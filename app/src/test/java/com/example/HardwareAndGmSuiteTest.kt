package com.example

import com.example.domain.CaptureInput
import com.example.domain.CaptureRateEngine
import com.example.domain.ExpeditionLogCategory
import com.example.domain.ExpeditionLogCodec
import com.example.domain.ExpeditionLogEntry
import com.example.domain.ForagingLootTable
import com.example.domain.HabitatZoneEngine
import com.example.domain.MajorStatus
import com.example.domain.PokeBallType
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.SpeciesFinderEngine
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import com.example.domain.WorldSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareAndGmSuiteTest {

    @Test
    fun masterBallIsGuaranteedEvenOnLegendaryFullHp() {
        val odds = CaptureRateEngine.calculate(
            CaptureInput(
                pokemonId = 150,
                speciesName = "Mewtwo",
                baseCatchRate = CaptureRateEngine.estimateCatchRate(150, 680),
                types = listOf(PokeType.PSYCHIC),
                hpPercent = 100,
                status = MajorStatus.NONE,
                ball = PokeBallType.MASTER
            )
        )
        assertTrue(odds.guaranteed)
        assertEquals(100.0, odds.catchChancePct, 0.01)
        assertEquals(1, odds.expectedBallsFor90Pct)
        val throwRes = CaptureRateEngine.simulateThrow(
            CaptureInput(150, "Mewtwo", 3, listOf(PokeType.PSYCHIC), ball = PokeBallType.MASTER),
            seed = 42L
        )
        assertTrue(throwRes.caught)
    }

    @Test
    fun lowHpAndSleepIncreaseOddsOverHealthyPokeBall() {
        val easy = CaptureRateEngine.calculate(
            CaptureInput(
                pokemonId = 131,
                speciesName = "Lapras",
                baseCatchRate = 45,
                types = listOf(PokeType.WATER, PokeType.ICE),
                hpPercent = 10,
                status = MajorStatus.SLEEP,
                ball = PokeBallType.NET
            )
        )
        val hard = CaptureRateEngine.calculate(
            CaptureInput(
                pokemonId = 131,
                speciesName = "Lapras",
                baseCatchRate = 45,
                types = listOf(PokeType.WATER, PokeType.ICE),
                hpPercent = 100,
                status = MajorStatus.NONE,
                ball = PokeBallType.POKE
            )
        )
        assertTrue(easy.ballConditionActive)
        assertTrue(easy.catchChancePct > hard.catchChancePct)
        assertTrue(easy.expectedBallsFor90Pct <= hard.expectedBallsFor90Pct)
    }

    @Test
    fun seasonCycleAndForagingLootAreDeterministic() {
        assertEquals(WorldSeason.SPRING, WorldSeason.forDay(1))
        assertEquals(WorldSeason.SUMMER, WorldSeason.forDay(11))
        assertEquals(WorldSeason.AUTUMN, WorldSeason.forDay(21))
        assertEquals(WorldSeason.WINTER, WorldSeason.forDay(31))
        assertEquals(WorldSeason.SPRING, WorldSeason.WINTER.next())

        val d1 = ForagingLootTable.roll(TtrpgBiome.TEMPERATE_FOREST, WorldSeason.AUTUMN, seed = 999L)
        val d2 = ForagingLootTable.roll(TtrpgBiome.TEMPERATE_FOREST, WorldSeason.AUTUMN, seed = 999L)
        assertEquals(d1, d2)
        val preview = ForagingLootTable.previewFor(TtrpgBiome.TEMPERATE_FOREST, WorldSeason.AUTUMN)
        assertTrue(preview.any { it.itemName == "Dusk Stone" })
    }

    @Test
    fun speciesFinderMatchesHabitatZoneRosterAndBagCodecRoundTrips() {
        val sampleDex = listOf(
            PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
            PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
            PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
            PokemonSummary(16, "pidgey", "Pidgey", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 251),
            PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
            PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535)
        )
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Test Atlas",
                seed = 12345L,
                regionCount = 1,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1)
            ),
            sampleDex
        )
        val region = world.regions.first()
        val ecology = HabitatZoneEngine.getOrBuild(region, sampleDex, setOf(1))
        val roamers = WorldSimulationEngine.computeRoamers(world, region, 12, 0f, sampleDex, ecologyMap = ecology)

        val regionPins = world.pins.filter { it.regionId == region.id }
        val anySpecies = ecology.zones.firstOrNull()?.commonRoster?.firstOrNull()?.id ?: 16
        val hit = SpeciesFinderEngine.findInRegion(anySpecies, regionPins, ecology, roamers)
        assertFalse(hit.isEmpty)

        val bag = mapOf("poke_ball" to 12, "ultra_ball" to 3, "potion" to 4)
        val decoded = ExpeditionLogCodec.decodeBagMap(ExpeditionLogCodec.encodeBagMap(bag))
        assertEquals(bag, decoded)

        val md = ExpeditionLogCodec.toMarkdown(
            "Red",
            listOf(
                ExpeditionLogEntry(
                    dayNumber = 3,
                    seasonName = "Autumn",
                    category = ExpeditionLogCategory.CAPTURE,
                    title = "Caught Lapras",
                    regionName = "Azure Coast",
                    tileX = 12,
                    tileY = 8
                )
            )
        )
        assertTrue(md.contains("# Expedition Log — Red"))
        assertTrue(md.contains("Caught Lapras"))
        assertTrue(md.contains("Day 3"))
    }
}

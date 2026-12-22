package com.example

import com.example.domain.DungeonGenerator
import com.example.domain.DungeonTheme
import com.example.domain.PokeType
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSearchIndex
import com.example.domain.PokemonSummary
import com.example.domain.RegionClimateBias
import com.example.domain.RegionSizePreset
import com.example.domain.RegionWeather
import com.example.domain.RulerMetrics
import com.example.domain.RulerPoint
import com.example.domain.StatsBlock
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.Weather
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldClockState
import com.example.domain.WorldSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasSimulationAndPerfTest {

    private val sampleRoster = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), baseStats = StatsBlock(45, 49, 49, 65, 65, 45), bst = 318),
        PokemonSummary(6, "charizard", "Charizard", listOf(PokeType.FIRE, PokeType.FLYING), baseStats = StatsBlock(78, 84, 78, 109, 85, 100), bst = 534, isFavorite = true),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), baseStats = StatsBlock(35, 55, 40, 50, 50, 90), bst = 320, isCached = true),
        PokemonSummary(94, "gengar", "Gengar", listOf(PokeType.GHOST, PokeType.POISON), baseStats = StatsBlock(60, 65, 60, 130, 75, 110), bst = 500, isCached = true),
        PokemonSummary(248, "tyranitar", "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK), baseStats = StatsBlock(100, 134, 110, 95, 100, 61), bst = 600),
        PokemonSummary(445, "garchomp", "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), baseStats = StatsBlock(108, 130, 95, 80, 85, 102), bst = 600, isFavorite = true)
    )

    @Test
    fun worldClock_wrapsDaysAndClassifiesTimeOfDay() {
        val start = WorldClockState(hour = 22, dayCount = 1)
        assertEquals(TimeOfDay.NIGHT, start.timeOfDay)
        val after = start.advance(8)
        assertEquals(6, after.hour)
        assertEquals(2, after.dayCount)
        assertEquals(TimeOfDay.DAWN, after.timeOfDay)
        assertEquals(TimeOfDay.DAY, start.copy(hour = 12).timeOfDay)
        assertEquals(TimeOfDay.DUSK, start.copy(hour = 18).timeOfDay)
    }

    @Test
    fun worldSimulation_weatherFerriesRoamersAndOutbreaksWork() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Simulation Test",
                seed = 424242L,
                regionCount = 2,
                sizePreset = RegionSizePreset.COMPACT
            ),
            sampleRoster
        )
        val region = world.regions.first()
        val wAuto = WorldSimulationEngine.weatherForRegion(region, 12, 1, locked = null)
        val wAutoRepeat = WorldSimulationEngine.weatherForRegion(region, 12, 1, locked = null)
        assertEquals(wAuto, wAutoRepeat)
        assertEquals(RegionWeather.STORM, WorldSimulationEngine.weatherForRegion(region, 12, 1, RegionWeather.STORM))
        assertEquals(Weather.RAIN, RegionWeather.STORM.arenaWeather)

        val ovrFerries = WorldSimulationEngine.computeOverviewFerries(world, 10, 0.25f)
        assertTrue(ovrFerries.isNotEmpty())
        ovrFerries.forEach { f ->
            assertTrue(f.curX in 0f..1f && f.curY in 0f..1f)
        }

        val regionPins = world.pins.filter { it.regionId == region.id }
        val ferries = WorldSimulationEngine.computeRegionFerries(region, regionPins, 10, 0.5f)
        ferries.forEach { f -> assertTrue(f.progress in 0f..1f) }

        val roamers = WorldSimulationEngine.computeRoamers(world, region, 10, 0.3f, sampleRoster)
        assertTrue(roamers.isNotEmpty())
        roamers.forEach { r ->
            assertTrue(region.inBounds(r.tileX, r.tileY))
            assertTrue(r.trail.isNotEmpty())
        }

        val outbreaks = WorldSimulationEngine.computeOutbreaks(world, region, 10, 1, sampleRoster)
        assertTrue(outbreaks.isNotEmpty())
        outbreaks.forEach { ob ->
            assertTrue(region.inBounds(ob.tileX, ob.tileY))
            assertTrue(ob.shinyMultiplier in listOf(2, 4))
            assertTrue(ob.remainingHours in 1..6)
        }
    }

    @Test
    fun dungeonGenerator_guaranteesConnectivityAndFogReveal() {
        DungeonTheme.entries.forEachIndexed { idx, theme ->
            val floor = DungeonGenerator.generateFloor(
                seed = 1000L + idx * 77L,
                floorNumber = 1,
                isLastFloor = true,
                theme = theme,
                bossSpeciesId = 248,
                bossName = "Tyranitar",
                bossLevel = 55
            )
            assertTrue("Floor for theme $theme must be connected", DungeonGenerator.isConnected(floor))
            val fog = DungeonGenerator.revealFloorFog(
                BooleanArray(floor.width * floor.height),
                floor.width,
                floor.height,
                floor.entranceX,
                floor.entranceY,
                radius = 3
            )
            assertTrue(fog[floor.index(floor.entranceX, floor.entranceY)])
        }

        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(seed = 999L, regionCount = 1, sizePreset = RegionSizePreset.COMPACT),
            sampleRoster
        )
        val region = world.regions.first()
        val pin = TtrpgPin(
            id = "dng_test",
            regionId = region.id,
            tileX = region.width / 2,
            tileY = region.height / 2,
            category = TtrpgPinCategory.DUNGEON,
            title = "Iron Cave",
            recommendedLevel = 28
        )
        val dungeon = DungeonGenerator.generateDungeon(pin, region, sampleRoster, (1..9).toSet())
        assertEquals(3, dungeon.floors.size)
        assertTrue(dungeon.floors.all { DungeonGenerator.isConnected(it) })
    }

    @Test
    fun rulerMetrics_measuresMultiPointDistanceAndCost() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(seed = 777L, regionCount = 1, sizePreset = RegionSizePreset.COMPACT),
            sampleRoster
        )
        val r = world.regions.first()
        val summary = RulerMetrics.measure(r, listOf(RulerPoint(2, 2), RulerPoint(8, 2), RulerPoint(8, 6)))
        assertEquals(10, summary.totalTiles)
        assertEquals(15f, summary.distanceKm, 0.01f)
        assertTrue(summary.totalMoveCost > 0f)
        assertTrue(summary.estimatedDays >= 0.5f)
    }

    @Test
    fun ecologyV2_includesOutbreakSlotAtTopWeight() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(seed = 1234L, regionCount = 1, sizePreset = RegionSizePreset.COMPACT),
            sampleRoster
        )
        val region = world.regions.first()
        val outbreaks = WorldSimulationEngine.computeOutbreaks(world, region, 22, 1, sampleRoster)
        val ob = outbreaks.first()
        val table = PokemonEcologyEngine.buildEncounterTable(
            allPokemon = sampleRoster,
            biome = region.biomeAt(ob.tileX, ob.tileY),
            regionMinLevel = region.minLevel,
            regionMaxLevel = region.maxLevel,
            tileDifficulty = 0.5f,
            allowedGens = (1..9).toSet(),
            seed = 88L,
            timeOfDay = TimeOfDay.NIGHT,
            weather = RegionWeather.STORM,
            activeOutbreak = ob
        )
        assertEquals("Outbreak", table.first().rarityLabel)
        assertEquals(ob.speciesId, table.first().pokemonId)
    }

    @Test
    fun pokemonSearchIndex_filtersByQueryTypeBitmaskStatsAndSortModes() {
        val index = PokemonSearchIndex.build(sampleRoster)

        // Exact #ID match
        val byId = index.query("#025", 1..1025, null, null, false, false, 0, 0, 0, 0, 0)
        assertEquals(listOf(25), byId.map { it.id })

        // Dual-type bitmask match
        val poisonGrass = index.query("", 1..1025, PokeType.GRASS, PokeType.POISON, false, false, 0, 0, 0, 0, 0)
        assertEquals(listOf(1), poisonGrass.map { it.id })

        // Favorites sorted by Speed desc (ordinal 4)
        val favFast = index.query("", 1..1025, null, null, true, false, 0, 0, 0, 0, 4)
        assertEquals(listOf(445, 6), favFast.map { it.id })

        // Cached + min SpA
        val cachedSpa = index.query("", 1..1025, null, null, false, true, 0, 0, 0, 100, 6)
        assertEquals(listOf(94), cachedSpa.map { it.id })

        // Sorted A-Z (ordinal 1)
        val alpha = index.query("", 1..1025, null, null, false, false, 0, 0, 0, 0, 1)
        assertEquals(listOf("Bulbasaur", "Charizard", "Garchomp", "Gengar", "Pikachu", "Tyranitar"), alpha.map { it.displayName })
    }
}

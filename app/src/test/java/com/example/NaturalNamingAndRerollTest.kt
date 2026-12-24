package com.example

import com.example.domain.BattleRngState
import com.example.domain.DungeonTheme
import com.example.domain.DungeonTile
import com.example.domain.FactionStateModel
import com.example.domain.HabitatZoneEngine
import com.example.domain.LocationLoreEngine
import com.example.domain.PlanetarySettings
import com.example.domain.PlanetaryWorldEngine
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionNamingCulture
import com.example.domain.RegionSizePreset
import com.example.domain.RegionWeather
import com.example.domain.RegionalQuestEngine
import com.example.domain.StatsBlock
import com.example.domain.TownDistrictEngine
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldFrontsAndFactionsEngine
import com.example.domain.WorldNameReroller
import com.example.domain.WorldNamingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NaturalNamingAndRerollTest {

    private fun assertNoBannedTokens(label: String, context: String) {
        val lower = label.lowercase()
        val hit = WorldNamingEngine.bannedAiFantasyTokens.firstOrNull { token ->
            if (token.contains(' ')) {
                lower.contains(token)
            } else {
                Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(lower)
            }
        }
        assertTrue("Found banned AI-ish token '$hit' in $context: '$label'", hit == null)
    }

    private val samplePokemon = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), baseStats = StatsBlock(45, 49, 49, 65, 65, 45)),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), baseStats = StatsBlock(39, 52, 43, 60, 50, 65)),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), baseStats = StatsBlock(44, 48, 65, 50, 64, 43)),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), baseStats = StatsBlock(35, 55, 40, 50, 50, 90)),
        PokemonSummary(74, "geodude", "Geodude", listOf(PokeType.ROCK, PokeType.GROUND), baseStats = StatsBlock(40, 80, 100, 30, 30, 20)),
        PokemonSummary(92, "gastly", "Gastly", listOf(PokeType.GHOST, PokeType.POISON), baseStats = StatsBlock(30, 35, 30, 100, 35, 80))
    )

    @Test
    fun allCultureBanks_containZeroBannedAiFantasyTokens() {
        var rng = BattleRngState(424242L)
        RegionNamingCulture.entries.forEach { culture ->
            repeat(8) {
                val (region, r1) = WorldNamingEngine.regionName(culture, emptySet(), rng)
                val (town, r2) = WorldNamingEngine.starterTown(culture, emptySet(), r1)
                val (city, r3) = WorldNamingEngine.city(culture, emptySet(), r2)
                val (port, r4) = WorldNamingEngine.port(culture, emptySet(), r3)
                val (dungeon, r5) = WorldNamingEngine.dungeon(culture, TtrpgBiome.TEMPERATE_FOREST, emptySet(), r4)
                val (peak, r6) = WorldNamingEngine.dungeon(culture, TtrpgBiome.MOUNTAIN_PEAK, emptySet(), r5)
                val (shrine, r7) = WorldNamingEngine.shrine(culture, emptySet(), r6)
                val (lake, r8) = WorldNamingEngine.lakeName(culture, emptySet(), r7)
                rng = r8

                assertNoBannedTokens(region, "$culture region")
                assertNoBannedTokens(town, "$culture starterTown")
                assertNoBannedTokens(city, "$culture city")
                assertNoBannedTokens(port, "$culture port")
                assertNoBannedTokens(dungeon, "$culture dungeon")
                assertNoBannedTokens(peak, "$culture peak")
                assertNoBannedTokens(shrine, "$culture shrine")
                assertNoBannedTokens(lake, "$culture lake")
            }
            PokeType.entries.forEach { type ->
                val (gym, next) = WorldNamingEngine.gymName(culture, type, rng)
                rng = next
                assertNoBannedTokens(gym, "$culture gym($type)")
            }
        }
    }

    @Test
    fun planetaryAndAtlasGenerators_produceNaturalNames() {
        val planet = PlanetaryWorldEngine.generate(
            PlanetarySettings(seed = 202612L, continentCount = 4)
        )
        planet.regions.forEach { r ->
            assertNoBannedTokens(r.name, "PlanetaryWorldEngine region")
        }

        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Kuroba World",
                seed = 778899L,
                regionCount = 4,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1, 2, 3),
                shrineDensity = 2,
                roamingPerRegion = 1
            )
        )
        world.regions.forEach { region ->
            assertNoBannedTokens(region.name, "Region name")
            HabitatZoneEngine.build(region, samplePokemon, setOf(1, 2, 3)).zones.forEach { zone ->
                assertNoBannedTokens(zone.name, "Habitat zone name")
            }
        }
        world.pins.forEach { pin ->
            assertNoBannedTokens(pin.title, "Pin title (${pin.category})")
            val region = world.regions.first { it.id == pin.regionId }
            val dossier = LocationLoreEngine.buildDossierForPin(
                pin = pin,
                culture = region.namingCulture,
                regionSeed = region.seed,
                allPokemon = samplePokemon,
                allowedGens = setOf(1, 2, 3)
            )
            if (dossier != null) {
                assertNoBannedTokens(dossier.leaderName, "Dossier leader")
            }
            if (pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT)) {
                val gym = TownDistrictEngine.buildTownGym(world.seed, region, pin, samplePokemon)
                assertNoBannedTokens(gym.leaderName, "Town gym leader")
                assertNoBannedTokens(gym.leaderTitle, "Town gym leaderTitle")
            }
        }
    }

    @Test
    fun factionsRoadsideEventsDungeonsAndQuests_useGroundedCopy() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Hinoki World",
                seed = 13579L,
                regionCount = 3,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1)
            )
        )
        val factions = WorldFrontsAndFactionsEngine.generateDefaultFactions(world.id, world.seed, world.regions)
        assertEquals(4, factions.size)
        factions.forEach { f ->
            assertNoBannedTokens(f.name, "Faction name")
            assertNoBannedTokens(f.capitalName, "Faction capital")
        }

        for (seed in 1L..25L) {
            val ev = WorldFrontsAndFactionsEngine.rollRoadsideEvent(TtrpgBiome.DESERT_DUNES, RegionWeather.RAIN, seed)
            assertNoBannedTokens(ev.title, "RoadsideEvent title")
            assertNoBannedTokens(ev.summary, "RoadsideEvent summary")
        }

        DungeonTheme.entries.forEach { assertNoBannedTokens(it.label, "DungeonTheme") }
        DungeonTile.entries.forEach { assertNoBannedTokens(it.label, "DungeonTile") }

        val reg = world.regions.first()
        val regPins = world.pins.filter { it.regionId == reg.id }
        val quests = RegionalQuestEngine.generateQuests(world, reg, regPins, samplePokemon)
        assertTrue(quests.isNotEmpty())
        quests.forEach { q ->
            assertNoBannedTokens(q.title, "Quest title")
            assertNoBannedTokens(q.npcName, "Quest npcName")
            assertNoBannedTokens(q.archetype.label, "Quest archetype")
        }
    }

    @Test
    fun rerollWorld_preservesIdsGeometryFogAndCustomGmNotes() {
        val base = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Old Saved World",
                seed = 98765L,
                regionCount = 3,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1, 2)
            )
        )
        val firstRegion = base.regions.first()
        val customNote = TtrpgPin(
            id = "custom_gm_pin_1",
            regionId = firstRegion.id,
            tileX = 4,
            tileY = 4,
            category = TtrpgPinCategory.GM_NOTE,
            title = "My Secret Base",
            note = "Keep this exact note text"
        )
        val withCustom = base.copy(pins = base.pins + customNote)
        val oldRegionNames = withCustom.regions.map { it.name }
        val oldTownTitles = withCustom.pins.filter { it.category == TtrpgPinCategory.TOWN || it.category == TtrpgPinCategory.CITY }.map { it.title }

        val rerolled = WorldNameReroller.rerollWorld(withCustom, nonce = 777777L)

        assertEquals(withCustom.id, rerolled.id)
        assertEquals(withCustom.regions.map { it.id }, rerolled.regions.map { it.id })
        assertEquals(withCustom.regions.map { it.width to it.height }, rerolled.regions.map { it.width to it.height })
        assertEquals(withCustom.regions.map { it.partyX to it.partyY }, rerolled.regions.map { it.partyX to it.partyY })
        assertTrue(withCustom.regions.zip(rerolled.regions).all { (a, b) -> a.biomes.contentEquals(b.biomes) })
        assertTrue(withCustom.regions.zip(rerolled.regions).all { (a, b) -> a.fogOfWar.contentEquals(b.fogOfWar) })
        assertEquals(withCustom.pins.map { it.id }, rerolled.pins.map { it.id })
        assertEquals(withCustom.pins.map { it.tileX to it.tileY }, rerolled.pins.map { it.tileX to it.tileY })
        assertEquals(withCustom.pins.map { it.note }, rerolled.pins.map { it.note })

        val preservedNote = rerolled.pins.first { it.id == "custom_gm_pin_1" }
        assertEquals("My Secret Base", preservedNote.title)
        assertEquals("Keep this exact note text", preservedNote.note)

        assertNotEquals(oldRegionNames, rerolled.regions.map { it.name })
        val newTownTitles = rerolled.pins.filter { it.category == TtrpgPinCategory.TOWN || it.category == TtrpgPinCategory.CITY }.map { it.title }
        assertNotEquals(oldTownTitles, newTownTitles)
        rerolled.regions.forEach { assertNoBannedTokens(it.name, "Rerolled region") }
        rerolled.pins.filter { it.id != "custom_gm_pin_1" }.forEach { assertNoBannedTokens(it.title, "Rerolled pin") }
    }

    @Test
    fun rerollFactionNames_replacesOldAiNamesWhileKeepingStats() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(worldName = "Kuroba", seed = 555L, regionCount = 2, sizePreset = RegionSizePreset.COMPACT)
        )
        val oldFactions = listOf(
            FactionStateModel("f1", world.id, "League Vanguard", 0xFF0000L, "Old ethos", 10f, 10f, strength = 82, relation = "ALLIED", capitalName = "Aetherion Citadel"),
            FactionStateModel("f2", world.id, "Obsidian Syndicate", 0x00FF00L, "Old ethos", 20f, 20f, strength = 37, relation = "RIVAL", capitalName = "Horizon Keep")
        )
        val refreshed = WorldNameReroller.rerollFactionNames(oldFactions, world.seed, world.regions)
        assertEquals(2, refreshed.size)
        assertEquals(82, refreshed[0].strength)
        assertEquals("ALLIED", refreshed[0].relation)
        assertEquals(37, refreshed[1].strength)
        assertEquals("RIVAL", refreshed[1].relation)
        refreshed.forEach {
            assertNoBannedTokens(it.name, "Refreshed faction name")
            assertNoBannedTokens(it.capitalName, "Refreshed faction capital")
        }
    }
}

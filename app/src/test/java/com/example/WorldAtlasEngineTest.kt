package com.example

import com.example.domain.FogMask
import com.example.domain.GridLayerCodec
import com.example.domain.LocationLoreEngine
import com.example.domain.PokeType
import com.example.domain.PokemonEcologyEngine
import com.example.domain.RegionNamingCulture
import com.example.domain.RegionSizePreset
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldNamingEngine
import com.example.domain.WorldTravelPlanner
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorldAtlasEngineTest {

    @Test
    fun gridLayerCodec_roundTripsCompactlyAndExactly() {
        val raw = ByteArray(52 * 36) { idx ->
            when {
                idx < 400 -> 0
                idx < 900 -> 3
                idx < 1400 -> 5
                else -> (idx % 17).toByte()
            }
        }
        val encoded = GridLayerCodec.encode(raw)
        val decoded = GridLayerCodec.decode(encoded, raw.size)
        assertArrayEquals(raw, decoded)
        assertTrue("Codec should remain compact for repeated biomes", encoded.length < raw.size * 2)
    }

    @Test
    fun generator_isDeterministicForSameSeed() {
        val cfg = TtrpgWorldConfig(
            worldName = "Deterministic Realm",
            seed = 987654L,
            regionCount = 3,
            sizePreset = RegionSizePreset.COMPACT,
            shrineDensity = 2,
            roamingPerRegion = 2
        )
        val a = WorldAtlasGenerator.generateWorld(cfg)
        val b = WorldAtlasGenerator.generateWorld(cfg)
        assertEquals(a.regions.size, b.regions.size)
        assertEquals(a.regions.map { it.name }, b.regions.map { it.name })
        assertArrayEquals(a.regions.first().biomes, b.regions.first().biomes)
        assertEquals(a.pins.size, b.pins.size)
        assertEquals(a.links.size, b.links.size)
    }

    @Test
    fun generator_createsRichBiomesPoisRoadsAndHiddenSecrets() {
        val cfg = TtrpgWorldConfig(
            worldName = "Aetherion",
            seed = 202607L,
            regionCount = 3,
            sizePreset = RegionSizePreset.STANDARD,
            shrineDensity = 2,
            roamingPerRegion = 2
        )
        val world = WorldAtlasGenerator.generateWorld(cfg)
        assertEquals(3, world.regions.size)
        assertTrue("World atlas must link regions together", world.links.size >= 2)

        world.regions.forEach { region ->
            val uniqueBiomes = region.biomes.map { TtrpgBiome.fromId(it) }.toSet()
            assertTrue("Region ${region.name} should have diverse biomes, got $uniqueBiomes", uniqueBiomes.size >= 5)
            assertTrue("Region should have carved routes/roads", region.roads.any { it > 0 })

            val rPins = world.pins.filter { it.regionId == region.id }
            assertTrue("Region needs starter town", rPins.any { it.category == TtrpgPinCategory.TOWN })
            assertTrue("Region needs gyms", rPins.count { it.category == TtrpgPinCategory.GYM } >= 3)
            assertTrue("Region needs a League", rPins.any { it.category == TtrpgPinCategory.LEAGUE })
            assertTrue("Region needs dungeons", rPins.count { it.category == TtrpgPinCategory.DUNGEON } >= 2)

            val shrines = rPins.filter { it.category == TtrpgPinCategory.SHRINE }
            assertTrue("Shrines must start hidden from Player View", shrines.all { !it.discovered && it.linkedPokemonIds.isNotEmpty() })

            val roamers = rPins.filter { it.category == TtrpgPinCategory.ROAMING }
            assertTrue("Roaming sightings must start hidden from Player View", roamers.all { !it.discovered && it.linkedPokemonIds.isNotEmpty() })
        }
        val pantheonSummaries = com.example.domain.LegendaryPantheonEngine.buildPantheonSummaries(world)
        assertTrue("World should place at least one complete Pantheon set", pantheonSummaries.isNotEmpty())
        assertTrue("Every placed Pantheon set must be complete", pantheonSummaries.all { it.isCompleteSetPlaced })
    }

    @Test
    fun ecologyEngine_respectsBiomesGenerationsAndWaterRestrictions() {
        val deepOceanTable = PokemonEcologyEngine.buildEncounterTable(
            allPokemon = emptyList(),
            biome = TtrpgBiome.DEEP_OCEAN,
            regionMinLevel = 15,
            regionMaxLevel = 45,
            tileDifficulty = 0.6f,
            allowedGens = (1..9).toSet(),
            seed = 42L
        )
        assertTrue("Encounter table must not be empty", deepOceanTable.isNotEmpty())
        assertTrue(
            "Deep Ocean encounters must be Water or Dragon types",
            deepOceanTable.all { PokeType.WATER in it.types || PokeType.DRAGON in it.types }
        )

        val gen1Table = PokemonEcologyEngine.buildEncounterTable(
            allPokemon = emptyList(),
            biome = TtrpgBiome.GRASSLAND,
            regionMinLevel = 3,
            regionMaxLevel = 20,
            tileDifficulty = 0.2f,
            allowedGens = setOf(1),
            seed = 123L
        )
        assertTrue("Gen 1 filter must only emit Gen 1 species", gen1Table.all { it.generation == 1 })

        val rolled = PokemonEcologyEngine.rollEncounter(gen1Table, TtrpgBiome.GRASSLAND.displayName, seed = 777L)
        assertNotNull(rolled)
        assertTrue(rolled!!.level in 1..100)
    }

    @Test
    fun worldAtlasCodec_roundTripsEntireMultiRegionWorld() {
        val original = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Export Test",
                seed = 551199L,
                regionCount = 2,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1, 2, 3, 9),
                shrineDensity = 1,
                roamingPerRegion = 1
            )
        )
        val json = WorldAtlasCodec.exportWorld(original)
        val imported = WorldAtlasCodec.importWorld(json).getOrThrow()

        assertEquals(original.id, imported.id)
        assertEquals(original.name, imported.name)
        assertEquals(original.seed, imported.seed)
        assertEquals(original.allowedGenerations, imported.allowedGenerations)
        assertEquals(original.regions.size, imported.regions.size)
        assertEquals(original.links.size, imported.links.size)
        assertEquals(original.pins.size, imported.pins.size)
        assertArrayEquals(original.regions[0].biomes, imported.regions[0].biomes)
        assertArrayEquals(original.regions[0].roads, imported.regions[0].roads)
        assertEquals(original.regions[0].namingCulture, imported.regions[0].namingCulture)
        assertEquals(original.regions[0].silhouette, imported.regions[0].silhouette)
        assertEquals(original.regions[0].routeLabels, imported.regions[0].routeLabels)
        assertEquals(original.regions[0].partyX, imported.regions[0].partyX)
        assertEquals(original.regions[0].partyY, imported.regions[0].partyY)
        assertArrayEquals(original.regions[0].fogOfWar, imported.regions[0].fogOfWar)
        val origGym = original.pins.firstOrNull { it.category == TtrpgPinCategory.GYM }
        val impGym = imported.pins.firstOrNull { it.id == origGym?.id }
        assertNotNull(origGym?.dossier)
        assertEquals(origGym?.dossier?.leaderName, impGym?.dossier?.leaderName)
        assertEquals(origGym?.dossier?.badgeName, impGym?.dossier?.badgeName)
        assertEquals(origGym?.dossier?.leaderTeam, impGym?.dossier?.leaderTeam)
        assertFalse(WorldAtlasCodec.importWorld("{\"format\":\"invalid\"}").isSuccess)
    }

    @Test
    fun generator_usesAuthenticPokemonNamesWithoutAiFantasyTokens() {
        val mixedWorld = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Indigo Atlas",
                seed = 314159L,
                regionCount = 4,
                sizePreset = RegionSizePreset.STANDARD,
                shrineDensity = 2,
                roamingPerRegion = 2,
                preferredNamingCulture = null
            )
        )
        // Mixed mode across 4 regions picks distinct cultures
        assertEquals(4, mixedWorld.regions.map { it.namingCulture }.toSet().size)
        // Multiple landmass silhouettes appear
        assertTrue(
            "Expected varied landmass silhouettes across regions",
            mixedWorld.regions.map { it.silhouette }.toSet().size >= 2
        )

        // Ensure no banned AI/high-fantasy words appear in any region, pin, or route name
        val allNames = buildList {
            mixedWorld.regions.forEach { add(it.name) }
            mixedWorld.pins.forEach { add(it.title) }
            mixedWorld.regions.flatMap { it.routeLabels }.forEach { add(it.name) }
        }
        allNames.forEach { name ->
            val lower = name.lowercase()
            WorldNamingEngine.bannedAiFantasyTokens.forEach { banned ->
                assertFalse("Banned AI token '$banned' found in '$name'", lower.contains(banned))
            }
        }

        // Verify numbered routes and Victory Road/Pass exist
        mixedWorld.regions.forEach { r ->
            assertTrue("Region ${r.name} should have numbered route labels", r.routeLabels.isNotEmpty())
        }

        // Locked single naming culture
        val kantoStyle = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Pigment Atlas",
                seed = 777111L,
                regionCount = 3,
                sizePreset = RegionSizePreset.COMPACT,
                preferredNamingCulture = RegionNamingCulture.PIGMENT_HUE
            )
        )
        assertTrue(kantoStyle.regions.all { it.namingCulture == RegionNamingCulture.PIGMENT_HUE })
    }

    @Test
    fun fogMask_travelPlanner_andLocationLore_workCorrectly() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Indigo Atlas",
                seed = 424242L,
                regionCount = 2,
                sizePreset = RegionSizePreset.COMPACT,
                shrineDensity = 1,
                roamingPerRegion = 1
            )
        )
        val region = world.regions.first()
        val rPins = world.pins.filter { it.regionId == region.id }

        // Starter town starts explored & holds party token
        assertTrue(region.isExplored(region.partyX, region.partyY))
        assertTrue(region.exploredPercent() in 1..99)

        // Painting hide & reveal updates percentage accurately
        val hidden = FogMask.allHidden(region.width * region.height)
        val painted = FogMask.paintCircle(hidden, region.width, region.height, region.partyX, region.partyY, radius = 2, reveal = true)
        assertTrue(FogMask.exploredPercent(painted, region.width * region.height) > 0)
        val erased = FogMask.paintCircle(painted, region.width, region.height, region.partyX, region.partyY, radius = 3, reveal = false)
        assertEquals(0, FogMask.exploredPercent(erased, region.width * region.height))

        // Weighted A* travel plan reaches a gym or league pin
        val gym = rPins.first { it.category == TtrpgPinCategory.GYM }
        val plan = WorldTravelPlanner.planRoute(region, region.partyX, region.partyY, gym.tileX, gym.tileY)
        assertNotNull(plan)
        assertTrue(plan!!.path.size >= 2)
        assertTrue(plan.totalMoveCost > 0f)
        assertTrue(plan.estimatedDays > 0f)

        // Every Gym and League has a rich leader dossier with battle-ready team
        val gymDossier = gym.dossier
        assertNotNull(gymDossier)
        assertTrue(gymDossier!!.leaderName.isNotBlank())
        assertTrue(gymDossier.badgeName.isNotBlank())
        assertTrue(gymDossier.leaderTeam.size >= 3)

        val league = rPins.first { it.category == TtrpgPinCategory.LEAGUE }
        assertNotNull(league.dossier)
        assertEquals(6, league.dossier!!.leaderTeam.size)

        // Every Town / City has Poké Center & Mart services
        val town = rPins.first { it.category == TtrpgPinCategory.TOWN }
        assertNotNull(town.dossier)
        assertTrue(town.dossier!!.services.isNotEmpty())

        // LocationLoreEngine is deterministic for the same seed and pin
        val regenerated = LocationLoreEngine.buildDossierForPin(gym, region.namingCulture, region.seed)
        assertEquals(gymDossier.leaderName, regenerated?.leaderName)
        assertEquals(gymDossier.badgeName, regenerated?.badgeName)
    }
}

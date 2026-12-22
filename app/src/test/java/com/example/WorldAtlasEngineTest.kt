package com.example

import com.example.domain.GridLayerCodec
import com.example.domain.PokeType
import com.example.domain.PokemonEcologyEngine
import com.example.domain.RegionSizePreset
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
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
            assertEquals(2, shrines.size)
            assertTrue("Shrines must start hidden from Player View", shrines.all { !it.discovered && it.linkedPokemonIds.isNotEmpty() })

            val roamers = rPins.filter { it.category == TtrpgPinCategory.ROAMING }
            assertEquals(2, roamers.size)
            assertTrue("Roaming sightings must start hidden from Player View", roamers.all { !it.discovered && it.linkedPokemonIds.isNotEmpty() })
        }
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
        assertFalse(WorldAtlasCodec.importWorld("{\"format\":\"invalid\"}").isSuccess)
    }
}

package com.example

import com.example.domain.AtlasMapLayer
import com.example.domain.ChunkCoord
import com.example.domain.ChunkGridMath
import com.example.domain.DeviceCapabilities
import com.example.domain.MultiLayerMapEngine
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.QuestStatus
import com.example.domain.RegionalQuestEngine
import com.example.domain.RegionSizePreset
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AtlasV3AndPerfTest {

    private val samplePokemon = listOf(
        PokemonSummary(id = 6, apiName = "charizard", displayName = "Charizard", types = listOf(PokeType.FIRE, PokeType.FLYING), bst = 534),
        PokemonSummary(id = 25, apiName = "pikachu", displayName = "Pikachu", types = listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(id = 94, apiName = "gengar", displayName = "Gengar", types = listOf(PokeType.GHOST, PokeType.POISON), bst = 500),
        PokemonSummary(id = 149, apiName = "dragonite", displayName = "Dragonite", types = listOf(PokeType.DRAGON, PokeType.FLYING), bst = 600),
        PokemonSummary(id = 248, apiName = "tyranitar", displayName = "Tyranitar", types = listOf(PokeType.ROCK, PokeType.DARK), bst = 600),
        PokemonSummary(id = 376, apiName = "metagross", displayName = "Metagross", types = listOf(PokeType.STEEL, PokeType.PSYCHIC), bst = 600)
    )

    private fun makeWorld() = WorldAtlasGenerator.generateWorld(
        config = TtrpgWorldConfig(
            worldName = "Indigo V3",
            seed = 424242L,
            regionCount = 2,
            sizePreset = RegionSizePreset.COMPACT,
            allowedGenerations = setOf(1, 2, 3)
        ),
        allPokemon = samplePokemon
    )

    @Test
    fun performanceGovernorAdaptsForAndroid6LowRamAndBatterySaver() {
        val api23LowRam = DeviceCapabilities(apiLevel = 23, isLowRamDevice = true, memoryClassMb = 128, isPowerSaveMode = false)
        val ecoAuto = PerformanceGovernor.resolve(PerfMode.AUTO, api23LowRam)
        assertEquals("Eco Lite", ecoAuto.effectiveTierName)
        assertTrue(ecoAuto.useRgb565Chunks)
        assertEquals(0, ecoAuto.prefetchRing)
        assertTrue(ecoAuto.animationIntervalMs >= 100L)

        val api23Normal = DeviceCapabilities(apiLevel = 23, isLowRamDevice = false, memoryClassMb = 192, isPowerSaveMode = false)
        val balanced = PerformanceGovernor.resolve(PerfMode.AUTO, api23Normal)
        assertEquals("Balanced", balanced.effectiveTierName)
        assertTrue(balanced.useRgb565Chunks)

        val modernBatterySaver = DeviceCapabilities(apiLevel = 35, isLowRamDevice = false, memoryClassMb = 512, isPowerSaveMode = true)
        val saver = PerformanceGovernor.resolve(PerfMode.AUTO, modernBatterySaver)
        assertEquals("Eco Lite", saver.effectiveTierName)

        val modernFull = PerformanceGovernor.resolve(PerfMode.AUTO, DeviceCapabilities(35, false, 512, false))
        assertEquals("Full Quality", modernFull.effectiveTierName)
        assertEquals(false, modernFull.useRgb565Chunks)
        assertEquals(16L, modernFull.animationIntervalMs)
    }

    @Test
    fun chunkGridMathBoundsAndViewportCullingWork() {
        val bounds = ChunkGridMath.chunkBounds(ChunkCoord(2, 1), regionWidth = 36, regionHeight = 24, chunkTiles = 16)
        assertEquals(32, bounds.startX)
        assertEquals(36, bounds.endX)
        assertEquals(16, bounds.startY)
        assertEquals(24, bounds.endY)

        val tight = ChunkGridMath.visibleChunks(84, 60, 16, 0.0f, 0.0f, 0.1f, 0.1f, prefetchRing = 0)
        assertEquals(listOf(ChunkCoord(0, 0)), tight)

        val withRing = ChunkGridMath.visibleChunks(84, 60, 16, 0.0f, 0.0f, 0.1f, 0.1f, prefetchRing = 1)
        assertTrue(withRing.contains(ChunkCoord(1, 0)))
        assertTrue(withRing.contains(ChunkCoord(0, 1)))
        assertTrue(withRing.contains(ChunkCoord(1, 1)))
        assertEquals(4, withRing.size)
    }

    @Test
    fun worldAtlasCodecV2DeflateIsSmallerAndBackwardCompatible() {
        val world = makeWorld()
        val v1Json = WorldAtlasCodec.exportWorldLegacyJson(world)
        val v2Compressed = WorldAtlasCodec.exportWorld(world, compressed = true)

        assertTrue("v2 envelope should be flagged", v2Compressed.contains("dextactics-atlas-v2"))
        assertTrue("v2 DEFLATE (${v2Compressed.length}) should be smaller than v1 (${v1Json.length})", v2Compressed.length < v1Json.length)

        val decodedV2 = WorldAtlasCodec.importWorld(v2Compressed).getOrThrow()
        assertEquals(world.id, decodedV2.id)
        assertEquals(world.regions.size, decodedV2.regions.size)
        assertEquals(world.pins.size, decodedV2.pins.size)

        val decodedV1 = WorldAtlasCodec.importWorld(v1Json).getOrThrow()
        assertEquals(world.name, decodedV1.name)
    }

    @Test
    fun multiLayerMapEngineGeneratesSkyAndUndergroundWithPortals() {
        val world = makeWorld()
        val region = world.regions.first()
        val pins = world.pins.filter { it.regionId == region.id }

        val surfacePortals = MultiLayerMapEngine.buildSurfacePortals(region, pins)
        assertTrue(surfacePortals.any { it.toLayer == AtlasMapLayer.SKY })
        assertTrue(surfacePortals.any { it.toLayer == AtlasMapLayer.UNDERGROUND })

        val sky = MultiLayerMapEngine.buildLayer(region, pins, AtlasMapLayer.SKY)
        val under = MultiLayerMapEngine.buildLayer(region, pins, AtlasMapLayer.UNDERGROUND)
        assertTrue(sky.portals.size >= 2)
        assertTrue(under.portals.size >= 2)
        assertTrue(sky.portals.all { sky.tileAt(it.tileX, it.tileY).isPassable })
        assertTrue(under.portals.all { under.tileAt(it.tileX, it.tileY).isPassable })

        val enc = MultiLayerMapEngine.buildLayerEncounterTable(
            samplePokemon,
            sky.tileAt(sky.portals.first().tileX, sky.portals.first().tileY),
            region.minLevel,
            region.maxLevel,
            world.allowedGenerations,
            12345L
        )
        assertTrue(enc.isNotEmpty())
    }

    @Test
    fun regionalQuestEngineLifecycleAndMetadataTagRoundTrip() {
        val world = makeWorld()
        val region = world.regions.first()
        val pins = world.pins.filter { it.regionId == region.id }

        val quests = RegionalQuestEngine.generateQuests(world, region, pins, samplePokemon)
        assertEquals(6, quests.count { !it.id.startsWith("q_seal_") })
        assertTrue(quests.size >= 6)

        val statuses = mapOf(
            quests[0].id to QuestStatus.ACTIVE,
            quests[1].id to QuestStatus.COMPLETED
        )
        val encodedNotes = RegionalQuestEngine.encodeIntoWorldNotes("Party heading east.", statuses)
        assertTrue(encodedNotes.contains("Party heading east."))
        assertEquals("Party heading east.", RegionalQuestEngine.stripQuestTag(encodedNotes))

        val decoded = RegionalQuestEngine.decodeFromWorldNotes(encodedNotes)
        assertEquals(QuestStatus.ACTIVE, decoded[quests[0].id])
        assertEquals(QuestStatus.COMPLETED, decoded[quests[1].id])
    }
}

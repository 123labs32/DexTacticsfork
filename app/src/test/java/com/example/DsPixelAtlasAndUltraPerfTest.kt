package com.example

import com.example.domain.AtlasArtStyle
import com.example.domain.AtlasMapLayer
import com.example.domain.AtlasRenderStats
import com.example.domain.DeviceCapabilities
import com.example.domain.DsPixelChunkRasterizer
import com.example.domain.DsPixelPalettes
import com.example.domain.DsPixelSpriteAtlas
import com.example.domain.MultiLayerMapEngine
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DsPixelAtlasAndUltraPerfTest {

    @Test
    fun performanceGovernorResolvesUltraEcoBalancedAndFull() {
        val android6LowRam = DeviceCapabilities(apiLevel = 23, isLowRamDevice = true, memoryClassMb = 96, isPowerSaveMode = false)
        val autoUltra = PerformanceGovernor.resolve(PerfMode.AUTO, android6LowRam)
        assertEquals("Ultra Perf", autoUltra.effectiveTierName)
        assertFalse(autoUltra.enableLiveLoop)
        assertEquals(0, autoUltra.weatherParticleCap)
        assertEquals(16, autoUltra.maxTilePx)
        assertEquals(PerformanceGovernor.ULTRA_CACHE_BYTES, autoUltra.maxChunkCacheBytes)

        val modern = DeviceCapabilities(apiLevel = 35, isLowRamDevice = false, memoryClassMb = 512, isPowerSaveMode = false)
        val full = PerformanceGovernor.resolve(PerfMode.FULL, modern)
        assertEquals("Full Quality", full.effectiveTierName)
        assertTrue(full.enableLiveLoop)
        assertTrue(full.enableFoamFrames)
        assertEquals(32, full.maxTilePx)

        val explicitUltra = PerformanceGovernor.resolve(PerfMode.ULTRA, modern)
        assertEquals("Ultra Perf", explicitUltra.effectiveTierName)
        assertTrue(explicitUltra.useRgb565Chunks)
        assertFalse(explicitUltra.enableCloudShadows)

        assertEquals(AtlasArtStyle.CLASSIC, AtlasArtStyle.PIXEL_DS.next())
        assertEquals(AtlasArtStyle.PIXEL_DS, AtlasArtStyle.CLASSIC.next())
    }

    @Test
    fun allBiomesSeasonsAndPinLandmarksRasterizeCleanly() {
        for (season in WorldSeason.entries) {
            for (tod in TimeOfDay.entries) {
                for (biome in TtrpgBiome.entries) {
                    val ramp = DsPixelPalettes.biomeRamp(biome, season, darkTheme = false, timeOfDay = tod)
                    assertEquals(0xFF, DsPixelPalettes.a(ramp.base))
                    assertEquals(0xFF, DsPixelPalettes.a(ramp.outline))
                }
            }
        }

        // Night window glow stays luminous warm gold
        val townNight = DsPixelSpriteAtlas.rasterizeLandmark(TtrpgPinCategory.TOWN, WorldSeason.SUMMER, TimeOfDay.NIGHT, darkTheme = false)
        val townDay = DsPixelSpriteAtlas.rasterizeLandmark(TtrpgPinCategory.TOWN, WorldSeason.SUMMER, TimeOfDay.DAY, darkTheme = false)
        assertTrue(townNight.any { it == DsPixelPalettes.windowNightGlow })
        assertFalse(townDay.any { it == DsPixelPalettes.windowNightGlow })

        for (cat in TtrpgPinCategory.entries) {
            val px = DsPixelSpriteAtlas.rasterizeLandmark(cat)
            assertEquals(DsPixelSpriteAtlas.PIXELS, px.size)
            assertTrue("Expected non-empty pixels for $cat", px.count { it != 0 } > 40)
        }
    }

    @Test
    fun pixelChunkRasterizerBlitsSurfaceSkyUndergroundAndAnimatesFoam() {
        val sampleDex = listOf(
            PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
            PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
            PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
            PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320)
        )
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(worldName = "Pixel Test", seed = 7777L, regionCount = 1, sizePreset = RegionSizePreset.COMPACT, allowedGenerations = setOf(1)),
            sampleDex
        )
        val region = world.regions.first()
        val pins = world.pins.filter { it.regionId == region.id }
        val waterDist = IntArray(region.width * region.height) { idx ->
            val x = idx % region.width
            val y = idx / region.width
            if (region.biomeAt(x, y).isWater) 1 else 0
        }

        val cw = 16
        val ch = 16
        val buf0 = IntArray(cw * 16 * ch * 16)
        val buf1 = IntArray(cw * 16 * ch * 16)
        DsPixelChunkRasterizer.rasterizeSurfaceChunk(
            buf0, region, waterDist, pins, 0, 0, cw, ch,
            WorldSeason.SPRING, TimeOfDay.DAY, darkTheme = false,
            foamFrame = 0, allowNightWindowGlow = true, drawProps = true, drawLandmarks = true
        )
        DsPixelChunkRasterizer.rasterizeSurfaceChunk(
            buf1, region, waterDist, pins, 0, 0, cw, ch,
            WorldSeason.SPRING, TimeOfDay.DAY, darkTheme = false,
            foamFrame = 1, allowNightWindowGlow = true, drawProps = true, drawLandmarks = true
        )
        assertTrue("Every Surface pixel must be opaque", buf0.all { DsPixelPalettes.a(it) == 0xFF })
        assertNotEquals("Foam frame 0 and 1 should differ on water/coast chunk", buf0.toList(), buf1.toList())

        val skyLayer = MultiLayerMapEngine.buildLayer(region, pins, AtlasMapLayer.SKY)
        val underLayer = MultiLayerMapEngine.buildLayer(region, pins, AtlasMapLayer.UNDERGROUND)
        val skyBuf = IntArray(cw * 16 * ch * 16)
        val underBuf = IntArray(cw * 16 * ch * 16)
        DsPixelChunkRasterizer.rasterizeSkyChunk(skyBuf, skyLayer, region.seed, 0, 0, cw, ch, darkTheme = false, foamFrame = 0)
        DsPixelChunkRasterizer.rasterizeUndergroundChunk(underBuf, underLayer, region.seed, 0, 0, cw, ch, darkTheme = false)
        assertTrue(skyBuf.all { DsPixelPalettes.a(it) == 0xFF })
        assertTrue(underBuf.all { DsPixelPalettes.a(it) == 0xFF })

        AtlasRenderStats.reset()
        AtlasRenderStats.recordChunkBuild(2_500_000L, reusedFromPool = true)
        assertEquals(1, AtlasRenderStats.totalChunksBuilt)
        assertEquals(1, AtlasRenderStats.poolReuses)
        assertTrue(AtlasRenderStats.lastChunkBuildMs >= 2.0f)
    }
}

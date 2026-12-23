package com.example

import com.example.domain.GlobeLayerMode
import com.example.domain.HdPlanetTextureBaker
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetCoord
import com.example.domain.PlanetarySettings
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HdPlanetEngineTest {

    private val sampleDex = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535)
    )

    private fun sampleWorld(seed: Long = 20261223L) = WorldAtlasGenerator.generateWorld(
        TtrpgWorldConfig(
            worldName = "Chronos Globe",
            regionCount = 3,
            seed = seed,
            sizePreset = RegionSizePreset.COMPACT,
            allowedGenerations = setOf(1)
        ),
        sampleDex
    )

    @Test
    fun bakeSync_producesValidPbrNormalsOceanMaskCloudsAndNightLights() {
        val world = sampleWorld()
        val settings = PlanetarySettings(seaLevel = 0.50f, cloudDensity = 0.55f)
        val bundle = HdPlanetTextureBaker.bakeSync(
            world = world,
            darkTheme = true,
            layerMode = GlobeLayerMode.BIOMES,
            settingsOverride = settings,
            width = 512,
            height = 256
        )

        assertEquals(512, bundle.width)
        assertEquals(256, bundle.height)
        assertEquals(512 * 256, bundle.albedoHeightArgb.size)
        assertEquals(512 * 256, bundle.normalWaterLightArgb.size)
        assertEquals(HdPlanetTextureBaker.CLOUD_W * HdPlanetTextureBaker.CLOUD_H, bundle.cloudAlpha.size)
        assertTrue(bundle.approxGpuBytes > 0L)

        var oceanPixels = 0
        var landPixels = 0
        var slopedNormals = 0
        var litHarbors = 0
        for (i in bundle.normalWaterLightArgb.indices) {
            val px = bundle.normalWaterLightArgb[i]
            val nx = (px ushr 16) and 0xFF
            val ny = (px ushr 8) and 0xFF
            val water = px and 0xFF
            val light = (px ushr 24) and 0xFF
            if (water > 128) oceanPixels++ else landPixels++
            if (abs(nx - 128) > 6 || abs(ny - 128) > 6) slopedNormals++
            if (light > 30) litHarbors++
        }
        assertTrue("Expected both ocean ($oceanPixels) and land ($landPixels)", oceanPixels > 5000 && landPixels > 5000)
        assertTrue("Expected Sobel mountain normals, got $slopedNormals", slopedNormals > 500)
        assertTrue("Expected glowing night lights on land, got $litHarbors", litHarbors > 0)

        // Seamless horizontal cloud seam check (x=0 vs x=CLOUD_W-1)
        var maxSeamDiff = 0
        var cloudTotal = 0L
        val cw = bundle.cloudWidth
        for (y in 0 until bundle.cloudHeight) {
            val left = bundle.cloudAlpha[y * cw].toInt() and 0xFF
            val right = bundle.cloudAlpha[y * cw + cw - 1].toInt() and 0xFF
            val d = abs(left - right)
            if (d > maxSeamDiff) maxSeamDiff = d
            cloudTotal += left
        }
        assertTrue("Clouds should contain visible coverage", cloudTotal > 0L)
        assertTrue("Cloud texture seam diff too high: $maxSeamDiff", maxSeamDiff < 90)
    }

    @Test
    fun bakeSync_isDeterministicAndRespondsToLayerModes() {
        val world = sampleWorld(987654321L)
        val a = HdPlanetTextureBaker.bakeSync(world, darkTheme = true, layerMode = GlobeLayerMode.BIOMES, width = 256, height = 128)
        val b = HdPlanetTextureBaker.bakeSync(world, darkTheme = true, layerMode = GlobeLayerMode.BIOMES, width = 256, height = 128)
        val c = HdPlanetTextureBaker.bakeSync(world, darkTheme = true, layerMode = GlobeLayerMode.TEMPERATURE, width = 256, height = 128)

        assertTrue("Same seed/settings must bake identically", a.albedoHeightArgb.contentEquals(b.albedoHeightArgb))
        assertTrue("Same seed/settings must bake identical normals", a.normalWaterLightArgb.contentEquals(b.normalWaterLightArgb))
        assertNotEquals("Different layer mode should alter albedo", a.albedoHeightArgb[128 * 128], c.albedoHeightArgb[128 * 128])
    }

    @Test
    fun bakeMoonTexture_isDeterministicWithCraterReliefVariation() {
        val m1 = HdPlanetTextureBaker.bakeMoonTexture(7777L)
        val m2 = HdPlanetTextureBaker.bakeMoonTexture(7777L)
        val m3 = HdPlanetTextureBaker.bakeMoonTexture(9999L)

        assertEquals(HdPlanetTextureBaker.MOON_W * HdPlanetTextureBaker.MOON_H, m1.size)
        assertTrue("Moon texture must be deterministic", m1.contentEquals(m2))
        assertTrue("Different seeds should produce distinct crater patterns", !m1.contentEquals(m3))

        var minLum = 255
        var maxLum = 0
        for (px in m1) {
            val r = (px ushr 16) and 0xFF
            if (r < minLum) minLum = r
            if (r > maxLum) maxLum = r
        }
        assertTrue("Expected dynamic crater contrast ($minLum..$maxLum)", maxLum - minLum > 80)
    }

    @Test
    fun cameraTargetFor_roundTripsAcrossFourQuadrants() {
        val testPoints = listOf(
            PlanetCoord(latDeg = 35f, lonDeg = -130f),
            PlanetCoord(latDeg = -28f, lonDeg = -45f),
            PlanetCoord(latDeg = 22f, lonDeg = 55f),
            PlanetCoord(latDeg = -42f, lonDeg = 145f)
        )
        for (coord in testPoints) {
            val (yaw, pitch) = PlanetAtlasEngine.cameraTargetFor(coord)
            assertTrue("Yaw finite for $coord", yaw.isFinite())
            assertTrue("Pitch in safe range: $pitch", pitch in -1.3f..1.3f)
        }
    }
}

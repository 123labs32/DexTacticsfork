package com.example

import com.example.domain.AtlasOverviewMode
import com.example.domain.AtlasRenderStats
import com.example.domain.DeviceCapabilities
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetCoord
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PlanetAtlasAndUniversalPerfTest {

    private val sampleDex = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535)
    )

    private val sampleWorld by lazy {
        WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Solis Globe Test",
                regionCount = 3,
                seed = 774123L,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1)
            ),
            sampleDex
        )
    }

    @Test
    fun placeRegionsOnPlanetProducesValidClimateAlignedCoords() {
        val placements = PlanetAtlasEngine.placeRegionsOnPlanet(sampleWorld)
        assertEquals(sampleWorld.regions.size, placements.size)
        placements.forEach { p ->
            assertTrue("lat out of range: ${p.coord.latDeg}", p.coord.latDeg in -72f..72f)
            assertTrue("lon out of range: ${p.coord.lonDeg}", p.coord.lonDeg in -180f..180f)
            assertTrue(p.spanLonDeg > 0f && p.spanLatDeg > 0f)
        }
    }

    @Test
    fun bakePlanetTextureProducesOpaqueTerrainCloudsAndNightLights() {
        val tex = PlanetAtlasEngine.bakePlanetTexture(sampleWorld, darkTheme = true)
        assertEquals(PlanetAtlasEngine.TEX_W, tex.width)
        assertEquals(PlanetAtlasEngine.TEX_H, tex.height)
        assertEquals(tex.width * tex.height, tex.terrainArgb.size)

        var anyTransparent = false
        for (px in tex.terrainArgb) {
            if ((px ushr 24) != 0xFF) {
                anyTransparent = true
                break
            }
        }
        assertFalse("Equirectangular planet terrain must be fully opaque", anyTransparent)
        assertTrue("Planet must contain glowing night-side pin/city lights", tex.nightLights.any { (it.toInt() and 0xFF) > 0 })
        assertTrue("Planet must contain cloud cover bytes", tex.clouds.any { (it.toInt() and 0xFF) > 0 })
    }

    @Test
    fun sphereLutContainsUnitLengthNormals() {
        val lut = PlanetAtlasEngine.getOrBuildLut(96)
        assertTrue("LUT should cover circular disk", lut.count in 6000..8000)
        for (i in 0 until lut.count step 73) {
            val magSq = lut.nx[i] * lut.nx[i] + lut.ny[i] * lut.ny[i] + lut.nz[i] * lut.nz[i]
            assertTrue("Normal must be unit length, got $magSq", abs(magSq - 1f) < 0.02f)
        }
    }

    @Test
    fun renderGlobeFrameRespondsToSpinAndSeasonalAxialTilt() {
        val lut = PlanetAtlasEngine.getOrBuildLut(64)
        val tex = PlanetAtlasEngine.bakePlanetTexture(sampleWorld, darkTheme = true)
        val frameA = IntArray(64 * 64)
        val frameSpun = IntArray(64 * 64)
        val frameWinter = IntArray(64 * 64)

        PlanetAtlasEngine.renderGlobeFrame(
            out = frameA, lut = lut, texture = tex,
            yawRad = 0f, pitchRad = 0.1f, sunLonRad = 0f, season = WorldSeason.SUMMER,
            cloudShift = 0f, currentShift = 0f, showClouds = true, showDayNight = true, showCurrents = true
        )
        // Corner pixel outside disk stays transparent
        assertEquals(0, frameA[0])
        // Center pixel inside disk is opaque
        assertEquals(0xFF, frameA[32 * 64 + 32] ushr 24)

        PlanetAtlasEngine.renderGlobeFrame(
            out = frameSpun, lut = lut, texture = tex,
            yawRad = 1.4f, pitchRad = 0.1f, sunLonRad = 0f, season = WorldSeason.SUMMER,
            cloudShift = 0f, currentShift = 0f, showClouds = true, showDayNight = true, showCurrents = true
        )
        assertTrue("Spinning yaw must change rendered pixels", frameA.indices.any { frameA[it] != frameSpun[it] })

        PlanetAtlasEngine.renderGlobeFrame(
            out = frameWinter, lut = lut, texture = tex,
            yawRad = 0f, pitchRad = 0.1f, sunLonRad = 0f, season = WorldSeason.WINTER,
            cloudShift = 0f, currentShift = 0f, showClouds = true, showDayNight = true, showCurrents = true
        )
        assertTrue("Changing axial tilt season must shift terminator shading", frameA.indices.any { frameA[it] != frameWinter[it] })
    }

    @Test
    fun projectPointCullsBackHemisphereAndArcCrossesDateLine() {
        val front = PlanetAtlasEngine.projectPoint(0f, 0f, yawRad = 0f, pitchRad = 0f, radiusPx = 100f, centerX = 200f, centerY = 200f)
        val back = PlanetAtlasEngine.projectPoint(0f, 180f, yawRad = 0f, pitchRad = 0f, radiusPx = 100f, centerX = 200f, centerY = 200f)
        assertTrue(front.visible)
        assertFalse(back.visible)

        val arcPts = ArrayList<Triple<Float, Float, Float>>()
        PlanetAtlasEngine.sampleGreatCircleArc(
            from = PlanetCoord(10f, 170f),
            to = PlanetCoord(10f, -170f),
            steps = 16,
            maxAltitude = 0.16f,
            outCoords = arcPts
        )
        assertEquals(17, arcPts.size)
        // Great-circle shortest path across ±180° stays near the Pacific date line (|lon| >= 169°)
        arcPts.forEach { (_, lon, alt) ->
            assertTrue("Expected arc to wrap shortest path across ±180°, got $lon", abs(lon) >= 169f)
            assertTrue("Altitude must stay non-negative", alt >= 0f)
        }
        assertTrue("Midpoint should arc above surface", arcPts[8].third > 0.12f)
    }

    @Test
    fun performanceGovernorScalesByRefreshRateAndGlobeResolutionAcrossTiers() {
        val full60 = PerformanceGovernor.resolve(PerfMode.FULL, DeviceCapabilities(34, false, 512, false, 60))
        val full90 = PerformanceGovernor.resolve(PerfMode.FULL, DeviceCapabilities(34, false, 512, false, 90))
        val full120 = PerformanceGovernor.resolve(PerfMode.FULL, DeviceCapabilities(34, false, 512, false, 120))
        assertEquals(16L, full60.animationIntervalMs)
        assertEquals(11L, full90.animationIntervalMs)
        assertEquals(8L, full120.animationIntervalMs)

        val ultra = PerformanceGovernor.resolve(PerfMode.ULTRA, DeviceCapabilities(23, true, 96, false, 60))
        val eco = PerformanceGovernor.resolve(PerfMode.ECO, DeviceCapabilities(26, false, 192, false, 60))
        val balanced = PerformanceGovernor.resolve(PerfMode.AUTO, DeviceCapabilities(25, false, 192, false, 60))
        assertEquals(96, ultra.globeResolutionPx)
        assertEquals(0L, ultra.globeFrameIntervalMs)
        assertEquals(104, eco.globeResolutionPx)
        assertEquals(120, balanced.globeResolutionPx)
        assertEquals(144, full120.globeResolutionPx)
        assertNotEquals(AtlasOverviewMode.GLOBE, AtlasOverviewMode.GLOBE.next())

        AtlasRenderStats.recordTrim()
        assertTrue(AtlasRenderStats.trimEventCount >= 1)
    }
}

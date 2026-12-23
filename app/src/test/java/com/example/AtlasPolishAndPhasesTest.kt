package com.example

import com.example.domain.EtymologyStyle
import com.example.domain.FrameMetricsRingBuffer
import com.example.domain.GlobeLayerMode
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetCoord
import com.example.domain.PlanetarySettings
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AtlasPolishAndPhasesTest {

    @Test
    fun cameraTargetForCentersEveryHemisphereAtDeadCenter() {
        val coords = listOf(
            PlanetCoord(45f, 60f),
            PlanetCoord(-45f, -60f),
            PlanetCoord(70f, -120f),
            PlanetCoord(-15f, 175f),
            PlanetCoord(0f, 0f)
        )
        val cx = 200f
        val cy = 200f
        val r = 100f
        coords.forEach { coord ->
            val (yaw, pitch) = PlanetAtlasEngine.cameraTargetFor(coord)
            val proj = PlanetAtlasEngine.projectPoint(
                latDeg = coord.latDeg,
                lonDeg = coord.lonDeg,
                yawRad = yaw,
                pitchRad = pitch,
                radiusPx = r,
                centerX = cx,
                centerY = cy
            )
            assertTrue("Point $coord must be front-visible", proj.visible)
            assertTrue("Expected zDepth ~ 1.0 for $coord, got ${proj.zDepth}", proj.zDepth > 0.999f)
            assertTrue("Expected x ~ $cx for $coord, got ${proj.x}", abs(proj.x - cx) < 0.5f)
            assertTrue("Expected y ~ $cy for $coord, got ${proj.y}", abs(proj.y - cy) < 0.5f)
        }
    }

    @Test
    fun planetarySettingsShareCodeAndCompactJsonRoundTrip() {
        val original = PlanetarySettings(
            seed = 987654L,
            seaLevel = 0.62f,
            axialTiltDeg = 31f,
            continentCount = 5,
            roughness = 0.68f,
            moonCount = 2,
            tideFactor = 0.72f,
            cloudDensity = 0.35f,
            connectivity = 4,
            bridgeThinStraits = false,
            splitSuperContinents = false,
            polarIceWorld = true,
            etymologyStyle = EtymologyStyle.MARITIME
        )
        val code = original.shareCode()
        val parsed = PlanetarySettings.parseShareCode(code)
        assertNotNull("Valid DX2 share code must parse: $code", parsed)
        parsed!!
        assertEquals(original.seed, parsed.seed)
        assertEquals(original.seaLevel, parsed.seaLevel, 0.01f)
        assertEquals(original.axialTiltDeg, parsed.axialTiltDeg, 0.5f)
        assertEquals(original.continentCount, parsed.continentCount)
        assertEquals(original.roughness, parsed.roughness, 0.01f)
        assertEquals(original.cloudDensity, parsed.cloudDensity, 0.01f)
        assertEquals(original.connectivity, parsed.connectivity)
        assertFalse(parsed.splitSuperContinents)
        assertTrue(parsed.polarIceWorld)
        assertEquals(EtymologyStyle.MARITIME, parsed.etymologyStyle)

        assertNull(PlanetarySettings.parseShareCode("INVALID-CODE"))
        assertNull(PlanetarySettings.parseShareCode(""))

        val json = original.toCompactJson()
        val fromJson = PlanetarySettings.fromCompactJson(json)
        assertNotNull(fromJson)
        assertEquals(original.seed, fromJson!!.seed)
        assertEquals(original.moonCount, fromJson.moonCount)
        assertEquals(original.tideFactor, fromJson.tideFactor, 0.001f)
        assertEquals(original.polarIceWorld, fromJson.polarIceWorld)
        assertEquals(original.etymologyStyle, fromJson.etymologyStyle)
    }

    @Test
    fun frameMetricsRingBufferComputesExactPercentilesAndWraps() {
        val ring = FrameMetricsRingBuffer(capacity = 100)
        // Record 1ms..100ms
        for (ms in 1..100) {
            ring.record(ms * 1_000_000L)
        }
        val snap = ring.snapshot(budgetNs = 16_666_667L)
        assertEquals(100, snap.sampleCount)
        assertEquals(50.5f, snap.p50Ms, 1.5f)
        assertEquals(90.0f, snap.p90Ms, 1.5f)
        assertEquals(95.0f, snap.p95Ms, 1.5f)
        assertEquals(99.0f, snap.p99Ms, 1.5f)
        assertEquals(84, snap.overBudgetCount) // 17..100 ms are > 16.67ms

        // Wrap around with 100 fast 2ms frames
        repeat(100) { ring.record(2_000_000L) }
        val fastSnap = ring.snapshot()
        assertEquals(100, fastSnap.sampleCount)
        assertEquals(2.0f, fastSnap.p99Ms, 0.01f)
        assertEquals(0, fastSnap.overBudgetCount)
    }

    @Test
    fun native256x128TextureBuildsCoastFoamMaskAndLayerModes() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(worldName = "Aurora Prime", seed = 70707L, regionCount = 3),
            emptyList()
        )
        val tex = PlanetAtlasEngine.bakePlanetTexture(world, darkTheme = false, layerMode = GlobeLayerMode.BIOMES)
        assertEquals(256, tex.width)
        assertEquals(128, tex.height)
        assertNotNull(tex.planetaryAtlas)
        assertEquals(256, tex.planetaryAtlas!!.width)
        assertEquals(128, tex.planetaryAtlas!!.height)
        assertEquals(0, tex.planetaryAtlas!!.unclaimedLandCells)
        assertTrue("Coast water foam mask must have coastal pixels", tex.isCoastWater.any { it })
        assertTrue("City/port light halo must have lit pixels", tex.nightLights.any { (it.toInt() and 0xFF) > 100 })

        val lut = PlanetAtlasEngine.getOrBuildLut(96)
        val buf = IntArray(96 * 96)
        PlanetAtlasEngine.renderGlobeFrame(
            out = buf,
            lut = lut,
            texture = tex,
            yawRad = 0.2f,
            pitchRad = 0.1f,
            sunLonRad = 1.2f,
            season = WorldSeason.WINTER,
            cloudShift = 0.1f,
            currentShift = 0.2f,
            showClouds = true,
            showDayNight = true,
            showCurrents = true,
            selectedRegionId = tex.placements.firstOrNull()?.numericRegionId ?: 0
        )
        assertTrue("Rendered globe must contain opaque shaded pixels", buf.any { (it ushr 24) == 0xFF })
    }
}

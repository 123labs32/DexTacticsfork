package com.example

import com.example.domain.HdPlanetTextureBaker
import com.example.domain.RegionClimateBias
import com.example.domain.RegionSizePreset
import com.example.domain.RegionTerrainEnhancer
import com.example.domain.RegionalQuestEngine
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionCraftAndOptimizationTest {

    @Test
    fun ruggedContinentsProduceVariedElevationRidgesAndBlendedFoothills() {
        val w = 48
        val h = 48
        val total = w * h
        val elev = FloatArray(total) { i ->
            val x = (i % w) / (w - 1f)
            val y = (i / w) / (h - 1f)
            val dx = x - 0.5f
            val dy = y - 0.5f
            (0.75f - kotlin.math.hypot(dx, dy) * 1.1f).coerceIn(0f, 1f)
        }
        val beforeMax = elev.maxOrNull() ?: 0f
        RegionTerrainEnhancer.applyRidgedSpinesAndShelves(
            elev = elev,
            w = w,
            h = h,
            seaLevel = 0.34f,
            seed = 90909L,
            ridgeNoise = { nx, ny, _, _ ->
                ((kotlin.math.sin(nx * 2.1 + ny * 1.3) + 1.0) * 0.5).toFloat()
            }
        )
        val afterMax = elev.maxOrNull() ?: 0f
        assertTrue("Ridged mountain spines should create elevated inland relief", afterMax > beforeMax)
        assertTrue("Open ocean shelf should stay bounded below sea level", elev[0] <= 0.34f)

        val biomes = ByteArray(total) { TtrpgBiome.GRASSLAND.id }
        biomes[24 * w + 24] = TtrpgBiome.MOUNTAIN_PEAK.id
        elev[24 * w + 25] = 0.58f
        RegionTerrainEnhancer.blendFoothillsAndCoasts(biomes, elev, w, h, 0.34f)
        assertEquals(
            "Lowland tile beside a peak at foothill height should transition into Highland Hills",
            TtrpgBiome.HIGHLAND_HILLS.id,
            biomes[24 * w + 25]
        )
    }

    @Test
    fun weightedRouteCarverConnectsAroundDeepWaterWithCleanBridges() {
        val w = 24
        val h = 24
        val total = w * h
        val biomes = ByteArray(total) { TtrpgBiome.GRASSLAND.id }
        val elev = ByteArray(total) { 50.toByte() }
        val roads = ByteArray(total)
        // Put a deep ocean wall blocking direct horizontal travel except a narrow coastal bridge gap
        for (y in 4..18) {
            biomes[y * w + 12] = if (y == 11) TtrpgBiome.COASTAL_SEA.id else TtrpgBiome.DEEP_OCEAN.id
        }
        val path = RegionTerrainEnhancer.carveWeightedRoute(
            roads = roads,
            biomes = biomes,
            elevBytes = elev,
            w = w,
            h = h,
            sx = 4,
            sy = 11,
            tx = 19,
            ty = 11,
            paintVictoryStone = false
        )
        assertTrue("Weighted A* must find path connecting endpoints", path.isNotEmpty())
        assertEquals(4 to 11, path.first())
        assertEquals(19 to 11, path.last())
        assertEquals("Water crossing must be stamped as a bridge (road=2)", 2.toByte(), roads[11 * w + 12])
        assertTrue("Land tiles must stay regular roads (road=1)", roads[11 * w + 6] == 1.toByte())
    }

    @Test
    fun newGeneratedWorldIncludesConnectedRiversRoutesAndTerrainGroundedQuests() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "KiriTest",
                seed = 777123L,
                regionCount = 2
            ),
            emptyList()
        )
        val region = world.regions.first()
        val pins = world.pins.filter { it.regionId == region.id }
        assertTrue("Generated region should contain roads connecting towns", region.roads.any { it > 0 })
        assertTrue("Generated region should contain carved rivers", region.rivers.any { it > 0 })
        assertTrue("Generated region should have multiple settlements/gyms", pins.size >= 4)

        val quests = RegionalQuestEngine.generateQuests(world, region, pins, emptyList())
        assertEquals(6, quests.count { !it.id.startsWith("q_seal_") })
        assertTrue(quests.size >= 6)
        val distinctRoles = quests.map { it.npcRole }.toSet()
        assertTrue("Quests should use natural grounded roles", distinctRoles.contains("Route Ranger") || distinctRoles.contains("Trail Scout"))
    }

    @Test
    fun hydrologyTracesRiversDownhillAndAvoidsAllZeroOutput() {
        val w = 32
        val h = 32
        val total = w * h
        val elev = FloatArray(total) { i ->
            val x = (i % w) / (w - 1f)
            val y = (i / w) / (h - 1f)
            val dist = kotlin.math.hypot(x - 0.5f, y - 0.5f)
            (0.92f - dist * 1.3f).coerceIn(0f, 1f)
        }
        val elevBytes = ByteArray(total) { (elev[it] * 100f).toInt().toByte() }
        val biomes = ByteArray(total) { i ->
            if (elev[i] <= 0.34f) TtrpgBiome.DEEP_OCEAN.id else TtrpgBiome.GRASSLAND.id
        }
        val rivers = ByteArray(total)
        RegionTerrainEnhancer.traceHydrologyWithBasins(elev, elevBytes, biomes, rivers, w, h, 0.34f, 555L)
        assertTrue("Hydrology should carve downhill river tiles", rivers.count { it > 0 } >= 10)
    }

    @Test
    fun adaptiveBakeSizeScalesDownForConstrainedTiers() {
        val (uw, uh) = HdPlanetTextureBaker.adaptiveBakeSize("Ultra Perf")
        val (bw, bh) = HdPlanetTextureBaker.adaptiveBakeSize("Balanced")
        val (fw, fh) = HdPlanetTextureBaker.adaptiveBakeSize("Full Quality")
        assertTrue(uw <= bw && bw <= fw)
        assertTrue(uh <= bh && bh <= fh)
        assertNotEquals(uw, fw)
    }
}

package com.example

import com.example.domain.AtlasBitmapBudget
import com.example.domain.AtlasCampEventRoller
import com.example.domain.AtlasCampsite
import com.example.domain.AtlasCustomRoute
import com.example.domain.AtlasFieldNote
import com.example.domain.AtlasLivingSnapshotCache
import com.example.domain.AtlasOverlayCodec
import com.example.domain.AtlasPinClusterItem
import com.example.domain.AtlasPinClusterer
import com.example.domain.AtlasRegionOverlays
import com.example.domain.AtlasRouteStyle
import com.example.domain.AtlasTerritoryOverlay
import com.example.domain.DeviceCapabilities
import com.example.domain.FogMask
import com.example.domain.MapPaintTool
import com.example.domain.MapPainterSession
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.PlanetCoord
import com.example.domain.PlanetRegionPlacement
import com.example.domain.RegionClimateBias
import com.example.domain.TileCoord
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasEvolutionTest {

    private fun testRegion(w: Int = 32, h: Int = 32): TtrpgRegion {
        val total = w * h
        return TtrpgRegion(
            id = "reg_evo",
            worldId = "world_evo",
            orderIndex = 0,
            name = "Kuroba",
            seed = 12345L,
            width = w,
            height = h,
            climate = RegionClimateBias.entries.first(),
            minLevel = 5,
            maxLevel = 25,
            atlasX = 0.5f,
            atlasY = 0.5f,
            biomes = ByteArray(total) { TtrpgBiome.GRASSLAND.id },
            elevations = ByteArray(total) { 120.toByte() },
            rivers = ByteArray(total),
            roads = ByteArray(total),
            fogOfWar = ByteArray(total),
            partyX = 4,
            partyY = 4
        )
    }

    @Test
    fun livingSnapshotCacheReusesInstancesBetweenTicks() {
        val cache = AtlasLivingSnapshotCache()
        val frontsA = cache.getActiveFronts(worldSeed = 42L, worldDay = 3, hourOfDay = 12)
        val frontsB = cache.getActiveFronts(worldSeed = 42L, worldDay = 3, hourOfDay = 12)
        assertSame("Same day/hour must reuse cached weather fronts without reallocating", frontsA, frontsB)

        val frontsC = cache.getActiveFronts(worldSeed = 42L, worldDay = 3, hourOfDay = 13)
        assertTrue(frontsC.isNotEmpty())
        assertTrue(frontsA !== frontsC)

        val placements = listOf(
            PlanetRegionPlacement("r1", 1, "A", PlanetCoord(10f, 10f), 12f, 12f),
            PlanetRegionPlacement("r2", 2, "B", PlanetCoord(20f, 40f), 12f, 12f)
        )
        val shipsA = cache.getTradeShips(placements, 1.00f)
        val shipsB = cache.getTradeShips(placements, 1.02f) // same 15Hz bucket
        assertSame("Sub-bucket redraws must reuse trade ship snapshot", shipsA, shipsB)

        val shipsC = cache.getTradeShips(placements, 1.50f)
        assertTrue(shipsA !== shipsC)
    }

    @Test
    fun pinClustererGroupsNearbyPinsAndSplitsOnZoom() {
        val pins = listOf(
            TtrpgPin("p1", "reg_evo", 5, 5, TtrpgPinCategory.TOWN, "North Town"),
            TtrpgPin("p2", "reg_evo", 6, 5, TtrpgPinCategory.GYM, "North Gym"),
            TtrpgPin("p3", "reg_evo", 5, 6, TtrpgPinCategory.CAMP, "Camp"),
            TtrpgPin("p4", "reg_evo", 28, 28, TtrpgPinCategory.PORT, "Far Port"),
            TtrpgPin("p5", "reg_evo", 6, 6, TtrpgPinCategory.LEAGUE, "League Hall")
        )
        val clustered = AtlasPinClusterer.cluster(
            pins = pins,
            tileW = 8f,
            tileH = 8f,
            imgLeft = 0f,
            imgTop = 0f,
            scale = 1.0f,
            cellPx = 64f,
            splitThresholdScale = 2.0f
        )
        val clusters = clustered.filterIsInstance<AtlasPinClusterItem.Cluster>()
        val singles = clustered.filterIsInstance<AtlasPinClusterItem.Single>()
        assertEquals(1, clusters.size)
        assertEquals(3, clusters[0].count)
        assertEquals(TtrpgPinCategory.GYM, clusters[0].leadPin.category)
        assertTrue(singles.any { it.pin.id == "p4" })
        assertTrue("League Hall stays unclustered for clarity", singles.any { it.pin.id == "p5" })

        val expanded = AtlasPinClusterer.cluster(
            pins = pins,
            tileW = 24f,
            tileH = 24f,
            imgLeft = 0f,
            imgTop = 0f,
            scale = 2.4f,
            cellPx = 64f,
            splitThresholdScale = 2.0f
        )
        assertEquals(pins.size, expanded.filterIsInstance<AtlasPinClusterItem.Single>().size)
    }

    @Test
    fun painterLineAndFloodFillSupportUndoRedo() {
        val region = testRegion(20, 20)
        val session = MapPainterSession(20, 20)

        val lineDirty = session.applyLineStroke(region, 2, 2, 10, 2, radius = 0, tool = MapPaintTool.ROAD)
        assertTrue(lineDirty.isNotEmpty())
        for (x in 2..10) {
            assertEquals(1.toByte(), region.roads[2 * 20 + x])
        }
        session.undo(region)
        assertEquals(0.toByte(), region.roads[2 * 20 + 6])
        session.redo(region)
        assertEquals(1.toByte(), region.roads[2 * 20 + 6])

        // Flood fill bounded cap test
        val fillDirty = session.applyFloodFill(
            region, 0, 0, MapPaintTool.BIOME, paintBiome = TtrpgBiome.TEMPERATE_FOREST, maxTiles = 64
        )
        assertTrue(fillDirty.isNotEmpty())
        val forestCount = region.biomes.count { it == TtrpgBiome.TEMPERATE_FOREST.id }
        assertEquals(64, forestCount)
        session.undo(region)
        assertEquals(0, region.biomes.count { it == TtrpgBiome.TEMPERATE_FOREST.id })
    }

    @Test
    fun overlayCodecRoundTripsEscapedFieldsAndBreadcrumbsCap() {
        val raw = AtlasRegionOverlays(
            routes = listOf(
                AtlasCustomRoute("r1", "King's\tRoad\nNorth", AtlasRouteStyle.SEA_LANE, 0xFF38BDF8L, "Hard", listOf(TileCoord(1, 2), TileCoord(9, 8)))
            ),
            territories = listOf(
                AtlasTerritoryOverlay("z1", "Harbor Club", 0xFFC9983AL, 12, 14, 7, 0.25f)
            ),
            campsites = listOf(
                AtlasCampsite("c1", "Pine Camp", 4, 5, 1L, 2, AtlasCampEventRoller.roll(TtrpgBiome.TEMPERATE_FOREST, 2, 99L), 1000L)
            ),
            notes = listOf(
                AtlasFieldNote("n1", "Ruins Clue", "Look under\tthe east stone", 8, 9, 0xFFFBBF24L, 2000L)
            )
        ).withBreadcrumb(1L, 1, 1).withBreadcrumb(1L, 1, 1).withBreadcrumb(1L, 2, 1)

        val encoded = AtlasOverlayCodec.encode(raw)
        val decoded = AtlasOverlayCodec.decode(encoded)
        assertEquals(raw.routes, decoded.routes)
        assertEquals(raw.territories, decoded.territories)
        assertEquals(raw.campsites, decoded.campsites)
        assertEquals(raw.notes, decoded.notes)
        assertEquals("Adjacent duplicate breadcrumbs must collapse", 2, decoded.breadcrumbs.first().points.size)

        // Corrupted input safely yields empty overlays
        assertTrue(AtlasOverlayCodec.decode("garbled#data").isEmpty)

        // Breadcrumb cap enforces ring buffer
        var many = AtlasRegionOverlays()
        for (i in 0 until 80) many = many.withBreadcrumb(2L, i, 0, maxPoints = 48)
        assertEquals(48, many.breadcrumbs.first().points.size)
        assertEquals(79, many.breadcrumbs.first().points.last().x)
    }

    @Test
    fun bitmapBudgetScalesMonotonicallyAcrossTiers() {
        val ultra = AtlasBitmapBudget.compute(PerformanceGovernor.resolve(PerfMode.ULTRA, DeviceCapabilities(23, true, 64, true, 60)))
        val eco = AtlasBitmapBudget.compute(PerformanceGovernor.resolve(PerfMode.ECO, DeviceCapabilities(26, false, 128, true, 60)))
        val balanced = AtlasBitmapBudget.compute(PerformanceGovernor.resolve(PerfMode.AUTO, DeviceCapabilities(25, false, 192, false, 60)))
        val full = AtlasBitmapBudget.compute(PerformanceGovernor.resolve(PerfMode.FULL, DeviceCapabilities(35, false, 512, false, 120)))

        assertTrue(ultra.chunkCacheBytes < eco.chunkCacheBytes)
        assertTrue(eco.chunkCacheBytes < balanced.chunkCacheBytes)
        assertTrue(balanced.chunkCacheBytes < full.chunkCacheBytes)
        assertTrue(ultra.mipCacheBytes < full.mipCacheBytes)
        assertTrue(ultra.maxPooledBitmaps < full.maxPooledBitmaps)
        assertFalse(full.maxPooledBitmaps > 24)
    }

    @Test
    fun fogMaskPaintPathRevealsAllWaypoints() {
        val w = 24
        val h = 24
        val empty = FogMask.allHidden(w * h)
        val path = listOf(2 to 2, 10 to 2, 18 to 18)
        val out = FogMask.paintPath(empty, w, h, path, radius = 1)
        assertEquals(1.toByte(), out[2 * w + 2])
        assertEquals(1.toByte(), out[2 * w + 10])
        assertEquals(1.toByte(), out[18 * w + 18])
        assertEquals(0.toByte(), out[0])
    }
}

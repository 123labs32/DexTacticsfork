package com.example

import com.example.domain.AtlasCameraMath
import com.example.domain.ChunkGridMath
import com.example.domain.MapPaintTool
import com.example.domain.MapPainterSession
import com.example.domain.RegionSizePreset
import com.example.domain.RegionTerrainEnhancer
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AtlasBiggerMapsAndFixesTest {

    @Test
    fun pinchZoomKeepsFingerFocalPointPinned() {
        val viewW = 1080f
        val viewH = 1600f
        val baseDrawW = 1080f
        val baseDrawH = 740f
        val centroidX = 810f // right-of-center (u = 0.75)
        val centroidY = 920f

        val beforeImgLeft = (viewW - baseDrawW) * 0.5f
        val beforeImgTop = (viewH - baseDrawH) * 0.5f
        val uBefore = (centroidX - beforeImgLeft) / baseDrawW
        val vBefore = (centroidY - beforeImgTop) / baseDrawH

        val next = AtlasCameraMath.applyPinchPan(
            curScale = 1f,
            curPanX = 0f,
            curPanY = 0f,
            centroidX = centroidX,
            centroidY = centroidY,
            gesturePanX = 0f,
            gesturePanY = 0f,
            zoomChange = 2.5f,
            baseDrawW = baseDrawW,
            baseDrawH = baseDrawH,
            viewW = viewW,
            viewH = viewH
        )

        val drawW = baseDrawW * next.scale
        val drawH = baseDrawH * next.scale
        val afterImgLeft = (viewW - drawW) * 0.5f + next.panX
        val afterImgTop = (viewH - drawH) * 0.5f + next.panY
        val uAfter = (centroidX - afterImgLeft) / drawW
        val vAfter = (centroidY - afterImgTop) / drawH

        assertEquals(2.5f, next.scale, 0.001f)
        assertTrue("Expected X focal drift < 0.01, got ${abs(uAfter - uBefore)}", abs(uAfter - uBefore) < 0.01f)
        assertTrue("Expected Y focal drift < 0.01, got ${abs(vAfter - vBefore)}", abs(vAfter - vBefore) < 0.01f)
    }

    @Test
    fun cameraClampPreventsOffScreenEdgeJumpsAndHandlesMaxZoom() {
        val t = AtlasCameraMath.focusTileTransform(
            tileX = 0,
            tileY = 0,
            regionWidth = 140,
            regionHeight = 96,
            targetScale = 12f, // exceeds MAX_ZOOM = 9f
            baseDrawW = 1000f,
            baseDrawH = 685f,
            viewW = 1000f,
            viewH = 1500f
        )
        assertEquals(AtlasCameraMath.MAX_ZOOM, t.scale, 0.001f)
        val maxX = AtlasCameraMath.maxPan(1000f, 1000f, t.scale)
        val maxY = AtlasCameraMath.maxPan(685f, 1500f, t.scale)
        assertTrue(abs(t.panX) <= maxX + 0.01f)
        assertTrue(abs(t.panY) <= maxY + 0.01f)

        val fit = AtlasCameraMath.focusTileTransform(
            tileX = 139,
            tileY = 95,
            regionWidth = 140,
            regionHeight = 96,
            targetScale = 1.0f,
            baseDrawW = 1000f,
            baseDrawH = 685f,
            viewW = 1000f,
            viewH = 1500f
        )
        assertEquals(0f, fit.panX, 0.001f)
        assertEquals(0f, fit.panY, 0.001f)
    }

    @Test
    fun epicRegionPresetGeneratesScaledWorldAndWeightedRoutesAcrossFullSpan() {
        val world = WorldAtlasGenerator.generateWorld(
            config = TtrpgWorldConfig(
                worldName = "ColossusTest",
                seed = 808081L,
                regionCount = 1,
                sizePreset = RegionSizePreset.EPIC
            ),
            allPokemon = emptyList()
        )
        val region = world.regions.first()
        assertEquals(RegionSizePreset.EPIC.width, region.width)
        assertEquals(RegionSizePreset.EPIC.height, region.height)

        val regionPins = world.pins.filter { it.regionId == region.id }
        val cities = regionPins.count { it.category == TtrpgPinCategory.CITY }
        val gyms = regionPins.count { it.category == TtrpgPinCategory.GYM }
        val dungeons = regionPins.count { it.category == TtrpgPinCategory.DUNGEON }
        assertTrue("Expected >= 2 cities on EPIC region, got $cities", cities >= 2)
        assertTrue("Expected >= 5 gyms on EPIC region, got $gyms", gyms >= 5)
        assertTrue("Expected >= 3 dungeons on EPIC region, got $dungeons", dungeons >= 3)

        // Verify weighted A* route carver completes long diagonal routes on 140x96 and bridges rivers
        val w = RegionSizePreset.EPIC.width
        val h = RegionSizePreset.EPIC.height
        val roads = ByteArray(w * h)
        val rivers = ByteArray(w * h)
        val biomes = ByteArray(w * h) { TtrpgBiome.GRASSLAND.id }
        val elev = ByteArray(w * h) { 50 }
        for (y in 0 until h) rivers[y * w + (w / 2)] = 1
        val path = RegionTerrainEnhancer.carveWeightedRoute(
            roads = roads,
            biomes = biomes,
            elevBytes = elev,
            w = w,
            h = h,
            sx = 4,
            sy = 6,
            tx = w - 5,
            ty = h - 7,
            paintVictoryStone = false,
            rivers = rivers
        )
        assertTrue("Expected long EPIC weighted route to succeed", path.size >= 150)
        val hasRiverBridge = path.any { (x, y) ->
            rivers[y * w + x].toInt() > 0 && roads[y * w + x].toInt() == 2
        }
        assertTrue("Expected road crossing river to be marked as bridge (roads == 2)", hasRiverBridge)
    }

    @Test
    fun painterFogToolsUndoRedoPreserveExactFogBytes() {
        val world = WorldAtlasGenerator.generateWorld(
            config = TtrpgWorldConfig(
                worldName = "FogPaintTest",
                seed = 314159L,
                regionCount = 1,
                sizePreset = RegionSizePreset.COMPACT
            ),
            allPokemon = emptyList()
        )
        val region = world.regions.first()
        val originalFog = region.fogOfWar.copyOf()
        val session = MapPainterSession(region.width, region.height)

        // Ensure starting tile is hidden first so FOG_CLEAR produces a delta
        val idx = 5 * region.width + 5
        region.fogOfWar[idx] = 0
        val beforeClear = region.fogOfWar.copyOf()

        val dirtyClear = session.applyStroke(region, 5, 5, radius = 1, tool = MapPaintTool.FOG_CLEAR)
        assertTrue(dirtyClear.isNotEmpty())
        assertEquals(1, region.fogOfWar[idx].toInt())

        val dirtyUndo = session.undo(region)
        assertTrue(dirtyUndo.isNotEmpty())
        assertTrue("Undo must restore exact fog bytes", beforeClear.contentEquals(region.fogOfWar))

        val dirtyRedo = session.redo(region)
        assertTrue(dirtyRedo.isNotEmpty())
        assertEquals(1, region.fogOfWar[idx].toInt())

        // Line hide fog stroke
        val dirtyLine = session.applyLineStroke(region, 4, 5, 6, 5, radius = 0, tool = MapPaintTool.FOG_HIDE)
        assertTrue(dirtyLine.isNotEmpty())
        assertEquals(0, region.fogOfWar[idx].toInt())
        assertFalse(originalFog.contentEquals(region.fogOfWar) && beforeClear[idx].toInt() == 1)
    }

    @Test
    fun allExpandedPresetsHaveGapFreeChunkCoverage() {
        for (preset in RegionSizePreset.entries) {
            val chunks = ChunkGridMath.visibleChunks(
                regionWidth = preset.width,
                regionHeight = preset.height,
                chunkTiles = 16,
                normLeft = 0f,
                normTop = 0f,
                normRight = 1f,
                normBottom = 1f,
                prefetchRing = 0
            )
            val covered = IntArray(preset.width * preset.height)
            for (cc in chunks) {
                val b = ChunkGridMath.chunkBounds(cc, preset.width, preset.height, 16)
                for (y in b.startY until b.endY) {
                    for (x in b.startX until b.endX) {
                        covered[y * preset.width + x]++
                    }
                }
            }
            for (i in covered.indices) {
                assertEquals("Preset ${preset.name} tile $i covered ${covered[i]} times", 1, covered[i])
            }
        }
    }
}

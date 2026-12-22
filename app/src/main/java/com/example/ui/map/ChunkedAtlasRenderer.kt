package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.domain.AtlasMapLayer
import com.example.domain.ChunkCoord
import com.example.domain.ChunkGridMath
import com.example.domain.DerivedLayerMap
import com.example.domain.LayerTileKind
import com.example.domain.ResolvedPerfProfile
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Byte-budgeted Chunked Tile Cache Renderer for Surface, Sky Routes, and Underground Tunnels.
 *
 * Cuts peak memory dramatically by rendering only visible 16x16-tile chunks on demand,
 * using opaque RGB_565 bitmaps in Eco/Balanced modes (50% RAM savings per chunk),
 * and preserving illustrated tabletop buildings/landmarks at close zoom.
 */
object ChunkedAtlasRenderer {
    private const val DEFAULT_MAX_BYTES = 12 * 1024 * 1024

    private data class CachedChunk(val bitmap: ImageBitmap, val byteSize: Int)

    private var currentMaxBytes: Int = DEFAULT_MAX_BYTES
    private val chunkCache = object : LruCache<String, CachedChunk>(DEFAULT_MAX_BYTES) {
        override fun sizeOf(key: String, value: CachedChunk): Int = value.byteSize
    }
    private val landDistCache = object : LruCache<String, IntArray>(6) {}

    fun applyBudget(maxBytes: Int) {
        val target = maxBytes.coerceIn(2 * 1024 * 1024, 24 * 1024 * 1024)
        if (target != currentMaxBytes) {
            currentMaxBytes = target
            chunkCache.resize(target)
        }
    }

    fun cacheUsageBytes(): Long = chunkCache.size().toLong()

    fun trimMemory() {
        chunkCache.trimToSize((currentMaxBytes / 3).coerceAtLeast(1024 * 1024))
        landDistCache.evictAll()
    }

    fun clearAll() {
        chunkCache.evictAll()
        landDistCache.evictAll()
    }

    fun keyFor(
        region: TtrpgRegion,
        layer: AtlasMapLayer,
        coord: ChunkCoord,
        lod: MapLod,
        pinCount: Int,
        darkTheme: Boolean,
        rgb565: Boolean
    ): String =
        "chk_${layer.code}_${lod.name}_${region.id}_${region.seed}_${coord.cx}_${coord.cy}_${pinCount}_${darkTheme}_${if (rgb565) 565 else 888}"

    fun getIfCached(key: String): ImageBitmap? = chunkCache.get(key)?.bitmap

    suspend fun renderChunkCached(
        region: TtrpgRegion,
        derivedLayer: DerivedLayerMap?,
        pins: List<TtrpgPin>,
        layer: AtlasMapLayer,
        coord: ChunkCoord,
        lod: MapLod,
        darkTheme: Boolean,
        profile: ResolvedPerfProfile
    ): ImageBitmap {
        applyBudget(profile.maxChunkCacheBytes)
        val rgb565 = profile.useRgb565Chunks
        val key = keyFor(region, layer, coord, lod, pins.size, darkTheme, rgb565)
        chunkCache.get(key)?.let { return it.bitmap }

        return withContext(Dispatchers.Default) {
            chunkCache.get(key)?.let { return@withContext it.bitmap }
            val tilePx = lod.tilePx.coerceAtMost(profile.maxTilePx)
            val bounds = ChunkGridMath.chunkBounds(coord, region.width, region.height, profile.chunkTileCount)
            val bmpW = (bounds.tileWidth * tilePx).coerceAtLeast(1)
            val bmpH = (bounds.tileHeight * tilePx).coerceAtLeast(1)
            val cfg = if (rgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            val raw = Bitmap.createBitmap(bmpW, bmpH, cfg)
            val canvas = Canvas(raw)
            val sc = RegionBitmapRenderer.RenderScratch()

            when (layer) {
                AtlasMapLayer.SURFACE -> drawSurfaceChunk(canvas, region, pins, bounds.startX, bounds.startY, bounds.endX, bounds.endY, tilePx, lod, darkTheme, sc)
                AtlasMapLayer.SKY -> if (derivedLayer != null) drawSkyChunk(canvas, derivedLayer, region.seed, bounds.startX, bounds.startY, bounds.endX, bounds.endY, tilePx, lod, darkTheme, sc)
                AtlasMapLayer.UNDERGROUND -> if (derivedLayer != null) drawUndergroundChunk(canvas, derivedLayer, region.seed, bounds.startX, bounds.startY, bounds.endX, bounds.endY, tilePx, lod, darkTheme, sc)
            }

            val img = raw.asImageBitmap()
            val bytes = bmpW * bmpH * if (rgb565) 2 else 4
            chunkCache.put(key, CachedChunk(img, bytes))
            img
        }
    }

    /** Renders a lightweight miniature preview bitmap for the floating corner Mini-Map on any layer. */
    suspend fun renderLayerMiniMap(
        region: TtrpgRegion,
        derivedLayer: DerivedLayerMap?,
        layer: AtlasMapLayer,
        darkTheme: Boolean
    ): ImageBitmap = withContext(Dispatchers.Default) {
        if (layer == AtlasMapLayer.SURFACE) {
            return@withContext RegionBitmapRenderer.renderPreviewCached(region, darkTheme)
        }
        val px = 4
        val bmp = Bitmap.createBitmap((region.width * px).coerceAtLeast(1), (region.height * px).coerceAtLeast(1), Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)
        val p = Paint()
        val dl = derivedLayer ?: return@withContext bmp.asImageBitmap()
        for (y in 0 until region.height) {
            for (x in 0 until region.width) {
                val tk = dl.tileAt(x, y)
                p.color = if (darkTheme) tk.darkColorArgb.toInt() else tk.dayColorArgb.toInt()
                canvas.drawRect((x * px).toFloat(), (y * px).toFloat(), ((x + 1) * px).toFloat(), ((y + 1) * px).toFloat(), p)
            }
        }
        bmp.asImageBitmap()
    }

    private fun getLandDist(region: TtrpgRegion): IntArray {
        val k = "${region.id}_${region.seed}_${region.width}x${region.height}"
        landDistCache.get(k)?.let { return it }
        val d = RegionBitmapRenderer.computeLandDistance(region)
        landDistCache.put(k, d)
        return d
    }

    private fun drawSurfaceChunk(
        canvas: Canvas,
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        tilePx: Int,
        lod: MapLod,
        darkTheme: Boolean,
        sc: RegionBitmapRenderer.RenderScratch
    ) {
        val w = region.width
        val h = region.height
        val t = tilePx.toFloat()
        val s = t / 28f
        val waterDist = getLandDist(region)

        val deepSea = if (darkTheme) Color.rgb(10, 29, 54) else Color.rgb(20, 80, 136)
        val midSea = if (darkTheme) Color.rgb(17, 56, 94) else Color.rgb(34, 126, 178)
        val shallowSea = if (darkTheme) Color.rgb(28, 92, 138) else Color.rgb(72, 182, 218)
        val foamColor = if (darkTheme) Color.argb(165, 186, 230, 253) else Color.argb(232, 244, 252, 255)
        val shelfContour = if (darkTheme) Color.argb(60, 125, 211, 252) else Color.argb(80, 224, 242, 254)
        canvas.drawColor(deepSea)

        // Pass 1: Ocean bathymetry
        sc.strokePaint.color = shelfContour
        sc.strokePaint.strokeWidth = (1.8f * s).coerceAtLeast(0.8f)
        for (y in sy until ey) {
            for (x in sx until ex) {
                val biome = region.biomeAt(x, y)
                val left = (x - sx) * t
                val top = (y - sy) * t
                val d = waterDist[y * w + x]
                sc.tilePaint.color = when {
                    biome == TtrpgBiome.FRESHWATER_LAKE -> if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                    d == 1 -> shallowSea
                    d == 2 -> midSea
                    else -> deepSea
                }
                canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                if (d == 1 && lod != MapLod.LOW) {
                    if (y > 0 && waterDist[(y - 1) * w + x] >= 2) canvas.drawLine(left, top + 2f * s, left + t, top + 2f * s, sc.strokePaint)
                    if (y < h - 1 && waterDist[(y + 1) * w + x] >= 2) canvas.drawLine(left, top + t - 2f * s, left + t, top + t - 2f * s, sc.strokePaint)
                    if (x > 0 && waterDist[y * w + (x - 1)] >= 2) canvas.drawLine(left + 2f * s, top, left + 2f * s, top + t, sc.strokePaint)
                    if (x < w - 1 && waterDist[y * w + (x + 1)] >= 2) canvas.drawLine(left + t - 2f * s, top, left + t - 2f * s, top + t, sc.strokePaint)
                }
                if (lod.drawProps && biome.isWater) {
                    RegionBitmapRenderer.drawTileProp(canvas, biome, left, top, t, s, x, y, region.seed, darkTheme, sc)
                }
            }
        }

        // Pass 2: Shoreline foam & drop shadow
        val shoreRadius = t * 0.42f
        val coastShadow = Color.argb(if (darkTheme) 94 else 70, 6, 26, 48)
        for (y in sy until ey) {
            for (x in sx until ex) {
                if (region.biomeAt(x, y).isWater) continue
                val left = (x - sx) * t
                val top = (y - sy) * t
                val nL = !region.biomeAt(x, y - 1).isWater
                val sL = !region.biomeAt(x, y + 1).isWater
                val wL = !region.biomeAt(x - 1, y).isWater
                val eL = !region.biomeAt(x + 1, y).isWater
                RegionBitmapRenderer.fillCornerRadii(sc.radii, !nL && !wL, !nL && !eL, !sL && !eL, !sL && !wL, shoreRadius)
                if (!sL) {
                    sc.tilePaint.color = coastShadow
                    sc.rect.set(left - 1f * s, top + 2f * s, left + t + 1f * s, top + t + 5f * s)
                    sc.path.reset(); sc.path.addRoundRect(sc.rect, sc.radii, Path.Direction.CW)
                    canvas.drawPath(sc.path, sc.tilePaint)
                }
                if (!nL || !sL || !wL || !eL) {
                    sc.tilePaint.color = foamColor
                    sc.rect.set(left - 2.6f * s, top - 2.6f * s, left + t + 2.6f * s, top + t + 2.6f * s)
                    sc.path.reset(); sc.path.addRoundRect(sc.rect, sc.radii, Path.Direction.CW)
                    canvas.drawPath(sc.path, sc.tilePaint)
                }
            }
        }

        // Pass 3: Land hillshade + biome props
        val landRadius = t * 0.36f
        for (y in sy until ey) {
            for (x in sx until ex) {
                val biome = region.biomeAt(x, y)
                if (biome.isWater) continue
                val left = (x - sx) * t
                val top = (y - sy) * t
                val elev = region.elevationAt(x, y)
                val baseColor = if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                val eastElev = region.elevationAt((x + 1).coerceAtMost(w - 1), y)
                val southElev = region.elevationAt(x, (y + 1).coerceAtMost(h - 1))
                val slope = ((elev - eastElev) + (elev - southElev)) * 0.0045f
                val shade = (1f + slope.coerceIn(-0.15f, 0.15f) + ((RegionBitmapRenderer.hash(x, y, region.seed) - 0.5f) * 0.05f))
                sc.tilePaint.color = RegionBitmapRenderer.scaleBrightness(baseColor, shade)

                val nL = !region.biomeAt(x, y - 1).isWater
                val sL = !region.biomeAt(x, y + 1).isWater
                val wL = !region.biomeAt(x - 1, y).isWater
                val eL = !region.biomeAt(x + 1, y).isWater
                if (!nL || !sL || !wL || !eL) {
                    RegionBitmapRenderer.fillCornerRadii(sc.radii, !nL && !wL, !nL && !eL, !sL && !eL, !sL && !wL, landRadius)
                    sc.rect.set(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f)
                    sc.path.reset(); sc.path.addRoundRect(sc.rect, sc.radii, Path.Direction.CW)
                    canvas.drawPath(sc.path, sc.tilePaint)
                } else {
                    canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                }
                if (lod.drawProps) {
                    RegionBitmapRenderer.drawTileProp(canvas, biome, left, top, t, s, x, y, region.seed, darkTheme, sc)
                }
            }
        }

        // Pass 4: Rivers
        sc.riverPaint.color = if (darkTheme) Color.rgb(56, 158, 224) else Color.rgb(44, 162, 226)
        sc.riverHighlight.color = if (darkTheme) Color.argb(95, 186, 230, 253) else Color.argb(160, 224, 242, 254)
        for (y in sy until ey) {
            for (x in sx until ex) {
                val r = region.riverAt(x, y)
                if (r <= 0) continue
                val cx = (x - sx) * t + t / 2f
                val cy = (y - sy) * t + t / 2f
                val rw = (3.4f + r * 2.1f) * s
                sc.riverPaint.strokeWidth = rw
                sc.riverHighlight.strokeWidth = (rw * 0.34f).coerceAtLeast(0.8f)
                if (x + 1 < w && (region.riverAt(x + 1, y) > 0 || region.biomeAt(x + 1, y).isWater)) {
                    canvas.drawLine(cx, cy, cx + t, cy, sc.riverPaint)
                    canvas.drawLine(cx, cy, cx + t, cy, sc.riverHighlight)
                }
                if (x > 0 && (region.riverAt(x - 1, y) > 0 || region.biomeAt(x - 1, y).isWater)) {
                    canvas.drawLine(cx, cy, cx - t, cy, sc.riverPaint)
                    canvas.drawLine(cx, cy, cx - t, cy, sc.riverHighlight)
                }
                if (y + 1 < h && (region.riverAt(x, y + 1) > 0 || region.biomeAt(x, y + 1).isWater)) {
                    canvas.drawLine(cx, cy, cx, cy + t, sc.riverPaint)
                    canvas.drawLine(cx, cy, cx, cy + t, sc.riverHighlight)
                }
                if (y > 0 && (region.riverAt(x, y - 1) > 0 || region.biomeAt(x, y - 1).isWater)) {
                    canvas.drawLine(cx, cy, cx, cy - t, sc.riverPaint)
                    canvas.drawLine(cx, cy, cx, cy - t, sc.riverHighlight)
                }
            }
        }

        // Pass 5: Roads & Bridges (draws outward links so chunk seams connect perfectly)
        sc.roadBg.color = if (darkTheme) Color.argb(210, 30, 24, 18) else Color.argb(185, 120, 78, 38)
        sc.roadBg.strokeWidth = (5.8f * s).coerceAtLeast(1.8f)
        sc.roadPaint.color = if (darkTheme) Color.rgb(248, 224, 166) else Color.rgb(255, 244, 210)
        sc.roadPaint.strokeWidth = (3.0f * s).coerceAtLeast(1.0f)
        sc.roadPaint.pathEffect = if (lod == MapLod.LOW) null else DashPathEffect(floatArrayOf(7f * s, 4f * s), 0f)
        sc.bridgePaint.color = if (darkTheme) Color.rgb(212, 160, 96) else Color.rgb(190, 134, 74)
        sc.bridgePaint.strokeWidth = (5.4f * s).coerceAtLeast(1.6f)
        for (y in sy until ey) {
            for (x in sx until ex) {
                val r = region.roadAt(x, y)
                if (r <= 0) continue
                val cx = (x - sx) * t + t / 2f
                val cy = (y - sy) * t + t / 2f
                val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
                for ((dx, dy) in dirs) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0 until w && ny in 0 until h && region.roadAt(nx, ny) > 0) {
                        val exP = cx + dx * t
                        val eyP = cy + dy * t
                        canvas.drawLine(cx, cy, exP, eyP, if (r == 2 || region.roadAt(nx, ny) == 2) sc.bridgePaint else sc.roadBg)
                        canvas.drawLine(cx, cy, exP, eyP, sc.roadPaint)
                    }
                }
            }
        }

        // Pass 6: Illustrated tabletop miniature architecture (HIGH LOD)
        if (lod.drawBuildings) {
            pins.forEach { pin ->
                if (pin.tileX in sx until ex && pin.tileY in sy until ey) {
                    RegionBitmapRenderer.drawIllustratedLandmark(
                        canvas, pin, (pin.tileX - sx) * t, (pin.tileY - sy) * t, t, s, darkTheme, sc
                    )
                }
            }
        }
    }

    private fun drawSkyChunk(
        canvas: Canvas,
        dl: DerivedLayerMap,
        seed: Long,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        tilePx: Int,
        lod: MapLod,
        darkTheme: Boolean,
        sc: RegionBitmapRenderer.RenderScratch
    ) {
        val t = tilePx.toFloat()
        val s = t / 28f
        canvas.drawColor(if (darkTheme) LayerTileKind.SKY_OPEN.darkColorArgb.toInt() else LayerTileKind.SKY_OPEN.dayColorArgb.toInt())
        val rect = sc.rect
        for (y in sy until ey) {
            for (x in sx until ex) {
                val tk = dl.tileAt(x, y)
                val left = (x - sx) * t
                val top = (y - sy) * t
                val n = RegionBitmapRenderer.hash(x, y, seed xor 0x51A7L)
                sc.tilePaint.color = RegionBitmapRenderer.scaleBrightness(
                    if (darkTheme) tk.darkColorArgb.toInt() else tk.dayColorArgb.toInt(),
                    0.94f + n * 0.12f
                )
                when (tk) {
                    LayerTileKind.SKY_OPEN -> {
                        canvas.drawRect(left, top, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                    }
                    LayerTileKind.CLOUD_BANK -> {
                        canvas.drawCircle(left + t * 0.5f, top + t * 0.55f, t * 0.58f, sc.tilePaint)
                        if (lod.drawProps) {
                            sc.detailPaint.color = if (darkTheme) Color.argb(65, 148, 163, 184) else Color.argb(170, 255, 255, 255)
                            canvas.drawCircle(left + t * 0.35f, top + t * 0.4f, t * 0.34f, sc.detailPaint)
                        }
                    }
                    LayerTileKind.WIND_CURRENT -> {
                        canvas.drawRect(left, top, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                        sc.strokePaint.color = if (darkTheme) Color.argb(190, 224, 242, 254) else Color.argb(220, 255, 255, 255)
                        sc.strokePaint.strokeWidth = (2.2f * s).coerceAtLeast(1f)
                        sc.strokePaint.pathEffect = DashPathEffect(floatArrayOf(5f * s, 4f * s), 0f)
                        canvas.drawLine(left + 2f * s, top + t * 0.5f, left + t - 2f * s, top + t * 0.5f, sc.strokePaint)
                        sc.strokePaint.pathEffect = null
                    }
                    LayerTileKind.FLOATING_ISLAND -> {
                        // Underside rock shadow
                        sc.detailPaint.color = if (darkTheme) Color.rgb(30, 41, 59) else Color.rgb(120, 113, 108)
                        rect.set(left + 1f * s, top + 5f * s, left + t - 1f * s, top + t + 2f * s)
                        canvas.drawRoundRect(rect, 5f * s, 5f * s, sc.detailPaint)
                        rect.set(left, top, left + t, top + t - 1f * s)
                        canvas.drawRoundRect(rect, 5f * s, 5f * s, sc.tilePaint)
                    }
                    LayerTileKind.SKY_ROOST -> {
                        rect.set(left + 1f * s, top + 1f * s, left + t - 1f * s, top + t - 1f * s)
                        canvas.drawRoundRect(rect, 4f * s, 4f * s, sc.tilePaint)
                        sc.detailPaint.color = Color.rgb(255, 251, 235)
                        canvas.drawCircle(left + t * 0.5f, top + t * 0.5f, t * 0.24f, sc.detailPaint)
                        sc.strokePaint.color = Color.rgb(217, 119, 6)
                        sc.strokePaint.strokeWidth = (2f * s).coerceAtLeast(1f)
                        canvas.drawCircle(left + t * 0.5f, top + t * 0.5f, t * 0.34f, sc.strokePaint)
                    }
                    LayerTileKind.STORM_SQUALL -> {
                        canvas.drawCircle(left + t * 0.5f, top + t * 0.5f, t * 0.56f, sc.tilePaint)
                        if (lod.drawProps && n > 0.6f) {
                            sc.detailPaint.color = Color.rgb(250, 204, 21)
                            canvas.drawCircle(left + t * 0.5f, top + t * 0.5f, 2.2f * s, sc.detailPaint)
                        }
                    }
                    else -> canvas.drawRect(left, top, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                }
            }
        }
    }

    private fun drawUndergroundChunk(
        canvas: Canvas,
        dl: DerivedLayerMap,
        seed: Long,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        tilePx: Int,
        lod: MapLod,
        darkTheme: Boolean,
        sc: RegionBitmapRenderer.RenderScratch
    ) {
        val t = tilePx.toFloat()
        val s = t / 28f
        canvas.drawColor(if (darkTheme) LayerTileKind.SOLID_ROCK.darkColorArgb.toInt() else LayerTileKind.SOLID_ROCK.dayColorArgb.toInt())
        val rect = sc.rect
        for (y in sy until ey) {
            for (x in sx until ex) {
                val tk = dl.tileAt(x, y)
                val left = (x - sx) * t
                val top = (y - sy) * t
                val n = RegionBitmapRenderer.hash(x, y, seed xor 0x3C47L)
                sc.tilePaint.color = RegionBitmapRenderer.scaleBrightness(
                    if (darkTheme) tk.darkColorArgb.toInt() else tk.dayColorArgb.toInt(),
                    0.92f + n * 0.14f
                )
                canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, sc.tilePaint)
                when (tk) {
                    LayerTileKind.TUNNEL_RAIL -> {
                        sc.strokePaint.color = Color.argb(190, 248, 250, 252)
                        sc.strokePaint.strokeWidth = (1.8f * s).coerceAtLeast(0.8f)
                        canvas.drawLine(left + 2f * s, top + t * 0.35f, left + t - 2f * s, top + t * 0.35f, sc.strokePaint)
                        canvas.drawLine(left + 2f * s, top + t * 0.65f, left + t - 2f * s, top + t * 0.65f, sc.strokePaint)
                    }
                    LayerTileKind.CRYSTAL_VEIN -> {
                        if (lod.drawProps || n > 0.35f) {
                            sc.detailPaint.color = Color.rgb(165, 243, 252)
                            sc.path.reset()
                            sc.path.moveTo(left + t * 0.5f, top + t * 0.2f)
                            sc.path.lineTo(left + t * 0.72f, top + t * 0.55f)
                            sc.path.lineTo(left + t * 0.5f, top + t * 0.82f)
                            sc.path.lineTo(left + t * 0.28f, top + t * 0.55f)
                            sc.path.close()
                            canvas.drawPath(sc.path, sc.detailPaint)
                        }
                    }
                    LayerTileKind.FOSSIL_BED -> {
                        sc.detailPaint.color = Color.rgb(254, 243, 199)
                        rect.set(left + 5f * s, top + 8f * s, left + t - 5f * s, top + t - 8f * s)
                        canvas.drawOval(rect, sc.detailPaint)
                    }
                    LayerTileKind.MAGMA_VENT -> {
                        sc.detailPaint.color = Color.rgb(251, 146, 60)
                        canvas.drawCircle(left + t * 0.5f, top + t * 0.5f, t * 0.26f, sc.detailPaint)
                    }
                    LayerTileKind.SUB_LAKE -> {
                        sc.strokePaint.color = Color.argb(110, 186, 230, 253)
                        sc.strokePaint.strokeWidth = (1.4f * s).coerceAtLeast(0.7f)
                        canvas.drawLine(left + 4f * s, top + t * 0.5f, left + t - 4f * s, top + t * 0.5f, sc.strokePaint)
                    }
                    else -> Unit
                }
            }
        }
    }
}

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
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * High-craft offscreen cartography renderer in a crisp modern Pokémon World Map style.
 *
 * Features:
 * - Multi-band ocean bathymetry contours (deep navy → cerulean → turquoise shallows)
 * - Smooth corner-rounded coastlines & bays using neighbor water/land bitmasks
 * - Crisp white shoreline foam & soft coastal elevation drop-shadow
 * - Illustrated miniature props (clustered forests, wildflowers, dunes, peaks,
 *   volcanoes, ruins, Poké Center roofs, inland lakes, Victory Road arches, harbor piers)
 * - Continuous river ribbons, road/bridge overlays, and cached Fog of War mist overlay
 */
object RegionBitmapRenderer {
    private const val TILE_PX = 28

    private val cache = object : LruCache<String, ImageBitmap>(12) {}
    private val previewCache = object : LruCache<String, ImageBitmap>(18) {}

    suspend fun renderCached(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val key = "v2_${region.id}_${region.seed}_${darkTheme}_${region.width}x${region.height}"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            val rendered = renderBitmap(region, darkTheme)
            cache.put(key, rendered)
            rendered
        }
    }

    /** Transparent-background miniature island preview for the World Atlas Overview. */
    suspend fun renderPreviewCached(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val key = "prev_${region.id}_${region.seed}_${darkTheme}_${region.width}x${region.height}"
        previewCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            val rendered = renderIslandPreview(region, darkTheme)
            previewCache.put(key, rendered)
            rendered
        }
    }

    /** Fast lightweight Fog of War cloud/mist overlay bitmap (1 cell = 10×10 px, bilinear filtered). */
    fun renderFogBitmap(region: TtrpgRegion, gmView: Boolean, darkTheme: Boolean): ImageBitmap {
        val cellPx = 10
        val w = region.width
        val h = region.height
        val bmp = Bitmap.createBitmap((w * cellPx).coerceAtLeast(1), (h * cellPx).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cloudColor = when {
            gmView && darkTheme -> Color.argb(95, 2, 6, 23)
            gmView -> Color.argb(82, 15, 23, 42)
            darkTheme -> Color.argb(236, 11, 20, 38)
            else -> Color.argb(232, 226, 238, 250)
        }
        val puffHighlight = when {
            gmView -> Color.TRANSPARENT
            darkTheme -> Color.argb(46, 148, 163, 184)
            else -> Color.argb(120, 255, 255, 255)
        }

        val c = cellPx.toFloat()
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.isExplored(x, y)) continue
                val left = x * c
                val top = y * c
                val touchesExplored = region.isExplored(x - 1, y) || region.isExplored(x + 1, y) ||
                    region.isExplored(x, y - 1) || region.isExplored(x, y + 1)

                paint.color = cloudColor
                if (touchesExplored) {
                    canvas.drawRoundRect(RectF(left - 2f, top - 2f, left + c + 2f, top + c + 2f), 4.5f, 4.5f, paint)
                } else {
                    canvas.drawRect(left - 0.5f, top - 0.5f, left + c + 0.5f, top + c + 0.5f, paint)
                }
                if (!gmView && hash(x, y, region.seed xor 0x7711L) > 0.62f) {
                    paint.color = puffHighlight
                    canvas.drawCircle(left + c * 0.5f, top + c * 0.45f, c * 0.62f, paint)
                }
            }
        }
        return bmp.asImageBitmap()
    }

    private fun renderIslandPreview(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val w = region.width
        val h = region.height
        val px = 4f
        val bmp = Bitmap.createBitmap((w * px).toInt().coerceAtLeast(1), (h * px).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val oceanRing = if (darkTheme) Color.argb(145, 56, 189, 248) else Color.argb(155, 125, 211, 252)
        val shadow = Color.argb(90, 4, 18, 36)

        // Pass 1: Coastal shallow aura & subtle floating drop shadow
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                val l = x * px
                val t = y * px
                paint.color = shadow
                canvas.drawCircle(l + px * 0.5f + 1.5f, t + px * 0.5f + 2.5f, px * 0.92f, paint)
            }
        }
        paint.color = oceanRing
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                canvas.drawCircle(x * px + px * 0.5f, y * px + px * 0.5f, px * 1.15f, paint)
            }
        }
        // Pass 2: White crisp shoreline outline
        paint.color = if (darkTheme) Color.argb(200, 224, 242, 254) else Color.argb(235, 255, 255, 255)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                canvas.drawCircle(x * px + px * 0.5f, y * px + px * 0.5f, px * 0.78f, paint)
            }
        }
        // Pass 3: Biome surface colors
        for (y in 0 until h) {
            for (x in 0 until w) {
                val b = region.biomeAt(x, y)
                if (b.isWater) continue
                paint.color = if (darkTheme) b.darkColorArgb.toInt() else b.dayColorArgb.toInt()
                canvas.drawRoundRect(RectF(x * px - 0.5f, y * px - 0.5f, (x + 1) * px + 0.5f, (y + 1) * px + 0.5f), 2.2f, 2.2f, paint)
            }
        }
        return bmp.asImageBitmap()
    }

    private fun renderBitmap(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val w = region.width
        val h = region.height
        val t = TILE_PX.toFloat()
        val bmp = Bitmap.createBitmap((w * TILE_PX).coerceAtLeast(1), (h * TILE_PX).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Precompute water distance-to-land (0 = land, 1 = shore shallows, 2 = mid shelf, 3+ = deep ocean)
        val waterDist = computeLandDistance(region)

        // Pass 1: Crisp 3-band ocean bathymetry backdrop with subtle wave contours
        val deepSea = if (darkTheme) Color.rgb(10, 29, 54) else Color.rgb(21, 82, 138)
        val midSea = if (darkTheme) Color.rgb(17, 56, 94) else Color.rgb(34, 126, 178)
        val shallowSea = if (darkTheme) Color.rgb(28, 92, 138) else Color.rgb(72, 182, 218)
        val foamColor = if (darkTheme) Color.argb(155, 186, 230, 253) else Color.argb(228, 240, 250, 255)
        val shelfContour = if (darkTheme) Color.argb(55, 125, 211, 252) else Color.argb(75, 224, 242, 254)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val biome = region.biomeAt(x, y)
                val left = x * t
                val top = y * t
                val d = waterDist[y * w + x]
                tilePaint.color = when {
                    biome == TtrpgBiome.FRESHWATER_LAKE -> if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                    d == 1 -> shallowSea
                    d == 2 -> midSea
                    else -> deepSea
                }
                canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, tilePaint)

                // Crisp bathymetry contour line between shallow shelf and mid-ocean
                if (d == 1) {
                    strokePaint.color = shelfContour
                    strokePaint.strokeWidth = 2.0f
                    strokePaint.pathEffect = null
                    if (y > 0 && waterDist[(y - 1) * w + x] >= 2) canvas.drawLine(left, top + 2f, left + t, top + 2f, strokePaint)
                    if (y < h - 1 && waterDist[(y + 1) * w + x] >= 2) canvas.drawLine(left, top + t - 2f, left + t, top + t - 2f, strokePaint)
                    if (x > 0 && waterDist[y * w + (x - 1)] >= 2) canvas.drawLine(left + 2f, top, left + 2f, top + t, strokePaint)
                    if (x < w - 1 && waterDist[y * w + (x + 1)] >= 2) canvas.drawLine(left + t - 2f, top, left + t - 2f, top + t, strokePaint)
                }

                if (biome.isWater) {
                    drawTileDetail(canvas, biome, left, top, t, x, y, region.seed, darkTheme, detailPaint, strokePaint)
                }
            }
        }

        // Pass 2: Soft coastal drop-shadow & rounded white shoreline foam beneath all land tiles
        val shoreRadius = t * 0.42f
        val coastShadow = Color.argb(if (darkTheme) 90 else 65, 6, 26, 48)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (region.biomeAt(x, y).isWater) continue
                val left = x * t
                val top = y * t
                val nW = !region.biomeAt(x, y - 1).isWater
                val sW = !region.biomeAt(x, y + 1).isWater
                val wW = !region.biomeAt(x - 1, y).isWater
                val eW = !region.biomeAt(x + 1, y).isWater
                val radii = floatArrayOf(
                    if (!nW && !wW) shoreRadius else 0f, if (!nW && !wW) shoreRadius else 0f,
                    if (!nW && !eW) shoreRadius else 0f, if (!nW && !eW) shoreRadius else 0f,
                    if (!sW && !eW) shoreRadius else 0f, if (!sW && !eW) shoreRadius else 0f,
                    if (!sW && !wW) shoreRadius else 0f, if (!sW && !wW) shoreRadius else 0f
                )
                if (!sW) {
                    tilePaint.color = coastShadow
                    val sp = Path().apply {
                        addRoundRect(RectF(left - 1f, top + 2f, left + t + 1f, top + t + 5f), radii, Path.Direction.CW)
                    }
                    canvas.drawPath(sp, tilePaint)
                }
                if (!nW || !sW || !wW || !eW) {
                    tilePaint.color = foamColor
                    val fp = Path().apply {
                        addRoundRect(RectF(left - 2.6f, top - 2.6f, left + t + 2.6f, top + t + 2.6f), radii, Path.Direction.CW)
                    }
                    canvas.drawPath(fp, tilePaint)
                }
            }
        }

        // Pass 3: Smooth rounded land tiles with elevation hillshade & illustrated micro-details
        for (y in 0 until h) {
            for (x in 0 until w) {
                val biome = region.biomeAt(x, y)
                if (biome.isWater) continue
                val elev = region.elevationAt(x, y)
                val baseColor = if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                val left = x * t
                val top = y * t

                val eastElev = region.elevationAt((x + 1).coerceAtMost(w - 1), y)
                val southElev = region.elevationAt(x, (y + 1).coerceAtMost(h - 1))
                val slope = ((elev - eastElev) + (elev - southElev)) * 0.0045f
                val shade = (1f + slope.coerceIn(-0.14f, 0.14f) + ((hash(x, y, region.seed) - 0.5f) * 0.05f))
                tilePaint.color = scaleBrightness(baseColor, shade)

                val nLand = !region.biomeAt(x, y - 1).isWater
                val sLand = !region.biomeAt(x, y + 1).isWater
                val wLand = !region.biomeAt(x - 1, y).isWater
                val eLand = !region.biomeAt(x + 1, y).isWater

                if (!nLand || !sLand || !wLand || !eLand) {
                    val r = t * 0.36f
                    val path = Path().apply {
                        addRoundRect(
                            RectF(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f),
                            floatArrayOf(
                                if (!nLand && !wLand) r else 0f, if (!nLand && !wLand) r else 0f,
                                if (!nLand && !eLand) r else 0f, if (!nLand && !eLand) r else 0f,
                                if (!sLand && !eLand) r else 0f, if (!sLand && !eLand) r else 0f,
                                if (!sLand && !wLand) r else 0f, if (!sLand && !wLand) r else 0f
                            ),
                            Path.Direction.CW
                        )
                    }
                    canvas.drawPath(path, tilePaint)
                } else {
                    canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, tilePaint)
                }

                // Soft feathered edge circles from contrasting neighboring land biomes
                drawTileDetail(canvas, biome, left, top, t, x, y, region.seed, darkTheme, detailPaint, strokePaint)
            }
        }

        // Pass 4: Whisper-light tactical graticule grid
        strokePaint.color = if (darkTheme) Color.argb(20, 255, 255, 255) else Color.argb(18, 15, 23, 42)
        strokePaint.strokeWidth = 0.85f
        strokePaint.pathEffect = null
        for (x in 0..w) canvas.drawLine(x * t, 0f, x * t, h * t, strokePaint)
        for (y in 0..h) canvas.drawLine(0f, y * t, w * t, y * t, strokePaint)

        // Pass 5: Continuous hydrological river ribbons
        val riverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.rgb(56, 158, 224) else Color.rgb(44, 162, 226)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val riverHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.argb(95, 186, 230, 253) else Color.argb(155, 224, 242, 254)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = region.riverAt(x, y)
                if (r <= 0) continue
                val cx = x * t + t / 2f
                val cy = y * t + t / 2f
                val width = (3.6f + r * 2.2f)
                riverPaint.strokeWidth = width
                riverHighlight.strokeWidth = (width * 0.34f).coerceAtLeast(1.2f)
                var connected = false
                for ((dx, dy) in listOf(1 to 0, 0 to 1)) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx < w && ny < h && (region.riverAt(nx, ny) > 0 || region.biomeAt(nx, ny).isWater)) {
                        val ex = nx * t + t / 2f
                        val ey = ny * t + t / 2f
                        canvas.drawLine(cx, cy, ex, ey, riverPaint)
                        canvas.drawLine(cx, cy, ex, ey, riverHighlight)
                        connected = true
                    }
                }
                if (!connected) {
                    canvas.drawCircle(cx, cy, width * 0.45f, riverPaint)
                }
            }
        }

        // Pass 6: Crisp modern Pokémon Route paths & coastal bridges
        val roadBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.argb(210, 30, 24, 18) else Color.argb(185, 120, 78, 38)
            style = Paint.Style.STROKE
            strokeWidth = 6.0f
            strokeCap = Paint.Cap.ROUND
        }
        val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.rgb(248, 224, 166) else Color.rgb(255, 244, 210)
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(7f, 4f), 0f)
        }
        val bridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.rgb(212, 160, 96) else Color.rgb(190, 134, 74)
            style = Paint.Style.STROKE
            strokeWidth = 5.4f
            strokeCap = Paint.Cap.BUTT
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = region.roadAt(x, y)
                if (r <= 0) continue
                val cx = x * t + t / 2f
                val cy = y * t + t / 2f
                for ((dx, dy) in listOf(1 to 0, 0 to 1)) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx < w && ny < h && region.roadAt(nx, ny) > 0) {
                        val ex = nx * t + t / 2f
                        val ey = ny * t + t / 2f
                        if (r == 2 || region.roadAt(nx, ny) == 2) {
                            canvas.drawLine(cx, cy, ex, ey, bridgePaint)
                            canvas.drawLine(cx, cy, ex, ey, roadPaint)
                        } else {
                            canvas.drawLine(cx, cy, ex, ey, roadBg)
                            canvas.drawLine(cx, cy, ex, ey, roadPaint)
                        }
                    }
                }
            }
        }

        return bmp.asImageBitmap()
    }

    /** Multi-source distance transform (BFS) classifying ocean shelf depth bands. */
    private fun computeLandDistance(region: TtrpgRegion): IntArray {
        val w = region.width
        val h = region.height
        val total = w * h
        val dist = IntArray(total) { 9 }
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (!region.biomeAt(x, y).isWater) {
                    dist[idx] = 0
                    queue[tail++] = idx
                }
            }
        }
        while (head < tail) {
            val cur = queue[head++]
            val d = dist[cur]
            if (d >= 3) continue
            val cx = cur % w
            val cy = cur / w
            val next = d + 1
            if (cx > 0 && dist[cur - 1] > next) { dist[cur - 1] = next; queue[tail++] = cur - 1 }
            if (cx < w - 1 && dist[cur + 1] > next) { dist[cur + 1] = next; queue[tail++] = cur + 1 }
            if (cy > 0 && dist[cur - w] > next) { dist[cur - w] = next; queue[tail++] = cur - w }
            if (cy < h - 1 && dist[cur + w] > next) { dist[cur + w] = next; queue[tail++] = cur + w }
        }
        return dist
    }

    private fun drawTileDetail(
        canvas: Canvas,
        biome: TtrpgBiome,
        left: Float,
        top: Float,
        t: Float,
        x: Int,
        y: Int,
        seed: Long,
        dark: Boolean,
        fill: Paint,
        stroke: Paint
    ) {
        val h = hash(x, y, seed)
        val cx = left + t * (0.35f + h * 0.30f)
        val cy = top + t * (0.38f + hash(x + 31, y + 17, seed) * 0.26f)
        fill.style = Paint.Style.FILL
        stroke.style = Paint.Style.STROKE
        stroke.pathEffect = null

        when (biome) {
            TtrpgBiome.DEEP_OCEAN, TtrpgBiome.COASTAL_SEA -> {
                if (h > 0.56f) {
                    stroke.color = if (dark) Color.argb(65, 165, 215, 255) else Color.argb(95, 255, 255, 255)
                    stroke.strokeWidth = 1.6f
                    val wy = top + t * (0.35f + h * 0.3f)
                    canvas.drawArc(RectF(left + 5f, wy - 3f, left + 16f, wy + 3f), 190f, 160f, false, stroke)
                    canvas.drawArc(RectF(left + 13f, wy - 3f, left + 23f, wy + 3f), 190f, 160f, false, stroke)
                }
            }
            TtrpgBiome.BEACH_COAST -> {
                if (h > 0.62f) {
                    fill.color = if (dark) Color.argb(85, 210, 185, 130) else Color.argb(120, 214, 182, 118)
                    canvas.drawCircle(cx, cy, 1.8f, fill)
                    canvas.drawCircle(cx + 5f, cy - 3f, 1.3f, fill)
                }
            }
            TtrpgBiome.GRASSLAND -> {
                if (h > 0.50f) {
                    stroke.color = if (dark) Color.argb(95, 115, 165, 92) else Color.argb(115, 90, 148, 44)
                    stroke.strokeWidth = 1.5f
                    canvas.drawLine(cx - 2f, cy + 3f, cx - 4f, cy - 2f, stroke)
                    canvas.drawLine(cx, cy + 3f, cx, cy - 3f, stroke)
                    canvas.drawLine(cx + 2f, cy + 3f, cx + 4f, cy - 2f, stroke)
                }
            }
            TtrpgBiome.MEADOW_FLOWER -> {
                fill.color = if (h > 0.5f) Color.argb(225, 252, 224, 98) else Color.argb(215, 244, 138, 178)
                canvas.drawCircle(cx - 3f, cy, 2.2f, fill)
                canvas.drawCircle(cx + 4f, cy - 3f, 1.8f, fill)
                fill.color = Color.argb(215, 255, 255, 255)
                canvas.drawCircle(cx + 2f, cy + 4f, 1.7f, fill)
            }
            TtrpgBiome.TEMPERATE_FOREST -> {
                fill.color = Color.argb(60, 10, 25, 12)
                canvas.drawOval(RectF(cx - 7.5f, cy + 2f, cx + 8.5f, cy + 8.5f), fill)
                fill.color = if (dark) Color.rgb(36, 92, 52) else Color.rgb(42, 116, 52)
                canvas.drawCircle(cx - 3f, cy, 5.5f, fill)
                fill.color = if (dark) Color.rgb(48, 118, 66) else Color.rgb(66, 152, 68)
                canvas.drawCircle(cx + 3f, cy - 2f, 5.8f, fill)
                fill.color = if (dark) Color.rgb(72, 144, 88) else Color.rgb(102, 186, 86)
                canvas.drawCircle(cx + 1.5f, cy - 3.5f, 2.4f, fill)
            }
            TtrpgBiome.JUNGLE -> {
                fill.color = if (dark) Color.rgb(18, 72, 54) else Color.rgb(22, 92, 66)
                canvas.drawCircle(cx - 4f, cy + 1f, 6.2f, fill)
                fill.color = if (dark) Color.rgb(34, 108, 78) else Color.rgb(38, 134, 92)
                canvas.drawCircle(cx + 3f, cy - 3f, 6.4f, fill)
                fill.color = if (dark) Color.rgb(68, 138, 92) else Color.rgb(88, 168, 96)
                canvas.drawCircle(cx + 1f, cy - 4f, 2.8f, fill)
            }
            TtrpgBiome.SWAMP_MARSH -> {
                fill.color = if (dark) Color.argb(120, 48, 98, 108) else Color.argb(125, 86, 134, 124)
                canvas.drawOval(RectF(cx - 7f, cy - 2f, cx + 7f, cy + 5f), fill)
                stroke.color = if (dark) Color.argb(130, 125, 160, 112) else Color.argb(135, 62, 86, 52)
                stroke.strokeWidth = 1.4f
                canvas.drawLine(cx + 5f, cy + 2f, cx + 6f, cy - 5f, stroke)
            }
            TtrpgBiome.DESERT_DUNES -> {
                stroke.color = if (dark) Color.argb(105, 178, 140, 74) else Color.argb(120, 198, 148, 72)
                stroke.strokeWidth = 1.7f
                canvas.drawArc(RectF(left + 3f, cy - 3f, left + t - 3f, cy + 7f), 200f, 140f, false, stroke)
            }
            TtrpgBiome.BADLANDS_CANYON -> {
                fill.color = if (dark) Color.rgb(138, 78, 48) else Color.rgb(176, 98, 62)
                canvas.drawRoundRect(RectF(cx - 6f, cy - 4f, cx + 6f, cy + 4f), 2.5f, 2.5f, fill)
                fill.color = if (dark) Color.rgb(162, 98, 64) else Color.rgb(212, 138, 94)
                canvas.drawRoundRect(RectF(cx - 4f, cy - 6f, cx + 4f, cy - 2f), 2f, 2f, fill)
            }
            TtrpgBiome.HIGHLAND_HILLS -> {
                fill.color = if (dark) Color.argb(105, 92, 102, 74) else Color.argb(105, 128, 138, 96)
                canvas.drawArc(RectF(cx - 9f, cy - 3f, cx + 9f, cy + 9f), 180f, 180f, true, fill)
            }
            TtrpgBiome.MOUNTAIN_PEAK -> {
                val peak = Path().apply {
                    moveTo(cx, cy - 9.5f)
                    lineTo(cx - 9.5f, cy + 6.5f)
                    lineTo(cx + 9.5f, cy + 6.5f)
                    close()
                }
                fill.color = if (dark) Color.rgb(88, 96, 110) else Color.rgb(112, 120, 132)
                canvas.drawPath(peak, fill)
                val cap = Path().apply {
                    moveTo(cx, cy - 9.5f)
                    lineTo(cx - 4.2f, cy - 2f)
                    lineTo(cx, cy - 4f)
                    lineTo(cx + 4.2f, cy - 2f)
                    close()
                }
                fill.color = if (dark) Color.rgb(214, 226, 236) else Color.rgb(248, 251, 255)
                canvas.drawPath(cap, fill)
            }
            TtrpgBiome.VOLCANIC_CALDERA -> {
                val cone = Path().apply {
                    moveTo(cx - 4f, cy - 7f)
                    lineTo(cx + 4f, cy - 7f)
                    lineTo(cx + 9f, cy + 6f)
                    lineTo(cx - 9f, cy + 6f)
                    close()
                }
                fill.color = if (dark) Color.rgb(62, 34, 34) else Color.rgb(104, 48, 42)
                canvas.drawPath(cone, fill)
                fill.color = Color.rgb(251, 146, 60)
                canvas.drawOval(RectF(cx - 4f, cy - 8f, cx + 4f, cy - 5f), fill)
                fill.color = Color.rgb(254, 240, 138)
                canvas.drawCircle(cx, cy - 6.5f, 1.8f, fill)
            }
            TtrpgBiome.TUNDRA -> {
                if (h > 0.45f) {
                    val pine = Path().apply {
                        moveTo(cx, cy - 6f)
                        lineTo(cx - 4.5f, cy + 3f)
                        lineTo(cx + 4.5f, cy + 3f)
                        close()
                    }
                    fill.color = if (dark) Color.rgb(68, 108, 118) else Color.rgb(92, 136, 144)
                    canvas.drawPath(pine, fill)
                }
            }
            TtrpgBiome.SNOW_ALPINE -> {
                val ridge = Path().apply {
                    moveTo(cx, cy - 8.5f)
                    lineTo(cx - 8.5f, cy + 5.5f)
                    lineTo(cx + 8.5f, cy + 5.5f)
                    close()
                }
                fill.color = if (dark) Color.rgb(154, 178, 194) else Color.rgb(220, 234, 242)
                canvas.drawPath(ridge, fill)
                fill.color = Color.argb(225, 255, 255, 255)
                canvas.drawCircle(cx - 2f, cy - 2f, 2f, fill)
            }
            TtrpgBiome.ANCIENT_RUINS -> {
                fill.color = if (dark) Color.rgb(126, 114, 92) else Color.rgb(142, 128, 102)
                canvas.drawRect(cx - 6f, cy - 5f, cx - 2.5f, cy + 5f, fill)
                canvas.drawRect(cx + 2.5f, cy - 3f, cx + 6f, cy + 5f, fill)
                canvas.drawRect(cx - 7f, cy - 6f, cx + 7f, cy - 4f, fill)
            }
            TtrpgBiome.URBAN_METRO -> {
                // Crisp modern Pokémon plaza + crimson Poké Center & cerulean Mart roofs
                fill.color = if (dark) Color.rgb(62, 74, 94) else Color.rgb(206, 214, 226)
                canvas.drawRoundRect(RectF(left + 1.5f, top + 1.5f, left + t - 1.5f, top + t - 1.5f), 4f, 4f, fill)
                fill.color = if (h > 0.70f) Color.rgb(225, 29, 72) else if (h > 0.36f) Color.rgb(37, 99, 235) else if (dark) Color.rgb(106, 120, 140) else Color.rgb(148, 163, 184)
                canvas.drawRoundRect(RectF(left + 4f, top + 4f, left + 13.5f, top + 13.5f), 2.5f, 2.5f, fill)
                fill.color = if (dark) Color.rgb(122, 138, 160) else Color.rgb(100, 116, 139)
                canvas.drawRoundRect(RectF(left + 15f, top + 13.5f, left + 24f, top + 23.5f), 2.5f, 2.5f, fill)
                fill.color = if (dark) Color.rgb(154, 174, 198) else Color.rgb(241, 245, 249)
                canvas.drawRoundRect(RectF(left + 16f, top + 4f, left + 23f, top + 9.5f), 1.5f, 1.5f, fill)
            }
            TtrpgBiome.FRESHWATER_LAKE -> {
                fill.color = if (dark) Color.argb(95, 125, 211, 252) else Color.argb(125, 224, 242, 254)
                canvas.drawOval(RectF(left + 4f, top + 6f, left + 22f, top + 16f), fill)
                stroke.color = if (dark) Color.argb(120, 186, 230, 253) else Color.argb(175, 255, 255, 255)
                stroke.strokeWidth = 1.6f
                canvas.drawLine(left + 7f, top + 17f, left + 19f, top + 17f, stroke)
            }
            TtrpgBiome.VICTORY_PASS -> {
                fill.color = if (dark) Color.rgb(96, 90, 82) else Color.rgb(158, 150, 140)
                canvas.drawRoundRect(RectF(left + 4f, top + 6f, left + 13f, top + 13f), 2f, 2f, fill)
                canvas.drawRoundRect(RectF(left + 15f, top + 14f, left + 24f, top + 21f), 2f, 2f, fill)
                fill.color = Color.argb(215, 245, 158, 11)
                canvas.drawCircle(cx, cy - 3f, 2.5f, fill)
            }
            TtrpgBiome.HARBOR_PIER -> {
                fill.color = if (dark) Color.rgb(17, 56, 94) else Color.rgb(44, 152, 198)
                canvas.drawRect(left, top, left + t, top + t, fill)
                fill.color = if (dark) Color.rgb(138, 96, 56) else Color.rgb(184, 134, 84)
                canvas.drawRoundRect(RectF(left + 3f, top + 6f, left + t - 3f, top + t - 6f), 2f, 2f, fill)
                stroke.color = if (dark) Color.rgb(88, 56, 30) else Color.rgb(120, 78, 42)
                stroke.strokeWidth = 1.3f
                for (px in listOf(7f, 12f, 17f, 22f)) {
                    canvas.drawLine(left + px, top + 6f, left + px, top + t - 6f, stroke)
                }
                // Warm lighthouse beacon glow at pier corner
                fill.color = Color.argb(110, 254, 240, 138)
                canvas.drawCircle(left + t - 6f, top + 7f, 4.2f, fill)
                fill.color = Color.rgb(255, 251, 235)
                canvas.drawCircle(left + t - 6f, top + 7f, 1.9f, fill)
            }
        }
    }

    private fun scaleBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }

    private fun hash(x: Int, y: Int, seed: Long): Float {
        var h = (x.toLong() * 374761393L) xor (y.toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        return abs((h xor (h ushr 16)) and 0xFFFFL).toFloat() / 65536f
    }
}

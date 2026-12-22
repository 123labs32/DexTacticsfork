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
 * Offscreen illustrated cartography renderer for TTRPG region maps.
 *
 * Pre-rasterizes biome tiles, elevation contour shading, soft shoreline foam,
 * miniature environmental props (trees, dunes, peaks, lava vents, ruins, waves,
 * urban blocks), hydrological rivers, and dashed route trails into a cached
 * [ImageBitmap] so pan/pinch-zoom gestures run smoothly at 60 FPS.
 */
object RegionBitmapRenderer {
    private const val TILE_PX = 28

    // Lightweight LRU cache keeping rendered bitmaps snappy across region/theme toggles
    private val cache = object : LruCache<String, ImageBitmap>(8) {}

    suspend fun renderCached(region: TtrpgRegion, darkTheme: Boolean): ImageBitmap {
        val key = "${region.id}_${region.seed}_${darkTheme}_${region.width}x${region.height}"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            val rendered = renderBitmap(region, darkTheme)
            cache.put(key, rendered)
            rendered
        }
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

        // Pass 1: Base biome tiles with subtle elevation shading & illustrated micro-details
        for (y in 0 until h) {
            for (x in 0 until w) {
                val biome = region.biomeAt(x, y)
                val elev = region.elevationAt(x, y)
                val baseColor = if (darkTheme) biome.darkColorArgb.toInt() else biome.dayColorArgb.toInt()
                val left = x * t
                val top = y * t

                // Subtle directional hillshade from neighbor elevation delta
                val eastElev = region.elevationAt((x + 1).coerceAtMost(w - 1), y)
                val southElev = region.elevationAt(x, (y + 1).coerceAtMost(h - 1))
                val slope = ((elev - eastElev) + (elev - southElev)) * 0.004f
                val shade = (1f + slope.coerceIn(-0.14f, 0.14f) + ((hash(x, y, region.seed) - 0.5f) * 0.06f))
                tilePaint.color = scaleBrightness(baseColor, shade)
                canvas.drawRect(left - 0.5f, top - 0.5f, left + t + 0.5f, top + t + 0.5f, tilePaint)

                // Soft shoreline foam where water meets land
                if (biome.isWater) {
                    val touchesLand = !region.biomeAt(x - 1, y).isWater ||
                        !region.biomeAt(x + 1, y).isWater ||
                        !region.biomeAt(x, y - 1).isWater ||
                        !region.biomeAt(x, y + 1).isWater
                    if (touchesLand) {
                        tilePaint.color = if (darkTheme) Color.argb(65, 160, 220, 255) else Color.argb(120, 235, 248, 255)
                        canvas.drawRect(left, top, left + t, top + t, tilePaint)
                    }
                }

                // Draw crisp miniature cartographic glyph per biome
                drawTileDetail(canvas, biome, left, top, t, x, y, region.seed, darkTheme, detailPaint, strokePaint)
            }
        }

        // Pass 2: Subtle map grid lines for tabletop hex/square distance estimation
        strokePaint.color = if (darkTheme) Color.argb(26, 255, 255, 255) else Color.argb(22, 15, 23, 42)
        strokePaint.strokeWidth = 1f
        strokePaint.pathEffect = null
        for (x in 0..w) canvas.drawLine(x * t, 0f, x * t, h * t, strokePaint)
        for (y in 0..h) canvas.drawLine(0f, y * t, w * t, y * t, strokePaint)

        // Pass 3: Continuous hydrological river ribbons
        val riverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.rgb(56, 145, 214) else Color.rgb(46, 152, 222)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val riverHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.argb(90, 186, 230, 253) else Color.argb(145, 224, 242, 254)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = region.riverAt(x, y)
                if (r <= 0) continue
                val cx = x * t + t / 2f
                val cy = y * t + t / 2f
                val width = (3.5f + r * 2.2f)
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

        // Pass 4: Dashed overland routes & coastal bridges/ferry lines
        val roadBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.argb(190, 30, 24, 18) else Color.argb(150, 92, 64, 38)
            style = Paint.Style.STROKE
            strokeWidth = 5.4f
            strokeCap = Paint.Cap.ROUND
        }
        val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.rgb(241, 211, 146) else Color.rgb(248, 232, 188)
            style = Paint.Style.STROKE
            strokeWidth = 3.0f
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(6f, 5f), 0f)
        }
        val bridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkTheme) Color.rgb(199, 146, 86) else Color.rgb(180, 125, 68)
            style = Paint.Style.STROKE
            strokeWidth = 4.6f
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
                    stroke.color = if (dark) Color.argb(65, 165, 215, 255) else Color.argb(85, 255, 255, 255)
                    stroke.strokeWidth = 1.5f
                    val wy = top + t * (0.35f + h * 0.3f)
                    canvas.drawArc(RectF(left + 5f, wy - 3f, left + 16f, wy + 3f), 190f, 160f, false, stroke)
                    canvas.drawArc(RectF(left + 13f, wy - 3f, left + 23f, wy + 3f), 190f, 160f, false, stroke)
                }
            }
            TtrpgBiome.BEACH_COAST -> {
                if (h > 0.62f) {
                    fill.color = if (dark) Color.argb(85, 210, 185, 130) else Color.argb(115, 214, 182, 118)
                    canvas.drawCircle(cx, cy, 1.8f, fill)
                    canvas.drawCircle(cx + 5f, cy - 3f, 1.3f, fill)
                }
            }
            TtrpgBiome.GRASSLAND -> {
                if (h > 0.50f) {
                    stroke.color = if (dark) Color.argb(95, 115, 165, 92) else Color.argb(110, 96, 148, 48)
                    stroke.strokeWidth = 1.4f
                    canvas.drawLine(cx - 2f, cy + 3f, cx - 4f, cy - 2f, stroke)
                    canvas.drawLine(cx, cy + 3f, cx, cy - 3f, stroke)
                    canvas.drawLine(cx + 2f, cy + 3f, cx + 4f, cy - 2f, stroke)
                }
            }
            TtrpgBiome.MEADOW_FLOWER -> {
                fill.color = if (h > 0.5f) Color.argb(215, 252, 224, 98) else Color.argb(205, 244, 138, 178)
                canvas.drawCircle(cx - 3f, cy, 2.0f, fill)
                canvas.drawCircle(cx + 4f, cy - 3f, 1.7f, fill)
                fill.color = Color.argb(200, 255, 255, 255)
                canvas.drawCircle(cx + 2f, cy + 4f, 1.6f, fill)
            }
            TtrpgBiome.TEMPERATE_FOREST -> {
                // Soft shadow + clustered broadleaf canopies
                fill.color = Color.argb(55, 10, 25, 12)
                canvas.drawOval(RectF(cx - 7f, cy + 2f, cx + 8f, cy + 8f), fill)
                fill.color = if (dark) Color.rgb(36, 92, 52) else Color.rgb(44, 112, 54)
                canvas.drawCircle(cx - 3f, cy, 5.2f, fill)
                fill.color = if (dark) Color.rgb(48, 114, 65) else Color.rgb(66, 144, 70)
                canvas.drawCircle(cx + 3f, cy - 2f, 5.6f, fill)
            }
            TtrpgBiome.JUNGLE -> {
                fill.color = if (dark) Color.rgb(18, 72, 54) else Color.rgb(22, 92, 66)
                canvas.drawCircle(cx - 4f, cy + 1f, 6f, fill)
                fill.color = if (dark) Color.rgb(34, 108, 78) else Color.rgb(38, 134, 92)
                canvas.drawCircle(cx + 3f, cy - 3f, 6.2f, fill)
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
                stroke.color = if (dark) Color.argb(100, 178, 140, 74) else Color.argb(110, 198, 148, 72)
                stroke.strokeWidth = 1.6f
                canvas.drawArc(RectF(left + 3f, cy - 3f, left + t - 3f, cy + 7f), 200f, 140f, false, stroke)
            }
            TtrpgBiome.BADLANDS_CANYON -> {
                fill.color = if (dark) Color.rgb(138, 78, 48) else Color.rgb(176, 98, 62)
                canvas.drawRoundRect(RectF(cx - 6f, cy - 4f, cx + 6f, cy + 4f), 2.5f, 2.5f, fill)
                fill.color = if (dark) Color.rgb(162, 98, 64) else Color.rgb(212, 138, 94)
                canvas.drawRoundRect(RectF(cx - 4f, cy - 6f, cx + 4f, cy - 2f), 2f, 2f, fill)
            }
            TtrpgBiome.HIGHLAND_HILLS -> {
                fill.color = if (dark) Color.argb(95, 92, 102, 74) else Color.argb(90, 128, 138, 96)
                canvas.drawArc(RectF(cx - 9f, cy - 3f, cx + 9f, cy + 9f), 180f, 180f, true, fill)
            }
            TtrpgBiome.MOUNTAIN_PEAK -> {
                val peak = Path().apply {
                    moveTo(cx, cy - 9f)
                    lineTo(cx - 9f, cy + 6f)
                    lineTo(cx + 9f, cy + 6f)
                    close()
                }
                fill.color = if (dark) Color.rgb(88, 94, 106) else Color.rgb(112, 118, 128)
                canvas.drawPath(peak, fill)
                val cap = Path().apply {
                    moveTo(cx, cy - 9f)
                    lineTo(cx - 4f, cy - 2f)
                    lineTo(cx, cy - 4f)
                    lineTo(cx + 4f, cy - 2f)
                    close()
                }
                fill.color = if (dark) Color.rgb(210, 222, 232) else Color.rgb(245, 249, 252)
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
                    moveTo(cx, cy - 8f)
                    lineTo(cx - 8f, cy + 5f)
                    lineTo(cx + 8f, cy + 5f)
                    close()
                }
                fill.color = if (dark) Color.rgb(154, 178, 194) else Color.rgb(220, 234, 242)
                canvas.drawPath(ridge, fill)
                fill.color = Color.argb(215, 255, 255, 255)
                canvas.drawCircle(cx - 2f, cy - 2f, 1.8f, fill)
            }
            TtrpgBiome.ANCIENT_RUINS -> {
                fill.color = if (dark) Color.rgb(126, 114, 92) else Color.rgb(142, 128, 102)
                canvas.drawRect(cx - 6f, cy - 5f, cx - 2.5f, cy + 5f, fill)
                canvas.drawRect(cx + 2.5f, cy - 3f, cx + 6f, cy + 5f, fill)
                canvas.drawRect(cx - 7f, cy - 6f, cx + 7f, cy - 4f, fill)
            }
            TtrpgBiome.URBAN_METRO -> {
                fill.color = if (dark) Color.rgb(106, 120, 140) else Color.rgb(162, 174, 190)
                canvas.drawRect(left + 4f, top + 5f, left + 13f, top + 14f, fill)
                canvas.drawRect(left + 15f, top + 13f, left + 24f, top + 23f, fill)
                fill.color = if (dark) Color.rgb(140, 158, 180) else Color.rgb(198, 208, 220)
                canvas.drawRect(left + 16f, top + 4f, left + 24f, top + 10f, fill)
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

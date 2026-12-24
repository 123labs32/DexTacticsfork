package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.example.domain.BattleFxSpec
import com.example.domain.BattleTurfKind
import com.example.domain.MoveFxPattern
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.ui.map.DevicePerfDetector
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Crisp DS Gen 4-5 stepped elliptical pixel battle platform.
 * Drawn purely with integer-snapped rectangular scan bands (no smooth anti-aliased blur!).
 */
@Composable
fun PixelBattleTurfPlatform(
    turf: BattleTurfKind,
    modifier: Modifier = Modifier,
    isEnemy: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val px = (w / 44f).coerceAtLeast(2f)
        val cx = w * 0.5f
        val cy = h * 0.56f
        val rx = w * (if (isEnemy) 0.44f else 0.48f)
        val ry = h * (if (isEnemy) 0.36f else 0.38f)

        val topCol = Color(turf.topHex)
        val midCol = Color(turf.midHex)
        val rimCol = Color(turf.rimHex)
        val shadowCol = Color(turf.shadowHex)
        val outlineCol = Color(turf.outlineHex)

        // Stepped base thickness (DS 2.5D disc lip)
        val thickness = px * 2.2f
        val bandStep = px
        var y = -ry
        while (y <= ry) {
            val ny = y / ry
            val xSpan = kotlin.math.sqrt((1f - ny * ny).coerceAtLeast(0f)) * rx
            val qSpan = floor(xSpan / px) * px
            val drawY = cy + floor(y / px) * px

            // Outer dark pixel outline rim
            drawRect(
                color = outlineCol,
                topLeft = Offset(cx - qSpan - px, drawY + thickness),
                size = Size(qSpan * 2f + px * 2f, bandStep)
            )
            // Raised side lip
            drawRect(
                color = if (ny > 0.35f) shadowCol else rimCol,
                topLeft = Offset(cx - qSpan, drawY + thickness * 0.55f),
                size = Size(qSpan * 2f, bandStep)
            )
            y += bandStep
        }

        // Top surface quantized scanlines + crisp DS pixel speckle tufts
        y = -ry
        var row = 0
        while (y <= ry) {
            val ny = y / ry
            val xSpan = kotlin.math.sqrt((1f - ny * ny).coerceAtLeast(0f)) * rx
            val qSpan = floor(xSpan / px) * px
            val drawY = cy + floor(y / px) * px

            val surfaceCol = when {
                ny < -0.55f -> topCol
                ny < 0.30f -> midCol
                else -> rimCol
            }
            // Outline left/right caps
            drawRect(
                color = outlineCol,
                topLeft = Offset(cx - qSpan - px, drawY),
                size = Size(px, bandStep)
            )
            drawRect(
                color = outlineCol,
                topLeft = Offset(cx + qSpan, drawY),
                size = Size(px, bandStep)
            )
            // Fill scan band
            drawRect(
                color = surfaceCol,
                topLeft = Offset(cx - qSpan, drawY),
                size = Size(qSpan * 2f, bandStep)
            )
            // Authentic grass/wave/ice pixel ticks
            if ((row and 1) == 0 && qSpan > px * 4f) {
                val tickCol = if (ny < 0f) topCol else shadowCol
                val offset = (((row * 7) % 5) - 2) * px * 3f
                drawRect(
                    color = tickCol.copy(alpha = 0.7f),
                    topLeft = Offset(cx + offset - px, drawY),
                    size = Size(px * 2f, bandStep * 0.9f)
                )
            }
            y += bandStep
            row++
        }

        // Inner oval dark grounding shadow beneath the sprite feet
        val sr = rx * 0.44f
        val sry = ry * 0.30f
        drawRect(
            color = outlineCol.copy(alpha = 0.28f),
            topLeft = Offset(cx - sr, cy - sry * 0.6f),
            size = Size(sr * 2f, sry * 1.4f)
        )
    }
}

/**
 * Isolated pixel-art move FX overlay rendered at target coordinates.
 * Runs cleanly inside its own Canvas so move buttons & log never recompose on FX frames.
 */
@Composable
fun PixelMoveFxOverlay(
    fx: BattleFxSpec?,
    progress: Float,
    modifier: Modifier = Modifier
) {
    PixelMoveFxOverlay(fx = fx, progressProvider = { progress }, modifier = modifier)
}

@Composable
fun PixelMoveFxOverlay(
    fx: BattleFxSpec?,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    if (fx == null) return
    Canvas(modifier = modifier) {
        val raw = progressProvider()
        if (raw <= 0f || raw >= 1f) return@Canvas
        val p = raw.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.46f
        val px = (minOf(w, h) / 18f).coerceAtLeast(3f)
        val primary = Color(fx.primaryHex)
        val accent = Color(fx.accentHex)
        val fade = (1f - p).coerceIn(0f, 1f)

        when (fx.pattern) {
            MoveFxPattern.SLASH -> {
                // Crisp diagonal pixel slash blades sweeping across target
                val steps = 8
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val head = (p * 1.35f).coerceAtMost(1f)
                    if (t > head || t < (p - 0.5f)) continue
                    val sx = cx - w * 0.34f + t * w * 0.68f
                    val sy = cy + h * 0.28f - t * h * 0.56f
                    drawRect(primary.copy(alpha = fade), Offset(sx - px, sy - px), Size(px * 2.2f, px * 2.2f))
                    drawRect(accent.copy(alpha = fade), Offset(sx - px * 0.5f, sy - px * 0.5f), Size(px, px))
                }
            }
            MoveFxPattern.BOLT -> {
                // Stepped zigzag lightning strike
                val segs = 7
                var lx = cx
                var ly = h * 0.04f
                for (i in 0 until segs) {
                    val nx = cx + (if (i % 2 == 0) px * 2.5f else -px * 2.5f) * (1f - p * 0.3f)
                    val ny = h * 0.04f + ((i + 1).toFloat() / segs) * (h * 0.58f)
                    val steps = 4
                    for (s in 0..steps) {
                        val f = s.toFloat() / steps
                        val bx = lx + (nx - lx) * f
                        val by = ly + (ny - ly) * f
                        drawRect(primary.copy(alpha = fade), Offset(bx - px, by - px), Size(px * 2f, px * 2f))
                        drawRect(accent.copy(alpha = fade), Offset(bx - px * 0.4f, by - px * 0.4f), Size(px * 0.9f, px * 0.9f))
                    }
                    lx = nx; ly = ny
                }
            }
            MoveFxPattern.BEAM -> {
                // Horizontal pulsing pixel ring burst
                val radius = (minOf(w, h) * (0.14f + p * 0.38f))
                for (i in 0 until 12) {
                    val ang = i * (Math.PI * 2.0 / 12.0) + p * 1.4
                    val bx = cx + cos(ang).toFloat() * radius
                    val by = cy + sin(ang).toFloat() * radius * 0.65f
                    drawRect(primary.copy(alpha = fade), Offset(bx - px, by - px), Size(px * 2f, px * 2f))
                    if (i % 2 == 0) {
                        drawRect(accent.copy(alpha = fade), Offset(bx - px * 0.5f, by - px * 0.5f), Size(px, px))
                    }
                }
            }
            MoveFxPattern.FLAME, MoveFxPattern.WAVE, MoveFxPattern.FROST, MoveFxPattern.SPORE -> {
                // Radial crisp pixel particle burst with stepped rise/drift
                val count = 10
                val spread = minOf(w, h) * (0.12f + p * 0.40f)
                val verticalDrift = when (fx.pattern) {
                    MoveFxPattern.FLAME -> -p * px * 5f
                    MoveFxPattern.FROST -> p * px * 3f
                    else -> 0f
                }
                for (i in 0 until count) {
                    val ang = i * (Math.PI * 2.0 / count) + 0.3
                    val bx = floor((cx + cos(ang).toFloat() * spread) / px) * px
                    val by = floor((cy + sin(ang).toFloat() * spread * 0.72f + verticalDrift) / px) * px
                    val sz = if (i % 2 == 0) px * 1.8f else px * 1.2f
                    drawRect(if (i % 3 == 0) accent.copy(alpha = fade) else primary.copy(alpha = fade), Offset(bx, by), Size(sz, sz))
                }
            }
            MoveFxPattern.SHADOW -> {
                // Contracting dark outer squares + bright core flash
                val r = minOf(w, h) * (0.44f - p * 0.28f)
                for (i in 0 until 8) {
                    val ang = i * (Math.PI / 4.0) + p * 2.2
                    val bx = cx + cos(ang).toFloat() * r
                    val by = cy + sin(ang).toFloat() * r * 0.78f
                    drawRect(Color(0xFF1A1228).copy(alpha = fade * 0.9f), Offset(bx - px, by - px), Size(px * 2.2f, px * 2.2f))
                    drawRect(primary.copy(alpha = fade), Offset(bx - px * 0.5f, by - px * 0.5f), Size(px, px))
                }
            }
            MoveFxPattern.ORB, MoveFxPattern.IMPACT -> {
                // Classic Gen 5 starburst hit-spark square cross
                val d = minOf(w, h) * (0.10f + p * 0.36f)
                val rays = 8
                for (i in 0 until rays) {
                    val ang = i * (Math.PI * 2.0 / rays)
                    val bx = cx + cos(ang).toFloat() * d
                    val by = cy + sin(ang).toFloat() * d
                    drawRect(primary.copy(alpha = fade), Offset(bx - px, by - px), Size(px * 2f, px * 2f))
                }
                if (p < 0.45f) {
                    drawRect(accent, Offset(cx - px * 1.5f, cy - px * 1.5f), Size(px * 3f, px * 3f))
                }
            }
        }
    }
}

/**
 * Dynamic DS-style pixel weather + terrain ambient overlay for the Battle Stage.
 * Defers phase reads strictly to the Canvas draw block so parent HUD never recomposes.
 */
@Composable
fun PixelBattleWeatherAndTerrainOverlay(
    weather: Weather,
    terrain: Terrain,
    modifier: Modifier = Modifier
) {
    if (weather == Weather.NONE && terrain == Terrain.NONE) return
    val context = LocalContext.current
    val reducedMotion = remember(context) { DevicePerfDetector.loadReducedMotion(context) }
    val phaseState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(weather, terrain, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var tick = 0f
        while (true) {
            delay(48L) // crisp ~20fps pixel-step animation cadence
            tick = (tick + 0.032f) % 1f
            phaseState.floatValue = tick
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = phaseState.floatValue

        // Subtle atmospheric weather washes + crisp pixel particles
        when (weather) {
            Weather.SUN -> {
                drawRect(Color(0xFFFDE047).copy(alpha = 0.08f))
                // Stepped diagonal sun shafts
                val shift = t * 60f
                for (i in 0 until 3) {
                    val sx = ((i * w * 0.38f + shift) % (w + 120f)) - 80f
                    for (step in 0 until 6) {
                        val y = step * (h / 6f)
                        drawRect(
                            color = Color(0xFFFEF08A).copy(alpha = 0.09f),
                            topLeft = Offset(sx - step * 18f, y),
                            size = Size(34f, h / 6f + 2f)
                        )
                    }
                }
            }
            Weather.RAIN -> {
                drawRect(Color(0xFF0F172A).copy(alpha = 0.14f))
                for (i in 0 until 28) {
                    val fx = floor((((i * 59f + t * 180f) % w) / 3f)) * 3f
                    val fy = floor((((i * 97f + t * 420f) % h) / 3f)) * 3f
                    drawRect(Color(0xFFBAE6FD).copy(alpha = 0.52f), Offset(fx, fy), Size(2.5f, 8f))
                    drawRect(Color(0xFFE0F2FE).copy(alpha = 0.38f), Offset(fx - 2.5f, fy + 8f), Size(2.5f, 7f))
                }
            }
            Weather.SNOW -> {
                drawRect(Color(0xFFE0F2FE).copy(alpha = 0.10f))
                for (i in 0 until 24) {
                    val drift = sin((t * 6.28f) + i) * 10f
                    val fx = floor((((i * 73f + t * 54f + drift) % w) / 3f)) * 3f
                    val fy = floor((((i * 89f + t * 150f) % h) / 3f)) * 3f
                    val sz = if ((i and 1) == 0) 5f else 3f
                    drawRect(Color.White.copy(alpha = 0.78f), Offset(fx, fy), Size(sz, sz))
                }
            }
            Weather.SAND -> {
                drawRect(Color(0xFFD97706).copy(alpha = 0.12f))
                for (i in 0 until 20) {
                    val fx = floor((((i * 83f + t * 340f) % w) / 3f)) * 3f
                    val fy = floor((((i * 61f + t * 28f) % h) / 3f)) * 3f
                    drawRect(Color(0xFFFDE68A).copy(alpha = 0.45f), Offset(fx, fy), Size(14f, 3f))
                    if (i % 3 == 0) {
                        drawRect(Color(0xFFB45309).copy(alpha = 0.34f), Offset(fx + 6f, fy + 5f), Size(9f, 3f))
                    }
                }
            }
            Weather.NONE -> Unit
        }

        // Terrain lower-arena pixel FX
        val floorTop = h * 0.52f
        when (terrain) {
            Terrain.ELECTRIC -> {
                for (i in 0 until 8) {
                    val sx = ((i * w * 0.13f + t * 40f) % w)
                    val sy = floorTop + ((i * 31f + t * 90f) % (h - floorTop - 10f))
                    val blink = sin((t * 12.56f) + i * 1.4f) > 0.25f
                    if (blink) {
                        drawRect(Color(0xFFFACC15).copy(alpha = 0.75f), Offset(sx, sy), Size(4f, 4f))
                        drawRect(Color(0xFFFEF08A).copy(alpha = 0.6f), Offset(sx + 4f, sy - 4f), Size(3f, 3f))
                    }
                }
            }
            Terrain.GRASSY -> {
                for (i in 0 until 10) {
                    val sx = ((i * w * 0.11f + sin(t * 6.28f + i) * 14f) % w).coerceAtLeast(0f)
                    val sy = h - ((i * 23f + t * 110f) % (h - floorTop + 12f))
                    drawRect(Color(0xFF4ADE80).copy(alpha = 0.65f), Offset(sx, sy), Size(4f, 4f))
                    drawRect(Color(0xFF16A34A).copy(alpha = 0.55f), Offset(sx + 3f, sy + 3f), Size(3f, 3f))
                }
            }
            Terrain.PSYCHIC -> {
                val r = (h * 0.18f) + (t * h * 0.22f)
                val alpha = (1f - t) * 0.36f
                drawCircle(
                    color = Color(0xFFE879F9).copy(alpha = alpha),
                    radius = r,
                    center = Offset(w * 0.5f, h * 0.72f),
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = Color(0xFFC084FC).copy(alpha = (1f - ((t + 0.5f) % 1f)) * 0.32f),
                    radius = (h * 0.14f) + (((t + 0.5f) % 1f) * h * 0.24f),
                    center = Offset(w * 0.5f, h * 0.72f),
                    style = Stroke(width = 2f)
                )
            }
            Terrain.MISTY -> {
                for (i in 0 until 6) {
                    val mx = ((i * 95f + t * 70f) % (w + 80f)) - 60f
                    val my = floorTop + (i % 3) * 28f
                    drawRect(Color(0xFFF9A8D4).copy(alpha = 0.22f), Offset(mx, my), Size(56f, 10f))
                    drawRect(Color(0xFFFCE7F3).copy(alpha = 0.18f), Offset(mx + 12f, my - 5f), Size(36f, 6f))
                }
            }
            Terrain.NONE -> Unit
        }
    }
}

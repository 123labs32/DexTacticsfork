package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.AtlasRegionOverlays

/**
 * Pure Compose Canvas layer rendering custom Atlas overlays above chunked map tiles:
 * - Translucent faction/custom Territory shading with crisp pixel-hardware rings
 * - Custom Route polylines (Road, Sea Lane, Air Lane, Secret Trail)
 * - Rolling party Breadcrumb trails
 * - Deployable Campsite icons & Quick Field Note badges
 * - Live Painter brush reticle & cyan Line-tool start anchor marker
 *
 * Scales strokes cleanly across 1x-9x zoom and uses remembered Path/PathEffect instances
 * so continuous panning allocates zero Paths.
 */
@Composable
fun AtlasOverlayCanvasLayer(
    overlays: AtlasRegionOverlays,
    imgLeft: Float,
    imgTop: Float,
    tileW: Float,
    tileH: Float,
    showTerritories: Boolean = true,
    showRoutes: Boolean = true,
    showBreadcrumbs: Boolean = true,
    showCampsites: Boolean = true,
    showNotes: Boolean = true,
    paintReticleTile: Pair<Int, Int>? = null,
    paintReticleRadius: Int = 0,
    paintLineStartTile: Pair<Int, Int>? = null,
    migrationSegments: FloatArray = FloatArray(0),
    showMigrations: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dashRoute = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
    val dashBorder = remember { PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f) }
    val dashMigration = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f) }
    val pathScratch = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (tileW <= 0f || tileH <= 0f) return@Canvas
        // Clamp visual stroke/icon scale across wide 1x views up to close 9x inspection
        val markerScale = (tileW / 16f).coerceIn(0.75f, 1.45f)
        val routeStroke = (3.0f * markerScale).coerceIn(2.2f, 5.2f)
        val routeHalo = routeStroke + 2.6f

        // 1. Territory Shading (soft fill + crisp dashed border)
        if (showTerritories && overlays.territories.isNotEmpty()) {
            val borderW = (2.2f * markerScale).coerceIn(1.6f, 3.6f)
            for (i in overlays.territories.indices) {
                val t = overlays.territories[i]
                val cx = imgLeft + (t.centerX + 0.5f) * tileW
                val cy = imgTop + (t.centerY + 0.5f) * tileH
                val radPx = t.radiusTiles * tileW
                val col = Color(t.colorArgb)
                drawCircle(
                    color = col.copy(alpha = t.fillAlpha.coerceIn(0.06f, 0.42f)),
                    radius = radPx,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = col.copy(alpha = 0.85f),
                    radius = radPx,
                    center = Offset(cx, cy),
                    style = Stroke(width = borderW, pathEffect = dashBorder)
                )
            }
        }

        // 1.5. Seasonal Habitat Migration Corridors (zero-alloc FloatArray draw)
        if (showMigrations && migrationSegments.size >= 4) {
            val migStroke = (2.6f * markerScale).coerceIn(1.8f, 4.2f)
            val migHalo = migStroke + 2.2f
            val dotR = (3.4f * markerScale).coerceIn(2.4f, 5.2f)
            var idx = 0
            while (idx + 3 < migrationSegments.size) {
                val x0 = imgLeft + (migrationSegments[idx] + 0.5f) * tileW
                val y0 = imgTop + (migrationSegments[idx + 1] + 0.5f) * tileH
                val x1 = imgLeft + (migrationSegments[idx + 2] + 0.5f) * tileW
                val y1 = imgTop + (migrationSegments[idx + 3] + 0.5f) * tileH
                val start = Offset(x0, y0)
                val end = Offset(x1, y1)
                drawLine(
                    color = Color(0xFF0A0F1A).copy(alpha = 0.58f),
                    start = start,
                    end = end,
                    strokeWidth = migHalo,
                    cap = StrokeCap.Round,
                    pathEffect = dashMigration
                )
                drawLine(
                    color = Color(0xFF22D3EE).copy(alpha = 0.90f),
                    start = start,
                    end = end,
                    strokeWidth = migStroke,
                    cap = StrokeCap.Round,
                    pathEffect = dashMigration
                )
                drawCircle(Color(0xFF0A0F1A), radius = dotR + 1.2f, center = start)
                drawCircle(Color(0xFF22D3EE), radius = dotR, center = start)
                drawCircle(Color(0xFF0A0F1A), radius = dotR + 1.2f, center = end)
                drawCircle(Color(0xFF34D399), radius = dotR, center = end)
                idx += 4
            }
        }

        // 2. Party Breadcrumb Trails
        if (showBreadcrumbs && overlays.breadcrumbs.isNotEmpty()) {
            val crumbOutline = Color(0xFF0A0F1A)
            val crumbFill = Color(0xFFE0F2FE)
            val outerR = (3.6f * markerScale).coerceIn(2.6f, 5.0f)
            val innerR = (2.1f * markerScale).coerceIn(1.4f, 3.2f)
            for (ti in overlays.breadcrumbs.indices) {
                val trail = overlays.breadcrumbs[ti]
                val pts = trail.points
                if (pts.isEmpty()) continue
                val step = if (pts.size > 24) 2 else 1
                var p = 0
                while (p < pts.size) {
                    val coord = pts[p]
                    val sx = imgLeft + (coord.x + 0.5f) * tileW
                    val sy = imgTop + (coord.y + 0.5f) * tileH
                    val fade = 0.25f + 0.65f * (p.toFloat() / pts.lastIndex.coerceAtLeast(1))
                    drawCircle(crumbOutline.copy(alpha = fade * 0.85f), radius = outerR, center = Offset(sx, sy))
                    drawCircle(crumbFill.copy(alpha = fade), radius = innerR, center = Offset(sx, sy))
                    p += step
                }
            }
        }

        // 3. Custom Route Polylines
        if (showRoutes && overlays.routes.isNotEmpty()) {
            val endOuter = 8f * markerScale
            val endInner = 5f * markerScale
            for (ri in overlays.routes.indices) {
                val r = overlays.routes[ri]
                if (r.waypoints.size < 2) continue
                pathScratch.reset()
                val p0 = r.waypoints[0]
                pathScratch.moveTo(
                    imgLeft + (p0.x + 0.5f) * tileW,
                    imgTop + (p0.y + 0.5f) * tileH
                )
                for (wi in 1 until r.waypoints.size) {
                    val wp = r.waypoints[wi]
                    pathScratch.lineTo(
                        imgLeft + (wp.x + 0.5f) * tileW,
                        imgTop + (wp.y + 0.5f) * tileH
                    )
                }
                val col = Color(r.colorArgb)
                drawPath(
                    path = pathScratch,
                    color = Color(0xFF0A0F1A).copy(alpha = 0.62f),
                    style = Stroke(
                        width = routeHalo,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (r.style.dashed) dashRoute else null
                    )
                )
                drawPath(
                    path = pathScratch,
                    color = col,
                    style = Stroke(
                        width = routeStroke,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (r.style.dashed) dashRoute else null
                    )
                )
                for (ep in listOf(r.waypoints.first(), r.waypoints.last())) {
                    val ex = imgLeft + (ep.x + 0.5f) * tileW
                    val ey = imgTop + (ep.y + 0.5f) * tileH
                    drawRect(Color(0xFF0A0F1A), Offset(ex - endOuter * 0.5f, ey - endOuter * 0.5f), Size(endOuter, endOuter))
                    drawRect(col, Offset(ex - endInner * 0.5f, ey - endInner * 0.5f), Size(endInner, endInner))
                }
            }
        }

        // 4. Deployable Campsites (crisp DS pixel campfire marker)
        if (showCampsites && overlays.campsites.isNotEmpty()) {
            val s = markerScale
            for (ci in overlays.campsites.indices) {
                val c = overlays.campsites[ci]
                val sx = imgLeft + (c.tileX + 0.5f) * tileW
                val sy = imgTop + (c.tileY + 0.5f) * tileH
                drawRect(Color(0xFF0A0F1A), Offset(sx - 7f * s, sy - 7f * s), Size(14f * s, 14f * s))
                drawRect(Color(0xFFF59E0B), Offset(sx - 5f * s, sy - 5f * s), Size(10f * s, 10f * s))
                drawRect(Color(0xFFFEF08A), Offset(sx - 2f * s, sy - 3f * s), Size(4f * s, 4f * s))
                drawRect(Color(0xFF78350F), Offset(sx - 4f * s, sy + 2f * s), Size(8f * s, 2f * s))
            }
        }

        // 5. Quick Field Note Markers (tiny crisp parchment pin)
        if (showNotes && overlays.notes.isNotEmpty()) {
            val s = markerScale
            for (ni in overlays.notes.indices) {
                val n = overlays.notes[ni]
                val sx = imgLeft + (n.tileX + 0.5f) * tileW
                val sy = imgTop + (n.tileY + 0.5f) * tileH
                val col = Color(n.colorArgb)
                drawRect(Color(0xFF0A0F1A), Offset(sx - 5.5f * s, sy - 6.5f * s), Size(11f * s, 13f * s))
                drawRect(col, Offset(sx - 4f * s, sy - 5f * s), Size(8f * s, 10f * s))
                drawRect(Color(0xFF0A0F1A), Offset(sx - 2.5f * s, sy - 2.5f * s), Size(5f * s, 1.5f * s))
                drawRect(Color(0xFF0A0F1A), Offset(sx - 2.5f * s, sy + 0.5f * s), Size(5f * s, 1.5f * s))
            }
        }

        // 6. Live Painter Brush Reticle
        if (paintReticleTile != null) {
            val (rx, ry) = paintReticleTile
            val r = paintReticleRadius.coerceIn(0, 3)
            val left = imgLeft + (rx - r) * tileW
            val top = imgTop + (ry - r) * tileH
            val boxW = (r * 2 + 1) * tileW
            val boxH = (r * 2 + 1) * tileH
            drawRect(
                color = Color(0xFF0A0F1A).copy(alpha = 0.72f),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = Stroke(width = 3.5f)
            )
            drawRect(
                color = Color(0xFFFBBF24),
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                style = Stroke(width = 1.8f)
            )
        }

        // 7. Line-Tool Start Anchor Marker (crisp cyan crosshair waiting for end tap)
        if (paintLineStartTile != null) {
            val (ax, ay) = paintLineStartTile
            val left = imgLeft + ax * tileW
            val top = imgTop + ay * tileH
            val cx = left + tileW * 0.5f
            val cy = top + tileH * 0.5f
            val pad = (tileW * 0.14f).coerceIn(1.5f, 4f)
            drawRect(
                color = Color(0xFF0A0F1A).copy(alpha = 0.85f),
                topLeft = Offset(left - pad, top - pad),
                size = Size(tileW + pad * 2f, tileH + pad * 2f),
                style = Stroke(width = 4f)
            )
            drawRect(
                color = Color(0xFF22D3EE),
                topLeft = Offset(left - pad, top - pad),
                size = Size(tileW + pad * 2f, tileH + pad * 2f),
                style = Stroke(width = 2.2f)
            )
            val tick = (tileW * 0.35f).coerceIn(4f, 10f)
            drawLine(Color(0xFF22D3EE), Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = 2f)
            drawLine(Color(0xFF22D3EE), Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = 2f)
        }
    }
}

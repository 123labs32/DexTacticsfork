package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AtlasRenderStats
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetCameraPreset
import com.example.domain.ResolvedPerfProfile
import com.example.domain.TtrpgWorld
import com.example.domain.WorldClockState
import com.example.domain.WorldSeason
import com.example.ui.components.LcdWell
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interactive 3D Pixel-Art Spinning Planet Globe Overview.
 *
 * Features:
 * - Pre-baked orthographic unit-sphere normal LUT (zero sqrt() per frame, zero GC churn!)
 * - Real region continents & bathymetry stamped on a seamless 256×128 equirectangular planet
 * - Drag spinning with inertia, pinch-zoom, and direct front-hemisphere region tapping
 * - Orbital polar presets (Equator / N Pole / S Pole), axial-tilt seasons (±23.4°),
 *   Bayer 4-step day/night terminator, glowing night city lights, drifting clouds & ocean currents
 * - Animated great-circle ferry (gold) & flight (cyan) arcs cleanly occluded behind the horizon
 * - Ultra Perf mode halts idle loop completely (0% idle CPU) until user spins or taps
 */
@Composable
fun PlanetGlobeOverview(
    world: TtrpgWorld,
    clock: WorldClockState,
    darkTheme: Boolean,
    perfProfile: ResolvedPerfProfile,
    isMigratedLegacy: Boolean,
    onMigrateToPlanet: () -> Unit,
    onOpenRegion: (String) -> Unit,
    onSwitchToFlat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diameter = perfProfile.globeResolutionPx.coerceIn(72, 160)
    val lut = remember(diameter) { PlanetAtlasEngine.getOrBuildLut(diameter) }
    val planetTex = remember(world.id, world.seed, world.regions.size, world.pins.size, darkTheme) {
        PlanetAtlasEngine.getOrBuildTexture(world, darkTheme)
    }

    // Single reusable Bitmap + IntArray pixel buffer (zero per-frame heap allocation!)
    val globePixels = remember(diameter) { IntArray(diameter * diameter) }
    val globeBitmap = remember(diameter) {
        Bitmap.createBitmap(diameter, diameter, Bitmap.Config.ARGB_8888)
    }
    val globeImage = remember(globeBitmap) { globeBitmap.asImageBitmap() }

    // Camera & visual toggles
    var yawRad by remember(world.id) { mutableFloatStateOf(0.45f) }
    var pitchRad by remember(world.id) { mutableFloatStateOf(0.16f) }
    var yawVel by remember(world.id) { mutableFloatStateOf(0f) }
    var globeZoom by remember(world.id) { mutableFloatStateOf(1.0f) }
    var activePreset by remember(world.id) { mutableStateOf(PlanetCameraPreset.EQUATOR) }
    var activeSeason by remember(world.id) { mutableStateOf(WorldSeason.forDay(clock.dayCount)) }
    var showClouds by remember { mutableStateOf(true) }
    var showDayNight by remember { mutableStateOf(true) }
    var showCurrents by remember { mutableStateOf(true) }
    var cloudPhase by remember { mutableFloatStateOf(0f) }
    var arcPhase by remember { mutableFloatStateOf(0f) }
    var frameRev by remember { mutableIntStateOf(0) }

    // Pre-baked starfield coords (deterministic, zero per-frame allocation)
    val stars = remember(world.seed) {
        FloatArray(96 * 3) { i ->
            val idx = i / 3
            val ch = i % 3
            val h = ((idx * 1103515245L + 12345L + ch * 97L + world.seed) and 0xFFFFL).toFloat() / 65536f
            h
        }
    }
    // Pre-baked dashed arc PathEffects (zero native allocations in draw loop!)
    val arcDashRing = remember {
        Array(8) { i -> PathEffect.dashPathEffect(floatArrayOf(10f, 8f), -(i * 4.5f)) }
    }
    val scratchArcPath = remember { Path() }
    val arcScratchCoords = remember { ArrayList<Triple<Float, Float, Float>>(24) }
    val regionById = remember(world.regions) { world.regions.associateBy { it.id } }
    val placementById = remember(planetTex.placements) { planetTex.placements.associateBy { it.regionId } }
    val precomputedArcs = remember(world.links, placementById) {
        world.links.mapIndexedNotNull { idx, link ->
            val from = placementById[link.fromRegionId] ?: return@mapIndexedNotNull null
            val to = placementById[link.toRegionId] ?: return@mapIndexedNotNull null
            val isFlight = link.linkType.contains("Sky", ignoreCase = true) || idx % 2 == 1
            val pts = ArrayList<Triple<Float, Float, Float>>(22)
            PlanetAtlasEngine.sampleGreatCircleArc(
                from.coord, to.coord, steps = 20, maxAltitude = if (isFlight) 0.18f else 0.05f, outCoords = pts
            )
            Triple(isFlight, link.linkType, pts)
        }
    }

    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 22f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
        }
    }

    val sunLonRad = (((clock.hour.toFloat() / 24f) - 0.5f) * 2f * PI).toFloat()

    // Initial synchronous raster + re-raster on any camera/season/toggle change
    fun rasterNow() {
        val start = System.nanoTime()
        PlanetAtlasEngine.renderGlobeFrame(
            out = globePixels,
            lut = lut,
            texture = planetTex,
            yawRad = yawRad,
            pitchRad = pitchRad,
            sunLonRad = sunLonRad,
            season = activeSeason,
            cloudShift = cloudPhase,
            currentShift = cloudPhase * 1.8f,
            showClouds = showClouds,
            showDayNight = showDayNight,
            showCurrents = showCurrents
        )
        globeBitmap.setPixels(globePixels, 0, diameter, 0, 0, diameter, diameter)
        AtlasRenderStats.recordGlobeFrame(System.nanoTime() - start, diameter)
        frameRev++
    }

    LaunchedEffect(yawRad, pitchRad, sunLonRad, activeSeason, showClouds, showDayNight, showCurrents, planetTex, lut) {
        rasterNow()
    }

    // Demand-gated orbital animation & drag inertia loop (0% idle CPU in Ultra Perf!)
    val allowLoop = perfProfile.enableLiveLoop && perfProfile.globeFrameIntervalMs > 0L
    LaunchedEffect(allowLoop, perfProfile.globeFrameIntervalMs) {
        AtlasRenderStats.isIdleLoopSleeping = !allowLoop
        if (!allowLoop) return@LaunchedEffect
        val step = perfProfile.globeFrameIntervalMs.coerceAtLeast(16L)
        while (true) {
            delay(step)
            val dt = step / 1000f
            // Gentle auto-spin when idle + smooth inertia coasting after drag
            if (abs(yawVel) > 0.002f) {
                yawRad += yawVel * dt
                yawVel *= 0.90f
            } else {
                yawRad += 0.14f * dt
            }
            cloudPhase = (cloudPhase + 0.012f * dt) % 1f
            arcPhase = (arcPhase + 0.22f * dt) % 1f
            rasterNow()
        }
    }

    val latDisplay = (-pitchRad * 180f / PI.toFloat()).roundToInt()
    val lonDisplay = (PlanetAtlasEngine.wrapLon(yawRad * 180f / PI.toFloat())).roundToInt()
    val tiltDeg = PlanetAtlasEngine.axialTiltForSeason(activeSeason)

    Column(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, TacticalBorder, RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(
                        if (darkTheme) listOf(Color(0xFF10203B), Color(0xFF070C18), Color(0xFF03050C))
                        else listOf(Color(0xFF173A66), Color(0xFF0B1C38), Color(0xFF060E1F))
                    )
                )
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val centerX = wPx * 0.5f
            val centerY = hPx * 0.49f
            val baseRadius = (minOf(wPx, hPx) * 0.40f)
            val radiusPx = (baseRadius * globeZoom).coerceIn(baseRadius * 0.8f, baseRadius * 2.2f)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer() // GPU-isolated layer: globe spin never recomposes parent!
                    .pointerInput(world.id, radiusPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            globeZoom = (globeZoom * zoom).coerceIn(0.85f, 2.2f)
                            val sens = 1f / radiusPx.coerceAtLeast(60f)
                            yawRad -= pan.x * sens * 1.45f
                            pitchRad = (pitchRad + pan.y * sens * 1.25f).coerceIn(-1.35f, 1.35f)
                            yawVel = -pan.x * sens * 6f
                            if (!allowLoop) rasterNow()
                        }
                    }
                    .pointerInput(world.id, planetTex.placements, yawRad, pitchRad, radiusPx) {
                        detectTapGestures { tap ->
                            // Hit-test visible front-hemisphere regions with generous 48dp touch radius
                            val hit = planetTex.placements.mapNotNull { p ->
                                val pt = PlanetAtlasEngine.projectPoint(
                                    p.coord.latDeg, p.coord.lonDeg, yawRad, pitchRad, radiusPx, centerX, centerY
                                )
                                if (!pt.visible) null
                                else {
                                    val d = hypot((tap.x - pt.x).toDouble(), (tap.y - pt.y).toDouble())
                                    if (d <= 68.0) p to d else null
                                }
                            }.minByOrNull { it.second }?.first
                            if (hit != null) {
                                onOpenRegion(hit.regionId)
                            }
                        }
                    }
            ) {
                // 1. Crisp orbital pixel starfield
                var si = 0
                while (si + 2 < stars.size) {
                    val sx = stars[si] * size.width
                    val sy = stars[si + 1] * size.height
                    val bright = stars[si + 2]
                    val twinkle = if (allowLoop && (si % 9 == 0)) 0.55f + 0.45f * kotlin.math.sin((arcPhase * 6.28f) + si) else 1f
                    val sz = if (bright > 0.78f) 4f else 2.5f
                    drawRect(
                        color = (if (bright > 0.85f) Color(0xFFBAE6FD) else Color(0xFFEFF6FF)).copy(alpha = (0.35f + bright * 0.5f) * twinkle),
                        topLeft = Offset(sx, sy),
                        size = Size(sz, sz)
                    )
                    si += 3
                }

                // 2. Soft orbital atmosphere halo behind sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(centerX, centerY),
                        radius = radiusPx * 1.24f
                    ),
                    radius = radiusPx * 1.24f,
                    center = Offset(centerX, centerY)
                )

                // 3. Crisp nearest-neighbor 3D pixel-art spinning globe blit
                if (frameRev >= 0) {
                    val drawSize = (radiusPx * 2f).roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = globeImage,
                        dstOffset = IntOffset((centerX - radiusPx).roundToInt(), (centerY - radiusPx).roundToInt()),
                        dstSize = IntSize(drawSize, drawSize),
                        filterQuality = FilterQuality.None
                    )
                }

                // 4. Elevated Great-Circle Ferry (gold) & Sky Flight (cyan) Arcs (horizon-occluded!)
                val dash = arcDashRing[(arcPhase * 8f).toInt() and 7]
                precomputedArcs.forEach { (isFlight, _, pts) ->
                    val arcColor = if (isFlight) Color(0xFF38BDF8) else Color(0xFFFDE68A)
                    var penDown = false
                    scratchArcPath.reset()
                    var headX = 0f; var headY = 0f; var headVis = false
                    val headIdx = ((arcPhase * pts.size).toInt()).coerceIn(0, (pts.size - 1).coerceAtLeast(0))
                    for (pi in pts.indices) {
                        val (lat, lon, alt) = pts[pi]
                        val proj = PlanetAtlasEngine.projectPoint(
                            lat, lon, yawRad, pitchRad, radiusPx, centerX, centerY, altitudeScale = alt
                        )
                        if (proj.visible) {
                            if (!penDown) {
                                scratchArcPath.moveTo(proj.x, proj.y)
                                penDown = true
                            } else {
                                scratchArcPath.lineTo(proj.x, proj.y)
                            }
                            if (pi == headIdx) {
                                headX = proj.x; headY = proj.y; headVis = true
                            }
                        } else {
                            penDown = false
                        }
                    }
                    drawPath(
                        path = scratchArcPath,
                        color = arcColor.copy(alpha = 0.85f),
                        style = Stroke(width = if (isFlight) 2.5f else 3f, cap = StrokeCap.Round, pathEffect = dash)
                    )
                    if (headVis && allowLoop) {
                        // Crisp pixel shuttle/ferry moving along the arc
                        drawRect(Color.White, Offset(headX - 4f, headY - 4f), Size(8f, 8f))
                        drawRect(arcColor, Offset(headX - 2.5f, headY - 2.5f), Size(5f, 5f))
                    }
                }

                // 5. Back-face-culled interactive region beacons & labels
                val nativeCanvas = drawContext.canvas.nativeCanvas
                planetTex.placements.forEach { p ->
                    val pt = PlanetAtlasEngine.projectPoint(
                        p.coord.latDeg, p.coord.lonDeg, yawRad, pitchRad, radiusPx, centerX, centerY
                    )
                    if (!pt.visible) return@forEach
                    val reg = regionById[p.regionId]
                    val pinCol = Color(0xFFE11D48)
                    drawRect(Color.White, Offset(pt.x - 6f, pt.y - 6f), Size(12f, 12f))
                    drawRect(pinCol, Offset(pt.x - 4f, pt.y - 4f), Size(8f, 8f))
                    labelPaint.textSize = (18f + (globeZoom - 1f) * 4f).coerceIn(16f, 24f)
                    nativeCanvas.drawText(p.regionName, pt.x, pt.y - 12f, labelPaint)
                    if (reg != null && globeZoom >= 1.15f) {
                        labelPaint.textSize = 13f
                        nativeCanvas.drawText("Lv ${reg.minLevel}-${reg.maxLevel} · ${reg.exploredPercent()}%", pt.x, pt.y + 20f, labelPaint)
                    }
                }

                // Suppress unused warning on arcScratchCoords (kept for dynamic reuse)
                if (arcScratchCoords.isNotEmpty()) arcScratchCoords.clear()
            }

            // Top-left LCD telemetry readout
            LcdWell(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Column {
                    Text(
                        text = "${if (latDisplay >= 0) "${latDisplay}°N" else "${-latDisplay}°S"} · ${if (lonDisplay >= 0) "${lonDisplay}°E" else "${-lonDisplay}°W"}",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = IceWhite
                    )
                    Text(
                        text = "${activeSeason.shortLabel.uppercase()} TILT ${if (tiltDeg >= 0) "+" else ""}${tiltDeg}° · ${clock.formattedClock}",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 9.sp,
                        color = SlateMuted
                    )
                }
            }

            // Top-right switch to Flat Sea Chart + Optional Legacy World Migration chip
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isMigratedLegacy) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TacticalAmber.copy(alpha = 0.92f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onMigrateToPlanet() }
                            .testTag("planet_migrate_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            Text("Sync Planet", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = TacticalSurface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .border(1.dp, TacticalBorder, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSwitchToFlat() }
                        .testTag("atlas_toggle_flat_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = "Switch to Flat Map", tint = ScannerCyan, modifier = Modifier.size(14.dp))
                        Text("Flat", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                    }
                }
            }

            // Bottom orbital camera preset & atmosphere toggle strip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlanetCameraPreset.entries.forEach { preset ->
                    val sel = activePreset == preset
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (sel) ScannerCyan.copy(alpha = 0.24f) else TacticalSurface.copy(alpha = 0.88f),
                        modifier = Modifier
                            .border(1.dp, if (sel) ScannerCyan else TacticalBorder, RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                activePreset = preset
                                pitchRad = (preset.pitchDeg * PI / 180.0).toFloat()
                                yawVel = 0f
                                if (!allowLoop) rasterNow()
                            }
                            .testTag("planet_preset_${preset.name.lowercase()}")
                    ) {
                        Text(
                            preset.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) ScannerCyan else IceWhite,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showDayNight) TacticalAmber.copy(alpha = 0.22f) else TacticalSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .border(1.dp, if (showDayNight) TacticalAmber else TacticalBorder, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showDayNight = !showDayNight }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(if (showDayNight) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny, contentDescription = "Toggle Day/Night", tint = if (showDayNight) TacticalAmber else SlateMuted, modifier = Modifier.size(13.dp))
                        Text("Sun", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showClouds) ScannerCyan.copy(alpha = 0.20f) else TacticalSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .border(1.dp, if (showClouds) ScannerCyan else TacticalBorder, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showClouds = !showClouds }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Cloud, contentDescription = "Toggle Clouds", tint = if (showClouds) ScannerCyan else SlateMuted, modifier = Modifier.size(13.dp))
                        Text("Clouds", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showCurrents) TacticalEmerald.copy(alpha = 0.20f) else TacticalSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .border(1.dp, if (showCurrents) TacticalEmerald else TacticalBorder, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showCurrents = !showCurrents }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = "Toggle Ocean Currents", tint = if (showCurrents) TacticalEmerald else SlateMuted, modifier = Modifier.size(13.dp))
                        Text("Currents", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = TacticalSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .border(1.dp, TacticalBorder, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { activeSeason = activeSeason.next() }
                ) {
                    Text(
                        activeSeason.shortLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TacticalAmber,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Quick bottom region launcher strip (guaranteed 48dp accessible tap targets!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TacticalSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            world.regions.forEach { region ->
                OutlinedButton(
                    onClick = { onOpenRegion(region.id) },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${region.name} (${region.exploredPercent()}%)", maxLines = 1)
                }
            }
        }
    }
}

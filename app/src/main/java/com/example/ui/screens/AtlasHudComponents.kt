package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.FerryVessel
import com.example.domain.MassOutbreak
import com.example.domain.RegionWeather
import com.example.domain.RoamingActor
import com.example.domain.RulerSummary
import com.example.domain.TimeOfDay
import com.example.domain.WorldClockState
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import kotlin.math.roundToInt

fun timeIcon(tod: TimeOfDay): ImageVector = when (tod) {
    TimeOfDay.DAWN -> Icons.Rounded.WbTwilight
    TimeOfDay.DAY -> Icons.Rounded.WbSunny
    TimeOfDay.DUSK -> Icons.Rounded.WbTwilight
    TimeOfDay.NIGHT -> Icons.Rounded.NightsStay
}

fun weatherIcon(w: RegionWeather): ImageVector = when (w) {
    RegionWeather.CLEAR -> Icons.Rounded.WbSunny
    RegionWeather.SUN -> Icons.Rounded.WbSunny
    RegionWeather.RAIN -> Icons.Rounded.WaterDrop
    RegionWeather.STORM -> Icons.Rounded.Bolt
    RegionWeather.SNOW -> Icons.Rounded.AcUnit
    RegionWeather.SAND -> Icons.Rounded.Grain
    RegionWeather.MIST -> Icons.Rounded.Cloud
}

/** Compact frosted top-corner HUD pill displaying World Clock & live regional Weather. */
@Composable
fun WorldClockWeatherPill(
    clock: WorldClockState,
    weather: RegionWeather,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = TacticalSurface.copy(alpha = 0.90f),
        shadowElevation = 6.dp,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, TacticalBorder, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("atlas_clock_weather_pill")
    ) {
        Row(
            modifier = Modifier.height(48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(timeIcon(clock.timeOfDay), contentDescription = clock.timeOfDay.label, tint = TacticalAmber, modifier = Modifier.size(16.dp))
            Text(
                "${clock.hour.toString().padStart(2, '0')}:00",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = IceWhite
            )
            Box(modifier = Modifier.size(width = 1.dp, height = 16.dp).background(TacticalBorder))
            Icon(weatherIcon(weather), contentDescription = weather.label, tint = ScannerCyan, modifier = Modifier.size(16.dp))
            Text(weather.shortCode, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ScannerCyan)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldClockWeatherDialog(
    clock: WorldClockState,
    effectiveWeather: RegionWeather,
    onUpdateClock: (WorldClockState) -> Unit,
    onSyncWeatherToArena: (RegionWeather) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = TacticalSurface, tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("World Clock & Weather", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                        Text("${clock.formattedClock} · ${clock.timeOfDay.label}", style = MaterialTheme.typography.labelSmall, color = TacticalAmber, fontFamily = FontFamily.Monospace)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SlateMuted)
                    }
                }

                // Quick time jumps
                Text("Time of Day", style = MaterialTheme.typography.labelLarge, color = IceWhite, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Dawn 06:00" to 6, "Day 12:00" to 12, "Dusk 18:00" to 18, "Night 22:00" to 22).forEach { (lbl, h) ->
                        FilterChip(
                            selected = clock.timeOfDay == TimeOfDay.fromHour(h),
                            onClick = { onUpdateClock(clock.copy(hour = h)) },
                            label = { Text(lbl) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateClock(clock.advance(1)) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("+1 Hr")
                    }
                    OutlinedButton(onClick = { onUpdateClock(clock.advance(6)) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("+6 Hrs")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Auto-Advance Clock", style = MaterialTheme.typography.labelMedium, color = IceWhite, fontWeight = FontWeight.SemiBold)
                        Text("Moves ferries, roamers & weather over time", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    Switch(checked = clock.autoAdvance, onCheckedChange = { onUpdateClock(clock.copy(autoAdvance = it)) })
                }

                // Weather lock
                Text("Regional Weather (${effectiveWeather.label})", style = MaterialTheme.typography.labelLarge, color = IceWhite, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = clock.lockedWeather == null,
                        onClick = { onUpdateClock(clock.copy(lockedWeather = null)) },
                        label = { Text("Auto") }
                    )
                    RegionWeather.entries.forEach { w ->
                        FilterChip(
                            selected = clock.lockedWeather == w,
                            onClick = { onUpdateClock(clock.copy(lockedWeather = w)) },
                            label = { Text(w.label) }
                        )
                    }
                }

                Button(
                    onClick = {
                        onSyncWeatherToArena(effectiveWeather)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                ) {
                    Icon(weatherIcon(effectiveWeather), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Set Arena Weather: ${effectiveWeather.arenaWeather.label}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Interactive floating mini-map showing terrain preview, party, outbreaks, and live viewport rect. */
@Composable
fun AtlasMiniMap(
    previewBitmap: ImageBitmap?,
    fogBitmap: ImageBitmap?,
    regionWidth: Int,
    regionHeight: Int,
    partyX: Int,
    partyY: Int,
    outbreaks: List<MassOutbreak>,
    viewportNormLeft: Float,
    viewportNormTop: Float,
    viewportNormRight: Float,
    viewportNormBottom: Float,
    onTapNormalized: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val outbreakColor = TacticalAmber
    val partyColor = SensorCrimson
    val viewportColor = ScannerCyan
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xCC0A1A30),
        shadowElevation = 6.dp,
        modifier = modifier
            .size(width = 112.dp, height = 78.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .testTag("atlas_minimap")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(regionWidth, regionHeight) {
                    detectTapGestures { tap ->
                        onTapNormalized(
                            (tap.x / size.width.toFloat()).coerceIn(0f, 1f),
                            (tap.y / size.height.toFloat()).coerceIn(0f, 1f)
                        )
                    }
                }
        ) {
            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            previewBitmap?.let { drawImage(it, dstSize = IntSize(w, h)) }
            fogBitmap?.let { drawImage(it, dstSize = IntSize(w, h), alpha = 0.65f) }

            // Outbreak blips
            outbreaks.forEach { ob ->
                val ox = (ob.tileX + 0.5f) / regionWidth * size.width
                val oy = (ob.tileY + 0.5f) / regionHeight * size.height
                drawCircle(outbreakColor, 3.2f, Offset(ox, oy))
            }

            // Party dot
            val px = (partyX + 0.5f) / regionWidth * size.width
            val py = (partyY + 0.5f) / regionHeight * size.height
            drawCircle(Color.White, 4.2f, Offset(px, py))
            drawCircle(partyColor, 2.8f, Offset(px, py))

            // Viewport rectangle
            val l = (viewportNormLeft.coerceIn(0f, 1f)) * size.width
            val t = (viewportNormTop.coerceIn(0f, 1f)) * size.height
            val r = (viewportNormRight.coerceIn(0f, 1f)) * size.width
            val b = (viewportNormBottom.coerceIn(0f, 1f)) * size.height
            drawRect(
                color = viewportColor,
                topLeft = Offset(l, t),
                size = Size((r - l).coerceAtLeast(6f), (b - t).coerceAtLeast(6f)),
                style = Stroke(2f)
            )
        }
    }
}

/** Floating Ruler summary bar displaying multi-point tabletop distance & terrain breakdown. */
@Composable
fun RulerMeasurementBar(
    summary: RulerSummary,
    onConvertToRoute: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TacticalSurface.copy(alpha = 0.96f),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, TacticalAmber.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Straighten, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(18.dp))
                    Text(
                        if (summary.waypoints.size < 2) "Ruler: Tap 2+ points"
                        else "${summary.totalTiles} tiles · ${String.format("%.1f", summary.distanceKm)} km · ${summary.estimatedDays}d",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = IceWhite
                    )
                }
                TextButton(onClick = onClear) { Text("Clear") }
            }
            if (summary.waypoints.size >= 2) {
                Text(
                    "Cost ${String.format("%.1f", summary.totalMoveCost)} · ${summary.roadTiles} road · ${summary.roughTiles} rough · ${summary.waterTiles} water",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateLight,
                    fontFamily = FontFamily.Monospace
                )
                Button(
                    onClick = onConvertToRoute,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk)
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Plan A* Route to End Point", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

sealed class LivingActorInspection {
    data class Ferry(val vessel: FerryVessel) : LivingActorInspection()
    data class Roamer(val roamer: RoamingActor) : LivingActorInspection()
    data class Outbreak(val outbreak: MassOutbreak) : LivingActorInspection()
}

@Composable
fun LivingActorDialog(
    actor: LivingActorInspection,
    shinyMode: Boolean,
    weather: RegionWeather,
    onBoardFerry: (Int, Int) -> Unit,
    onSendToArena: (Int, Int, RegionWeather) -> Unit,
    onOpenDossier: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = TacticalSurface, tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (actor) {
                    is LivingActorInspection.Ferry -> {
                        val v = actor.vessel
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DirectionsBoat, contentDescription = null, tint = ScannerCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                                Text("${v.fromName} → ${v.toName}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SlateMuted) }
                        }
                        Text(
                            "Currently ${(v.progress * 100).roundToInt()}% along crossing. Board to sail your Party directly to ${v.toName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateLight
                        )
                        Button(
                            onClick = { onBoardFerry(v.destTileX, v.destTileY); onDismiss() },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                        ) {
                            Text("Board Ferry to ${v.toName}", fontWeight = FontWeight.Bold)
                        }
                    }
                    is LivingActorInspection.Roamer -> {
                        val r = actor.roamer
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PokemonArtwork(url = artworkUrlFor(r.speciesId, shinyMode), contentDescription = r.displayName, size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = TacticalAmber)
                                Text("Roaming Legendary · Lv.${r.level}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r.types.forEach { TypeBadge(it) } }
                            }
                        }
                        Text("Spotted crossing ${r.habitatLabel} near (${r.tileX}, ${r.tileY}). Active weather: ${weather.label}.", style = MaterialTheme.typography.bodySmall, color = SlateLight)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onOpenDossier(r.speciesId); onDismiss() }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Dossier") }
                            Button(
                                onClick = { onSendToArena(r.speciesId, r.level, weather); onDismiss() },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Battle", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    is LivingActorInspection.Outbreak -> {
                        val ob = actor.outbreak
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PokemonArtwork(url = artworkUrlFor(ob.speciesId, shinyMode), contentDescription = ob.displayName, size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ob.displayName} Outbreak!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = TacticalEmerald)
                                Text("Lv.${ob.level} · ${ob.shinyMultiplier}× Shiny · ${ob.remainingHours}h left", style = MaterialTheme.typography.labelSmall, color = TacticalAmber, fontFamily = FontFamily.Monospace)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { ob.types.forEach { TypeBadge(it) } }
                            }
                        }
                        Text("Mass sighting inside ${ob.biomeName} (${ob.tileX}, ${ob.tileY}). Weather: ${weather.label}.", style = MaterialTheme.typography.bodySmall, color = SlateLight)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onOpenDossier(ob.speciesId); onDismiss() }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Dossier") }
                            Button(
                                onClick = { onSendToArena(ob.speciesId, ob.level, weather); onDismiss() },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                            ) {
                                Text("Battle", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.AtlasMapLayer
import com.example.domain.EncounterSlot
import com.example.domain.LayerPortal
import com.example.domain.LayerTileKind
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.QuestStatus
import com.example.domain.RegionalQuest
import com.example.domain.ResolvedPerfProfile
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestBoardDialog(
    regionName: String,
    quests: List<RegionalQuest>,
    shinyMode: Boolean,
    onSetStatus: (RegionalQuest, QuestStatus) -> Unit,
    onJumpToQuest: (RegionalQuest) -> Unit,
    onBattleTarget: (Int, Int) -> Unit,
    onRefreshBoard: () -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf<QuestStatus?>(null) }
    val filtered = remember(quests, filter) {
        if (filter == null) quests else quests.filter { it.status == filter }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(3.dp),
            color = TacticalSurface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, tint = TacticalAmber)
                        Column {
                            Text("Quest & Bounty Board", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                            Text(regionName, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                    }
                    Row {
                        IconButton(onClick = onRefreshBoard, modifier = Modifier.testTag("quest_refresh_btn")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh bounties", tint = ScannerCyan)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SlateMuted)
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All (${quests.size})") })
                    QuestStatus.entries.forEach { st ->
                        val count = quests.count { it.status == st }
                        FilterChip(selected = filter == st, onClick = { filter = st }, label = { Text("${st.label} ($count)") })
                    }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TacticalEmerald, modifier = Modifier.size(36.dp))
                        Text("No quests match this filter.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        OutlinedButton(onClick = onRefreshBoard, modifier = Modifier.height(48.dp)) {
                            Text("Post New Bounties")
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 6.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { q ->
                            val badgeColor = Color(q.archetype.colorArgb)
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel,
                                modifier = Modifier.fillMaxWidth().border(
                                    1.dp,
                                    if (q.status == QuestStatus.ACTIVE) TacticalAmber.copy(alpha = 0.7f) else TacticalBorder,
                                    RoundedCornerShape(3.dp)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (q.targetPokemonId != null) {
                                            PokemonArtwork(
                                                url = artworkUrlFor(q.targetPokemonId, shinyMode),
                                                contentDescription = q.targetPokemonName ?: q.title,
                                                size = 44.dp
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(badgeColor.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(q.archetype.code, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = badgeColor)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(q.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Person, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(13.dp))
                                                Text("${q.npcName} · ${q.npcRole}", style = MaterialTheme.typography.labelSmall, color = SlateLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.16f)) {
                                            Text(
                                                q.targetLayer.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Text(q.summary, style = MaterialTheme.typography.bodySmall, color = SlateLight, lineHeight = 16.sp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Reward: ${q.rewardText}", style = MaterialTheme.typography.labelSmall, color = TacticalEmerald, fontWeight = FontWeight.Bold)
                                        Text("Lv.${q.recommendedLevel}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        when (q.status) {
                                            QuestStatus.AVAILABLE -> Button(
                                                onClick = { onSetStatus(q, QuestStatus.ACTIVE) },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                                            ) { Text("Accept", fontWeight = FontWeight.Bold) }
                                            QuestStatus.ACTIVE -> Button(
                                                onClick = { onSetStatus(q, QuestStatus.COMPLETED) },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                                            ) { Text("Complete", fontWeight = FontWeight.Bold) }
                                            QuestStatus.COMPLETED -> OutlinedButton(
                                                onClick = { onSetStatus(q, QuestStatus.AVAILABLE) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Reopen") }
                                        }
                                        IconButton(
                                            onClick = { onJumpToQuest(q) },
                                            modifier = Modifier
                                                .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                        ) {
                                            Icon(Icons.Rounded.MyLocation, contentDescription = "Show on map", tint = ScannerCyan)
                                        }
                                        if (q.targetPokemonId != null) {
                                            IconButton(
                                                onClick = { onBattleTarget(q.targetPokemonId, q.recommendedLevel) },
                                                modifier = Modifier
                                                    .border(1.dp, SensorCrimson.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                                            ) {
                                                Icon(Icons.Rounded.SportsMma, contentDescription = "Battle target", tint = SensorCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LayerTileInspectorDialog(
    layer: AtlasMapLayer,
    tileX: Int,
    tileY: Int,
    tileKind: LayerTileKind,
    portal: LayerPortal?,
    encounters: List<EncounterSlot>,
    shinyMode: Boolean,
    onJumpPortal: (LayerPortal) -> Unit,
    onBattleEncounter: (Int, Int) -> Unit,
    onOpenDossier: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(3.dp), color = TacticalSurface, tonalElevation = 6.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(tileKind.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                        Text("${layer.label} · ($tileX, $tileY) · Move ${tileKind.moveCost}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = ScannerCyan)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SlateMuted)
                    }
                }

                if (portal != null) {
                    Button(
                        onClick = { onJumpPortal(portal) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enter ${portal.toLayer.label} (${portal.label})", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (encounters.isNotEmpty() && tileKind.isPassable) {
                    Text("${tileKind.habitatLabel} Encounters", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = IceWhite)
                    encounters.take(4).forEach { slot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(TacticalPanel)
                                .clickable { onOpenDossier(slot.pokemonId) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PokemonArtwork(
                                url = artworkUrlFor(slot.pokemonId, shinyMode),
                                contentDescription = slot.displayName,
                                size = 34.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.displayName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = IceWhite)
                                Text("${slot.rarityLabel} · Lv.${slot.minLevel}–${slot.maxLevel}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            TextButton(onClick = { onBattleEncounter(slot.pokemonId, slot.maxLevel) }) {
                                Text("Fight", color = SensorCrimson, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (!tileKind.isPassable) {
                    Text("Solid bedrock blocks movement here. Follow carved tunnels or cavern rooms.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }
        }
    }
}

@Composable
fun PerformanceProfileDialog(
    selectedMode: PerfMode,
    resolved: ResolvedPerfProfile,
    cacheBytes: Long,
    apiLevel: Int,
    onSelectMode: (PerfMode) -> Unit,
    onTrimNow: () -> Unit,
    onDismiss: () -> Unit,
    artStyle: com.example.domain.AtlasArtStyle = com.example.domain.AtlasArtStyle.PIXEL_DS,
    onSelectArtStyle: (com.example.domain.AtlasArtStyle) -> Unit = {}
) {
    com.example.ui.components.FieldSheet(
        title = "Atlas Style & Performance",
        subtitle = "${artStyle.label} · ${resolved.effectiveTierName}",
        accent = TacticalEmerald,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Map Artwork Style", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.example.domain.AtlasArtStyle.entries.forEach { style ->
                    val active = artStyle == style
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) ScannerCyan.copy(alpha = 0.16f) else TacticalPanel,
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (active) ScannerCyan else TacticalBorder, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectArtStyle(style) }
                            .testTag("atlas_style_${style.code}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(style.shortLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (active) ScannerCyan else IceWhite)
                            Text(
                                if (style == com.example.domain.AtlasArtStyle.PIXEL_DS) "Crisp Gen 4/5 16×16 tiles" else "Smooth vector shapes",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text("Performance Tier", style = MaterialTheme.typography.labelMedium, color = SlateMuted, fontWeight = FontWeight.Bold)
            PerfMode.entries.forEach { mode ->
                val active = selectedMode == mode
                val tint = if (mode == PerfMode.ULTRA) TacticalAmber else TacticalEmerald
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) tint.copy(alpha = 0.15f) else TacticalPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (active) tint else TacticalBorder, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("atlas_perf_${mode.name.lowercase()}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text(mode.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (active) tint else IceWhite)
                        val desc = when (mode) {
                            PerfMode.AUTO -> "Adapts automatically for API $apiLevel, RAM & Battery Saver."
                            PerfMode.FULL -> "ARGB_8888, 60fps pulses, animated foam, clouds & particles."
                            PerfMode.ECO -> "RGB_565 (50% less RAM), 6 MB cap & ~7fps stepped cadence."
                            PerfMode.ULTRA -> "Zero idle loop (0% CPU), 3.5 MB cap, RGB_565 & crisp 16px grid."
                        }
                        Text(desc, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                }
            }

            com.example.ui.components.LcdWell(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "TIER: ${resolved.effectiveTierName} · ${resolved.displayRefreshHz}Hz · ${if (resolved.useRgb565Chunks) "RGB_565" else "ARGB_8888"} · ${if (artStyle == com.example.domain.AtlasArtStyle.PIXEL_DS) "NEAREST" else "LINEAR"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = com.example.ui.theme.IbmPlexMonoFontFamily,
                        color = ScannerCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "CACHE: ${PerformanceGovernor.formatMb(cacheBytes)} / ${PerformanceGovernor.formatMb(resolved.maxChunkCacheBytes.toLong())} · POOL: ${com.example.domain.AtlasRenderStats.poolReuses} · TRIMS: ${com.example.domain.AtlasRenderStats.trimEventCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = com.example.ui.theme.IbmPlexMonoFontFamily,
                        color = SlateLight
                    )
                    Text(
                        "GLOBE: ${com.example.domain.AtlasRenderStats.globeResolutionPx.takeIf { it > 0 } ?: resolved.globeResolutionPx}px / ${String.format(java.util.Locale.US, "%.2f", com.example.domain.AtlasRenderStats.globeFrameMs)} ms · PREWARM: ${if (com.example.domain.AtlasRenderStats.prewarmComplete) "OK" else "..."}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = com.example.ui.theme.IbmPlexMonoFontFamily,
                        color = SlateLight
                    )
                    Text(
                        "LAST CHUNK: ${String.format(java.util.Locale.US, "%.2f", com.example.domain.AtlasRenderStats.lastChunkBuildMs)} ms · IDLE: ${if (com.example.domain.AtlasRenderStats.isIdleLoopSleeping) "SLEEP 0%" else "${resolved.animationIntervalMs}ms"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = com.example.ui.theme.IbmPlexMonoFontFamily,
                        color = SlateMuted
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTrimNow,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Trim Cache")
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BreedingAndShinyEngine
import com.example.domain.PokemonSummary
import com.example.domain.ShinyHuntMethod
import com.example.domain.ShinyHuntModel
import com.example.domain.ShinyHuntStatus
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

@Composable
fun BreedingAndShinySection(
    allPokemon: List<PokemonSummary>,
    shinyHunts: List<ShinyHuntModel>,
    shinyMode: Boolean,
    onStartHunt: (PokemonSummary, ShinyHuntMethod, Boolean) -> Unit,
    onAdjustHuntCount: (ShinyHuntModel, Int) -> Unit,
    onMarkHuntCaught: (ShinyHuntModel) -> Unit,
    onDeleteHunt: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickPool = remember(allPokemon) {
        allPokemon.filter { it.id in listOf(3, 6, 9, 25, 94, 130, 132, 133, 143, 149, 248, 279, 282, 373, 445, 448, 591, 637, 727, 812, 823, 887) }
            .ifEmpty { allPokemon.take(18) }
    }
    var parentAId by remember(quickPool) { mutableIntStateOf(quickPool.firstOrNull()?.id ?: 6) }
    var parentBId by remember(quickPool) { mutableIntStateOf(quickPool.getOrNull(1)?.id ?: 149) }
    var hasDestinyKnot by remember { mutableStateOf(true) }
    var hasEverstone by remember { mutableStateOf(true) }
    var powerItemStat by remember { mutableStateOf<String?>(null) }

    var huntMethod by remember { mutableStateOf(ShinyHuntMethod.MASUDA) }
    var charmActive by remember { mutableStateOf(true) }
    var huntTargetId by remember(quickPool) { mutableIntStateOf(quickPool.firstOrNull()?.id ?: 25) }

    val parentA = quickPool.firstOrNull { it.id == parentAId } ?: quickPool.firstOrNull()
    val parentB = quickPool.firstOrNull { it.id == parentBId } ?: quickPool.lastOrNull()
    val compatibility = remember(parentA, parentB) {
        if (parentA != null && parentB != null) BreedingAndShinyEngine.checkCompatibility(parentA, parentB) else null
    }
    val ivSummary = remember(hasDestinyKnot, hasEverstone, powerItemStat) {
        BreedingAndShinyEngine.ivInheritanceSummary(hasDestinyKnot, hasEverstone, powerItemStat)
    }

    @Composable
    fun BreedingPane(paneMod: Modifier) {
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("EGG GROUP COMPATIBILITY")
                        Text("Parent A", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickPool, key = { "pa_${it.id}" }) { p ->
                                FilterChip(
                                    selected = parentAId == p.id,
                                    onClick = { parentAId = p.id },
                                    label = { Text(p.displayName, maxLines = 1) },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        Text("Parent B", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickPool, key = { "pb_${it.id}" }) { p ->
                                FilterChip(
                                    selected = parentBId == p.id,
                                    onClick = { parentBId = p.id },
                                    label = { Text(p.displayName, maxLines = 1) },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        compatibility?.let { res ->
                            val badgeCol = if (res.compatible) TacticalEmerald else if (res.bridgeChain.isNotEmpty()) TacticalAmber else SensorCrimson
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, badgeCol),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        if (res.compatible) "COMPATIBLE" else if (res.bridgeChain.isNotEmpty()) "BRIDGE CHAIN FOUND" else "INCOMPATIBLE",
                                        fontFamily = SilkscreenFontFamily,
                                        fontSize = 11.sp,
                                        color = badgeCol
                                    )
                                    Text(res.note, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                                    if (res.hatchStepsApprox > 0) {
                                        Text("~${res.hatchStepsApprox} hatch steps", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("IV INHERITANCE PREVIEW")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Destiny Knot (5 IVs)", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                            Switch(checked = hasDestinyKnot, onCheckedChange = { hasDestinyKnot = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Everstone (Lock Nature)", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                            Switch(checked = hasEverstone, onCheckedChange = { hasEverstone = it })
                        }
                        val powerItemStats = remember { listOf(null, "HP", "Atk", "Def", "SpA", "SpD", "Spe") }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(powerItemStats, key = { it ?: "NONE" }) { st ->
                                FilterChip(
                                    selected = powerItemStat == st,
                                    onClick = { powerItemStat = st },
                                    label = { Text(st ?: "No Power") },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        Text(ivSummary, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = ScannerCyan)
                    }
                }
            }
        }
    }

    @Composable
    fun ShinyPane(paneMod: Modifier) {
        val targetSpec = quickPool.firstOrNull { it.id == huntTargetId } ?: quickPool.firstOrNull()
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("SHINY HUNT TRACKER")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickPool, key = { "sh_${it.id}" }) { p ->
                                FilterChip(
                                    selected = huntTargetId == p.id,
                                    onClick = { huntTargetId = p.id },
                                    label = { Text(p.displayName, maxLines = 1) },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ShinyHuntMethod.entries, key = { it.name }) { m ->
                                FilterChip(
                                    selected = huntMethod == m,
                                    onClick = { huntMethod = m },
                                    label = { Text(m.label, maxLines = 1) },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Shiny Charm Active (+2 rolls)", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                            Switch(checked = charmActive, onCheckedChange = { charmActive = it })
                        }
                        val previewOdds = remember(huntMethod, charmActive) {
                            BreedingAndShinyEngine.computeShinyOdds(huntMethod, charmActive, 0)
                        }
                        Text(
                            "Odds: 1/${previewOdds.denominator} · 50% @ ${previewOdds.rollsFor50Pct} · 90% @ ${previewOdds.rollsFor90Pct}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 11.sp,
                            color = TacticalAmber
                        )
                        Button(
                            onClick = { targetSpec?.let { onStartHunt(it, huntMethod, charmActive) } },
                            shape = RoundedCornerShape(3.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("start_shiny_hunt_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  START HUNT", fontFamily = SilkscreenFontFamily, fontSize = 11.sp)
                        }
                    }
                }
            }
            if (shinyHunts.isEmpty()) {
                item {
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No shiny hunts active yet. Pick a target above to save a persistent counter.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                }
            }
            items(shinyHunts, key = { it.id }) { h ->
                val odds = remember(h.method, h.charmActive, h.currentCount) {
                    BreedingAndShinyEngine.computeShinyOdds(h.method, h.charmActive, h.currentCount)
                }
                val isCaught = h.status == ShinyHuntStatus.CAUGHT
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface,
                    border = BorderStroke(1.dp, if (isCaught) TacticalEmerald else TacticalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PokemonArtwork(
                                url = artworkUrlFor(h.pokemonId, isCaught || shinyMode),
                                contentDescription = h.speciesName,
                                size = 44.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.speciesName, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                Text("${h.method.label} · 1/${odds.denominator}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                Text(
                                    "${h.currentCount} checks · ${"%.1f".format(odds.cumulativeChancePct)}% cum.",
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isCaught) TacticalEmerald else TacticalAmber
                                )
                            }
                            IconButton(onClick = { onDeleteHunt(h.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete hunt", tint = SlateMuted)
                            }
                        }
                        if (!isCaught) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onAdjustHuntCount(h, (h.currentCount - 1).coerceAtLeast(0)) },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Text("-1", fontFamily = IbmPlexMonoFontFamily) }
                                Button(
                                    onClick = { onAdjustHuntCount(h, h.currentCount + 1) },
                                    shape = RoundedCornerShape(3.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("shiny_plus_one_${h.id}")
                                ) { Text("+1 CHECK", fontFamily = SilkscreenFontFamily, fontSize = 11.sp) }
                                IconButton(
                                    onClick = { onAdjustHuntCount(h, 0) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.Refresh, contentDescription = "Reset counter", tint = SlateMuted) }
                                OutlinedButton(
                                    onClick = { onMarkHuntCaught(h) },
                                    shape = RoundedCornerShape(3.dp),
                                    border = BorderStroke(1.dp, TacticalEmerald),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Text("CAUGHT", fontFamily = SilkscreenFontFamily, fontSize = 9.sp, color = TacticalEmerald) }
                            }
                        } else {
                            Text("SHINY CAUGHT IN ${h.currentCount} CHECKS", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = TacticalEmerald)
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        if (maxWidth >= 760.dp) {
            Row(modifier = Modifier.fillMaxSize()) {
                BreedingPane(Modifier.weight(1f).fillMaxHeight())
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(TacticalBorder))
                ShinyPane(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            var subTab by remember { mutableIntStateOf(0) }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Breeding") }, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f).minimumInteractiveComponentSize())
                    FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Shiny Hunts") }, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f).minimumInteractiveComponentSize())
                }
                if (subTab == 0) BreedingPane(Modifier.weight(1f).fillMaxWidth())
                else ShinyPane(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

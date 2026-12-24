package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BattleEventTone
import com.example.domain.BattleReplayModel
import com.example.domain.MainlineMechanics
import com.example.domain.MetaGauntlet
import com.example.domain.MoveCategory
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.ui.CompareUnit
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.SelectableTypeChip
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SideABlue
import com.example.ui.theme.SideBRed
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun OneVsAllMetaSection(
    attacker: CompareUnit?,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onPickAttacker: (Int) -> Unit,
    onOpenInCalc: (CompareUnit, CompareUnit) -> Unit
) {
    var picking by remember { mutableStateOf(false) }
    var moveType by remember { mutableStateOf(PokeType.FIRE) }
    var moveCategory by remember { mutableStateOf(MoveCategory.SPECIAL) }
    var movePower by remember { mutableIntStateOf(100) }
    var filterOhkoOnly by remember { mutableStateOf(false) }

    val evaluations = remember(attacker, moveType, moveCategory, movePower, filterOhkoOnly) {
        if (attacker == null) emptyList()
        else MetaGauntlet.threats.map { threat ->
            val dmg = MainlineMechanics.calculateDamage(
                attackerLevel = attacker.level,
                attackerStats = attacker.stats,
                attackerTypes = attacker.types,
                defenderStats = threat.statsAt50,
                defenderTypes = threat.types,
                moveType = moveType,
                moveCategory = moveCategory,
                movePower = movePower,
                attackerItem = attacker.heldItem,
                defenderItem = threat.heldItem,
                attackerPokemonId = attacker.pokemonId,
                attackerTeraType = attacker.teraType,
                attackerAbility = attacker.ability,
                defenderAbility = threat.ability
            )
            val outspeeds = attacker.stats.spe > threat.statsAt50.spe
            Triple(threat, dmg, outspeeds)
        }
            .sortedByDescending { it.second.maxPercent }
            .filter { !filterOhkoOnly || it.second.ohkoChancePct > 0 }
    }

    val ohkoCount = evaluations.count { it.second.ohkoChancePct == 100 }
    val twoHitCount = evaluations.count { it.second.ohkoChancePct < 100 && it.second.twoHitKoChancePct >= 80 }
    val outspeedCount = evaluations.count { it.third }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("One vs All Meta Gauntlet (24 Threats)", accent = SensorCrimson)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { picking = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (attacker != null) {
                        PokemonArtwork(attacker.displayArtwork(shinyMode), attacker.name, 56.dp, accentColor = SideABlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(attacker.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Lv${attacker.level} · SPE ${attacker.stats.spe} · Tap to change", fontSize = 11.sp, color = SlateMuted)
                        }
                    } else {
                        Button(onClick = { picking = true }, colors = ButtonDefaults.buttonColors(containerColor = SideABlue), modifier = Modifier.fillMaxWidth()) {
                            Text("Pick Attacker Pokémon")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TacticalPillButton("Physical", moveCategory == MoveCategory.PHYSICAL, { moveCategory = MoveCategory.PHYSICAL }, Modifier.weight(1f), SensorCrimson)
                    TacticalPillButton("Special", moveCategory == MoveCategory.SPECIAL, { moveCategory = MoveCategory.SPECIAL }, Modifier.weight(1f), ScannerCyan)
                    TacticalPillButton(if (filterOhkoOnly) "OHKO Only" else "All 24", filterOhkoOnly, { filterOhkoOnly = !filterOhkoOnly }, Modifier.weight(1f), TacticalEmerald)
                }
                Slider(
                    value = movePower.toFloat(),
                    onValueChange = { movePower = (it.roundToInt() / 5) * 5 },
                    valueRange = 40f..160f,
                    colors = SliderDefaults.colors(thumbColor = ScannerCyan, activeTrackColor = ScannerCyan)
                )
                Text("Attack Power: $movePower BP (${moveType.displayName} ${moveCategory.label})", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(PokeType.entries, key = { it.name }) { t -> SelectableTypeChip(t, moveType == t, { moveType = t }, compact = true) }
                }
            }
        }

        if (attacker != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryChip("OHKO", "$ohkoCount/24", TacticalEmerald, Modifier.weight(1f))
                    SummaryChip("2HKO", "$twoHitCount/24", ScannerCyan, Modifier.weight(1f))
                    SummaryChip("Faster", "$outspeedCount/24", TacticalAmber, Modifier.weight(1f))
                }
            }

            items(evaluations, key = { it.first.pokemonId }) { (threat, dmg, faster) ->
                val badgeColor = when {
                    dmg.ohkoChancePct == 100 -> TacticalEmerald
                    dmg.ohkoChancePct > 0 -> TacticalAmber
                    dmg.twoHitKoChancePct >= 80 -> ScannerCyan
                    else -> SensorCrimson
                }
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface,
                    border = BorderStroke(1.dp, TacticalBorder),
                    modifier = Modifier.fillMaxWidth().clickable {
                        onOpenInCalc(
                            attacker,
                            CompareUnit(
                                pokemonId = threat.pokemonId, name = threat.name, types = threat.types,
                                baseStats = threat.baseStats, level = 50, nature = threat.nature,
                                ivs = threat.ivs, evs = threat.evs, heldItem = threat.heldItem,
                                teraType = threat.teraType, ability = threat.ability
                            )
                        )
                    }
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PokemonArtwork(threat.displayArtwork(shinyMode), threat.name, 46.dp, accentColor = threat.types.firstOrNull()?.color ?: ScannerCyan)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(threat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(threat.tierTag, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet)
                            }
                            Text(
                                "${threat.heldItem.displayName} · ${if (faster) "Outspeeds" else "Slower"} (${threat.statsAt50.spe})",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (faster) TacticalEmerald else SlateMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${dmg.minPercent.roundToInt()}–${dmg.maxPercent.roundToInt()}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = badgeColor)
                            Text(dmg.koSummary, fontSize = 9.5.sp, color = badgeColor, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        QuickDexPickerDialog(
            title = "Select Attacker for 1vAll",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { picking = false },
            onPick = { id -> onPickAttacker(id); picking = false }
        )
    }
}

@Composable
private fun SummaryChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(10.dp), color = color.copy(alpha = 0.12f), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = color)
        }
    }
}

@Composable
fun ReplayLibrarySection(
    replays: List<BattleReplayModel>,
    onDeleteReplay: (Long) -> Unit,
    onImportReplayJson: (String) -> Unit = {}
) {
    var activeReplay by remember { mutableStateOf<BattleReplayModel?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TacticalPillButton(
                    text = "Import Replay JSON",
                    selected = false,
                    onClick = { showImportDialog = true },
                    accentColor = ScannerCyan,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (replays.isEmpty()) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No Saved Replays Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Tap the bookmark icon during or after any Battle Arena match to archive and replay it turn by turn.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                }
            }
        } else {
            items(replays, key = { it.id }) { rep ->
                TacticalPanelCard(onClick = { activeReplay = rep }, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(5.dp), color = if (rep.format == "DOUBLES") TacticalViolet else ScannerCyan) {
                                    Text(if (rep.format == "DOUBLES") "2v2" else "1v1", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                }
                                Text(rep.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("Winner: ${rep.winnerLabel} · ${rep.turnCount} turns · ${rep.events.size} events", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp, color = SlateMuted)
                        }
                        TextButton(onClick = {
                            val json = com.example.domain.ReplayCodec.exportReplay(rep)
                            com.example.ui.components.copyPlainTextToClipboard(context, "Battle Replay", json)
                        }) {
                            Text("Copy JSON", fontSize = 10.5.sp, color = ScannerCyan)
                        }
                        IconButton(onClick = { onDeleteReplay(rep.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete replay", tint = SensorCrimson, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = TacticalSurface,
            title = { Text("Import Replay JSON") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Paste exported dextactics-replay-v1 JSON...") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (importText.isNotBlank()) {
                        onImportReplayJson(importText)
                        importText = ""
                        showImportDialog = false
                    }
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (activeReplay != null) {
        val rep = activeReplay!!
        var currentTurn by remember(rep.id) { mutableIntStateOf(1) }
        var isPlaying by remember(rep.id) { mutableStateOf(false) }
        val maxTurn = remember(rep) { rep.events.maxOfOrNull { it.turn } ?: 1 }

        LaunchedEffect(isPlaying, currentTurn, maxTurn) {
            if (isPlaying) {
                if (currentTurn < maxTurn) {
                    delay(1400)
                    currentTurn++
                } else {
                    isPlaying = false
                }
            }
        }

        val visibleEvents = remember(rep, currentTurn) {
            rep.events.filter { it.turn <= currentTurn }
        }

        AlertDialog(
            onDismissRequest = { isPlaying = false; activeReplay = null },
            containerColor = TacticalSurface,
            title = { Text("${rep.title} · Turn $currentTurn/$maxTurn") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (currentTurn > 1) currentTurn-- }) { Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous turn") }
                        Button(
                            onClick = { isPlaying = !isPlaying },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isPlaying) TacticalAmber else ScannerCyan)
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlaying) "Pause" else "Auto Play")
                        }
                        IconButton(onClick = { if (currentTurn < maxTurn) currentTurn++ }) { Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next turn") }
                    }
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(visibleEvents, key = { "${it.id}_${it.turn}" }) { ev ->
                            val c = when (ev.tone) {
                                BattleEventTone.SIDE_A -> SideABlue
                                BattleEventTone.SIDE_B -> SideBRed
                                BattleEventTone.SUPER -> TacticalEmerald
                                BattleEventTone.KO -> SensorCrimson
                                BattleEventTone.ABILITY -> ScannerCyan
                                BattleEventTone.TERA, BattleEventTone.ITEM -> TacticalViolet
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("T${ev.turn}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted, fontWeight = FontWeight.Bold)
                                Text(ev.text, style = MaterialTheme.typography.bodySmall, color = c)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { isPlaying = false; activeReplay = null }) { Text("Close") } }
        )
    }
}

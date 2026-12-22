package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BattlePuzzle
import com.example.domain.BattlePuzzles
import com.example.domain.BattleReplayModel
import com.example.domain.DraftPoolBuilder
import com.example.domain.LocalStatsCalculator
import com.example.domain.PokemonSummary
import com.example.domain.TeamWithMembers
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalViolet
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtrasSection(
    allPokemon: List<PokemonSummary>,
    teams: List<TeamWithMembers>,
    replays: List<BattleReplayModel>,
    shinyMode: Boolean,
    darkTheme: Boolean,
    largeText: Boolean,
    colorBlindTypes: Boolean,
    onToggleDarkTheme: () -> Unit,
    onToggleLargeText: () -> Unit,
    onToggleColorBlindTypes: () -> Unit,
    onPlayPuzzle: (BattlePuzzle) -> Unit,
    onAddDraftToBattle: (Int) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit
) {
    val context = LocalContext.current
    val puzzles = remember { BattlePuzzles.all() }
    var draftSeed by remember { mutableLongStateOf(42L) }
    val draftPool = remember(allPokemon, draftSeed) {
        DraftPoolBuilder.buildDraftPool(allPokemon, poolSize = 12, seed = draftSeed)
    }
    val stats = remember(teams, replays) { LocalStatsCalculator.compute(teams, replays) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) onImportBackupJson(text)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Accessibility & Display
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("Display & Accessibility", accent = ScannerCyan)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TacticalPillButton(
                        text = if (darkTheme) "Dark Theme ON" else "Dark Theme",
                        selected = darkTheme,
                        onClick = onToggleDarkTheme,
                        accentColor = TacticalViolet,
                        modifier = Modifier.testTag("toggle_dark_theme")
                    )
                    TacticalPillButton(
                        text = if (largeText) "Larger Text ON" else "Larger Text",
                        selected = largeText,
                        onClick = onToggleLargeText,
                        accentColor = ScannerCyan,
                        modifier = Modifier.testTag("toggle_large_text")
                    )
                    TacticalPillButton(
                        text = if (colorBlindTypes) "CB Symbols ON" else "CB Type Symbols",
                        selected = colorBlindTypes,
                        onClick = onToggleColorBlindTypes,
                        accentColor = TacticalEmerald,
                        modifier = Modifier.testTag("toggle_cb_types")
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Adds unique shape glyphs to every type badge for color-blind clarity, scales fonts 1.18×, and switches between daylight and dark themes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }

        // 2. Full Backup & Restore (SAF, zero broad storage permissions)
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("Full Backup & Restore", accent = TacticalEmerald)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Exports all saved teams (EVs, IVs, moves, folders, tags, W-L) and battle replays to a JSON file using Android's system document picker. Restoring safely appends without wiping existing data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("dextactics-backup.json") },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("backup_export_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = "Export backup")
                        Spacer(Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("backup_import_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = "Restore backup")
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // 3. Battle Puzzles (Win in N Turns)
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("Battle Puzzles (Win in N Turns)", accent = SensorCrimson)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    puzzles.forEach { puzzle ->
                        var showHint by remember(puzzle.id) { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TacticalBorder),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${puzzle.title} · ${puzzle.maxTurns}T", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(puzzle.difficulty, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                }
                                Text(puzzle.objective, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                if (showHint) {
                                    Text("Hint: ${puzzle.hint}", style = MaterialTheme.typography.bodySmall, color = ScannerCyan)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { onPlayPuzzle(puzzle) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("puzzle_play_${puzzle.id}")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Play", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { showHint = !showHint },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (showHint) "Hide Hint" else "Hint", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Draft Mode Pool Builder
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Draft Mode Pool (Seed $draftSeed)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TacticalViolet)
                    OutlinedButton(onClick = { draftSeed = Random.nextLong(100L, 9999L) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                        Icon(Icons.Rounded.Casino, contentDescription = "Roll new draft pool")
                        Spacer(Modifier.width(4.dp))
                        Text("Roll", fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (draftPool.isEmpty()) {
                    Text("Open the Pokédex once to populate the index for Draft Mode.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        draftPool.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TacticalBorder),
                                color = MaterialTheme.colorScheme.surface,
                                onClick = { onAddDraftToBattle(p.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).width(76.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PokemonArtwork(if (shinyMode) p.shinyArtworkUrl else p.artworkUrl, p.displayName, 44.dp)
                                    Text(p.displayName, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Tap any drafted Pokémon to configure and send it directly into the Battle Arena.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }
        }

        // 5. Local Statistics
        item {
            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                SectionEyebrow("Local Statistics", accent = TacticalAmber)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Teams: ${stats.totalTeams}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Replays: ${stats.totalReplays}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Record: ${stats.totalWinsRecorded}W-${stats.totalLossesRecorded}L", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = TacticalEmerald, fontWeight = FontWeight.Bold)
                }
                if (stats.totalReplays > 0) {
                    Text("Avg turns per replay: ${"%.1f".format(stats.avgTurnsPerReplay)}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
                if (stats.topPokemon.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Most Used Pokémon", style = MaterialTheme.typography.labelSmall, color = ScannerCyan, fontWeight = FontWeight.Bold)
                    stats.topPokemon.forEach { st ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(st.label, style = MaterialTheme.typography.bodySmall)
                            Text(st.secondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                        }
                    }
                }
                if (stats.topMoves.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Top Moves", style = MaterialTheme.typography.labelSmall, color = TacticalViolet, fontWeight = FontWeight.Bold)
                    stats.topMoves.forEach { st ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(st.label, style = MaterialTheme.typography.bodySmall)
                            Text(st.secondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                        }
                    }
                }
            }
        }
    }
}

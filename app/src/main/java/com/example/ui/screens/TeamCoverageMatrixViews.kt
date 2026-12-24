package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AutoFixCandidate
import com.example.domain.TeamCoverageExtensions
import com.example.domain.TeamCoverageMatrix
import com.example.domain.TeamWithMembers
import com.example.ui.components.LcdWell
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDexColors
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamCoverageMatrixCard(
    team: TeamWithMembers,
    matrix: TeamCoverageMatrix,
    autoFixCandidates: List<AutoFixCandidate>,
    onAddAutoFix: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDexColors.current
    val gradeColor = Color(matrix.synergyGrade.colorHex)
    val sharp = RoundedCornerShape(3.dp)

    TacticalPanelCard(
        modifier = modifier.fillMaxWidth().testTag("team_coverage_matrix_card"),
        borderColor = gradeColor.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionEyebrow("18x${team.members.size} Coverage Matrix", accent = gradeColor)
                Spacer(Modifier.height(4.dp))
                Text(
                    matrix.scoreNotes.take(2).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = sharp,
                color = gradeColor.copy(alpha = 0.16f),
                border = BorderStroke(2.dp, gradeColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        matrix.synergyGrade.letter,
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = gradeColor
                    )
                    Text(
                        "${matrix.synergyScore}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        LcdWell(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
            val hScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScroll),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Header row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "ATK",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkMuted,
                        modifier = Modifier.width(38.dp)
                    )
                    team.members.forEach { m ->
                        Text(
                            m.displayLabel.take(4).uppercase(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.width(34.dp)
                        )
                    }
                    Text(
                        "SE",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ScannerCyan,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(26.dp)
                    )
                    Text(
                        "NET",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(28.dp)
                    )
                }
                HorizontalDivider(color = TacticalBorder)

                matrix.rows.forEach { row ->
                    val netFg = when {
                        row.netBalance <= -2 -> palette.crimson
                        row.netBalance == -1 -> palette.amber
                        row.netBalance >= 2 -> palette.emerald
                        row.netBalance == 1 -> palette.cyan
                        else -> palette.inkMuted
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(row.defendingType.color.copy(alpha = 0.85f))
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                row.defendingType.shortName.take(3).uppercase(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        row.memberMultipliers.forEach { mult ->
                            val (label, bg, fg) = when {
                                mult == 0.0 -> Triple("0", palette.violet.copy(alpha = 0.18f), palette.violet)
                                mult <= 0.25 -> Triple("¼", palette.emeraldContainer, palette.emerald)
                                mult <= 0.5 -> Triple("½", palette.cyanContainer, palette.cyan)
                                mult >= 4.0 -> Triple("4×", palette.crimsonContainer, palette.crimson)
                                mult >= 2.0 -> Triple("2×", palette.amberContainer, palette.amber)
                                else -> Triple("·", palette.panel, palette.inkMuted.copy(alpha = 0.6f))
                            }
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = if (mult != 1.0) FontWeight.Bold else FontWeight.Normal,
                                    color = fg,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (row.offensiveSeCount == 0) palette.crimsonContainer else palette.panel),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${row.offensiveSeCount}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (row.offensiveSeCount == 0) palette.crimson else ScannerCyan
                            )
                        }
                        Text(
                            if (row.netBalance > 0) "+${row.netBalance}" else "${row.netBalance}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = netFg,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(28.dp)
                        )
                    }
                }
            }
        }

        if (autoFixCandidates.isNotEmpty() && team.members.size < 6) {
            Spacer(Modifier.height(10.dp))
            Text(
                "AUTO-FIX PICKS",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalEmerald
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                autoFixCandidates.forEach { candidate ->
                    Surface(
                        shape = sharp,
                        color = TacticalPanel,
                        border = BorderStroke(1.5.dp, TacticalEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(sharp)
                            .clickable { onAddAutoFix(candidate.pokemon.id) }
                            .testTag("team_autofix_${candidate.pokemon.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PokemonArtwork(
                                url = candidate.pokemon.artworkUrl,
                                contentDescription = candidate.pokemon.displayName,
                                size = 28.dp,
                                accentColor = candidate.pokemon.types.firstOrNull()?.color ?: TacticalEmerald
                            )
                            Column {
                                Text(
                                    candidate.pokemon.displayName,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.inkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    candidate.reason,
                                    fontSize = 9.sp,
                                    color = TacticalEmerald,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Add ${candidate.pokemon.displayName}",
                                tint = TacticalEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShowdownImportPreviewDialog(
    onDismiss: () -> Unit,
    onConfirmImport: (paste: String, squadName: String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var pasteInput by remember { mutableStateOf("") }
    val report = remember(pasteInput) {
        if (pasteInput.isBlank()) null else TeamCoverageExtensions.validateAndParseShowdown(pasteInput)
    }
    val sharp = RoundedCornerShape(3.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        shape = sharp,
        title = {
            Text(
                "IMPORT SHOWDOWN PASTE",
                fontFamily = SilkscreenFontFamily,
                fontSize = 13.sp,
                color = ScannerCyan
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Squad Name") },
                    singleLine = true,
                    shape = sharp,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pasteInput,
                    onValueChange = { pasteInput = it },
                    label = { Text("Paste Pokémon Showdown team text") },
                    minLines = 5,
                    maxLines = 8,
                    shape = sharp,
                    modifier = Modifier.fillMaxWidth().testTag("showdown_import_input")
                )

                if (report != null) {
                    val statusColor = when {
                        report.hasErrors -> SensorCrimson
                        report.issues.isNotEmpty() -> TacticalAmber
                        else -> TacticalEmerald
                    }
                    Surface(
                        shape = sharp,
                        color = statusColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, statusColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "${report.sets.size} SET(S) PARSED · ${report.issues.size} NOTE(S)",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                            report.issues.take(5).forEach { issue ->
                                Text(
                                    "L${issue.lineNumber}: ${issue.message}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    color = if (issue.isError) SensorCrimson else TacticalAmber
                                )
                            }
                            report.sets.take(6).forEach { set ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, TacticalBorder, sharp)
                                        .background(TacticalPanel)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        set.speciesName + (if (set.heldItemName.isNotBlank()) " @ ${set.heldItemName}" else ""),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${set.moveNames.size}M · ${set.evs.total}EV",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = ScannerCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmImport(pasteInput, nameInput.ifBlank { "Imported Squad" })
                    onDismiss()
                },
                enabled = report != null && !report.hasErrors && report.sets.isNotEmpty(),
                shape = sharp,
                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                modifier = Modifier.testTag("showdown_import_confirm")
            ) {
                Text("IMPORT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = SlateMuted)
            }
        }
    )
}

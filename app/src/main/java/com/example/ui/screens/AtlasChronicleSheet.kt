package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.ChronicleEventKind
import com.example.domain.FactionStateModel
import com.example.domain.WorldChronicleEntry
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

/**
 * Offline World Chronicle Timeline + Campaign Factions Manager dialog.
 */
@Composable
fun AtlasChronicleDialog(
    worldName: String,
    worldDay: Int,
    entries: List<WorldChronicleEntry>,
    factions: List<FactionStateModel>,
    onAddNote: (title: String, detail: String, kind: ChronicleEventKind) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onCycleFactionRelation: (FactionStateModel) -> Unit,
    onSeedDefaultFactions: () -> Unit,
    onResetGroupNames: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var draftTitle by remember { mutableStateOf("") }
    var draftDetail by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(2.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TacticalPanel)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (tab == 0) Icons.Rounded.HistoryEdu else Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = TacticalAmber
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (tab == 0) "JOURNAL" else "GROUPS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = IceWhite,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            "$worldName · Day $worldDay",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScannerCyan,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("chronicle_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close journal", tint = IceWhite)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Timeline (${entries.size})", fontFamily = FontFamily.Monospace) },
                        modifier = Modifier.testTag("chronicle_tab_timeline")
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Groups (${factions.size})", fontFamily = FontFamily.Monospace) },
                        modifier = Modifier.testTag("chronicle_tab_factions")
                    )
                }

                if (tab == 0) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                        OutlinedTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            label = { Text("Entry Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("chronicle_title_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draftDetail,
                                onValueChange = { draftDetail = it },
                                label = { Text("Notes (optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (draftTitle.isNotBlank()) {
                                        onAddNote(draftTitle.trim(), draftDetail.trim(), ChronicleEventKind.DISCOVERY)
                                        draftTitle = ""
                                        draftDetail = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.testTag("chronicle_add_btn")
                            ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add entry")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entries.isEmpty()) {
                            item {
                                Text(
                                    "No entries yet. Beat gyms, clear caves, or note discoveries along the road.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            items(entries, key = { it.id }) { e ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(TacticalPanel)
                                        .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "DAY ${e.worldDay} · ${e.kind.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TacticalAmber,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(e.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = IceWhite)
                                        if (e.detail.isNotBlank()) {
                                            Text(e.detail, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteEntry(e.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (factions.isEmpty()) {
                            item {
                                Button(
                                    onClick = onSeedDefaultFactions,
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                                    modifier = Modifier.fillMaxWidth().testTag("seed_factions_btn")
                                ) {
                                    Text("Create 4 Local Groups", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            items(factions, key = { it.id }) { fac ->
                                val relColor = when (fac.relation) {
                                    "ALLIED" -> TacticalEmerald
                                    "RIVAL" -> SensorCrimson
                                    else -> TacticalAmber
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(TacticalPanel)
                                        .border(1.dp, Color(fac.colorArgb).copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp, 36.dp)
                                            .background(Color(fac.colorArgb))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fac.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                                        Text("${fac.ethos} · ${fac.capitalName}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                        Text("Strength ${fac.strength}/100", style = MaterialTheme.typography.labelSmall, color = ScannerCyan, fontFamily = FontFamily.Monospace)
                                    }
                                    Button(
                                        onClick = { onCycleFactionRelation(fac) },
                                        colors = ButtonDefaults.buttonColors(containerColor = relColor, contentColor = DarkInk),
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text(fac.relation, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (onResetGroupNames != null) {
                                item {
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = onResetGroupNames,
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("reset_group_names_btn")
                                    ) {
                                        Text("Reset Group Names", fontWeight = FontWeight.SemiBold)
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

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BattleSideId
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.toDisplayTitle
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalHpBar
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TypeBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet

@Composable
fun TeamsListScreen(
    teams: List<TeamWithMembers>,
    onCreateTeam: (String, String) -> Unit,
    onOpenTeam: (Long) -> Unit,
    onDeleteTeam: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = SensorCrimson,
                contentColor = Color.White,
                modifier = Modifier.testTag("teams_create_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_team))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Surface(color = TacticalSurface, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text("Squads", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Saved on-device · Ready for Battle Arena",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalEmerald
                    )
                }
            }
            HorizontalDivider(color = TacticalBorder)

            if (teams.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_daylight_empty_squad_1797872534930),
                            contentDescription = stringResource(R.string.cd_empty_squad),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(196.dp).clip(RoundedCornerShape(20.dp))
                        )
                        Text(stringResource(R.string.empty_teams_title), style = MaterialTheme.typography.headlineSmall)
                        Text(
                            stringResource(R.string.empty_teams_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("teams_empty_create_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Create First Squad")
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(teams, key = { it.id }) { team ->
                        TeamSummaryCard(team, onClick = { onOpenTeam(team.id) }, onDelete = { onDeleteTeam(team.id) })
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TeamFormDialog(
            title = "New Squad",
            initialName = "",
            initialNotes = "",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, notes -> onCreateTeam(name, notes); showCreateDialog = false }
        )
    }
}

@Composable
private fun TeamSummaryCard(
    team: TeamWithMembers,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val avgLevel = if (team.members.isNotEmpty()) team.members.map { it.level }.average().toInt() else 0
    TacticalPanelCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("team_card_${team.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(team.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${team.members.size}/6 Pokémon" + if (avgLevel > 0) " · Avg Lv $avgLevel" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = ScannerCyan
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_team), tint = SlateMuted)
            }
        }
        if (team.notes.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(team.notes, style = MaterialTheme.typography.bodySmall, color = SlateMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(6) { idx ->
                val member = team.members.getOrNull(idx)
                Box(
                    modifier = Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(10.dp)).background(TacticalPanel),
                    contentAlignment = Alignment.Center
                ) {
                    if (member != null) {
                        PokemonArtwork(
                            url = member.artworkUrl,
                            contentDescription = member.displayLabel,
                            size = 48.dp,
                            accentColor = member.types.firstOrNull()?.color ?: ScannerCyan
                        )
                    } else {
                        Text("—", fontFamily = JetBrainsMonoFontFamily, color = SlateMuted.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamDetailScreen(
    team: TeamWithMembers,
    allPokemon: List<PokemonSummary>,
    onBack: () -> Unit,
    onRenameTeam: (String, String) -> Unit,
    onHealTeam: () -> Unit,
    onAddPokemonById: (Int) -> Unit,
    onEditMember: (Long) -> Unit,
    onAdjustHp: (TeamMemberModel, Int) -> Unit,
    onRemoveMember: (TeamMemberModel) -> Unit,
    onLoadTeamToArena: (BattleSideId) -> Unit,
    onLoadTeamToSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddPokemonSheet by remember { mutableStateOf(false) }
    val coverage = remember(team.members) { MainlineMechanics.analyzeTeamDefense(team.members) }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("team_detail_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(team.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${team.members.size}/6 Members", style = MaterialTheme.typography.labelSmall, color = ScannerCyan)
                }
                IconButton(onClick = onHealTeam, modifier = Modifier.testTag("team_heal_all")) {
                    Icon(Icons.Rounded.Healing, contentDescription = "Heal entire squad", tint = TacticalEmerald)
                }
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit squad name", tint = SlateMuted)
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (team.members.isNotEmpty()) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onLoadTeamToArena(BattleSideId.SIDE_A) },
                            colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Blue Side", maxLines = 1)
                        }
                        Button(
                            onClick = { onLoadTeamToArena(BattleSideId.SIDE_B) },
                            colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Red Side", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onLoadTeamToSpeed,
                            border = BorderStroke(1.dp, TacticalAmber),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Speed", color = TacticalAmber, maxLines = 1)
                        }
                    }
                }
            }

            if (team.members.size < 6) {
                item {
                    OutlinedButton(
                        onClick = { showAddPokemonSheet = true },
                        border = BorderStroke(1.dp, ScannerCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("team_add_member_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ScannerCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Pokémon (${team.members.size}/6)", color = ScannerCyan)
                    }
                }
            }

            items(team.members, key = { it.id }) { member ->
                TeamMemberCard(
                    member = member,
                    onEdit = { onEditMember(member.id) },
                    onAdjustHp = { delta -> onAdjustHp(member, delta) },
                    onRemove = { onRemoveMember(member) }
                )
            }

            if (team.members.isNotEmpty()) {
                item {
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        SectionEyebrow("Defensive Coverage Scan", accent = TacticalEmerald)
                        Spacer(Modifier.height(10.dp))
                        val severeWeaknesses = PokeType.entries.filter { (coverage.weakCounts[it] ?: 0) >= 2 }
                        val strongResists = PokeType.entries.filter {
                            ((coverage.resistCounts[it] ?: 0) + (coverage.immuneCounts[it] ?: 0)) >= 2
                        }

                        Text("SHARED WEAKNESSES (2+)", style = MaterialTheme.typography.labelSmall, color = SensorCrimson)
                        Spacer(Modifier.height(6.dp))
                        if (severeWeaknesses.isEmpty()) {
                            Text("Balanced coverage — no shared blind spots.", style = MaterialTheme.typography.bodySmall, color = TacticalEmerald)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                severeWeaknesses.forEach { t ->
                                    val cnt = coverage.weakCounts[t] ?: 0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TacticalPanel).padding(end = 6.dp)
                                    ) {
                                        TypeBadge(t, compact = true)
                                        Text("×$cnt", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (cnt >= 3) SensorCrimson else TacticalAmber)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("KEY RESISTANCES / IMMUNITIES (2+)", style = MaterialTheme.typography.labelSmall, color = TacticalEmerald)
                        Spacer(Modifier.height(6.dp))
                        if (strongResists.isEmpty()) {
                            Text("Add varied typings to build defensive pivots.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                strongResists.forEach { t ->
                                    val cnt = (coverage.resistCounts[t] ?: 0) + (coverage.immuneCounts[t] ?: 0)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TacticalPanel).padding(end = 6.dp)
                                    ) {
                                        TypeBadge(t, compact = true)
                                        Text("×$cnt", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        TeamFormDialog("Edit Squad", team.name, team.notes, "Save", { showRenameDialog = false }) { name, notes ->
            onRenameTeam(name, notes)
            showRenameDialog = false
        }
    }

    if (showAddPokemonSheet) {
        QuickPokemonPickerDialog("Add Pokémon to ${team.name}", allPokemon, { showAddPokemonSheet = false }) { id ->
            onAddPokemonById(id)
            showAddPokemonSheet = false
        }
    }
}

@Composable
private fun TeamMemberCard(
    member: TeamMemberModel,
    onEdit: () -> Unit,
    onAdjustHp: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val stats = member.calculatedStats
    val accent = member.types.firstOrNull()?.color ?: ScannerCyan

    TacticalPanelCard(borderColor = accent.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PokemonArtwork(url = member.artworkUrl, contentDescription = member.displayLabel, size = 68.dp, accentColor = accent)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(member.displayLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Lv ${member.level}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ScannerCyan)
                }
                Text("${member.nature.displayName} · ${member.ability}", style = MaterialTheme.typography.bodySmall, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    member.types.forEach { TypeBadge(it, compact = true) }
                    if (member.teraType != null) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(TacticalViolet.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("TERA ${member.teraType.shortName}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet)
                        }
                    }
                }
                if (member.heldItemEnum != HeldItem.NONE) {
                    Text("Item: ${member.heldItemEnum.displayName}", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                }
            }
            Column {
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Edit build", tint = ScannerCyan) }
                IconButton(onClick = onRemove) { Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = SlateMuted) }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HP", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text("${member.clampedCurrentHp} / ${stats.hp}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
        }
        Spacer(Modifier.height(4.dp))
        TacticalHpBar(member.clampedCurrentHp, stats.hp, height = 10.dp)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HpAdjustChip("-10", SensorCrimson) { onAdjustHp(-10) }
            HpAdjustChip("-1", SensorCrimson) { onAdjustHp(-1) }
            HpAdjustChip("+1", TacticalEmerald) { onAdjustHp(1) }
            HpAdjustChip("MAX", ScannerCyan) { onAdjustHp(stats.hp) }
        }

        if (member.moveApiNames.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                member.moveApiNames.take(4).forEach { mv ->
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(TacticalPanel).padding(horizontal = 6.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(mv.toDisplayTitle(), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HpAdjustChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = color)
    }
}

@Composable
fun TeamFormDialog(
    title: String,
    initialName: String,
    initialNotes: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var notes by remember { mutableStateOf(initialNotes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Squad Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("team_name_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.ifBlank { "Untitled Squad" }, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                modifier = Modifier.testTag("team_form_confirm")
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SlateMuted) } }
    )
}

@Composable
fun QuickPokemonPickerDialog(
    title: String,
    allPokemon: List<PokemonSummary>,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allPokemon, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allPokemon.take(40)
        else allPokemon.filter {
            it.displayName.lowercase().contains(q) ||
                it.id.toString() == q.removePrefix("#") ||
                it.formattedId.contains(q)
        }.take(40)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 1,025 Pokémon...", color = SlateMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ScannerCyan,
                        unfocusedBorderColor = TacticalBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TacticalPanel,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(p.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PokemonArtwork(p.artworkUrl, p.displayName, 40.dp)
                                Text(p.formattedId, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                                Text(p.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = SlateMuted) } }
    )
}

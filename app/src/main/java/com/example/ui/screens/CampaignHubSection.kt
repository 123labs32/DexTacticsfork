package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ExpeditionLogCategory
import com.example.domain.ExpeditionLogCodec
import com.example.domain.ExpeditionLogEntry
import com.example.domain.PcBoxEntry
import com.example.domain.PokemonSummary
import com.example.domain.TeamWithMembers
import com.example.domain.TrainerProfile
import com.example.domain.artworkUrlFor
import com.example.ui.components.FieldSheet
import com.example.ui.components.HardwareBadge
import com.example.ui.components.LcdWell
import com.example.ui.components.LedgerRow
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

private enum class CampaignSubTab(val label: String) {
    PC_BOX("PC Box"),
    TRAINER("Trainer & Bag"),
    LOG("Expedition Log")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignHubSection(
    allPokemon: List<PokemonSummary>,
    teams: List<TeamWithMembers>,
    pcBoxEntries: List<PcBoxEntry>,
    trainerProfile: TrainerProfile,
    expeditionLog: List<ExpeditionLogEntry>,
    shinyMode: Boolean,
    onAddPcBoxEntry: (PcBoxEntry) -> Unit,
    onDeletePcBoxEntry: (Long) -> Unit,
    onCopyPcBoxToTeam: (PcBoxEntry, Long) -> Unit,
    onUpdateTrainerName: (String) -> Unit,
    onAdjustPokeDollars: (Int) -> Unit,
    onToggleBadge: (String) -> Unit,
    onAdjustBagItem: (String, Int) -> Unit,
    onAddExpeditionLog: (ExpeditionLogEntry) -> Unit,
    onDeleteExpeditionLog: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableStateOf(CampaignSubTab.PC_BOX) }
    var selectedBox by remember { mutableStateOf("Box 1") }
    var showAddCatchSheet by remember { mutableStateOf(false) }
    var showAddLogSheet by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Compact hardware sub-switch bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TacticalSurface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CampaignSubTab.entries.forEach { tab ->
                val sel = subTab == tab
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (sel) ScannerCyan else TacticalPanel,
                    border = BorderStroke(1.dp, if (sel) ScannerCyan else TacticalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { subTab = tab }
                        .testTag("campaign_sub_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) DarkInk else IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        when (subTab) {
            CampaignSubTab.PC_BOX -> {
                val filtered = remember(pcBoxEntries, selectedBox) {
                    pcBoxEntries.filter { it.boxName == selectedBox }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Box 1", "Box 2", "Box 3", "Box 4").forEach { box ->
                                    val sel = selectedBox == box
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (sel) SensorCrimson else TacticalSurface,
                                        border = BorderStroke(1.dp, if (sel) SensorCrimson else TacticalBorder),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { selectedBox = box }
                                    ) {
                                        Text(
                                            box,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (sel) DarkInk else IceWhite,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { showAddCatchSheet = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Log Catch", tint = SensorCrimson)
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            LcdWell(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "$selectedBox is empty",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Log a tabletop catch here or send a capture straight from the Capture Calculator.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { showAddCatchSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Store Pokemon")
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            TacticalPanelCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PokemonArtwork(
                                        url = artworkUrlFor(entry.pokemonId, entry.isShiny),
                                        contentDescription = entry.displayTitle,
                                        size = 52.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(entry.displayTitle, style = MaterialTheme.typography.titleSmall, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            HardwareBadge("Lv.${entry.level}", ScannerCyan, numeric = true)
                                        }
                                        Text(
                                            buildString {
                                                append(entry.ballName)
                                                if (entry.caughtLocation.isNotBlank()) append(" · ${entry.caughtLocation}")
                                                append(" · Loyalty ${entry.loyalty}%")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted,
                                            maxLines = 2
                                        )
                                    }
                                    if (teams.isNotEmpty()) {
                                        IconButton(onClick = { onCopyPcBoxToTeam(entry, teams.first().id) }) {
                                            Icon(Icons.Rounded.Send, contentDescription = "Copy to first team", tint = TacticalEmerald)
                                        }
                                    }
                                    IconButton(onClick = { onDeletePcBoxEntry(entry.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Release", tint = SlateMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CampaignSubTab.TRAINER -> {
                var nameDraft by remember(trainerProfile.name) { mutableStateOf(trainerProfile.name) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LcdWell(modifier = Modifier.fillMaxWidth()) {
                            Text("Trainer Card", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    singleLine = true,
                                    label = { Text("Trainer Name") },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onUpdateTrainerName(nameDraft) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Save")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("PokeDollars", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    Text(
                                        "₽ ${trainerProfile.pokeDollars}",
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = TacticalAmber
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(-500 to "-500", 500 to "+500", 1000 to "+1k").forEach { (delta, lbl) ->
                                        OutlinedButton(
                                            onClick = { onAdjustPokeDollars(delta) },
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(lbl, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 8-slot Badge Case
                    item {
                        val earnedCount = trainerProfile.earnedBadgeIds.size
                        SectionEyebrow("Badge Case ($earnedCount / ${TrainerProfile.defaultBadges.size})", accent = TacticalAmber)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TrainerProfile.defaultBadges.forEach { (id, info) ->
                                val (title, type) = info
                                val earned = id in trainerProfile.earnedBadgeIds
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (earned) type.color.copy(alpha = 0.2f) else TacticalPanel,
                                    border = BorderStroke(if (earned) 1.5.dp else 1.dp, if (earned) type.color else TacticalBorder),
                                    modifier = Modifier
                                        .width(104.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleBadge(id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (earned) type.color else TacticalBorder)
                                                .border(1.5.dp, if (earned) IceWhite else TacticalBorder, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.MilitaryTech,
                                                contentDescription = title,
                                                tint = if (earned) DarkInk else SlateMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            title.replace(" Badge", ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (earned) IceWhite else SlateMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bag inventory ledger
                    item {
                        SectionEyebrow("Field Bag", accent = TacticalEmerald)
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TacticalSurface,
                            border = BorderStroke(1.dp, TacticalBorder)
                        ) {
                            Column {
                                TrainerProfile.catalog.forEachIndexed { idx, (id, meta) ->
                                    val (itemName, cat) = meta
                                    val qty = trainerProfile.bagItems[id] ?: 0
                                    LedgerRow(
                                        title = itemName,
                                        subtitle = cat,
                                        showDivider = idx != TrainerProfile.catalog.lastIndex,
                                        trailing = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                IconButton(onClick = { onAdjustBagItem(id, -1) }) {
                                                    Text("−", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = IceWhite)
                                                }
                                                Text(
                                                    "$qty",
                                                    fontFamily = IbmPlexMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (qty > 0) TacticalEmerald else SlateMuted,
                                                    modifier = Modifier.width(28.dp)
                                                )
                                                IconButton(onClick = { onAdjustBagItem(id, 1) }) {
                                                    Text("+", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = ScannerCyan)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CampaignSubTab.LOG -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddLogSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Log Entry")
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = ExpeditionLogCodec.toMarkdown(trainerProfile.name, expeditionLog)
                                    clipboard.setText(AnnotatedString(md))
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy MD")
                            }
                        }
                    }
                    if (expeditionLog.isEmpty()) {
                        item {
                            LcdWell(modifier = Modifier.fillMaxWidth()) {
                                Text("No expedition entries yet", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                Spacer(Modifier.height(4.dp))
                                Text("Record discoveries, captures, battles, or session notes. Export anytime as Markdown.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            }
                        }
                    } else {
                        items(expeditionLog, key = { it.id }) { entry ->
                            TacticalPanelCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            HardwareBadge("Day ${entry.dayNumber}", TacticalAmber, numeric = true)
                                            HardwareBadge(entry.category.label, ScannerCyan)
                                            Text(entry.seasonName, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                        }
                                        Text(entry.title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                        if (entry.body.isNotBlank()) {
                                            Text(entry.body, style = MaterialTheme.typography.bodySmall, color = SlateLight)
                                        }
                                        if (entry.regionName.isNotBlank()) {
                                            Text(
                                                "${entry.regionName}${if (entry.tileX >= 0) " (${entry.tileX}, ${entry.tileY})" else ""}",
                                                fontFamily = IbmPlexMonoFontFamily,
                                                fontSize = 10.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteExpeditionLog(entry.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete log", tint = SlateMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCatchSheet) {
        var search by remember { mutableStateOf("") }
        var pickedId by remember { mutableIntStateOf(allPokemon.firstOrNull()?.id ?: 25) }
        var nickname by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var level by remember { mutableIntStateOf(18) }
        val picked = allPokemon.firstOrNull { it.id == pickedId }
        FieldSheet(
            title = "Log Pokemon to $selectedBox",
            subtitle = "Campaign storage & location note",
            onDismiss = { showAddCatchSheet = false },
            accent = TacticalEmerald
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search species...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val hits = remember(allPokemon, search) {
                val q = search.trim().lowercase()
                if (q.isEmpty()) allPokemon.take(6) else allPokemon.filter { it.displayName.lowercase().contains(q) }.take(6)
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                hits.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (p.id == pickedId) ScannerCyan else TacticalPanel,
                        border = BorderStroke(1.dp, if (p.id == pickedId) ScannerCyan else TacticalBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { pickedId = p.id }
                    ) {
                        Text(p.displayName, style = MaterialTheme.typography.labelSmall, color = if (p.id == pickedId) DarkInk else IceWhite, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Caught zone / route") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Level: $level", fontFamily = IbmPlexMonoFontFamily, color = IceWhite)
                OutlinedButton(onClick = { if (level > 1) level-- }) { Text("−") }
                OutlinedButton(onClick = { if (level < 100) level++ }) { Text("+") }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    onAddPcBoxEntry(
                        PcBoxEntry(
                            pokemonId = pickedId,
                            speciesName = picked?.displayName ?: "Pokemon #$pickedId",
                            nickname = nickname,
                            level = level,
                            isShiny = shinyMode,
                            caughtLocation = location,
                            boxName = selectedBox
                        )
                    )
                    showAddCatchSheet = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Store in $selectedBox")
            }
        }
    }

    if (showAddLogSheet) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var region by remember { mutableStateOf("") }
        var dayNum by remember { mutableIntStateOf((expeditionLog.maxOfOrNull { it.dayNumber } ?: 0) + 1) }
        var category by remember { mutableStateOf(ExpeditionLogCategory.DISCOVERY) }
        FieldSheet(
            title = "New Expedition Entry",
            subtitle = "Day $dayNum campaign note",
            onDismiss = { showAddLogSheet = false },
            accent = TacticalAmber
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpeditionLogCategory.entries.forEach { c ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (c == category) ScannerCyan else TacticalPanel,
                        border = BorderStroke(1.dp, if (c == category) ScannerCyan else TacticalBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { category = c }
                    ) {
                        Text(c.label, style = MaterialTheme.typography.labelSmall, color = if (c == category) DarkInk else IceWhite, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Region / Zone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAddExpeditionLog(
                            ExpeditionLogEntry(
                                title = title,
                                body = body,
                                regionName = region,
                                dayNumber = dayNum,
                                category = category
                            )
                        )
                        showAddLogSheet = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Entry")
            }
        }
    }
}

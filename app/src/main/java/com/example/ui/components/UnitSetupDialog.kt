package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleUnit
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MoveCategory
import com.example.domain.MoveEffectsCatalog
import com.example.domain.MoveSupportLevel
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonDetail
import com.example.domain.PokemonGender
import com.example.domain.PokemonMoveEntry
import com.example.domain.StatKind
import com.example.domain.StatsBlock
import com.example.domain.TeamWithMembers
import com.example.domain.toDisplayTitle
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

data class ConfiguredUnitSpec(
    val detail: PokemonDetail,
    val nickname: String,
    val level: Int,
    val nature: Nature,
    val ability: String,
    val heldItem: HeldItem,
    val teraType: PokeType?,
    val ivs: StatsBlock,
    val evs: StatsBlock,
    val moveApiNames: List<String>,
    val gender: PokemonGender,
    val isShiny: Boolean,
    val currentHp: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitSetupDialog(
    title: String,
    detail: PokemonDetail,
    initialUnit: BattleUnit? = null,
    teams: List<TeamWithMembers>,
    isSwitchingForm: Boolean = false,
    onSwitchForm: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onQuickAdd: (PokemonDetail) -> Unit,
    onConfirm: (ConfiguredUnitSpec) -> Unit,
    onSaveToTeam: (ConfiguredUnitSpec, Long?) -> Unit
) {
    val defaultMoves = remember(detail.id, initialUnit) {
        if (initialUnit != null && initialUnit.moves.isNotEmpty()) {
            initialUnit.moves.map { it.apiName }.take(4)
        } else {
            val levelUps = detail.moves.filter { it.method == "Level Up" }.map { it.apiName }
            val curated = detail.moves.filter { MoveEffectsCatalog.curatedSpec(it.apiName) != null }.map { it.apiName }
            (curated.take(2) + levelUps.takeLast(4)).distinct().take(4)
                .ifEmpty { detail.moves.take(4).map { it.apiName } }
        }
    }

    var nickname by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.name?.takeIf { it != detail.displayName }.orEmpty()) }
    var level by remember(detail.id, initialUnit) { mutableIntStateOf(initialUnit?.level ?: 50) }
    var nature by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.nature ?: Nature.HARDY) }
    var ability by remember(detail.id, initialUnit) {
        mutableStateOf(
            initialUnit?.ability?.takeIf { a -> detail.abilities.any { it.name.equals(a, true) } }
                ?: detail.abilities.firstOrNull()?.name
                ?: "Standard"
        )
    }
    var heldItem by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.heldItem ?: HeldItem.NONE) }
    var teraType by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.teraType ?: detail.types.firstOrNull()) }
    var ivs by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.ivs ?: StatsBlock.MAX_IVS) }
    var evs by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.evs ?: StatsBlock.ZERO_EVS) }
    var gender by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.gender ?: PokemonGender.UNKNOWN) }
    var isShiny by remember(detail.id, initialUnit) { mutableStateOf(initialUnit?.isShiny ?: false) }

    val selectedMoves = remember(detail.id, initialUnit) {
        mutableStateListOf<String>().apply { addAll(defaultMoves) }
    }

    val computedStats = remember(detail.baseStats, ivs, evs, level, nature, detail.id) {
        MainlineMechanics.calculateStats(detail.baseStats, ivs, evs, level, nature, detail.id)
    }
    var hpRatio by remember(detail.id, initialUnit) {
        mutableStateOf(
            if (initialUnit != null && initialUnit.maxHp > 0) (initialUnit.currentHp.toFloat() / initialUnit.maxHp).coerceIn(0f, 1f)
            else 1f
        )
    }
    val currentHp = (computedStats.hp * hpRatio).toInt().coerceIn(0, computedStats.hp)

    var showMovePickerSlot by remember { mutableStateOf<Int?>(null) }
    var showNatureMenu by remember { mutableStateOf(false) }
    var showItemMenu by remember { mutableStateOf(false) }
    var showTeraMenu by remember { mutableStateOf(false) }
    var showSaveTeamDialog by remember { mutableStateOf(false) }
    var showEvEditor by remember { mutableStateOf(false) }

    fun buildSpec(): ConfiguredUnitSpec = ConfiguredUnitSpec(
        detail = detail,
        nickname = nickname.trim(),
        level = level.coerceIn(1, 100),
        nature = nature,
        ability = ability,
        heldItem = heldItem,
        teraType = teraType,
        ivs = ivs,
        evs = evs,
        moveApiNames = selectedMoves.filter { it.isNotBlank() }.distinct().take(4),
        gender = gender,
        isShiny = isShiny,
        currentHp = currentHp.coerceAtLeast(1)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TacticalSurface,
            border = BorderStroke(1.dp, TacticalBorder),
            modifier = Modifier.fillMaxWidth(0.96f).padding(vertical = 18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        PokemonArtwork(detail.displayArtwork(isShiny), detail.displayName, 50.dp, accentColor = ScannerCyan)
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                detail.types.forEach { TypeBadge(it, compact = true) }
                                if (isSwitchingForm) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                    IconButton(onClick = { isShiny = !isShiny }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Toggle shiny", tint = if (isShiny) TacticalAmber else SlateMuted)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close setup")
                    }
                }
                HorizontalDivider(color = TacticalBorder)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Alternate forms (Mega / Regional / Varieties)
                    if (detail.varieties.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionEyebrow("Form / Variety", accent = TacticalViolet)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(detail.varieties, key = { it.id }) { v ->
                                    TacticalPillButton(
                                        text = v.label,
                                        selected = v.id == detail.id,
                                        onClick = { if (v.id != detail.id) onSwitchForm(v.id) },
                                        accentColor = TacticalViolet
                                    )
                                }
                            }
                        }
                    }

                    // Nickname + Gender + Level
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it.take(18) },
                        label = { Text("Nickname (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Level $level", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(50, 100).forEach { lv ->
                                TacticalPillButton("Lv $lv", level == lv, { level = lv }, accentColor = ScannerCyan)
                            }
                        }
                    }
                    Slider(
                        value = level.toFloat(),
                        onValueChange = { level = it.toInt().coerceIn(1, 100) },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(thumbColor = ScannerCyan, activeTrackColor = ScannerCyan)
                    )

                    // Gender & Current HP
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Gender:", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        PokemonGender.entries.forEach { g ->
                            TacticalPillButton(
                                text = if (g == PokemonGender.UNKNOWN) "—" else g.symbol,
                                selected = gender == g,
                                onClick = { gender = g },
                                accentColor = if (g == PokemonGender.FEMALE) Color(0xFFDB2777) else ScannerCyan
                            )
                        }
                    }
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Starting HP", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text("$currentHp / ${computedStats.hp}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = hpRatio,
                            onValueChange = { hpRatio = it },
                            valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(thumbColor = TacticalEmerald, activeTrackColor = TacticalEmerald)
                        )
                    }

                    // Ability (Legal species/form choices only)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionEyebrow("Ability (Legal Choices)", accent = ScannerCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            detail.abilities.forEach { ab ->
                                val tag = if (ab.isHidden) "${ab.name} (HA)" else ab.name
                                TacticalPillButton(tag, ability.equals(ab.name, true), { ability = ab.name }, accentColor = ScannerCyan)
                            }
                        }
                    }

                    // Nature / Item / Tera dropdown row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { showNatureMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("NATURE", fontSize = 9.sp, color = SlateMuted)
                                    Text(nature.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            DropdownMenu(expanded = showNatureMenu, onDismissRequest = { showNatureMenu = false }) {
                                Nature.entries.forEach { n ->
                                    DropdownMenuItem(text = { Text("${n.displayName} (${n.summaryLabel})") }, onClick = { nature = n; showNatureMenu = false })
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { showItemMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("ITEM", fontSize = 9.sp, color = SlateMuted)
                                    Text(heldItem.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            DropdownMenu(expanded = showItemMenu, onDismissRequest = { showItemMenu = false }) {
                                HeldItem.entries.forEach { item ->
                                    DropdownMenuItem(text = { Text("${item.displayName} (${item.badgeTag})") }, onClick = { heldItem = item; showItemMenu = false })
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { showTeraMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("TERA", fontSize = 9.sp, color = SlateMuted)
                                    Text(teraType?.displayName ?: "None", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = teraType?.color ?: SlateMuted, maxLines = 1)
                                }
                            }
                            DropdownMenu(expanded = showTeraMenu, onDismissRequest = { showTeraMenu = false }) {
                                PokeType.entries.forEach { t ->
                                    DropdownMenuItem(text = { Text(t.displayName) }, onClick = { teraType = t; showTeraMenu = false })
                                }
                            }
                        }
                    }

                    // Four Moves (Legal only, with coverage badges)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionEyebrow("Moveset (${selectedMoves.size}/4)", accent = SensorCrimson)
                        for (slot in 0 until 4) {
                            val mvName = selectedMoves.getOrNull(slot)
                            val spec = mvName?.let { MoveEffectsCatalog.curatedSpec(it) }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showMovePickerSlot = slot }
                                    .testTag("unit_setup_move_slot_$slot")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            mvName?.toDisplayTitle() ?: "Tap to choose Move ${slot + 1}",
                                            fontWeight = if (mvName != null) FontWeight.Bold else FontWeight.Normal,
                                            color = if (mvName != null) MaterialTheme.colorScheme.onSurface else SlateMuted,
                                            fontSize = 13.sp
                                        )
                                        if (spec != null && spec.supportNote.isNotBlank()) {
                                            Text(spec.supportNote, fontSize = 10.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (mvName != null) {
                                        val isCurated = spec != null
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = (if (isCurated) TacticalEmerald else TacticalAmber).copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                if (isCurated) "Full" else "API",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurated) TacticalEmerald else TacticalAmber,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable IVs & EVs with live totals
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SectionEyebrow("IVs & EVs (${evs.total}/508)", accent = TacticalAmber)
                        TacticalPillButton(if (showEvEditor) "Hide Sliders" else "Edit EVs/IVs", showEvEditor, { showEvEditor = !showEvEditor }, accentColor = TacticalAmber)
                    }
                    if (showEvEditor) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { TacticalPillButton("Reset 0", false, { evs = StatsBlock.ZERO_EVS }, accentColor = SlateMuted) }
                            item { TacticalPillButton("252 Atk/Spe", false, { evs = StatsBlock(hp = 4, atk = 252, spe = 252) }, accentColor = SensorCrimson) }
                            item { TacticalPillButton("252 SpA/Spe", false, { evs = StatsBlock(hp = 4, spa = 252, spe = 252) }, accentColor = TacticalViolet) }
                            item { TacticalPillButton("252 HP/Def", false, { evs = StatsBlock(hp = 252, def = 252, spd = 4) }, accentColor = TacticalEmerald) }
                            item { TacticalPillButton("All 31 IV", ivs == StatsBlock.MAX_IVS, { ivs = StatsBlock.MAX_IVS }, accentColor = ScannerCyan) }
                            item { TacticalPillButton("0 Atk IV", ivs.atk == 0, { ivs = ivs.copy(atk = 0) }, accentColor = TacticalAmber) }
                            item { TacticalPillButton("0 Spe IV", ivs.spe == 0, { ivs = ivs.copy(spe = 0) }, accentColor = TacticalAmber) }
                        }
                        StatKind.entries.forEach { stat ->
                            val curEv = evs.get(stat)
                            val curIv = ivs.get(stat)
                            val finalVal = computedStats.get(stat)
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${stat.shortLabel}: $finalVal", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("IV $curIv · EV $curEv", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted)
                                }
                                Slider(
                                    value = curEv.toFloat(),
                                    onValueChange = { raw ->
                                        val snapped = (raw.toInt() / 4) * 4
                                        val otherSum = evs.total - curEv
                                        val clamped = snapped.coerceIn(0, (508 - otherSum).coerceIn(0, 252))
                                        evs = evs.with(stat, clamped)
                                    },
                                    valueRange = 0f..252f,
                                    colors = SliderDefaults.colors(thumbColor = TacticalAmber, activeTrackColor = TacticalAmber)
                                )
                            }
                        }
                    }

                    // Final stat preview chip bar
                    Surface(shape = RoundedCornerShape(10.dp), color = ObsidianBg, border = BorderStroke(1.dp, TacticalBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            StatKind.entries.forEach { k ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(k.shortLabel, fontSize = 9.sp, color = SlateMuted)
                                    Text(computedStats.get(k).toString(), fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = TacticalBorder)

                // Footer Actions
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onQuickAdd(detail) },
                            modifier = Modifier.weight(1f).testTag("unit_setup_quick_add_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = TacticalAmber)
                            Spacer(Modifier.width(4.dp))
                            Text("Quick Add", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showSaveTeamDialog = true },
                            modifier = Modifier.weight(1f).testTag("unit_setup_save_team_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = ScannerCyan)
                            Spacer(Modifier.width(4.dp))
                            Text("Save to Team", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = { onConfirm(buildSpec()) },
                        colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unit_setup_confirm_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (initialUnit == null) "Add Configured Pokémon" else "Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showMovePickerSlot != null) {
        val slotIdx = showMovePickerSlot!!
        LegalMovePickerDialog(
            moves = detail.moves,
            selected = selectedMoves.toSet(),
            onDismiss = { showMovePickerSlot = null },
            onPick = { mv ->
                if (slotIdx < selectedMoves.size) selectedMoves[slotIdx] = mv.apiName
                else selectedMoves.add(mv.apiName)
                showMovePickerSlot = null
            }
        )
    }

    if (showSaveTeamDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTeamDialog = false },
            containerColor = TacticalSurface,
            title = { Text("Save to Team") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ScannerCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ScannerCyan),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onSaveToTeam(buildSpec(), null)
                            showSaveTeamDialog = false
                        }
                    ) {
                        Text("+ Create New Team", fontWeight = FontWeight.Bold, color = ScannerCyan, modifier = Modifier.padding(12.dp))
                    }
                    teams.forEach { t ->
                        val full = t.members.size >= 6
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !full) {
                                onSaveToTeam(buildSpec(), t.id)
                                showSaveTeamDialog = false
                            }
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t.name, fontWeight = FontWeight.Bold, color = if (full) SlateMuted else MaterialTheme.colorScheme.onSurface)
                                Text("${t.members.size}/6", fontFamily = JetBrainsMonoFontFamily, color = SlateMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSaveTeamDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LegalMovePickerDialog(
    moves: List<PokemonMoveEntry>,
    selected: Set<String>,
    onDismiss: () -> Unit,
    onPick: (PokemonMoveEntry) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf("All") }
    val methods = remember(moves) { listOf("All") + moves.map { it.method }.distinct() }
    val filtered = remember(moves, query, methodFilter) {
        val q = query.trim().lowercase()
        moves.filter { mv ->
            val okMethod = methodFilter == "All" || mv.method == methodFilter
            val okQuery = q.isEmpty() || mv.displayName.lowercase().contains(q)
            okMethod && okQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text("Pick Legal Move (${filtered.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search legal moves...", color = SlateMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(methods) { m ->
                        TacticalPillButton(m, methodFilter == m, { methodFilter = m }, accentColor = ScannerCyan)
                    }
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { "${it.apiName}_${it.method}_${it.levelLearnedAt}" }) { mv ->
                        val spec = MoveEffectsCatalog.curatedSpec(mv.apiName)
                        val isAlreadyPicked = mv.apiName in selected
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isAlreadyPicked) ScannerCyan.copy(alpha = 0.1f) else ObsidianBg,
                            border = BorderStroke(1.dp, if (isAlreadyPicked) ScannerCyan else TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onPick(mv) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mv.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        if (mv.method == "Level Up" && mv.levelLearnedAt > 0) "Lv ${mv.levelLearnedAt}" else mv.method,
                                        fontSize = 10.sp, color = SlateMuted
                                    )
                                }
                                val badgeColor = when {
                                    spec?.supportLevel == MoveSupportLevel.FULL -> TacticalEmerald
                                    spec != null -> TacticalAmber
                                    else -> SlateMuted
                                }
                                Text(
                                    when {
                                        spec?.supportLevel == MoveSupportLevel.FULL -> "FULL"
                                        spec != null -> "PARTIAL"
                                        else -> "API"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.StatKind
import com.example.domain.StatsBlock
import com.example.domain.TeamAnalyzer
import com.example.domain.TeamMemberModel
import com.example.domain.toDisplayTitle
import com.example.ui.DetailLoadState
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.SelectableTypeChip
import com.example.ui.components.StatBarRow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.components.TypeBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatAtkColor
import com.example.ui.theme.StatDefColor
import com.example.ui.theme.StatHpColor
import com.example.ui.theme.StatSpaColor
import com.example.ui.theme.StatSpdColor
import com.example.ui.theme.StatSpeColor
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamMemberEditorScreen(
    member: TeamMemberModel,
    detailState: DetailLoadState,
    onBack: () -> Unit,
    onSave: (TeamMemberModel) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var nickname by remember(member.id) { mutableStateOf(member.nickname) }
    var level by remember(member.id) { mutableIntStateOf(member.level) }
    var nature by remember(member.id) { mutableStateOf(member.nature) }
    var ability by remember(member.id) { mutableStateOf(member.ability) }
    var heldItem by remember(member.id) { mutableStateOf(member.heldItemEnum) }
    var teraType by remember(member.id) { mutableStateOf<PokeType?>(member.teraType) }
    var ivs by remember(member.id) { mutableStateOf(member.ivs) }
    var evs by remember(member.id) { mutableStateOf(member.evs) }
    var moves by remember(member.id) {
        mutableStateOf(List(4) { idx -> member.moveApiNames.getOrNull(idx) ?: "" })
    }

    var showNatureMenu by remember { mutableStateOf(false) }
    var showItemMenu by remember { mutableStateOf(false) }
    var editingMoveSlot by remember { mutableStateOf<Int?>(null) }

    val availableMoves = remember(detailState) {
        (detailState as? DetailLoadState.Success)?.detail?.moves.orEmpty()
    }
    val calcStats = remember(member.baseStats, ivs, evs, level, nature, member.pokemonId) {
        MainlineMechanics.calculateStats(member.baseStats, ivs, evs, level, nature, member.pokemonId)
    }

    fun buildUpdated(): TeamMemberModel = member.copy(
        nickname = nickname.trim(),
        level = level.coerceIn(1, 100),
        nature = nature,
        ability = ability.trim().ifBlank { member.ability },
        heldItem = heldItem.id,
        teraType = teraType,
        ivs = ivs,
        evs = evs,
        moveApiNames = moves.filter { it.isNotBlank() },
        currentHp = member.currentHp.coerceIn(0, calcStats.hp)
    )

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Text("Edit ${member.speciesName}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(
                    onClick = { onSave(buildUpdated()) },
                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PokemonArtwork(member.artworkUrl, member.speciesName, 76.dp, accentColor = member.types.firstOrNull()?.color ?: ScannerCyan)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(member.speciesName, style = MaterialTheme.typography.headlineSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { member.types.forEach { TypeBadge(it, compact = true) } }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    val legalAbilities = remember(detailState) {
                        (detailState as? DetailLoadState.Success)?.detail?.abilities?.map { it.name }.orEmpty()
                    }
                    if (legalAbilities.isNotEmpty()) {
                        Text("LEGAL ABILITIES", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            legalAbilities.forEach { ab ->
                                TacticalPillButton(ab, ability.equals(ab, ignoreCase = true), { ability = ab }, accentColor = ScannerCyan)
                            }
                        }
                    } else {
                        OutlinedTextField(value = ability, onValueChange = { ability = it }, label = { Text("Ability") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Held Item & Tera Type
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Held Item & Tera Type", accent = TacticalViolet)
                    Spacer(Modifier.height(10.dp))
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(TacticalPanel)
                                .clickable { showItemMenu = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(heldItem.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(heldItem.shortEffect, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            }
                            Text(heldItem.badgeTag, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TacticalViolet, fontWeight = FontWeight.Bold)
                        }
                        DropdownMenu(expanded = showItemMenu, onDismissRequest = { showItemMenu = false }) {
                            HeldItem.entries.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.displayName} (${item.badgeTag})") },
                                    onClick = { heldItem = item; showItemMenu = false }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("TERA TYPE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PokeType.entries, key = { it.name }) { t ->
                            SelectableTypeChip(t, teraType == t, { teraType = if (teraType == t) null else t }, compact = true)
                        }
                    }
                }
            }

            // Level & Nature
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Level & Nature")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LV $level", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = ScannerCyan, modifier = Modifier.width(54.dp))
                        listOf(1, 50, 100).forEach { p -> TacticalPillButton("Lv $p", level == p, { level = p }, modifier = Modifier.weight(1f)) }
                    }
                    Slider(value = level.toFloat(), onValueChange = { level = it.toInt().coerceIn(1, 100) }, valueRange = 1f..100f, colors = SliderDefaults.colors(thumbColor = SensorCrimson, activeTrackColor = SensorCrimson))
                    Box {
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(TacticalPanel).clickable { showNatureMenu = true }.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("NATURE", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                            Text("${nature.displayName} (${nature.summaryLabel})", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.5.sp, color = TacticalAmber)
                        }
                        DropdownMenu(expanded = showNatureMenu, onDismissRequest = { showNatureMenu = false }) {
                            Nature.entries.forEach { n ->
                                DropdownMenuItem(text = { Text("${n.displayName} (${n.summaryLabel})", fontFamily = JetBrainsMonoFontFamily) }, onClick = { nature = n; showNatureMenu = false })
                            }
                        }
                    }
                }
            }

            // Moves
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Move Loadout (4 Slots)")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        moves.forEachIndexed { idx, moveApi ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier.fillMaxWidth().clickable { editingMoveSlot = idx }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("SLOT ${idx + 1}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    Text(if (moveApi.isBlank()) "Tap to pick move" else moveApi.toDisplayTitle(), style = MaterialTheme.typography.titleSmall, color = if (moveApi.isBlank()) SlateMuted else ScannerCyan)
                                }
                            }
                        }
                    }
                }
            }

            // Stats & EVs
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Stats & EVs (${evs.total}/510)")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatBarRow("HP", member.baseStats.hp, calcStats.hp, StatHpColor, maxForBar = 255f)
                        StatBarRow("ATK", member.baseStats.atk, calcStats.atk, StatAtkColor)
                        StatBarRow("DEF", member.baseStats.def, calcStats.def, StatDefColor)
                        StatBarRow("SPA", member.baseStats.spa, calcStats.spa, StatSpaColor)
                        StatBarRow("SPD", member.baseStats.spd, calcStats.spd, StatSpdColor)
                        StatBarRow("SPE", member.baseStats.spe, calcStats.spe, StatSpeColor)
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TacticalPillButton("0 EV", evs.total == 0, { evs = StatsBlock.ZERO_EVS })
                        TacticalPillButton("Phys", evs.atk == 252 && evs.spe == 252, { evs = StatsBlock(4, 252, 0, 0, 0, 252) })
                        TacticalPillButton("Spec", evs.spa == 252 && evs.spe == 252, { evs = StatsBlock(4, 0, 0, 252, 0, 252) })
                        TacticalPillButton("Tank", evs.hp == 252 && evs.def == 128, { evs = StatsBlock(252, 0, 128, 0, 128, 0) })
                        TacticalPillButton("Max IV", ivs == StatsBlock.MAX_IVS, { ivs = StatsBlock.MAX_IVS }, accentColor = TacticalAmber)
                    }
                    Spacer(Modifier.height(8.dp))
                    StatKind.entries.forEach { stat ->
                        val ivVal = ivs.get(stat)
                        val evVal = evs.get(stat)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stat.fullLabel, style = MaterialTheme.typography.labelMedium)
                            Text("IV $ivVal · EV $evVal", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = ScannerCyan)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Slider(value = ivVal.toFloat(), onValueChange = { ivs = ivs.with(stat, it.toInt()) }, valueRange = 0f..31f, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = TacticalAmber, activeTrackColor = TacticalAmber))
                            Slider(
                                value = evVal.toFloat(),
                                onValueChange = { raw ->
                                    val others = evs.total - evVal
                                    evs = evs.with(stat, raw.toInt().coerceIn(0, (510 - others).coerceIn(0, 252)))
                                },
                                valueRange = 0f..252f,
                                modifier = Modifier.weight(1.2f),
                                colors = SliderDefaults.colors(thumbColor = ScannerCyan, activeTrackColor = ScannerCyan)
                            )
                        }
                    }
                }
            }

            // Live Competitive Benchmarks (Survives / Outspeeds)
            item {
                val benchOutGarchomp = remember(calcStats.spe, level) {
                    val gSpe = if (level >= 100) 333 else 169
                    TeamAnalyzer.evaluateOutspeedBenchmark(calcStats.spe, gSpe, "Jolly Garchomp")
                }
                val benchOutFlutter = remember(calcStats.spe, level) {
                    val fSpe = if (level >= 100) 405 else 205
                    TeamAnalyzer.evaluateOutspeedBenchmark(calcStats.spe, fSpe, "Timid Flutter Mane")
                }
                val benchSurvEq = remember(calcStats.hp, calcStats.def, member.types, level) {
                    val atk = if (level >= 100) 359 else 182
                    TeamAnalyzer.evaluateSurvivalBenchmark(
                        defenderHp = calcStats.hp,
                        defenderDef = calcStats.def,
                        defenderTypes = member.types,
                        attackerLevel = level,
                        attackerStat = atk,
                        movePower = 100,
                        moveType = PokeType.GROUND,
                        moveCategory = MoveCategory.PHYSICAL,
                        label = "Garchomp EQ"
                    )
                }
                val benchSurvMb = remember(calcStats.hp, calcStats.spd, member.types, level) {
                    val spa = if (level >= 100) 369 else 187
                    TeamAnalyzer.evaluateSurvivalBenchmark(
                        defenderHp = calcStats.hp,
                        defenderDef = calcStats.spd,
                        defenderTypes = member.types,
                        attackerLevel = level,
                        attackerStat = spa,
                        movePower = 95,
                        moveType = PokeType.FAIRY,
                        moveCategory = MoveCategory.SPECIAL,
                        label = "Flutter Moonblast"
                    )
                }
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Live Benchmarks (Lv $level)", accent = TacticalViolet)
                    Spacer(Modifier.height(8.dp))
                    listOf(benchOutGarchomp, benchOutFlutter, benchSurvEq, benchSurvMb).forEach { b ->
                        Text(
                            (if (b.passes) "✓ " else "✗ ") + b.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (b.passes) com.example.ui.theme.TacticalEmerald else SensorCrimson,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    if (editingMoveSlot != null) {
        val slot = editingMoveSlot!!
        var query by remember { mutableStateOf("") }
        val filtered = remember(availableMoves, query) {
            availableMoves.filter { query.isBlank() || it.displayName.contains(query, ignoreCase = true) }.take(60)
        }
        AlertDialog(
            onDismissRequest = { editingMoveSlot = null },
            containerColor = TacticalSurface,
            title = { Text("Select Move (Slot ${slot + 1})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("Search moves...", color = SlateMuted) }, leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { "${it.apiName}_${it.method}" }) { mv ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TacticalPanel,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    moves = moves.toMutableList().also { it[slot] = mv.apiName }
                                    editingMoveSlot = null
                                }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(mv.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(if (mv.levelLearnedAt > 0) "Lv ${mv.levelLearnedAt}" else mv.method, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (query.isNotBlank()) {
                    TextButton(onClick = {
                        moves = moves.toMutableList().also { it[slot] = query.trim().lowercase().replace(' ', '-') }
                        editingMoveSlot = null
                    }) { Text("Use \"$query\"", color = ScannerCyan) }
                }
            },
            dismissButton = { TextButton(onClick = { editingMoveSlot = null }) { Text("Cancel", color = SlateMuted) } }
        )
    }
}

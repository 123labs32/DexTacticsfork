package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BattleAction
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleEventTone
import com.example.domain.BattleFormat
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.TeamWithMembers
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalHpBar
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.components.TypeBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SideABlue
import com.example.ui.theme.SideABlueSoft
import com.example.ui.theme.SideBRed
import com.example.ui.theme.SideBRedSoft
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun BattleScreen(
    arenaState: BattleArenaState,
    loadingNote: String?,
    shinyMode: Boolean,
    teams: List<TeamWithMembers>,
    allPokemon: List<PokemonSummary>,
    onToggleShiny: () -> Unit,
    onSetFormat: (BattleFormat) -> Unit,
    onAddUnitByDexId: (BattleSideId, Int) -> Unit,
    onLoadTeam: (BattleSideId, TeamWithMembers) -> Unit,
    onRemoveUnit: (BattleSideId, Int) -> Unit,
    onUpdateUnitItem: (BattleSideId, Int, HeldItem) -> Unit,
    onUpdateUnitTera: (BattleSideId, Int, PokeType?) -> Unit,
    onStartBattle: () -> Unit,
    onExitToSetup: () -> Unit,
    onSelectAction: (BattleSlotId, BattleAction) -> Unit,
    onSetSelectingSlot: (BattleSlotId) -> Unit,
    onExecuteTurn: () -> Unit,
    onUndoTurn: () -> Unit,
    onSaveReplay: () -> Unit,
    onForcedSwitch: (BattleSlotId, Int) -> Unit,
    onSetWeather: (Weather) -> Unit,
    onSetTerrain: (Terrain) -> Unit,
    onToggleTrickRoom: () -> Unit,
    onToggleHazard: (BattleSideId, String) -> Unit,
    onTogglePreview: () -> Unit,
    onInflictStatus: (BattleSlotId, MajorStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!arenaState.isBattleActive) {
        ArenaSetupLobby(
            arenaState = arenaState,
            loadingNote = loadingNote,
            shinyMode = shinyMode,
            teams = teams,
            allPokemon = allPokemon,
            onToggleShiny = onToggleShiny,
            onSetFormat = onSetFormat,
            onAddUnitByDexId = onAddUnitByDexId,
            onLoadTeam = onLoadTeam,
            onRemoveUnit = onRemoveUnit,
            onUpdateUnitItem = onUpdateUnitItem,
            onUpdateUnitTera = onUpdateUnitTera,
            onStartBattle = onStartBattle,
            modifier = modifier
        )
    } else {
        LiveBattleArena(
            state = arenaState,
            shinyMode = shinyMode,
            onToggleShiny = onToggleShiny,
            onExitToSetup = onExitToSetup,
            onSelectAction = onSelectAction,
            onSetSelectingSlot = onSetSelectingSlot,
            onExecuteTurn = onExecuteTurn,
            onUndoTurn = onUndoTurn,
            onSaveReplay = onSaveReplay,
            onForcedSwitch = onForcedSwitch,
            onSetWeather = onSetWeather,
            onSetTerrain = onSetTerrain,
            onToggleTrickRoom = onToggleTrickRoom,
            onToggleHazard = onToggleHazard,
            onTogglePreview = onTogglePreview,
            onInflictStatus = onInflictStatus,
            onRematch = onStartBattle,
            modifier = modifier
        )
    }
}

@Composable
private fun ArenaSetupLobby(
    arenaState: BattleArenaState,
    loadingNote: String?,
    shinyMode: Boolean,
    teams: List<TeamWithMembers>,
    allPokemon: List<PokemonSummary>,
    onToggleShiny: () -> Unit,
    onSetFormat: (BattleFormat) -> Unit,
    onAddUnitByDexId: (BattleSideId, Int) -> Unit,
    onLoadTeam: (BattleSideId, TeamWithMembers) -> Unit,
    onRemoveUnit: (BattleSideId, Int) -> Unit,
    onUpdateUnitItem: (BattleSideId, Int, HeldItem) -> Unit,
    onUpdateUnitTera: (BattleSideId, Int, PokeType?) -> Unit,
    onStartBattle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickingForSide by remember { mutableStateOf<BattleSideId?>(null) }
    var loadingTeamForSide by remember { mutableStateOf<BattleSideId?>(null) }
    val minReq = arenaState.format.activeSlots
    val canStart = arenaState.sideA.roster.size >= minReq && arenaState.sideB.roster.size >= minReq

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battle Arena", style = MaterialTheme.typography.headlineLarge)
                    Text("Control both sides · Hazards, abilities & undo", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
                IconButton(onClick = onToggleShiny) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Shiny toggle", tint = if (shinyMode) TacticalAmber else SlateMuted)
                }
            }
        }
        if (loadingNote != null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = SensorCrimson)
            Text(loadingNote, fontSize = 11.sp, color = SlateMuted, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Format Toggle: 1v1 Singles vs 2v2 Doubles
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BattleFormat.entries.forEach { fmt ->
                            TacticalPillButton(
                                text = fmt.label,
                                selected = arenaState.format == fmt,
                                onClick = { onSetFormat(fmt) },
                                accentColor = if (fmt == BattleFormat.DOUBLES) TacticalViolet else ScannerCyan,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (arenaState.format == BattleFormat.DOUBLES) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "2v2 Doubles puts 2 Pokémon active per side with spread-move (0.75×) & target picking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TacticalViolet
                        )
                    }
                }
            }

            // Blue Side Setup
            item {
                LobbySideCard(
                    side = arenaState.sideA,
                    shinyMode = shinyMode,
                    accent = SideABlue,
                    softBg = SideABlueSoft,
                    onAddPokemon = { pickingForSide = BattleSideId.SIDE_A },
                    onLoadTeam = { loadingTeamForSide = BattleSideId.SIDE_A },
                    onRemove = { idx -> onRemoveUnit(BattleSideId.SIDE_A, idx) },
                    onUpdateItem = { idx, item -> onUpdateUnitItem(BattleSideId.SIDE_A, idx, item) },
                    onUpdateTera = { idx, tera -> onUpdateUnitTera(BattleSideId.SIDE_A, idx, tera) }
                )
            }

            // Red Side Setup
            item {
                LobbySideCard(
                    side = arenaState.sideB,
                    shinyMode = shinyMode,
                    accent = SideBRed,
                    softBg = SideBRedSoft,
                    onAddPokemon = { pickingForSide = BattleSideId.SIDE_B },
                    onLoadTeam = { loadingTeamForSide = BattleSideId.SIDE_B },
                    onRemove = { idx -> onRemoveUnit(BattleSideId.SIDE_B, idx) },
                    onUpdateItem = { idx, item -> onUpdateUnitItem(BattleSideId.SIDE_B, idx, item) },
                    onUpdateTera = { idx, tera -> onUpdateUnitTera(BattleSideId.SIDE_B, idx, tera) }
                )
            }

            item {
                Button(
                    onClick = onStartBattle,
                    enabled = canStart,
                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("arena_start_battle_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (canStart) "Start ${arenaState.format.label}"
                        else "Need at least $minReq Pokémon per side",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (pickingForSide != null) {
        QuickDexPickerDialog(
            title = "Add to ${if (pickingForSide == BattleSideId.SIDE_A) "Blue Side" else "Red Side"}",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { pickingForSide = null },
            onPick = { id -> onAddUnitByDexId(pickingForSide!!, id); pickingForSide = null }
        )
    }

    if (loadingTeamForSide != null) {
        AlertDialog(
            onDismissRequest = { loadingTeamForSide = null },
            containerColor = TacticalSurface,
            title = { Text("Load Saved Squad") },
            text = {
                if (teams.isEmpty()) Text("No saved squads yet. Create one in the Teams tab.", color = SlateMuted)
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    teams.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onLoadTeam(loadingTeamForSide!!, t); loadingTeamForSide = null }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(t.name, fontWeight = FontWeight.Bold)
                                Text("${t.members.size}/6", fontFamily = JetBrainsMonoFontFamily, color = SlateMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { loadingTeamForSide = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun LobbySideCard(
    side: BattleSideState,
    shinyMode: Boolean,
    accent: Color,
    softBg: Color,
    onAddPokemon: () -> Unit,
    onLoadTeam: () -> Unit,
    onRemove: (Int) -> Unit,
    onUpdateItem: (Int, HeldItem) -> Unit,
    onUpdateTera: (Int, PokeType?) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TacticalSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
                    Text(side.trainerLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                    Text("${side.roster.size}/6", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onLoadTeam, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("Load Team", fontSize = 11.sp, color = accent)
                    }
                    Button(onClick = onAddPokemon, colors = ButtonDefaults.buttonColors(containerColor = accent), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("Add", fontSize = 11.sp)
                    }
                }
            }

            if (side.roster.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(softBg).padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    Text("No Pokémon yet — tap Add or Load Team", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    side.roster.forEachIndexed { idx, unit ->
                        var itemMenu by remember { mutableStateOf(false) }
                        var teraMenu by remember { mutableStateOf(false) }
                        Surface(shape = RoundedCornerShape(12.dp), color = softBg, border = BorderStroke(1.dp, accent.copy(alpha = 0.2f))) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PokemonArtwork(unit.displayArtwork(shinyMode), unit.name, 48.dp, accentColor = accent)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${unit.name} · Lv ${unit.level}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("${unit.ability} · HP ${unit.maxHp} · SPE ${unit.stats.spe}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box {
                                            Text(
                                                unit.heldItem.displayName,
                                                fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet,
                                                modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(Color.White).clickable { itemMenu = true }.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                                                HeldItem.entries.forEach { itx ->
                                                    DropdownMenuItem(text = { Text("${itx.displayName} (${itx.badgeTag})") }, onClick = { onUpdateItem(idx, itx); itemMenu = false })
                                                }
                                            }
                                        }
                                        Box {
                                            Text(
                                                "Tera ${unit.teraType?.shortName ?: "—"}",
                                                fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = unit.teraType?.color ?: SlateMuted,
                                                modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(Color.White).clickable { teraMenu = true }.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            DropdownMenu(expanded = teraMenu, onDismissRequest = { teraMenu = false }) {
                                                PokeType.entries.forEach { t ->
                                                    DropdownMenuItem(text = { Text(t.displayName) }, onClick = { onUpdateTera(idx, t); teraMenu = false })
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { onRemove(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${unit.name}", tint = SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveBattleArena(
    state: BattleArenaState,
    shinyMode: Boolean,
    onToggleShiny: () -> Unit,
    onExitToSetup: () -> Unit,
    onSelectAction: (BattleSlotId, BattleAction) -> Unit,
    onSetSelectingSlot: (BattleSlotId) -> Unit,
    onExecuteTurn: () -> Unit,
    onUndoTurn: () -> Unit,
    onSaveReplay: () -> Unit,
    onForcedSwitch: (BattleSlotId, Int) -> Unit,
    onSetWeather: (Weather) -> Unit,
    onSetTerrain: (Terrain) -> Unit,
    onToggleTrickRoom: () -> Unit,
    onToggleHazard: (BattleSideId, String) -> Unit,
    onTogglePreview: () -> Unit,
    onInflictStatus: (BattleSlotId, MajorStatus) -> Unit,
    onRematch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDoubles = state.format == BattleFormat.DOUBLES
    var wantTera by remember(state.selectingSlot, state.field.turnNumber) { mutableStateOf(false) }
    var selectedTarget by remember(state.selectingSlot, state.field.turnNumber) {
        mutableStateOf(
            if (state.selectingSlot.side == BattleSideId.SIDE_A) BattleSlotId.B1 else BattleSlotId.A1
        )
    }
    var showSwitchPanel by remember { mutableStateOf(false) }
    var showFieldPanel by remember { mutableStateOf(false) }
    var showBanner by remember { mutableStateOf(false) }

    // Hit shake animation state triggered whenever BattleEngine increments animCue.sequence
    val shakeOffset = remember { Animatable(0f) }
    val lungeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.animCue.sequence) {
        if (state.animCue.sequence > 0L) {
            if (state.animCue.bannerText != null) showBanner = true
            lungeOffset.animateTo(16f, tween(90))
            lungeOffset.animateTo(0f, spring(stiffness = 400f))
            if (state.animCue.hitSlots.isNotEmpty()) {
                for (d in listOf(-12f, 12f, -8f, 8f, -4f, 0f)) {
                    shakeOffset.animateTo(d, tween(42))
                }
            }
            if (showBanner) {
                delay(1800)
                showBanner = false
            }
        }
    }

    val selectingSlot = state.selectingSlot
    val selectingSide = state.sideOf(selectingSlot)
    val selectingUnit = state.unitAt(selectingSlot)
    val oppSideId = if (selectingSlot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A
    val oppSlots = BattleSlotId.forSide(oppSideId, state.format)
    val targetUnit = state.unitAt(selectedTarget)?.takeIf { !it.isFainted }
        ?: oppSlots.firstNotNullOfOrNull { state.unitAt(it)?.takeIf { u -> !u.isFainted } }
    val targetSide = state.sideOf(if (selectedTarget.side == oppSideId) selectedTarget else oppSlots.first())

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Top Arena Controls Bar
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitToSetup) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit arena") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Turn ${state.field.turnNumber} · ${state.format.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${state.sideA.trainerLabel} vs ${state.sideB.trainerLabel}", style = MaterialTheme.typography.labelSmall, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onUndoTurn, enabled = state.canUndo, modifier = Modifier.testTag("arena_undo_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo turn", tint = if (state.canUndo) ScannerCyan else SlateMuted.copy(alpha = 0.4f))
                }
                IconButton(onClick = onTogglePreview) {
                    Icon(if (state.showDamagePreview) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle damage preview", tint = ScannerCyan)
                }
                IconButton(onClick = onSaveReplay, modifier = Modifier.testTag("arena_save_replay_button")) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save replay", tint = TacticalEmerald)
                }
                IconButton(onClick = onToggleShiny) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Shiny toggle", tint = if (shinyMode) TacticalAmber else SlateMuted)
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 1. Live Daylight Animated Battle Stage
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, TacticalBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(if (isDoubles) 290.dp else 235.dp)) {
                        Image(
                            painter = painterResource(R.drawable.img_daylight_arena_1797872531853),
                            contentDescription = "Daylight battle stadium",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle daylight scrim for crisp readability
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent, Color.White.copy(alpha = 0.45f)))
                            )
                        )
                        // Weather Particle Canvas Overlay
                        WeatherParticleOverlay(weather = state.field.weather, modifier = Modifier.fillMaxSize())

                        // Active Field Timers Pill Strip (Top Center)
                        Row(
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (state.field.weather != Weather.NONE) MiniFieldChip(state.field.weather.label, TacticalAmber)
                            if (state.field.terrain != Terrain.NONE) MiniFieldChip(state.field.terrain.label, TacticalEmerald)
                            if (state.field.trickRoomTurns > 0) MiniFieldChip("TR ${state.field.trickRoomTurns}", TacticalViolet)
                        }

                        // Ability Activation Banner
                        this@Column.AnimatedVisibility(
                            visible = showBanner && state.animCue.bannerText != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF0F172A).copy(alpha = 0.9f),
                                shadowElevation = 4.dp
                            ) {
                                Text(
                                    text = state.animCue.bannerText ?: "",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Active Unit Plates (Red Top Row, Blue Bottom Row)
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 26.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Red Side (B1, and B2 in Doubles)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                HazardChipRow(state.sideB, SideBRed)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BattleSlotId.forSide(BattleSideId.SIDE_B, state.format).forEach { slot ->
                                        val u = state.unitAt(slot)
                                        val isHit = slot in state.animCue.hitSlots
                                        val isAttacker = slot == state.animCue.attackerSlot
                                        BattleStageUnitPlate(
                                            slot = slot,
                                            unit = u,
                                            shinyMode = shinyMode,
                                            accent = SideBRed,
                                            isSelected = slot == selectingSlot || (isDoubles && slot == selectedTarget),
                                            offsetX = if (isHit) shakeOffset.value else if (isAttacker) -lungeOffset.value else 0f,
                                            modifier = Modifier.weight(1f).clickable {
                                                if (isDoubles && selectingSlot.side == BattleSideId.SIDE_A) selectedTarget = slot
                                                else onSetSelectingSlot(slot)
                                            }
                                        )
                                    }
                                }
                            }

                            // Blue Side (A1, and A2 in Doubles)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BattleSlotId.forSide(BattleSideId.SIDE_A, state.format).forEach { slot ->
                                        val u = state.unitAt(slot)
                                        val isHit = slot in state.animCue.hitSlots
                                        val isAttacker = slot == state.animCue.attackerSlot
                                        BattleStageUnitPlate(
                                            slot = slot,
                                            unit = u,
                                            shinyMode = shinyMode,
                                            accent = SideABlue,
                                            isSelected = slot == selectingSlot || (isDoubles && slot == selectedTarget),
                                            offsetX = if (isHit) shakeOffset.value else if (isAttacker) lungeOffset.value else 0f,
                                            modifier = Modifier.weight(1f).clickable {
                                                if (isDoubles && selectingSlot.side == BattleSideId.SIDE_B) selectedTarget = slot
                                                else onSetSelectingSlot(slot)
                                            }
                                        )
                                    }
                                }
                                HazardChipRow(state.sideA, SideABlue)
                            }
                        }
                    }
                }
            }

            // 2. Victory Banner
            if (state.winner != null) {
                item {
                    val winLabel = if (state.winner == BattleSideId.SIDE_A) state.sideA.trainerLabel else state.sideB.trainerLabel
                    val winColor = if (state.winner == BattleSideId.SIDE_A) SideABlue else SideBRed
                    TacticalPanelCard(borderColor = winColor) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("🏆 $winLabel Wins!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = winColor)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onRematch, colors = ButtonDefaults.buttonColors(containerColor = winColor)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rematch")
                                }
                                OutlinedButton(onClick = onSaveReplay) { Text("Save Replay") }
                            }
                        }
                    }
                }
            } else if (state.forcedSwitchSlots.isNotEmpty()) {
                // 3. Forced Switch Prompt
                val forcedSlot = state.forcedSwitchSlots.first()
                val fSide = state.sideOf(forcedSlot)
                item {
                    TacticalPanelCard(borderColor = TacticalAmber) {
                        Text("Replace fainted unit (${forcedSlot.label} · ${fSide.trainerLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TacticalAmber)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(fSide.healthyBenchIndices(state.format)) { benchIdx ->
                                val bUnit = fSide.roster[benchIdx]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ObsidianBg,
                                    border = BorderStroke(1.dp, TacticalBorder),
                                    modifier = Modifier.clickable { onForcedSwitch(forcedSlot, benchIdx) }
                                ) {
                                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PokemonArtwork(bUnit.displayArtwork(shinyMode), bUnit.name, 36.dp)
                                        Column {
                                            Text(bUnit.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text("${bUnit.currentHp}/${bUnit.maxHp} HP", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = SlateMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 4. Two-Sided Action Deck (Controls A1, A2, B1, B2)
                item {
                    TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                        // Active Slot Tabs with Ready Checkmarks
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.activeSlots().forEach { slot ->
                                val u = state.unitAt(slot)
                                val ready = state.pendingActions.containsKey(slot)
                                val isSelected = slot == selectingSlot
                                val accent = if (slot.side == BattleSideId.SIDE_A) SideABlue else SideBRed
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) accent else accent.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier.weight(1f).clickable { onSetSelectingSlot(slot) }
                                ) {
                                    Row(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        if (ready) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (isSelected) Color.White else TacticalEmerald, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = if (u != null) "${slot.label} ${u.name.take(6)}" else slot.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else accent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (selectingUnit != null && !selectingUnit.isFainted) {
                            Spacer(Modifier.height(10.dp))
                            // Doubles target selector + Tera + Switch + Field toggle row
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isDoubles) {
                                    oppSlots.forEach { tSlot ->
                                        val tu = state.unitAt(tSlot)
                                        if (tu != null && !tu.isFainted) {
                                            TacticalPillButton(
                                                text = "→ ${tSlot.label} ${tu.name.take(7)}",
                                                selected = selectedTarget == tSlot,
                                                onClick = { selectedTarget = tSlot },
                                                accentColor = if (oppSideId == BattleSideId.SIDE_A) SideABlue else SideBRed
                                            )
                                        }
                                    }
                                }
                                if (!selectingSide.hasUsedTera && selectingUnit.teraType != null) {
                                    TacticalPillButton(
                                        text = if (wantTera) "✦ Tera ON" else "Tera ${selectingUnit.teraType.shortName}",
                                        selected = wantTera,
                                        onClick = { wantTera = !wantTera },
                                        accentColor = TacticalViolet
                                    )
                                }
                                TacticalPillButton(text = "Switch", selected = showSwitchPanel, onClick = { showSwitchPanel = !showSwitchPanel }, accentColor = TacticalAmber)
                                TacticalPillButton(text = "Field/Hz", selected = showFieldPanel, onClick = { showFieldPanel = !showFieldPanel }, accentColor = TacticalEmerald)
                            }

                            Spacer(Modifier.height(8.dp))

                            if (showSwitchPanel) {
                                val bench = selectingSide.healthyBenchIndices(state.format)
                                if (bench.isEmpty()) Text("No healthy bench Pokémon left.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(bench) { idx ->
                                        val bu = selectingSide.roster[idx]
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ObsidianBg,
                                            border = BorderStroke(1.dp, TacticalBorder),
                                            modifier = Modifier.clickable {
                                                onSelectAction(selectingSlot, BattleAction.SwitchTo(idx))
                                                showSwitchPanel = false
                                            }
                                        ) {
                                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(16.dp))
                                                Text("${bu.name} (${bu.currentHp} HP)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // 2x2 Move Cards with Live Damage Preview
                                val moves = selectingUnit.moves
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    moves.chunked(2).forEachIndexed { rowIdx, pair ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            pair.forEachIndexed { colIdx, move ->
                                                val moveIdx = rowIdx * 2 + colIdx
                                                val isLockedOut = selectingUnit.lockedMoveIndex != null && selectingUnit.lockedMoveIndex != moveIdx
                                                val noPp = move.currentPp <= 0
                                                val pending = state.pendingActions[selectingSlot]
                                                val isPicked = pending is BattleAction.UseMove && pending.moveIndex == moveIdx
                                                val preview = if (state.showDamagePreview && targetUnit != null && (move.power ?: 0) > 0) {
                                                    BattleEngine.previewDamage(
                                                        attacker = selectingUnit,
                                                        defender = targetUnit,
                                                        move = move,
                                                        field = state.field,
                                                        defenderSide = targetSide,
                                                        terastallizeNow = wantTera,
                                                        isDoubles = isDoubles && move.isSpreadMove
                                                    )
                                                } else null

                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isPicked) move.type.color else move.type.color.copy(alpha = 0.1f),
                                                    border = BorderStroke(if (isPicked) 2.dp else 1.dp, move.type.color.copy(alpha = if (isLockedOut || noPp) 0.25f else 0.7f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .alpha(if (isLockedOut || noPp) 0.45f else 1f)
                                                        .clickable(enabled = !isLockedOut && !noPp) {
                                                            onSelectAction(
                                                                selectingSlot,
                                                                BattleAction.UseMove(moveIdx, wantTera, if (isDoubles) selectedTarget else null)
                                                            )
                                                        }
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                            Text(move.displayName, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = if (isPicked) Color.White else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                            Text("${move.currentPp}/${move.maxPp}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = if (isPicked) Color.White.copy(alpha = 0.85f) else SlateMuted)
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Text(move.type.shortName, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (isPicked) Color.White else move.type.color)
                                                            if (isDoubles && move.isSpreadMove) Text("¾× ALL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isPicked) Color.White else TacticalViolet)
                                                            if (move.priority > 0) Text("+${move.priority}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isPicked) Color.White else TacticalAmber)
                                                        }
                                                        if (preview != null) {
                                                            Text(
                                                                text = "${preview.minPercent.roundToInt()}–${preview.maxPercent.roundToInt()}% · ${MainlineMechanics.formatMultiplier(preview.typeEffectiveness)}",
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isPicked) Color.White else when {
                                                                    preview.typeEffectiveness >= 2.0 -> TacticalEmerald
                                                                    preview.typeEffectiveness <= 0.5 -> SensorCrimson
                                                                    else -> SlateMuted
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            // Tabletop Quick Field, Hazard & Status Controls
                            AnimatedVisibility(visible = showFieldPanel) {
                                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("WEATHER & TERRAIN", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(Weather.entries) { w -> TacticalPillButton(w.label, state.field.weather == w, { onSetWeather(w) }, accentColor = TacticalAmber) }
                                        item { TacticalPillButton(if (state.field.trickRoomTurns > 0) "TR ON" else "TR OFF", state.field.trickRoomTurns > 0, onToggleTrickRoom, accentColor = TacticalViolet) }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(Terrain.entries) { t -> TacticalPillButton(t.label, state.field.terrain == t, { onSetTerrain(t) }, accentColor = TacticalEmerald) }
                                    }
                                    Text("HAZARDS (${selectingSide.trainerLabel})", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("SR", "SPK", "TSPK", "WEB", "CLEAR").forEach { hz ->
                                            TacticalPillButton(hz, false, { onToggleHazard(selectingSlot.side, hz) }, accentColor = if (hz == "CLEAR") TacticalEmerald else SensorCrimson)
                                        }
                                    }
                                    Text("STATUS (${selectingUnit.name})", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(MajorStatus.entries) { st ->
                                            TacticalPillButton(st.code, selectingUnit.status == st, { onInflictStatus(selectingSlot, st) }, accentColor = TacticalAmber)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onExecuteTurn,
                                enabled = state.allLivingSlotsReady(),
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("arena_resolve_turn_button")
                            ) {
                                Text(
                                    if (state.allLivingSlotsReady()) "Resolve Turn ${state.field.turnNumber}"
                                    else "Pick moves for all active slots",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 5. Play-by-Play Battle Feed
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    SectionEyebrow("Battle Feed (${state.events.size})", accent = ScannerCyan)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.events.take(18).forEach { ev ->
                            val color = when (ev.tone) {
                                BattleEventTone.SIDE_A -> SideABlue
                                BattleEventTone.SIDE_B -> SideBRed
                                BattleEventTone.SUPER -> TacticalEmerald
                                BattleEventTone.RESIST -> SlateMuted
                                BattleEventTone.ITEM -> TacticalViolet
                                BattleEventTone.STATUS -> TacticalAmber
                                BattleEventTone.KO -> SensorCrimson
                                BattleEventTone.TERA -> TacticalViolet
                                BattleEventTone.ABILITY -> ScannerCyan
                                BattleEventTone.HAZARD -> Color(0xFFB45309)
                                BattleEventTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                Text("T${ev.turn}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted, fontWeight = FontWeight.Bold)
                                Text(ev.text, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = if (ev.tone in setOf(BattleEventTone.KO, BattleEventTone.ABILITY, BattleEventTone.TERA)) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleStageUnitPlate(
    slot: BattleSlotId,
    unit: BattleUnit?,
    shinyMode: Boolean,
    accent: Color,
    isSelected: Boolean,
    offsetX: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.9f),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else TacticalBorder),
        shadowElevation = 2.dp,
        modifier = modifier.offset { IntOffset(offsetX.roundToInt(), 0) }
    ) {
        if (unit == null) {
            Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                Text("${slot.label} Empty", fontSize = 10.sp, color = SlateMuted)
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp).alpha(if (unit.isFainted) 0.35f else 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (unit.isTerastallized) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, TacticalViolet, CircleShape))
                    }
                    PokemonArtwork(unit.displayArtwork(shinyMode), unit.name, 40.dp, accentColor = if (unit.isTerastallized) TacticalViolet else accent)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(unit.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (unit.status != MajorStatus.NONE) StatusBadge(unit.status)
                    }
                    TacticalHpBar(currentHp = unit.currentHp, maxHp = unit.maxHp, height = 6.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${unit.currentHp}/${unit.maxHp}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = SlateMuted)
                        Text(if (unit.isTerastallized) "✦${unit.teraType?.shortName ?: ""}" else unit.activeItem.badgeTag, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = if (unit.isTerastallized) TacticalViolet else accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HazardChipRow(side: BattleSideState, accent: Color) {
    val chips = buildList {
        addAll(side.hazards.summaryChips())
        if (side.reflectTurns > 0) add("REF ${side.reflectTurns}")
        if (side.lightScreenTurns > 0) add("LS ${side.lightScreenTurns}")
        if (side.auroraVeilTurns > 0) add("VEIL ${side.auroraVeilTurns}")
        if (side.tailwindTurns > 0) add("TW ${side.tailwindTurns}")
    }
    if (chips.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        chips.forEach { c ->
            Surface(shape = RoundedCornerShape(5.dp), color = accent.copy(alpha = 0.85f)) {
                Text(c, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
            }
        }
    }
}

@Composable
private fun MiniFieldChip(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = color) {
        Text(text, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun WeatherParticleOverlay(weather: Weather, modifier: Modifier = Modifier) {
    if (weather == Weather.NONE) return
    val transition = rememberInfiniteTransition(label = "weather_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "weather_phase"
    )
    Canvas(modifier = modifier) {
        when (weather) {
            Weather.SUN -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.28f), Color.Transparent)),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.88f, size.height * 0.1f)
                )
            }
            Weather.RAIN -> {
                for (i in 0..22) {
                    val x = ((i * 53f + phase * 180f) % size.width)
                    val y = ((i * 41f + phase * size.height * 1.4f) % size.height)
                    drawLine(Color(0xFF38BDF8).copy(alpha = 0.45f), Offset(x, y), Offset(x - 10f, y + 26f), strokeWidth = 2f)
                }
            }
            Weather.SAND -> {
                for (i in 0..20) {
                    val x = ((i * 61f + phase * size.width * 1.3f) % size.width)
                    val y = ((i * 29f + 20f) % size.height)
                    drawCircle(Color(0xFFD97706).copy(alpha = 0.35f), radius = 3.5f, center = Offset(x, y))
                }
            }
            Weather.SNOW -> {
                for (i in 0..24) {
                    val x = ((i * 47f + phase * 40f) % size.width)
                    val y = ((i * 37f + phase * size.height) % size.height)
                    drawCircle(Color.White.copy(alpha = 0.72f), radius = 4f, center = Offset(x, y))
                }
            }
            Weather.NONE -> {}
        }
    }
}

@Composable
fun QuickDexPickerDialog(
    title: String,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allPokemon, query) {
        val q = query.trim().lowercase()
        allPokemon.filter { q.isBlank() || it.displayName.lowercase().contains(q) || it.id.toString() == q }.take(50)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Pokémon...", color = SlateMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            modifier = Modifier.fillMaxWidth().clickable { onPick(p.id) }
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PokemonArtwork(p.displayArtwork(shinyMode), p.displayName, 36.dp)
                                Text(p.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(p.formattedId, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

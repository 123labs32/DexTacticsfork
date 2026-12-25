package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PokemonUserMetaEntity
import com.example.domain.BattleSideId
import com.example.domain.CompetitivePresets
import com.example.domain.EvolutionNode
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MoveDetail
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonDetail
import com.example.domain.StatKind
import com.example.domain.StatsBlock
import com.example.domain.TeamWithMembers
import com.example.ui.CompareUnit
import com.example.ui.DetailLoadState
import com.example.ui.components.MultiplierPill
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
import com.example.ui.theme.SideABlue
import com.example.ui.theme.SideBRed
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatAtkColor
import com.example.ui.theme.StatDefColor
import com.example.ui.theme.StatHpColor
import com.example.ui.theme.StatSpaColor
import com.example.ui.theme.StatSpdColor
import com.example.ui.theme.StatSpeColor
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet

private enum class LearnsetFilter(val label: String) {
    ALL("All"),
    LEVEL("Level Up"),
    TM("TM"),
    EGG("Egg"),
    TUTOR("Tutor")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PokemonDossierScreen(
    pokemonId: Int,
    detailState: DetailLoadState,
    evolutionChain: EvolutionNode?,
    evoLoading: Boolean,
    userMeta: PokemonUserMetaEntity?,
    shinyMode: Boolean,
    teams: List<TeamWithMembers>,
    inspectedMove: MoveDetail?,
    moveLoading: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleShiny: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onSaveNote: (Int, String) -> Unit,
    onSwitchForm: (Int) -> Unit,
    onSelectEvolution: (Int) -> Unit,
    onInspectMove: (String) -> Unit,
    onClearInspectedMove: () -> Unit,
    onSendToCalc: (CompareUnit) -> Unit,
    onAddToTeam: (teamId: Long, detail: PokemonDetail, level: Int, nature: Nature, ivs: StatsBlock, evs: StatsBlock, ability: String, item: HeldItem, tera: PokeType?) -> Unit,
    onCreateTeamAndAdd: (teamName: String, detail: PokemonDetail, level: Int, nature: Nature, ivs: StatsBlock, evs: StatsBlock, ability: String, item: HeldItem, tera: PokeType?) -> Unit,
    onSendToArena: (detail: PokemonDetail, level: Int, nature: Nature, ivs: StatsBlock, evs: StatsBlock, item: HeldItem, tera: PokeType?, side: BattleSideId) -> Unit,
    locatorIndex: com.example.domain.DexLocatorIndex? = null,
    onJumpToHabitat: (String, Int, Int, com.example.domain.EncounterMethod, com.example.domain.DayWindow) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var showLocator by remember { mutableStateOf(false) }

    var level by remember { mutableIntStateOf(50) }
    var nature by remember { mutableStateOf(Nature.HARDY) }
    var heldItem by remember { mutableStateOf(HeldItem.NONE) }
    var teraType by remember { mutableStateOf<PokeType?>(null) }
    var ivs by remember { mutableStateOf(StatsBlock.MAX_IVS) }
    var evs by remember { mutableStateOf(StatsBlock.ZERO_EVS) }
    var showIvEvEditor by remember { mutableStateOf(false) }
    var showNatureMenu by remember { mutableStateOf(false) }
    var showItemMenu by remember { mutableStateOf(false) }
    var showAddToTeamDialog by remember { mutableStateOf(false) }
    var moveQuery by remember { mutableStateOf("") }
    var learnsetFilter by remember { mutableStateOf(LearnsetFilter.LEVEL) }
    var noteDraft by remember(pokemonId, userMeta?.personalNote) { mutableStateOf(userMeta?.personalNote ?: "") }

    LaunchedEffect(pokemonId) {
        noteDraft = userMeta?.personalNote ?: ""
    }

    val isFavorite = userMeta?.isFavorite ?: false

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Daylight Top Bar
        Surface(color = TacticalSurface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("dossier_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Text(
                    text = "#${pokemonId.toString().padStart(4, '0')}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = SlateMuted,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showLocator = true }, modifier = Modifier.testTag("dossier_locate_button")) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Place,
                        contentDescription = "Locate habitats on Atlas",
                        tint = TacticalEmerald
                    )
                }
                IconButton(onClick = { onToggleFavorite(pokemonId) }, modifier = Modifier.testTag("dossier_favorite_toggle")) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite Pokémon",
                        tint = if (isFavorite) SensorCrimson else SlateMuted
                    )
                }
                IconButton(onClick = onToggleShiny, modifier = Modifier.testTag("dossier_shiny_toggle")) {
                    Icon(
                        imageVector = Icons.Rounded.Grade,
                        contentDescription = stringResource(R.string.cd_shiny_toggle),
                        tint = if (shinyMode) TacticalAmber else SlateMuted
                    )
                }
                IconButton(onClick = onRetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh dossier", tint = SlateMuted)
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        if (showLocator) {
            val monName = (detailState as? DetailLoadState.Success)?.detail?.displayName ?: "#$pokemonId"
            DexLocatorDialog(
                pokemonId = pokemonId,
                pokemonName = monName,
                locatorIndex = locatorIndex,
                shinyMode = shinyMode,
                onJumpToRegion = onJumpToHabitat,
                onDismiss = { showLocator = false }
            )
        }

        when (detailState) {
            DetailLoadState.Idle,
            DetailLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = SensorCrimson)
                        Text("Loading Pokédex entry...", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                }
            }
            is DetailLoadState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    TacticalPanelCard(borderColor = SensorCrimson.copy(alpha = 0.5f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(detailState.message, style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson)) { Text("Retry") }
                        }
                    }
                }
            }
            is DetailLoadState.Success -> {
                val detail = detailState.detail
                val primaryAccent = detail.types.firstOrNull()?.color ?: ScannerCyan
                val calcStats = remember(detail, level, nature, ivs, evs) {
                    MainlineMechanics.calculateStats(detail.baseStats, ivs, evs, level, nature, detail.id)
                }
                val presets = remember(detail.id, detail.baseStats) { CompetitivePresets.presetsFor(detail) }
                val activeTera = teraType
                val activeDefTypes = if (activeTera != null) listOf(activeTera) else detail.types
                val defMatchups = remember(activeDefTypes) { MainlineMechanics.defensiveMatchups(activeDefTypes) }

                val filteredMoves = remember(detail.moves, moveQuery, learnsetFilter) {
                    detail.moves.filter { m ->
                        val methodOk = when (learnsetFilter) {
                            LearnsetFilter.ALL -> true
                            LearnsetFilter.LEVEL -> m.method == "Level Up"
                            LearnsetFilter.TM -> m.method == "TM"
                            LearnsetFilter.EGG -> m.method == "Egg"
                            LearnsetFilter.TUTOR -> m.method == "Tutor"
                        }
                        val queryOk = moveQuery.isBlank() || m.displayName.contains(moveQuery, ignoreCase = true)
                        methodOk && queryOk
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Hero Card + Alternate Forms Switcher
                    item {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = TacticalSurface,
                            border = BorderStroke(1.5.dp, primaryAccent.copy(alpha = 0.72f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(primaryAccent.copy(alpha = 0.12f))
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        PokemonArtwork(
                                            url = detail.displayArtwork(shinyMode),
                                            contentDescription = detail.displayName,
                                            size = 116.dp,
                                            accentColor = if (shinyMode) TacticalAmber else primaryAccent
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(detail.formattedId, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = SlateMuted, fontWeight = FontWeight.Bold)
                                            Text(detail.displayName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                                            Text(detail.genus, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                detail.types.forEach { TypeBadge(it, compact = false) }
                                            }
                                            activeTera?.let { t ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = TacticalViolet.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, TacticalViolet.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        "Tera ${t.displayName}",
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TacticalViolet,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Alternate Forms / Mega / Gigantamax / Regional Toggle
                                if (detail.varieties.size > 1) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("FORMS & VARIETIES", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(detail.varieties, key = { it.id }) { variety ->
                                                TacticalPillButton(
                                                    text = variety.label,
                                                    selected = variety.id == detail.id,
                                                    onClick = { onSwitchForm(variety.id) },
                                                    accentColor = TacticalViolet
                                                )
                                            }
                                        }
                                    }
                                }

                                // Flavor text & physical metrics
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(detail.flavorText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MiniMetricBox("HEIGHT", "%.1f m".format(detail.heightMeters), Modifier.weight(1f))
                                        MiniMetricBox("WEIGHT", "%.1f kg".format(detail.weightKg), Modifier.weight(1f))
                                        MiniMetricBox("BST", detail.baseStats.total.toString(), Modifier.weight(1f), accent = ScannerCyan)
                                    }
                                    // Abilities
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        detail.abilities.forEach { ab ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (ab.isHidden) TacticalAmber.copy(alpha = 0.14f) else TacticalPanel,
                                                border = BorderStroke(1.dp, if (ab.isHidden) TacticalAmber.copy(alpha = 0.45f) else TacticalBorder)
                                            ) {
                                                Text(
                                                    text = if (ab.isHidden) "${ab.name} (Hidden)" else ab.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (ab.isHidden) TacticalAmber else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Quick Actions (Team, Calc, Arena Blue/Red)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showAddToTeamDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.weight(1f).testTag("dossier_add_to_team_button")
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add to Team", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSendToCalc(
                                            CompareUnit(
                                                pokemonId = detail.id, name = detail.displayName,
                                                types = detail.types, baseStats = detail.baseStats,
                                                level = level, nature = nature, ivs = ivs, evs = evs,
                                                heldItem = heldItem, teraType = teraType,
                                                ability = detail.abilities.firstOrNull()?.name ?: ""
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("16-Roll Calc", color = ScannerCyan, maxLines = 1)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSendToArena(detail, level, nature, ivs, evs, heldItem, teraType, BattleSideId.SIDE_A) },
                                    border = BorderStroke(1.dp, SideABlue.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = SideABlue, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Arena Blue", color = SideABlue, fontSize = 12.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { onSendToArena(detail, level, nature, ivs, evs, heldItem, teraType, BattleSideId.SIDE_B) },
                                    border = BorderStroke(1.dp, SideBRed.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SideBRed, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Arena Red", color = SideBRed, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }

                    // 3. Visual Evolution Chain Tree
                    if (evoLoading || evolutionChain != null) {
                        item {
                            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                                SectionEyebrow("Evolution Chain", accent = TacticalEmerald)
                                Spacer(Modifier.height(10.dp))
                                if (evoLoading && evolutionChain == null) {
                                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = TacticalEmerald)
                                    }
                                } else if (evolutionChain != null) {
                                    DossierEvolutionTree(
                                        root = evolutionChain,
                                        currentId = detail.speciesId,
                                        shinyMode = shinyMode,
                                        onSelect = onSelectEvolution
                                    )
                                }
                            }
                        }
                    }

                    // 4. One-Tap Competitive EV Spread Presets
                    item {
                        TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                            SectionEyebrow("Competitive EV Presets", accent = TacticalViolet)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presets, key = { it.id }) { p ->
                                    Surface(
                                        shape = RoundedCornerShape(3.dp),
                                        color = ObsidianBg,
                                        border = BorderStroke(1.dp, TacticalBorder),
                                        modifier = Modifier.clickable {
                                            nature = p.nature
                                            ivs = p.ivs
                                            evs = p.evs
                                            heldItem = p.suggestedItem
                                            teraType = p.suggestedTera
                                        }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(p.roleTag.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TacticalViolet)
                                            Text(p.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(p.summary, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted)
                                            if (p.suggestedItem != HeldItem.NONE) {
                                                Text("${p.suggestedItem.displayName} · Tera ${p.suggestedTera?.shortName ?: "—"}", fontSize = 10.sp, color = ScannerCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Lv 1–100 Stats, Held Item & Tera Builder
                    item {
                        TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                            SectionEyebrow("Stats & Build (Lv $level)", accent = ScannerCyan)
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatBarRow("HP", detail.baseStats.hp, calcStats.hp, StatHpColor, maxForBar = 255f)
                                StatBarRow("ATK", detail.baseStats.atk, calcStats.atk, StatAtkColor, natureTag = natureTag(nature, StatKind.ATK))
                                StatBarRow("DEF", detail.baseStats.def, calcStats.def, StatDefColor, natureTag = natureTag(nature, StatKind.DEF))
                                StatBarRow("SPA", detail.baseStats.spa, calcStats.spa, StatSpaColor, natureTag = natureTag(nature, StatKind.SPA))
                                StatBarRow("SPD", detail.baseStats.spd, calcStats.spd, StatSpdColor, natureTag = natureTag(nature, StatKind.SPD))
                                StatBarRow("SPE", detail.baseStats.spe, calcStats.spe, StatSpeColor, natureTag = natureTag(nature, StatKind.SPE))
                            }
                            Spacer(Modifier.height(10.dp))

                            // Level controls
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 50, 100).forEach { p ->
                                    TacticalPillButton("Lv $p", level == p, { level = p }, modifier = Modifier.weight(1f))
                                }
                            }
                            Slider(
                                value = level.toFloat(),
                                onValueChange = { level = it.toInt().coerceIn(1, 100) },
                                valueRange = 1f..100f,
                                colors = SliderDefaults.colors(thumbColor = SensorCrimson, activeTrackColor = SensorCrimson)
                            )

                            // Nature & Held Item Dropdowns
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(TacticalPanel)
                                            .clickable { showNatureMenu = true }
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("NATURE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                        Text(nature.displayName, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TacticalAmber)
                                    }
                                    DropdownMenu(expanded = showNatureMenu, onDismissRequest = { showNatureMenu = false }) {
                                        Nature.entries.forEach { n ->
                                            DropdownMenuItem(text = { Text("${n.displayName} (${n.summaryLabel})") }, onClick = { nature = n; showNatureMenu = false })
                                        }
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(TacticalPanel)
                                            .clickable { showItemMenu = true }
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("ITEM", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                        Text(heldItem.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TacticalViolet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    DropdownMenu(expanded = showItemMenu, onDismissRequest = { showItemMenu = false }) {
                                        HeldItem.entries.forEach { itx ->
                                            DropdownMenuItem(text = { Text("${itx.displayName} (${itx.badgeTag})") }, onClick = { heldItem = itx; showItemMenu = false })
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("TERA TYPE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(PokeType.entries, key = { it.name }) { t ->
                                    SelectableTypeChip(t, teraType == t, { teraType = if (teraType == t) null else t }, compact = true)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { showIvEvEditor = !showIvEvEditor }) {
                                Text(if (showIvEvEditor) "Hide IV/EV Sliders (${evs.total}/510)" else "Fine-Tune IVs & EVs (${evs.total}/510)", color = ScannerCyan)
                            }
                            AnimatedVisibility(visible = showIvEvEditor) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatKind.entries.forEach { stat ->
                                        val ivV = ivs.get(stat)
                                        val evV = evs.get(stat)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(stat.fullLabel, style = MaterialTheme.typography.labelMedium)
                                            Text("IV $ivV · EV $evV", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = ScannerCyan)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Slider(value = ivV.toFloat(), onValueChange = { ivs = ivs.with(stat, it.toInt()) }, valueRange = 0f..31f, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = TacticalAmber, activeTrackColor = TacticalAmber))
                                            Slider(
                                                value = evV.toFloat(),
                                                onValueChange = { raw ->
                                                    val others = evs.total - evV
                                                    evs = evs.with(stat, raw.toInt().coerceIn(0, (510 - others).coerceIn(0, 252)))
                                                },
                                                valueRange = 0f..252f, modifier = Modifier.weight(1.2f),
                                                colors = SliderDefaults.colors(thumbColor = ScannerCyan, activeTrackColor = ScannerCyan)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Live Defensive Matchups (Tera-Aware)
                    item {
                        TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                            SectionEyebrow(
                                title = if (activeTera != null) "Matchups (Tera ${activeTera.displayName})" else "Defensive Matchups",
                                accent = SensorCrimson
                            )
                            Spacer(Modifier.height(8.dp))
                            listOf(4.0, 2.0, 0.5, 0.25, 0.0).forEach { mult ->
                                val list = defMatchups[mult].orEmpty()
                                if (list.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MultiplierPill(mult, modifier = Modifier.width(50.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            list.forEach { TypeBadge(it, compact = true) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7. Personal Strategy Notes (Saved Locally)
                    item {
                        TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                            SectionEyebrow("Personal Strategy Notes", accent = TacticalAmber)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it },
                                placeholder = { Text("Jot down calcs, threats, tabletop notes...", color = SlateMuted) },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(3.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TacticalAmber,
                                    unfocusedBorderColor = TacticalBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { onSaveNote(pokemonId, noteDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Note")
                            }
                        }
                    }

                    // 8. Serebii-Style Grouped Learnset Browser
                    item {
                        TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                            SectionEyebrow(
                                title = "Learnset" + (if (detail.learnsetVersion.isNotBlank()) " · ${detail.learnsetVersion}" else ""),
                                accent = ScannerCyan
                            )
                            Spacer(Modifier.height(8.dp))
                            val learnsetCounts = remember(detail.moves) {
                                val counts = IntArray(LearnsetFilter.entries.size)
                                counts[LearnsetFilter.ALL.ordinal] = detail.moves.size
                                for (mv in detail.moves) {
                                    when (mv.method) {
                                        "Level Up" -> counts[LearnsetFilter.LEVEL.ordinal]++
                                        "TM" -> counts[LearnsetFilter.TM.ordinal]++
                                        "Egg" -> counts[LearnsetFilter.EGG.ordinal]++
                                        "Tutor" -> counts[LearnsetFilter.TUTOR.ordinal]++
                                    }
                                }
                                counts
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(LearnsetFilter.entries, key = { it.name }) { lf ->
                                    val count = learnsetCounts[lf.ordinal]
                                    TacticalPillButton(
                                        text = "${lf.label} ($count)",
                                        selected = learnsetFilter == lf,
                                        onClick = { learnsetFilter = lf },
                                        accentColor = ScannerCyan
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = moveQuery,
                                onValueChange = { moveQuery = it },
                                placeholder = { Text("Search ${filteredMoves.size} moves...", color = SlateMuted) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted) },
                                trailingIcon = {
                                    if (moveQuery.isNotEmpty()) {
                                        IconButton(onClick = { moveQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                filteredMoves.take(60).forEach { mv ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ObsidianBg,
                                        border = BorderStroke(1.dp, TacticalBorder),
                                        modifier = Modifier.fillMaxWidth().clickable { onInspectMove(mv.apiName) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(mv.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = when (mv.method) {
                                                    "Level Up" -> ScannerCyan.copy(alpha = 0.12f)
                                                    "TM" -> TacticalViolet.copy(alpha = 0.12f)
                                                    "Egg" -> TacticalEmerald.copy(alpha = 0.12f)
                                                    else -> TacticalPanel
                                                }
                                            ) {
                                                Text(
                                                    text = if (mv.method == "Level Up" && mv.levelLearnedAt > 0) "Lv ${mv.levelLearnedAt}" else mv.method,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (mv.method) {
                                                        "Level Up" -> ScannerCyan
                                                        "TM" -> TacticalViolet
                                                        "Egg" -> TacticalEmerald
                                                        else -> SlateMuted
                                                    },
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (filteredMoves.size > 60) {
                                    Text("Showing first 60 of ${filteredMoves.size} — filter to narrow.", style = MaterialTheme.typography.labelSmall, color = SlateMuted, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }

                // Add to Team Dialog
                if (showAddToTeamDialog) {
                    DossierAddToTeamDialog(
                        teams = teams,
                        speciesName = detail.displayName,
                        onDismiss = { showAddToTeamDialog = false },
                        onSelectTeam = { tid ->
                            onAddToTeam(tid, detail, level, nature, ivs, evs, detail.abilities.firstOrNull()?.name ?: "Standard", heldItem, teraType)
                            showAddToTeamDialog = false
                        },
                        onCreateAndAdd = { tName ->
                            onCreateTeamAndAdd(tName, detail, level, nature, ivs, evs, detail.abilities.firstOrNull()?.name ?: "Standard", heldItem, teraType)
                            showAddToTeamDialog = false
                        }
                    )
                }
            }
        }
    }

    // Move Inspect Modal
    if (inspectedMove != null || moveLoading) {
        AlertDialog(
            onDismissRequest = onClearInspectedMove,
            containerColor = TacticalSurface,
            title = { Text(inspectedMove?.displayName ?: "Loading move...") },
            text = {
                if (inspectedMove != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TypeBadge(inspectedMove.type)
                            Surface(shape = RoundedCornerShape(8.dp), color = TacticalPanel) {
                                Text(inspectedMove.category.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                            if (inspectedMove.isSpreadMove) {
                                Surface(shape = RoundedCornerShape(8.dp), color = TacticalViolet.copy(alpha = 0.14f)) {
                                    Text("SPREAD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TacticalViolet, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniMetricBox("PWR", inspectedMove.power?.toString() ?: "—", Modifier.weight(1f))
                            MiniMetricBox("ACC", inspectedMove.accuracy?.let { "$it%" } ?: "—", Modifier.weight(1f))
                            MiniMetricBox("PP", inspectedMove.pp?.toString() ?: "—", Modifier.weight(1f))
                            MiniMetricBox("PRI", inspectedMove.priority.toString(), Modifier.weight(1f))
                        }
                        Text(inspectedMove.effectText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ScannerCyan)
                    }
                }
            },
            confirmButton = { TextButton(onClick = onClearInspectedMove) { Text("Close") } }
        )
    }
}

@Composable
private fun DossierEvolutionTree(
    root: EvolutionNode,
    currentId: Int,
    shinyMode: Boolean,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Group nodes by depth for clear left-to-right branching flow
        val tiers = remember(root) {
            val out = mutableListOf<List<EvolutionNode>>()
            var current = listOf(root)
            while (current.isNotEmpty()) {
                out.add(current)
                current = current.flatMap { it.evolvesTo }
            }
            out
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            tiers.forEachIndexed { idx, tier ->
                item(key = "evo_tier_$idx") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        tier.forEach { node ->
                            val isCurrent = node.speciesId == currentId
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isCurrent) ScannerCyan.copy(alpha = 0.14f) else ObsidianBg,
                                border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) ScannerCyan else TacticalBorder),
                                modifier = Modifier.clickable { onSelect(node.speciesId) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    PokemonArtwork(
                                        url = node.displayArtwork(shinyMode),
                                        contentDescription = node.displayName,
                                        size = 56.dp,
                                        accentColor = if (isCurrent) ScannerCyan else TacticalEmerald
                                    )
                                    Text(node.displayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                    if (idx > 0 && node.triggerLabel.isNotBlank()) {
                                        com.example.ui.components.HardwareBadge(
                                            label = node.triggerLabel,
                                            accent = TacticalEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (idx < tiers.lastIndex) {
                    item(key = "evo_arrow_$idx") {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = TacticalEmerald, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetricBox(label: String, value: String, modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.onSurface) {
    com.example.ui.components.LcdWell(modifier = modifier, padding = 7.dp) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontSize = 9.5.sp)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = accent)
        }
    }
}

private fun natureTag(nature: Nature, stat: StatKind): String? = when {
    nature.boosted == stat && nature.lowered != stat -> "+"
    nature.lowered == stat && nature.boosted != stat -> "−"
    else -> null
}

@Composable
private fun DossierAddToTeamDialog(
    teams: List<TeamWithMembers>,
    speciesName: String,
    onDismiss: () -> Unit,
    onSelectTeam: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var newTeamName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text("Add $speciesName to Squad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (teams.isNotEmpty()) {
                    teams.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onSelectTeam(t.id) }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(t.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${t.members.size}/6", fontFamily = JetBrainsMonoFontFamily, color = SlateMuted)
                            }
                        }
                    }
                    HorizontalDivider(color = TacticalBorder)
                }
                OutlinedTextField(
                    value = newTeamName,
                    onValueChange = { newTeamName = it },
                    placeholder = { Text("Or create new squad name...", color = SlateMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (newTeamName.isNotBlank()) {
                Button(onClick = { onCreateAndAdd(newTeamName.trim()) }, colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Create & Add")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SlateMuted) } }
    )
}

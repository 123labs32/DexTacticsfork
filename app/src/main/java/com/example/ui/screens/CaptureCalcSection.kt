package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CaptureInput
import com.example.domain.CaptureRateEngine
import com.example.domain.CaptureThrowResult
import com.example.domain.MajorStatus
import com.example.domain.PcBoxEntry
import com.example.domain.PokeBallType
import com.example.domain.PokemonSummary
import com.example.domain.artworkUrlFor
import com.example.ui.components.FieldSheet
import com.example.ui.components.HardwareBadge
import com.example.ui.components.LcdWell
import com.example.ui.components.LedgerRow
import com.example.ui.components.PokeballShakeIndicator
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TypeBadge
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
import com.example.ui.theme.TacticalBorderBright
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptureCalcSection(
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onAddCatchToPcBox: (PcBoxEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultSpecies = remember(allPokemon) {
        allPokemon.firstOrNull { it.id == 131 } ?: allPokemon.firstOrNull()
    }
    var selectedId by remember(defaultSpecies) { mutableIntStateOf(defaultSpecies?.id ?: 25) }
    val species = remember(allPokemon, selectedId) {
        allPokemon.firstOrNull { it.id == selectedId }
    }
    var showPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var hpPercent by remember { mutableIntStateOf(25) }
    var selectedStatus by remember { mutableStateOf(MajorStatus.SLEEP) }
    var selectedBall by remember { mutableStateOf(PokeBallType.ULTRA) }
    var turnNumber by remember { mutableIntStateOf(1) }
    var targetLevel by remember { mutableIntStateOf(30) }
    var playerLevel by remember { mutableIntStateOf(40) }
    var isNightOrCave by remember { mutableStateOf(false) }
    var isWaterEncounter by remember { mutableStateOf(false) }
    var alreadyCaught by remember { mutableStateOf(false) }

    val baseCatchRate = remember(selectedId, species?.bst) {
        CaptureRateEngine.estimateCatchRate(selectedId, species?.bst ?: 0)
    }
    var manualRateOverride by remember(selectedId) { mutableIntStateOf(baseCatchRate) }

    val captureInput = remember(
        selectedId, species, manualRateOverride, hpPercent, selectedStatus, selectedBall,
        turnNumber, isNightOrCave, isWaterEncounter, alreadyCaught, targetLevel, playerLevel
    ) {
        CaptureInput(
            pokemonId = selectedId,
            speciesName = species?.displayName ?: "Pokemon #$selectedId",
            baseCatchRate = manualRateOverride,
            types = species?.types.orEmpty(),
            baseSpeed = species?.baseStats?.spe ?: 65,
            hpPercent = hpPercent,
            status = selectedStatus,
            ball = selectedBall,
            turnNumber = turnNumber,
            isNightOrCave = isNightOrCave,
            isWaterEncounter = isWaterEncounter,
            alreadyCaught = alreadyCaught,
            targetLevel = targetLevel,
            playerLevel = playerLevel
        )
    }
    val odds = remember(captureInput) { CaptureRateEngine.calculate(captureInput) }

    var throwSerial by remember { mutableIntStateOf(0) }
    var lastThrow by remember { mutableStateOf<CaptureThrowResult?>(null) }
    var showSaveSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Target species plate
        item {
            TacticalPanelCard(onClick = { showPicker = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PokemonArtwork(
                        url = artworkUrlFor(selectedId, shinyMode),
                        contentDescription = species?.displayName ?: "Target",
                        size = 68.dp,
                        accentColor = species?.types?.firstOrNull()?.color ?: ScannerCyan
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "#${selectedId.toString().padStart(3, '0')}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                            Text(
                                text = species?.displayName ?: "Select Pokemon",
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            species?.types?.forEach { TypeBadge(it, compact = true) }
                        }
                        Text(
                            text = "Catch rate: $manualRateOverride / 255 · Tap to change",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                    Icon(Icons.Rounded.Search, contentDescription = "Pick Pokemon", tint = ScannerCyan)
                }
            }
        }

        // Main LCD Odds Readout
        item {
            val oddsColor = when {
                odds.guaranteed || odds.catchChancePct >= 65.0 -> TacticalEmerald
                odds.catchChancePct >= 30.0 -> TacticalAmber
                else -> SensorCrimson
            }
            LcdWell(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Catch probability", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                        Text(
                            text = if (odds.guaranteed) "100%" else "${odds.catchChancePct}%",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            color = oddsColor
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HardwareBadge(
                            label = if (odds.ballConditionActive) "×${"%.1f".format(odds.effectiveBallMult)} Ball" else "×1.0 Ball",
                            accent = if (odds.ballConditionActive) TacticalEmerald else SlateMuted,
                            numeric = true
                        )
                        Text(
                            text = "Shake: ${"%.1f".format(odds.singleShakeProb * 100)}%",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = SlateLight
                        )
                        Text(
                            text = if (odds.expectedBallsFor90Pct >= 999) "90% est: 999+" else "90% est: ${odds.expectedBallsFor90Pct} ball${if (odds.expectedBallsFor90Pct == 1) "" else "s"}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = SlateMuted
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = TacticalBorder)
                Spacer(Modifier.height(10.dp))
                PokeballShakeIndicator(
                    throwSerial = throwSerial,
                    shakes = lastThrow?.shakes ?: 0,
                    caught = lastThrow?.caught ?: false
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            lastThrow = CaptureRateEngine.simulateThrow(captureInput)
                            throwSerial++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).testTag("capture_throw_btn")
                    ) {
                        Icon(Icons.Rounded.CatchingPokemon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Throw ${selectedBall.shortCode}", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showSaveSheet = true },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, TacticalBorderBright),
                        modifier = Modifier.testTag("capture_send_pc_btn")
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PC Box", maxLines = 1)
                    }
                }
                if (lastThrow?.criticalCapture == true) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Critical capture roll triggered!",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber
                    )
                }
            }
        }

        // Poke Ball selector
        item {
            SectionEyebrow("Poke Ball", accent = SensorCrimson)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PokeBallType.entries, key = { it.name }) { ball ->
                    val sel = selectedBall == ball
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (sel) SensorCrimson else TacticalSurface,
                        border = BorderStroke(1.dp, if (sel) SensorCrimson else TacticalBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { selectedBall = ball }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                ball.displayName.replace(" Ball", ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) DarkInk else IceWhite,
                                maxLines = 1
                            )
                            Text(
                                ball.shortCode,
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 9.5.sp,
                                color = if (sel) DarkInk.copy(alpha = 0.8f) else SlateMuted
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(selectedBall.hint, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }

        // HP & Status
        item {
            SectionEyebrow("Target Condition", accent = ScannerCyan)
            Spacer(Modifier.height(6.dp))
            TacticalPanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Remaining HP", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    Text(
                        text = "$hpPercent%",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            hpPercent <= 20 -> SensorCrimson
                            hpPercent <= 50 -> TacticalAmber
                            else -> TacticalEmerald
                        }
                    )
                }
                Slider(
                    value = hpPercent.toFloat(),
                    onValueChange = { hpPercent = it.toInt().coerceIn(1, 100) },
                    valueRange = 1f..100f,
                    colors = SliderDefaults.colors(thumbColor = SensorCrimson, activeTrackColor = SensorCrimson)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1, 25, 50, 100).forEach { preset ->
                        OutlinedButton(
                            onClick = { hpPercent = preset },
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("$preset%", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.5.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        MajorStatus.NONE,
                        MajorStatus.SLEEP,
                        MajorStatus.FREEZE,
                        MajorStatus.PARALYSIS,
                        MajorStatus.BURN,
                        MajorStatus.POISON
                    ).forEach { st ->
                        val sel = selectedStatus == st
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (sel) ScannerCyan else TacticalPanel,
                            border = BorderStroke(1.dp, if (sel) ScannerCyan else TacticalBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { selectedStatus = st }
                        ) {
                            Text(
                                text = if (st == MajorStatus.NONE) "Healthy" else "${st.displayName} (×${CaptureRateEngine.statusMultiplier(st)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) DarkInk else IceWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Field & ball modifiers
        item {
            SectionEyebrow("Field Modifiers", accent = TacticalAmber)
            Spacer(Modifier.height(6.dp))
            TacticalPanelCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToggleFlagChip("Night / Cave", isNightOrCave) { isNightOrCave = !isNightOrCave }
                    ToggleFlagChip("Water", isWaterEncounter) { isWaterEncounter = !isWaterEncounter }
                    ToggleFlagChip("Already Caught", alreadyCaught) { alreadyCaught = !alreadyCaught }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Turn", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepperButton("−") { if (turnNumber > 1) turnNumber-- }
                        Text(
                            "$turnNumber",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                        StepperButton("+") { if (turnNumber < 20) turnNumber++ }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wild Lv / Your Lv", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepperButton("−") { if (targetLevel > 1) targetLevel-- }
                        Text("$targetLevel", fontFamily = IbmPlexMonoFontFamily, color = IceWhite)
                        StepperButton("+") { if (targetLevel < 100) targetLevel++ }
                        Text("/", color = SlateMuted)
                        StepperButton("−") { if (playerLevel > 1) playerLevel-- }
                        Text("$playerLevel", fontFamily = IbmPlexMonoFontFamily, color = IceWhite)
                        StepperButton("+") { if (playerLevel < 100) playerLevel++ }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Catch rate override: $manualRateOverride / 255",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Slider(
                    value = manualRateOverride.toFloat(),
                    onValueChange = { manualRateOverride = it.toInt().coerceIn(3, 255) },
                    valueRange = 3f..255f
                )
            }
        }
    }

    if (showPicker) {
        FieldSheet(
            title = "Select Target Species",
            subtitle = "Offline catch rates included",
            onDismiss = { showPicker = false },
            accent = ScannerCyan
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name or #ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            val matches = remember(allPokemon, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) allPokemon.take(60)
                else allPokemon.filter {
                    it.displayName.lowercase().contains(q) || it.id.toString() == q
                }.take(60)
            }
            LazyColumn(modifier = Modifier.height(340.dp)) {
                items(matches, key = { it.id }) { p ->
                    LedgerRow(
                        title = "${p.displayName}",
                        subtitle = "#${p.id.toString().padStart(3, '0')} · Rate ${CaptureRateEngine.estimateCatchRate(p.id, p.bst)}",
                        leading = {
                            PokemonArtwork(artworkUrlFor(p.id, shinyMode), p.displayName, 36.dp)
                        },
                        onClick = {
                            selectedId = p.id
                            manualRateOverride = CaptureRateEngine.estimateCatchRate(p.id, p.bst)
                            throwSerial = 0
                            lastThrow = null
                            showPicker = false
                        }
                    )
                }
            }
        }
    }

    if (showSaveSheet) {
        var nickname by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var boxName by remember { mutableStateOf("Box 1") }
        FieldSheet(
            title = "Store in PC Box",
            subtitle = "${species?.displayName ?: "Pokemon"} · Lv.$targetLevel · ${selectedBall.displayName}",
            onDismiss = { showSaveSheet = false },
            accent = TacticalEmerald
        ) {
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Nickname (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Caught location / Habitat Zone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Box 1", "Box 2", "Box 3", "Box 4").forEach { box ->
                    ToggleFlagChip(box, boxName == box) { boxName = box }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val startLoyalty = when (selectedBall) {
                        PokeBallType.FRIEND -> 90
                        PokeBallType.LUXURY -> 80
                        else -> 70
                    }
                    onAddCatchToPcBox(
                        PcBoxEntry(
                            pokemonId = selectedId,
                            speciesName = species?.displayName ?: "Pokemon #$selectedId",
                            nickname = nickname,
                            level = targetLevel,
                            isShiny = shinyMode,
                            ballName = selectedBall.displayName,
                            caughtLocation = location,
                            boxName = boxName,
                            loyalty = startLoyalty
                        )
                    )
                    showSaveSheet = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save to $boxName")
            }
        }
    }
}

@Composable
private fun ToggleFlagChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) ScannerCyan else TacticalPanel,
        border = BorderStroke(1.dp, if (active) ScannerCyan else TacticalBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) DarkInk else IceWhite,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun StepperButton(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = TacticalPanel,
        border = BorderStroke(1.dp, TacticalBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.size(width = 36.dp, height = 34.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = IceWhite)
        }
    }
}

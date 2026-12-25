package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.EncounterSlot
import com.example.domain.PokeType
import com.example.domain.RegionNamingCulture
import com.example.domain.RegionSizePreset
import com.example.domain.RolledEncounter
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorldConfig
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenerateWorldDialog(
    onDismiss: () -> Unit,
    onGenerate: (TtrpgWorldConfig) -> Unit
) {
    var name by remember { mutableStateOf("Kuroba World") }
    var seedText by remember { mutableStateOf((100000L..999999L).random().toString()) }
    var regionCount by remember { mutableIntStateOf(3) }
    var sizePreset by remember { mutableStateOf(RegionSizePreset.STANDARD) }
    var preferredCulture by remember { mutableStateOf<RegionNamingCulture?>(null) }
    var allowedGens by remember { mutableStateOf((1..9).toSet()) }
    var shrineDensity by remember { mutableIntStateOf(2) }
    var roamingCount by remember { mutableIntStateOf(2) }
    var includeUrban by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(4.dp)).border(1.5.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Generate World Atlas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = IceWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dialog", tint = SlateMuted)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("World Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("atlas_world_name_input")
                )

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { v -> seedText = v.filter { it.isDigit() || it == '-' }.take(12) },
                        label = { Text("World Seed") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { seedText = Random.nextLong(10000L, 9999999L).toString() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Randomize seed", tint = ScannerCyan)
                    }
                }

                Column {
                    Text("Linked Regions: $regionCount", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    Slider(
                        value = regionCount.toFloat(),
                        onValueChange = { regionCount = it.toInt() },
                        valueRange = 2f..6f,
                        steps = 3
                    )
                }

                Text("Region Size", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RegionSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = sizePreset == preset,
                            onClick = { sizePreset = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Text("Naming Style", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FilterChip(
                        selected = preferredCulture == null,
                        onClick = { preferredCulture = null },
                        label = { Text("Mixed Per Region") }
                    )
                    RegionNamingCulture.entries.forEach { culture ->
                        FilterChip(
                            selected = preferredCulture == culture,
                            onClick = { preferredCulture = culture },
                            label = { Text(culture.displayName) }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pokémon Generations", style = MaterialTheme.typography.labelLarge, color = IceWhite)
                    TextButton(onClick = { allowedGens = if (allowedGens.size == 9) setOf(1, 2, 3) else (1..9).toSet() }) {
                        Text(if (allowedGens.size == 9) "Classic 1–3" else "All 1–9")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..9).forEach { gen ->
                        val active = gen in allowedGens
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) allowedGens - gen else allowedGens + gen
                                if (next.isNotEmpty()) allowedGens = next
                            },
                            label = { Text("G$gen") }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shrines / Region: $shrineDensity", style = MaterialTheme.typography.labelMedium, color = SlateLight)
                        Slider(value = shrineDensity.toFloat(), onValueChange = { shrineDensity = it.toInt() }, valueRange = 1f..4f, steps = 2)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Roamers / Region: $roamingCount", style = MaterialTheme.typography.labelMedium, color = SlateLight)
                        Slider(value = roamingCount.toFloat(), onValueChange = { roamingCount = it.toInt() }, valueRange = 0f..4f, steps = 3)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Urban City Districts", style = MaterialTheme.typography.bodyMedium, color = IceWhite, fontWeight = FontWeight.SemiBold)
                        Text("Paint city tiles around major hubs for urban spawns", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                    Switch(checked = includeUrban, onCheckedChange = { includeUrban = it })
                }

                Button(
                    onClick = {
                        val parsedSeed = seedText.toLongOrNull() ?: Random.nextLong(10000L, 9999999L)
                        onGenerate(
                            TtrpgWorldConfig(
                                worldName = name.trim().ifBlank { "Kuroba World" },
                                seed = parsedSeed,
                                regionCount = regionCount,
                                sizePreset = sizePreset,
                                allowedGenerations = allowedGens,
                                shrineDensity = shrineDensity,
                                roamingPerRegion = roamingCount,
                                includeUrban = includeUrban,
                                preferredNamingCulture = preferredCulture
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("atlas_confirm_generate_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create World", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TileInspectorDialog(
    region: TtrpgRegion,
    tileX: Int,
    tileY: Int,
    table: List<EncounterSlot>,
    lastRoll: RolledEncounter?,
    shinyMode: Boolean,
    habitatZone: com.example.domain.HabitatZone? = null,
    isBorderTile: Boolean = false,
    season: com.example.domain.WorldSeason = com.example.domain.WorldSeason.SPRING,
    onRoll: () -> Unit,
    onDropPinHere: () -> Unit,
    onOpenDossier: (Int) -> Unit,
    onSendToArena: (Int, Int) -> Unit,
    onLaunchPack: (List<Int>, Int, String) -> Unit = { ids, lv, _ -> ids.firstOrNull()?.let { onSendToArena(it, lv) } },
    onLogDiscovery: (String) -> Unit = {},
    onOpenCaptureCalc: () -> Unit = {},
    wallet: com.example.domain.SessionWalletSnapshot? = null,
    lastCatch: com.example.domain.WildCatchOutcome? = null,
    isNightOrCave: Boolean = false,
    onThrowWildBall: ((RolledEncounter, com.example.domain.PokeBallType) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val biome = region.biomeAt(tileX, tileY)
    val elev = region.elevationAt(tileX, tileY)
    val hasRiver = region.riverAt(tileX, tileY) > 0
    val hasRoad = region.roadAt(tileX, tileY) > 0
    var forageResult by remember(tileX, tileY, season) { mutableStateOf<com.example.domain.ForagingDrop?>(null) }
    var forageSerial by remember { mutableIntStateOf(0) }
    val inspectContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(tileX, tileY, table.size, shinyMode) {
        val ids = table.map { it.pokemonId }.distinct()
        com.example.ui.components.SpriteRequestFactory.prefetchIds(
            context = inspectContext,
            pokemonIds = ids,
            shiny = shinyMode,
            bucket = com.example.ui.components.SpriteRequestFactory.SizeBucket.ICON
        )
    }

    com.example.ui.components.FieldSheet(
        title = habitatZone?.name ?: biome.displayName,
        subtitle = "${biome.displayName} · ($tileX, $tileY) · ${elev}m · ${season.displayName}",
        accent = Color(biome.dayColorArgb),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (habitatZone != null) {
                com.example.ui.components.LcdWell(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Connected Habitat · ${habitatZone.tileCount} tiles",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TacticalEmerald
                                )
                                Text(
                                    if (isBorderTile) "Border tile — neighbor species drift in" else "Shared roster across connected terrain",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted
                                )
                            }
                            if (isBorderTile) InfoPill("Border")
                        }
                        val mc = habitatZone.microClimate
                        val fc = habitatZone.foodChain
                        if (mc != null || fc != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (mc != null) {
                                    Text(
                                        mc.summaryLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ScannerCyan,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                }
                                if (fc != null) {
                                    val chainAccent = when (fc.statusLabel) {
                                        "Apex-Dominated" -> SensorCrimson
                                        "Predator-Heavy" -> TacticalAmber
                                        "Balanced Web" -> TacticalEmerald
                                        else -> ScannerCyan
                                    }
                                    com.example.ui.components.HardwareBadge(
                                        label = fc.statusLabel,
                                        accent = chainAccent
                                    )
                                }
                            }
                        }
                        habitatZone.warnings.forEach { warning ->
                            val isCritical = warning.contains("Apex", ignoreCase = true) ||
                                warning.contains("Predator", ignoreCase = true)
                            Text(
                                text = "! $warning",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCritical) SensorCrimson else TacticalAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Text(biome.description, style = MaterialTheme.typography.bodySmall, color = SlateLight)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoPill("Move ×${biome.moveCost}")
                if (hasRiver) InfoPill("Fresh River")
                if (hasRoad) InfoPill(if (biome.isWater) "Ferry / Bridge" else "Marked Route")
                InfoPill(season.shortLabel)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onRoll,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_roll_encounter_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Roll Wild", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        forageSerial++
                        forageResult = com.example.domain.ForagingLootTable.roll(
                            biome = biome,
                            season = season,
                            seed = System.nanoTime() + forageSerial * 31L
                        )
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.height(48.dp).testTag("atlas_forage_btn")
                ) {
                    Text("Forage", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onDropPinHere,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("+ Pin", maxLines = 1)
                }
            }

            forageResult?.let { drop ->
                com.example.ui.components.LcdWell(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Foraged: ${drop.itemName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = IceWhite
                            )
                            Text(
                                "${drop.category} · ${drop.effect}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                        com.example.ui.components.HardwareBadge(
                            label = drop.rarity.label,
                            accent = when (drop.rarity) {
                                com.example.domain.ForagingRarity.RARE -> TacticalAmber
                                com.example.domain.ForagingRarity.UNCOMMON -> ScannerCyan
                                else -> TacticalEmerald
                            }
                        )
                    }
                }
            }

            // Quick GM Pack / Log / Capture actions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val packIds = table.shuffled().take(2).map { it.pokemonId }
                        val avgLv = ((table.firstOrNull()?.minLevel ?: 12) + (table.firstOrNull()?.maxLevel ?: 16)) / 2
                        if (packIds.isNotEmpty()) {
                            onLaunchPack(packIds, avgLv, "${biome.shortLabel} Pack")
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Pack Fight", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onLogDiscovery(habitatZone?.name ?: biome.displayName) },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Log", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenCaptureCalc,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Catch %", maxLines = 1)
                }
            }

            AnimatedVisibility(visible = lastRoll != null, enter = fadeIn() + scaleIn(initialScale = 0.94f)) {
                lastRoll?.let { roll ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = if (roll.isShiny) com.example.ui.theme.LocalDexColors.current.amberContainer else TacticalPanel
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PokemonArtwork(
                                    url = artworkUrlFor(roll.pokemonId, roll.isShiny || shinyMode),
                                    contentDescription = roll.displayName,
                                    size = 54.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            "${roll.displayName} Lv.${roll.level}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = IceWhite
                                        )
                                        if (roll.isShiny) {
                                            Icon(Icons.Rounded.Grade, contentDescription = "Shiny", tint = TacticalAmber, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text("${roll.rarityLabel} · Gen ${roll.generation}${if (roll.isShiny) " · SHINY" else ""}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        roll.types.forEach { TypeBadge(it, compact = true) }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onOpenDossier(roll.pokemonId) }, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("Dex Entry")
                                }
                                Button(
                                    onClick = { onSendToArena(roll.pokemonId, roll.level) },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk)
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Battle")
                                }
                            }

                            if (onThrowWildBall != null && wallet != null) {
                                val ballChoices = remember(wallet.bagCounts) {
                                    val core = listOf(
                                        com.example.domain.PokeBallType.POKE,
                                        com.example.domain.PokeBallType.GREAT,
                                        com.example.domain.PokeBallType.ULTRA
                                    )
                                    val extras = com.example.domain.PokeBallType.entries.filter { b ->
                                        b !in core && wallet.countOf(com.example.domain.SessionWalletSnapshot.itemKey(b.displayName)) > 0
                                    }
                                    core + extras
                                }
                                var selectedBall by remember(roll.pokemonId, roll.level) {
                                    mutableStateOf(
                                        ballChoices.firstOrNull {
                                            wallet.countOf(com.example.domain.SessionWalletSnapshot.itemKey(it.displayName)) > 0
                                        } ?: com.example.domain.PokeBallType.POKE
                                    )
                                }
                                val ownedCount = wallet.countOf(com.example.domain.SessionWalletSnapshot.itemKey(selectedBall.displayName))
                                val previewOdds = remember(roll.pokemonId, roll.level, selectedBall, isNightOrCave, biome) {
                                    com.example.domain.CaptureRateEngine.calculate(
                                        com.example.domain.CaptureInput(
                                            pokemonId = roll.pokemonId,
                                            speciesName = roll.displayName,
                                            baseCatchRate = com.example.domain.CaptureRateEngine.estimateCatchRate(roll.pokemonId),
                                            types = roll.types,
                                            hpPercent = 100,
                                            ball = selectedBall,
                                            turnNumber = 1,
                                            isNightOrCave = isNightOrCave ||
                                                biome == TtrpgBiome.BADLANDS_CANYON ||
                                                biome == TtrpgBiome.ANCIENT_RUINS ||
                                                biome == TtrpgBiome.VICTORY_PASS,
                                            isWaterEncounter = biome.isWater
                                        )
                                    )
                                }
                                HorizontalDivider(color = TacticalBorder)
                                Text(
                                    text = "Throw from Bag · ${String.format(java.util.Locale.US, "%.1f", previewOdds.catchChancePct)}% odds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ScannerCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ballChoices.forEach { ball ->
                                        val count = wallet.countOf(com.example.domain.SessionWalletSnapshot.itemKey(ball.displayName))
                                        FilterChip(
                                            selected = selectedBall == ball,
                                            onClick = { selectedBall = ball },
                                            modifier = Modifier.testTag("atlas_ball_chip_${ball.shortCode.lowercase()}"),
                                            label = {
                                                Text(
                                                    "${ball.shortCode} ×$count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                        )
                                    }
                                }
                                val alreadyCaughtThisRoll = lastCatch?.caught == true &&
                                    lastCatch.speciesId == roll.pokemonId &&
                                    lastCatch.level == roll.level
                                Button(
                                    onClick = { onThrowWildBall(roll, selectedBall) },
                                    enabled = ownedCount > 0 && !alreadyCaughtThisRoll,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("atlas_throw_ball_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TacticalAmber,
                                        contentColor = DarkInk
                                    )
                                ) {
                                    Text(
                                        when {
                                            alreadyCaughtThisRoll -> "Caught!"
                                            ownedCount <= 0 -> "Out of ${selectedBall.displayName}s (Buy at Mart)"
                                            else -> "Throw ${selectedBall.displayName} (×$ownedCount)"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                if (lastCatch != null) {
                                    val bannerColor = if (lastCatch.caught) TacticalEmerald else SensorCrimson
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = bannerColor.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, bannerColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                            .testTag("atlas_catch_result_banner")
                                    ) {
                                        Text(
                                            text = lastCatch.message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = bannerColor,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

                HorizontalDivider(color = TacticalBorder)
                val methods = remember(biome) { com.example.domain.EncounterTableEngine.availableMethods(biome) }
                var selectedMethod by remember(biome) { mutableStateOf(methods.first()) }
                var selectedDayWindow by remember { mutableStateOf(com.example.domain.DayWindow.DAY) }
                val slotPool = remember(table) {
                    table.map { s ->
                        com.example.domain.PokemonSummary(s.pokemonId, s.displayName.lowercase(), s.displayName, s.types)
                    }
                }
                val tileDiff = remember(region.id, tileX, tileY) {
                    com.example.domain.WorldAtlasGenerator.terrainDifficulty(region, tileX, tileY)
                }
                val densityScore = remember(biome, tileDiff, selectedDayWindow) {
                    com.example.domain.EncounterTableEngine.ecologicalDensityScore(biome, tileDiff, com.example.domain.RegionWeather.CLEAR, selectedDayWindow)
                }
                val gen45Slots = remember(biome, selectedMethod, selectedDayWindow, region.id, tileX, tileY, slotPool) {
                    com.example.domain.EncounterTableEngine.buildMethodTable(
                        biome = biome,
                        method = selectedMethod,
                        regionMinLevel = region.minLevel,
                        regionMaxLevel = region.maxLevel,
                        tileDifficulty = tileDiff,
                        dayWindow = selectedDayWindow,
                        weather = com.example.domain.RegionWeather.CLEAR,
                        allPokemon = slotPool,
                        allowedGens = (1..9).toSet(),
                        seed = region.seed xor (tileX * 73856093L) xor (tileY * 19349663L)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (habitatZone != null) habitatZone.name else "Encounter Table",
                        style = MaterialTheme.typography.labelLarge,
                        color = IceWhite
                    )
                    com.example.ui.components.HardwareBadge(
                        label = "DENSITY ${(densityScore * 100).toInt()}%",
                        accent = TacticalEmerald,
                        numeric = true
                    )
                }
                // Method tabs (GRASS / SURF / OLD / GOOD / SUPER)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    methods.forEach { m ->
                        val active = m == selectedMethod
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) ScannerCyan.copy(alpha = 0.22f) else TacticalPanel)
                                .border(1.dp, if (active) ScannerCyan else TacticalBorder, RoundedCornerShape(2.dp))
                                .clickable { selectedMethod = m },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                m.shortLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) ScannerCyan else SlateLight,
                                maxLines = 1
                            )
                        }
                    }
                }
                // Time-of-day tabs (MORN / DAY / NIGHT)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.example.domain.DayWindow.entries.forEach { dw ->
                        val active = dw == selectedDayWindow
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) TacticalAmber.copy(alpha = 0.22f) else TacticalPanel)
                                .border(1.dp, if (active) TacticalAmber else TacticalBorder, RoundedCornerShape(2.dp))
                                .clickable { selectedDayWindow = dw },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                dw.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) TacticalAmber else SlateLight,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    "${selectedMethod.displayLabel} · ${com.example.domain.EncounterTableEngine.formatRateSignature(selectedMethod)}${if (tileDiff < 0.25f) "· Starter-safe" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted
                )
                val slotById = remember(table) { table.associateBy { it.pokemonId } }
                gen45Slots.forEach { slot ->
                    val eco = slotById[slot.pokemonId]
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { onOpenDossier(slot.pokemonId) }
                            .padding(horizontal = 4.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PokemonArtwork(url = artworkUrlFor(slot.pokemonId, shinyMode), contentDescription = slot.displayName, size = 34.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(slot.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = IceWhite, maxLines = 1)
                                if (slot.isTimeExclusive) com.example.ui.components.HardwareBadge("TIME", TacticalAmber)
                                if (slot.isEndemic) com.example.ui.components.HardwareBadge("ENDEMIC", TacticalEmerald)
                                if (slot.isMigrating) com.example.ui.components.HardwareBadge("MIGR", ScannerCyan)
                            }
                            val ecoMeta = buildString {
                                append("G${slot.generation} · Lv ${slot.minLevel}–${slot.maxLevel} · ${slot.rarityLabel}")
                                if (eco != null && eco.trophicRole.isNotBlank()) append(" · ${eco.trophicRole}")
                            }
                            Text(ecoMeta, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            if (eco != null && (eco.ecologyReason.isNotBlank() || eco.nicheTags.isNotEmpty())) {
                                val detailText = buildString {
                                    if (eco.ecologyReason.isNotBlank()) append(eco.ecologyReason)
                                    if (eco.nicheTags.isNotEmpty()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(eco.nicheTags.joinToString(" / "))
                                    }
                                }
                                Text(detailText, style = MaterialTheme.typography.labelSmall, color = ScannerCyan, maxLines = 2)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(TacticalPanel)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((slot.ratePercent / 70f).coerceIn(0.04f, 1f))
                                        .height(4.dp)
                                        .background(if (slot.ratePercent >= 20) TacticalEmerald else if (slot.ratePercent >= 5) ScannerCyan else TacticalAmber)
                                )
                            }
                        }
                        com.example.ui.components.HardwareBadge(
                            label = "${slot.ratePercent}%",
                            accent = if (slot.ratePercent >= 20) TacticalEmerald else if (slot.ratePercent >= 5) ScannerCyan else TacticalAmber,
                            numeric = true
                        )
                    }
                }
                if (gen45Slots.isEmpty()) table.forEach { slot ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenDossier(slot.pokemonId) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PokemonArtwork(url = artworkUrlFor(slot.pokemonId, shinyMode), contentDescription = slot.displayName, size = 34.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(slot.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = IceWhite)
                            val ecoMeta = buildString {
                                append("G${slot.generation} · Lv ${slot.minLevel}–${slot.maxLevel}")
                                if (slot.trophicRole.isNotBlank()) append(" · ${slot.trophicRole}")
                            }
                            Text(ecoMeta, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            if (slot.ecologyReason.isNotBlank() || slot.nicheTags.isNotEmpty()) {
                                val detailText = buildString {
                                    if (slot.ecologyReason.isNotBlank()) append(slot.ecologyReason)
                                    if (slot.nicheTags.isNotEmpty()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(slot.nicheTags.joinToString(" / "))
                                    }
                                }
                                Text(detailText, style = MaterialTheme.typography.labelSmall, color = ScannerCyan, maxLines = 2)
                            }
                        }
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                .background(
                                    when (slot.rarityLabel) {
                                        "Outbreak" -> TacticalAmber.copy(alpha = 0.22f)
                                        "Nearby" -> TacticalEmerald.copy(alpha = 0.16f)
                                        "Rare" -> SensorCrimson.copy(alpha = 0.14f)
                                        "Uncommon" -> ScannerCyan.copy(alpha = 0.14f)
                                        else -> TacticalPanel
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                slot.rarityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (slot.rarityLabel) {
                                    "Outbreak" -> TacticalAmber
                                    "Nearby" -> TacticalEmerald
                                    "Rare" -> SensorCrimson
                                    "Uncommon" -> ScannerCyan
                                    else -> SlateLight
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinEditorDialog(
    initialPin: TtrpgPin,
    isNew: Boolean,
    onSave: (TtrpgPin) -> Unit,
    onDelete: (() -> Unit)? = null,
    onOpenPokemon: (Int) -> Unit,
    onBattlePokemon: (Int, Int) -> Unit,
    onExploreDungeon: (() -> Unit)? = null,
    pantheonSummary: com.example.domain.PantheonSetSummary? = null,
    onJumpToSibling: ((regionId: String, tx: Int, ty: Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var title by remember(initialPin.id) { mutableStateOf(initialPin.title) }
    var category by remember(initialPin.id) { mutableStateOf(initialPin.category) }
    var specialty by remember(initialPin.id) { mutableStateOf(initialPin.specialtyType) }
    var level by remember(initialPin.id) { mutableIntStateOf(initialPin.recommendedLevel) }
    var note by remember(initialPin.id) { mutableStateOf(initialPin.note) }
    var discovered by remember(initialPin.id) { mutableStateOf(initialPin.discovered) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(4.dp)).border(1.5.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(category.colorArgb)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(category.code.take(1), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(if (isNew) "New Map Pin" else "Edit Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SlateMuted)
                    }
                }

                if (initialPin.linkedPokemonIds.isNotEmpty()) {
                    val linkedId = initialPin.linkedPokemonIds.first()
                    Surface(shape = RoundedCornerShape(3.dp), color = TacticalPanel, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PokemonArtwork(url = artworkUrlFor(linkedId, false), contentDescription = "Linked Pokémon", size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Featured Encounter #$linkedId", style = MaterialTheme.typography.labelLarge, color = IceWhite, fontWeight = FontWeight.Bold)
                                Text("Recommended Lv.$level", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            TextButton(onClick = { onOpenPokemon(linkedId) }) { Text("Dex") }
                            TextButton(onClick = { onBattlePokemon(linkedId, level) }) { Text("Fight", color = SensorCrimson) }
                        }
                    }
                }

                if (pantheonSummary != null) {
                    com.example.ui.components.LcdWell(
                        modifier = Modifier.fillMaxWidth().testTag("atlas_pantheon_set_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    pantheonSummary.def.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TacticalAmber
                                )
                                com.example.ui.components.HardwareBadge(
                                    label = "${pantheonSummary.discoveredCount}/${pantheonSummary.totalSubordinates} FOUND",
                                    accent = if (pantheonSummary.discoveredCount >= pantheonSummary.totalSubordinates) TacticalEmerald else ScannerCyan,
                                    numeric = true
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                pantheonSummary.placedMembers.forEach { member ->
                                    val isCurrent = member.pinId == initialPin.id
                                    FilterChip(
                                        selected = isCurrent,
                                        onClick = {
                                            onJumpToSibling?.invoke(member.regionId, member.tileX, member.tileY)
                                        },
                                        label = {
                                            Text(
                                                "${if (member.discovered) "Found" else "Unfound"} · ${member.displayName}",
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                            pantheonSummary.placedMaster?.let { master ->
                                val sealStatus = if (pantheonSummary.isMasterUnlocked) {
                                    "Master Unlocked: ${master.displayName}"
                                } else {
                                    "Master Sealed: ${master.displayName} (discover all ${pantheonSummary.totalSubordinates})"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        sealStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pantheonSummary.isMasterUnlocked) TacticalEmerald else TacticalAmber,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onJumpToSibling != null && master.pinId != initialPin.id) {
                                        TextButton(
                                            onClick = { onJumpToSibling(master.regionId, master.tileX, master.tileY) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Locate", color = ScannerCyan)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (onExploreDungeon != null && !isNew) {
                    Button(
                        onClick = onExploreDungeon,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("atlas_pin_explore_dungeon_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk)
                    ) {
                        Text("Explore Floor Map (B1F–B3F)", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, color = SlateLight)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TtrpgPinCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Column {
                    Text("Recommended Level: Lv.$level", style = MaterialTheme.typography.labelMedium, color = SlateLight)
                    Slider(value = level.toFloat(), onValueChange = { level = it.toInt() }, valueRange = 1f..100f)
                }

                if (category == TtrpgPinCategory.GYM) {
                    Text("Gym Type", style = MaterialTheme.typography.labelMedium, color = SlateLight)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PokeType.entries.forEach { t ->
                            FilterChip(selected = specialty == t, onClick = { specialty = t }, label = { Text(t.displayName) })
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("GM / Campaign Notes") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                if (category == TtrpgPinCategory.GYM || category == TtrpgPinCategory.LEAGUE) {
                    val isCleared = com.example.domain.AtlasLeagueSyncEngine.isPinCleared(note)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isCleared) "Stage Cleared (Synced)" else "Stage Active",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCleared) TacticalEmerald else IceWhite
                            )
                            Text(
                                "Auto-syncs with Tools League & Nuzlocke level cap",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                        Switch(
                            checked = isCleared,
                            onCheckedChange = { checked ->
                                note = com.example.domain.AtlasLeagueSyncEngine.withClearedMarker(note, checked)
                                if (checked) discovered = true
                            },
                            modifier = Modifier.testTag("atlas_pin_cleared_switch")
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(if (discovered) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null, tint = if (discovered) TacticalEmerald else TacticalAmber)
                        Text(if (discovered) "Visible to Players" else "Hidden (GM Secret)", style = MaterialTheme.typography.bodyMedium, color = IceWhite)
                    }
                    Switch(checked = discovered, onCheckedChange = { discovered = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onDelete != null && !isNew) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete pin", tint = SensorCrimson)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                initialPin.copy(
                                    title = title.trim().ifBlank { category.label },
                                    category = category,
                                    specialtyType = specialty,
                                    recommendedLevel = level,
                                    note = note.trim(),
                                    discovered = discovered
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                    ) {
                        Text("Save Pin", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoPill(label: String) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(TacticalPanel).padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateLight, fontWeight = FontWeight.SemiBold)
    }
}

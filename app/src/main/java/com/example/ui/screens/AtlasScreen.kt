package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.RolledEncounter
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import com.example.ui.components.TacticalPanelCard
import com.example.ui.map.RegionBitmapRenderer
import com.example.ui.theme.DarkInk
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
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class PinLayerFilter(val label: String) {
    ALL("All"),
    TOWNS("Settlements"),
    GYMS("Gyms"),
    DUNGEONS("Dungeons"),
    SECRETS("Secrets"),
    NOTES("Notes")
}

@Composable
fun AtlasScreen(
    worlds: List<TtrpgWorld>,
    activeWorldId: String?,
    activeRegionId: String?,
    isGenerating: Boolean,
    allPokemon: List<PokemonSummary>,
    darkTheme: Boolean,
    shinyMode: Boolean,
    onSelectWorld: (String?) -> Unit,
    onSelectRegion: (String?) -> Unit,
    onGenerateWorld: (TtrpgWorldConfig) -> Unit,
    onDeleteWorld: (String) -> Unit,
    onImportWorldJson: (String) -> Unit,
    onUpsertPin: (String, TtrpgPin) -> Unit,
    onDeletePin: (String, String) -> Unit,
    onOpenPokemonDossier: (Int) -> Unit,
    onSendEncounterToArena: (Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showGenerateDialog by remember { mutableStateOf(false) }
    var gmView by remember { mutableStateOf(true) }
    var exportPendingJson by remember { mutableStateOf<String?>(null) }

    val activeWorld = remember(worlds, activeWorldId) { worlds.firstOrNull { it.id == activeWorldId } }
    val activeRegion = remember(activeWorld, activeRegionId) {
        activeWorld?.regions?.firstOrNull { it.id == activeRegionId }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                onImportWorldJson(text)
            } ?: onShowMessage("Could not read selected atlas file.")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = exportPendingJson
        exportPendingJson = null
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                onShowMessage("World Atlas exported!")
            }.onFailure {
                onShowMessage("Export failed: ${it.message}")
            }
        }
    }

    BackHandler(enabled = activeRegion != null || activeWorld != null) {
        when {
            activeRegion != null -> onSelectRegion(null)
            activeWorld != null -> onSelectWorld(null)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        when {
            activeWorld != null && activeRegion != null -> {
                RegionMapExplorer(
                    world = activeWorld,
                    region = activeRegion,
                    gmView = gmView,
                    darkTheme = darkTheme,
                    shinyMode = shinyMode,
                    allPokemon = allPokemon,
                    onToggleGmView = { gmView = !gmView },
                    onBackToAtlas = { onSelectRegion(null) },
                    onUpsertPin = { onUpsertPin(activeWorld.id, it) },
                    onDeletePin = { onDeletePin(activeWorld.id, it) },
                    onOpenPokemonDossier = onOpenPokemonDossier,
                    onSendEncounterToArena = onSendEncounterToArena
                )
            }
            activeWorld != null -> {
                WorldAtlasOverview(
                    world = activeWorld,
                    gmView = gmView,
                    darkTheme = darkTheme,
                    onToggleGmView = { gmView = !gmView },
                    onBackToLibrary = { onSelectWorld(null) },
                    onOpenRegion = { onSelectRegion(it) },
                    onExportWorld = {
                        exportPendingJson = WorldAtlasCodec.exportWorld(activeWorld)
                        val safeName = activeWorld.name.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        exportLauncher.launch("dextactics_atlas_${safeName}.json")
                    }
                )
            }
            else -> {
                WorldLibraryView(
                    worlds = worlds,
                    onGenerateClick = { showGenerateDialog = true },
                    onImportClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    onOpenWorld = { onSelectWorld(it) },
                    onExportWorld = { w ->
                        exportPendingJson = WorldAtlasCodec.exportWorld(w)
                        val safeName = w.name.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        exportLauncher.launch("dextactics_atlas_${safeName}.json")
                    },
                    onDeleteWorld = onDeleteWorld
                )
            }
        }

        if (isGenerating) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(18.dp), color = TacticalSurface) {
                    Row(modifier = Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(color = ScannerCyan, modifier = Modifier.size(28.dp))
                        Column {
                            Text("Forging World Atlas…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = IceWhite)
                            Text("Sculpting biomes, rivers, gyms & secret shrines", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                    }
                }
            }
        }
    }

    if (showGenerateDialog) {
        GenerateWorldDialog(
            onDismiss = { showGenerateDialog = false },
            onGenerate = { cfg ->
                showGenerateDialog = false
                onGenerateWorld(cfg)
            }
        )
    }
}

@Composable
private fun WorldLibraryView(
    worlds: List<TtrpgWorld>,
    onGenerateClick: () -> Unit,
    onImportClick: () -> Unit,
    onOpenWorld: (String) -> Unit,
    onExportWorld: (TtrpgWorld) -> Unit,
    onDeleteWorld: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("World Atlas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                Text("Open-world Pokémon TTRPG map generator", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            }
            OutlinedButton(
                onClick = onImportClick,
                modifier = Modifier.height(48.dp).testTag("atlas_import_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import")
            }
        }

        Button(
            onClick = onGenerateClick,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("atlas_generate_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Generate New World Atlas", fontWeight = FontWeight.Bold)
        }

        if (worlds.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = ScannerCyan.copy(alpha = 0.65f), modifier = Modifier.size(64.dp))
                    Text("No saved worlds yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite)
                    Text(
                        "Create a linked multi-region world with illustrated biomes, rivers, cities, gyms, hidden legendary shrines, and all-gen wild encounter tables — saved 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(worlds, key = { it.id }) { world ->
                    TacticalPanelCard(
                        onClick = { onOpenWorld(world.id) },
                        modifier = Modifier.fillMaxWidth().testTag("atlas_world_card_${world.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(ScannerCyan.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, tint = ScannerCyan)
                                    }
                                    Column {
                                        Text(world.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${world.regions.size} Regions · ${world.pins.size} Pins · Seed ${world.seed}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                                IconButton(onClick = { onExportWorld(world) }) {
                                    Icon(Icons.Rounded.Upload, contentDescription = "Export atlas JSON", tint = ScannerCyan)
                                }
                                IconButton(onClick = { onDeleteWorld(world.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete world", tint = SensorCrimson)
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                world.regions.forEach { r ->
                                    Box(
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(TacticalPanel).padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("${r.name} (Lv ${r.minLevel}–${r.maxLevel})", style = MaterialTheme.typography.labelSmall, color = SlateLight)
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

@Composable
private fun WorldAtlasOverview(
    world: TtrpgWorld,
    gmView: Boolean,
    darkTheme: Boolean,
    onToggleGmView: () -> Unit,
    onBackToLibrary: () -> Unit,
    onOpenRegion: (String) -> Unit,
    onExportWorld: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "atlas_link_pulse")
    val dashPhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "dash_phase"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToLibrary) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to worlds", tint = IceWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(world.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${world.regions.size} linked regions · Seed ${world.seed}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
            IconButton(onClick = onToggleGmView) {
                Icon(if (gmView) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle GM view", tint = if (gmView) TacticalAmber else SlateMuted)
            }
            IconButton(onClick = onExportWorld) {
                Icon(Icons.Rounded.Upload, contentDescription = "Export JSON", tint = ScannerCyan)
            }
        }

        // Stylized World Atlas Map
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, TacticalBorder, RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        if (darkTheme) listOf(Color(0xFF0E2540), Color(0xFF15385E), Color(0xFF0E2540))
                        else listOf(Color(0xFF1E578A), Color(0xFF2B76A8), Color(0xFF1C4E7A))
                    )
                )
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val regionById = remember(world.regions) { world.regions.associateBy { it.id } }

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Graticule grid
                val gridColor = Color.White.copy(alpha = 0.08f)
                for (i in 1..5) {
                    val x = size.width * (i / 6f)
                    val y = size.height * (i / 6f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Subtle compass rose in bottom-right
                val cr = Offset(size.width - 54f, size.height - 54f)
                drawCircle(Color.White.copy(alpha = 0.14f), 26f, cr, style = Stroke(2f))
                drawLine(Color.White.copy(alpha = 0.35f), Offset(cr.x, cr.y - 22f), Offset(cr.x, cr.y + 22f), 2f)
                drawLine(Color.White.copy(alpha = 0.35f), Offset(cr.x - 22f, cr.y), Offset(cr.x + 22f, cr.y), 2f)

                // Animated dashed sea/rail/bridge links
                val effect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -dashPhase)
                world.links.forEach { link ->
                    val a = regionById[link.fromRegionId] ?: return@forEach
                    val b = regionById[link.toRegionId] ?: return@forEach
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                        start = Offset(a.atlasX * size.width, a.atlasY * size.height),
                        end = Offset(b.atlasX * size.width, b.atlasY * size.height),
                        strokeWidth = 4f,
                        pathEffect = effect
                    )
                }
            }

            // Tappable Region Cards on the Atlas
            world.regions.forEach { region ->
                val pinCount = world.pins.count { it.regionId == region.id && (gmView || it.discovered) }
                val secretCount = world.pins.count { it.regionId == region.id && it.category.secretByDefault }
                val cx = (region.atlasX * wPx).roundToInt()
                val cy = (region.atlasY * hPx).roundToInt()

                Surface(
                    modifier = Modifier
                        .offset { IntOffset((cx - 125).coerceIn(10, (wPx - 260).toInt().coerceAtLeast(10)), (cy - 64).coerceIn(10, (hPx - 140).toInt().coerceAtLeast(10))) }
                        .width(136.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenRegion(region.id) }
                        .testTag("atlas_region_node_${region.orderIndex}"),
                    color = if (darkTheme) Color(0xEE182638) else Color(0xF5FFFFFF),
                    shadowElevation = 6.dp,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(region.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${region.climate.label} · Lv ${region.minLevel}–${region.maxLevel}", style = MaterialTheme.typography.labelSmall, color = ScannerCyan, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$pinCount POIs${if (gmView && secretCount > 0) " · $secretCount ★" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        }

        // Bottom region quick-strip
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            world.regions.forEach { region ->
                OutlinedButton(onClick = { onOpenRegion(region.id) }, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(region.name, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RegionMapExplorer(
    world: TtrpgWorld,
    region: TtrpgRegion,
    gmView: Boolean,
    darkTheme: Boolean,
    shinyMode: Boolean,
    allPokemon: List<PokemonSummary>,
    onToggleGmView: () -> Unit,
    onBackToAtlas: () -> Unit,
    onUpsertPin: (TtrpgPin) -> Unit,
    onDeletePin: (String) -> Unit,
    onOpenPokemonDossier: (Int) -> Unit,
    onSendEncounterToArena: (Int, Int) -> Unit
) {
    var mapBitmap by remember(region.id, darkTheme) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(region.id, region.seed, darkTheme) {
        mapBitmap = RegionBitmapRenderer.renderCached(region, darkTheme)
    }

    var scale by remember(region.id) { mutableFloatStateOf(1f) }
    var pan by remember(region.id) { mutableStateOf(Offset.Zero) }
    var layerFilter by remember { mutableStateOf(PinLayerFilter.ALL) }
    var dropPinMode by remember { mutableStateOf(false) }

    var inspectedTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastRoll by remember { mutableStateOf<RolledEncounter?>(null) }
    var rollCounter by remember { mutableLongStateOf(1L) }
    var editingPin by remember { mutableStateOf<Pair<TtrpgPin, Boolean>?>(null) } // pin to isNew

    val starterPin = remember(world.pins, region.id) {
        world.pins.firstOrNull { it.regionId == region.id && it.category == TtrpgPinCategory.TOWN }
    }
    val visiblePins = remember(world.pins, region.id, gmView, layerFilter) {
        world.pins.filter { it.regionId == region.id }
            .filter { gmView || it.discovered }
            .filter { pin ->
                when (layerFilter) {
                    PinLayerFilter.ALL -> true
                    PinLayerFilter.TOWNS -> pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP)
                    PinLayerFilter.GYMS -> pin.category in setOf(TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE)
                    PinLayerFilter.DUNGEONS -> pin.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.DANGER)
                    PinLayerFilter.SECRETS -> pin.category in setOf(TtrpgPinCategory.SHRINE, TtrpgPinCategory.ROAMING)
                    PinLayerFilter.NOTES -> pin.category in setOf(TtrpgPinCategory.GM_NOTE, TtrpgPinCategory.QUEST)
                }
            }
    }

    val pulse = rememberInfiniteTransition(label = "secret_beacon")
    val beaconPhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "beacon_phase"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Region Header
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToAtlas) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to atlas", tint = IceWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(region.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${region.climate.label} · Lv ${region.minLevel}–${region.maxLevel} · ${if (gmView) "GM View" else "Player View"}", style = MaterialTheme.typography.labelSmall, color = if (gmView) TacticalAmber else TacticalEmerald)
            }
            IconButton(onClick = onToggleGmView, modifier = Modifier.testTag("atlas_gm_toggle_btn")) {
                Icon(if (gmView) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle GM view", tint = if (gmView) TacticalAmber else SlateMuted)
            }
            IconButton(onClick = { dropPinMode = !dropPinMode }, modifier = Modifier.testTag("atlas_drop_pin_btn")) {
                Icon(Icons.Rounded.AddLocationAlt, contentDescription = "Drop custom pin", tint = if (dropPinMode) SensorCrimson else ScannerCyan)
            }
            IconButton(onClick = { scale = 1f; pan = Offset.Zero }) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset zoom", tint = SlateMuted)
            }
        }

        // Layer Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PinLayerFilter.entries.forEach { f ->
                FilterChip(
                    selected = layerFilter == f,
                    onClick = { layerFilter = f },
                    label = { Text(f.label) }
                )
            }
        }

        AnimatedVisibility(visible = dropPinMode) {
            Box(modifier = Modifier.fillMaxWidth().background(SensorCrimson.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Tap any tile to place a custom GM pin.", style = MaterialTheme.typography.labelMedium, color = SensorCrimson, fontWeight = FontWeight.SemiBold)
            }
        }

        // Interactive 60 FPS Pan & Pinch-Zoom Map Viewport
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(if (darkTheme) Color(0xFF0A192F) else Color(0xFF1D4E89))
        ) {
            val viewW = constraints.maxWidth.toFloat()
            val viewH = constraints.maxHeight.toFloat()
            val aspect = region.width.toFloat() / region.height.toFloat().coerceAtLeast(1f)
            val baseDrawW = min(viewW, viewH * aspect)
            val baseDrawH = baseDrawW / aspect
            val baseLeft = (viewW - baseDrawW) / 2f
            val baseTop = (viewH - baseDrawH) / 2f

            val labelPaint = remember(darkTheme) {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = 24f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    textAlign = android.graphics.Paint.Align.CENTER
                    setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
                }
            }
            val codePaint = remember {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = 18f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    textAlign = android.graphics.Paint.Align.CENTER
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(region.id, viewW, viewH) {
                        detectTransformGestures { centroid, gesturePan, zoomChange, _ ->
                            val newScale = (scale * zoomChange).coerceIn(1f, 6.5f)
                            val appliedZoom = newScale / scale
                            val nextPan = (pan - centroid) * appliedZoom + centroid + gesturePan
                            val maxPanX = (baseDrawW * (newScale - 1f) * 0.65f) + viewW * 0.25f
                            val maxPanY = (baseDrawH * (newScale - 1f) * 0.65f) + viewH * 0.25f
                            scale = newScale
                            pan = Offset(nextPan.x.coerceIn(-maxPanX, maxPanX), nextPan.y.coerceIn(-maxPanY, maxPanY))
                        }
                    }
                    .pointerInput(region.id, visiblePins, dropPinMode, scale, pan) {
                        detectTapGestures { tap ->
                            val drawW = baseDrawW * scale
                            val drawH = baseDrawH * scale
                            val originX = baseLeft * scale + pan.x - (viewW * (scale - 1f) / 2f) + (viewW * (scale - 1f) / 2f) * 0f
                            // Consistent transform anchored at viewport center for base image
                            val imgLeft = (viewW - drawW) / 2f + pan.x
                            val imgTop = (viewH - drawH) / 2f + pan.y
                            val tileW = drawW / region.width
                            val tileH = drawH / region.height

                            if (!dropPinMode) {
                                // Hit-test POIs first in screen coordinates
                                val hit = visiblePins.minByOrNull { pin ->
                                    val px = imgLeft + (pin.tileX + 0.5f) * tileW
                                    val py = imgTop + (pin.tileY + 0.5f) * tileH
                                    hypot((tap.x - px).toDouble(), (tap.y - py).toDouble())
                                }?.takeIf { pin ->
                                    val px = imgLeft + (pin.tileX + 0.5f) * tileW
                                    val py = imgTop + (pin.tileY + 0.5f) * tileH
                                    hypot((tap.x - px).toDouble(), (tap.y - py).toDouble()) <= 44.0
                                }
                                if (hit != null) {
                                    editingPin = hit to false
                                    return@detectTapGestures
                                }
                            }

                            val tx = ((tap.x - imgLeft) / tileW).toInt()
                            val ty = ((tap.y - imgTop) / tileH).toInt()
                            if (region.inBounds(tx, ty)) {
                                if (dropPinMode) {
                                    dropPinMode = false
                                    editingPin = TtrpgPin(
                                        id = "pin_${UUID.randomUUID().toString().take(8)}",
                                        regionId = region.id,
                                        tileX = tx,
                                        tileY = ty,
                                        category = TtrpgPinCategory.GM_NOTE,
                                        title = "New Waypoint",
                                        recommendedLevel = region.minLevel,
                                        discovered = false
                                    ) to true
                                } else {
                                    lastRoll = null
                                    inspectedTile = tx to ty
                                }
                            }
                            @Suppress("UNUSED_EXPRESSION") originX
                        }
                    }
            ) {
                val drawW = baseDrawW * scale
                val drawH = baseDrawH * scale
                val imgLeft = (size.width - drawW) / 2f + pan.x
                val imgTop = (size.height - drawH) / 2f + pan.y
                val tileW = drawW / region.width
                val tileH = drawH / region.height

                mapBitmap?.let { bmp ->
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                    )
                }

                // Draw visible POI markers + pulsing beacons on shrines/roamers
                visiblePins.forEach { pin ->
                    val px = imgLeft + (pin.tileX + 0.5f) * tileW
                    val py = imgTop + (pin.tileY + 0.5f) * tileH
                    if (px < -80f || px > size.width + 80f || py < -80f || py > size.height + 80f) return@forEach

                    val pinColor = Color(pin.category.colorArgb)
                    val radius = (12f + (scale - 1f) * 2.2f).coerceIn(11f, 22f)

                    if (pin.category == TtrpgPinCategory.SHRINE || pin.category == TtrpgPinCategory.ROAMING) {
                        val pulseR = radius + beaconPhase * 22f
                        drawCircle(
                            color = pinColor.copy(alpha = (1f - beaconPhase) * 0.65f),
                            radius = pulseR,
                            center = Offset(px, py),
                            style = Stroke(width = 3f)
                        )
                    }

                    // Drop shadow + border + colored marker disc
                    drawCircle(Color.Black.copy(alpha = 0.35f), radius + 2.5f, Offset(px, py + 2.5f))
                    drawCircle(
                        color = if (!pin.discovered) Color(0xFFFEF3C7) else Color.White,
                        radius = radius + 2.5f,
                        center = Offset(px, py)
                    )
                    drawCircle(pinColor, radius, Offset(px, py))

                    // Center 1-letter glyph
                    codePaint.textSize = (radius * 1.05f).coerceIn(14f, 24f)
                    drawContext.canvas.nativeCanvas.drawText(
                        pin.category.code.take(1),
                        px,
                        py + codePaint.textSize * 0.35f,
                        codePaint
                    )

                    // LOD labels: show major hubs at all zooms; all labels when zoomed in
                    val showLabel = scale >= 1.75f || pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.LEAGUE)
                    if (showLabel) {
                        labelPaint.textSize = (18f + (scale - 1f) * 2.5f).coerceIn(18f, 28f)
                        drawContext.canvas.nativeCanvas.drawText(
                            pin.title,
                            px,
                            py + radius + 20f,
                            labelPaint
                        )
                    }
                }
            }

            if (mapBitmap == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
            }
        }

        // Bottom info strip
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pinch to zoom · Tap any tile to roll encounters", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(
                "${(scale * 100).roundToInt()}% · ${visiblePins.size} pins",
                style = MaterialTheme.typography.labelSmall,
                color = IceWhite,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // Tile Encounter Inspector Sheet
    inspectedTile?.let { (tx, ty) ->
        val difficulty = remember(region.id, tx, ty, starterPin) {
            WorldAtlasGenerator.terrainDifficulty(region, tx, ty, starterPin)
        }
        val table = remember(region.id, tx, ty, allPokemon.size, world.allowedGenerations) {
            PokemonEcologyEngine.buildEncounterTable(
                allPokemon = allPokemon,
                biome = region.biomeAt(tx, ty),
                regionMinLevel = region.minLevel,
                regionMaxLevel = region.maxLevel,
                tileDifficulty = difficulty,
                allowedGens = world.allowedGenerations,
                seed = region.seed xor ((tx * 73856093L) xor (ty * 19349663L))
            )
        }
        TileInspectorDialog(
            region = region,
            tileX = tx,
            tileY = ty,
            table = table,
            lastRoll = lastRoll,
            shinyMode = shinyMode,
            onRoll = {
                rollCounter++
                lastRoll = PokemonEcologyEngine.rollEncounter(
                    table = table,
                    biomeName = region.biomeAt(tx, ty).displayName,
                    seed = System.nanoTime() xor (rollCounter * 9973L)
                )
            },
            onDropPinHere = {
                inspectedTile = null
                editingPin = TtrpgPin(
                    id = "pin_${UUID.randomUUID().toString().take(8)}",
                    regionId = region.id,
                    tileX = tx,
                    tileY = ty,
                    category = TtrpgPinCategory.GM_NOTE,
                    title = "${region.biomeAt(tx, ty).shortLabel} Camp",
                    recommendedLevel = (region.minLevel + (region.maxLevel - region.minLevel) * difficulty).toInt(),
                    discovered = true
                ) to true
            },
            onOpenDossier = { id ->
                inspectedTile = null
                onOpenPokemonDossier(id)
            },
            onSendToArena = { id, lv ->
                inspectedTile = null
                onSendEncounterToArena(id, lv)
            },
            onDismiss = { inspectedTile = null }
        )
    }

    // Pin Editor Dialog
    editingPin?.let { (pin, isNew) ->
        PinEditorDialog(
            initialPin = pin,
            isNew = isNew,
            onSave = { updated ->
                onUpsertPin(updated)
                editingPin = null
            },
            onDelete = if (!isNew) {
                {
                    onDeletePin(pin.id)
                    editingPin = null
                }
            } else null,
            onOpenPokemon = { id ->
                editingPin = null
                onOpenPokemonDossier(id)
            },
            onBattlePokemon = { id, lv ->
                editingPin = null
                onSendEncounterToArena(id, lv)
            },
            onDismiss = { editingPin = null }
        )
    }
}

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
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FogMask
import com.example.domain.LeaderPokemonSlot
import com.example.domain.LocationLoreEngine
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.RolledEncounter
import com.example.domain.TravelPlan
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldTravelPlanner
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
import kotlin.random.Random

private enum class PinLayerFilter(val label: String) {
    ALL("All"),
    TOWNS("Settlements"),
    GYMS("Gyms"),
    DUNGEONS("Dungeons"),
    ROUTES("Routes"),
    SECRETS("Secrets"),
    NOTES("Notes")
}

private enum class AtlasToolMode(val label: String) {
    INSPECT("Inspect"),
    TRAVEL("Travel"),
    FOG("Fog"),
    PIN("Pin")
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
    onUpdateExploration: (String, String, ByteArray, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onChallengeLeader: (String, List<LeaderPokemonSlot>) -> Unit = { _, _ -> },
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
                    onSendEncounterToArena = onSendEncounterToArena,
                    onUpdateExploration = { fog, px, py ->
                        onUpdateExploration(activeWorld.id, activeRegion.id, fog, px, py)
                    },
                    onChallengeLeader = onChallengeLeader,
                    onShowMessage = onShowMessage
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
                            Text("Sculpting smooth coasts, routes, gyms & fog frontiers", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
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
                        "Create a linked multi-region world with sculpted islands, ocean contours, Fog of War, Party Travel planning, Gym Leaders, and all-gen wild encounter tables — saved 100% offline.",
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
                items(worlds, key = { it.id }, contentType = { "world_card" }) { world ->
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
                                        Text("${r.name} · ${r.exploredPercent()}%", style = MaterialTheme.typography.labelSmall, color = SlateLight)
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
    var previews by remember(world.id, darkTheme) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(world.id, darkTheme) {
        val loaded = buildMap {
            world.regions.forEach { r ->
                put(r.id, RegionBitmapRenderer.renderPreviewCached(r, darkTheme))
            }
        }
        previews = loaded
    }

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

        // Crisp Modern Pokémon World Atlas with REAL transparent miniature island previews
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.5.dp, TacticalBorder, RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        if (darkTheme) listOf(Color(0xFF091B30), Color(0xFF103156), Color(0xFF0A203A))
                        else listOf(Color(0xFF165A92), Color(0xFF2282B8), Color(0xFF155184))
                    )
                )
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val regionById = remember(world.regions) { world.regions.associateBy { it.id } }
            val dashEffect = remember(dashPhase) {
                PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -dashPhase)
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Crisp cartographic graticule & ocean longitude curves
                val gridColor = Color.White.copy(alpha = 0.08f)
                for (i in 1..5) {
                    val x = size.width * (i / 6f)
                    val y = size.height * (i / 6f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Stylized compass rose in bottom-right
                val cr = Offset(size.width - 54f, size.height - 54f)
                drawCircle(Color.White.copy(alpha = 0.14f), 28f, cr, style = Stroke(2f))
                drawCircle(Color.White.copy(alpha = 0.28f), 14f, cr, style = Stroke(1.2f))
                drawLine(Color.White.copy(alpha = 0.45f), Offset(cr.x, cr.y - 26f), Offset(cr.x, cr.y + 26f), 2.2f)
                drawLine(Color.White.copy(alpha = 0.45f), Offset(cr.x - 26f, cr.y), Offset(cr.x + 26f, cr.y), 2.2f)

                // Animated Sea Lane / Sky Rail / Great Bridge links
                world.links.forEach { link ->
                    val a = regionById[link.fromRegionId] ?: return@forEach
                    val b = regionById[link.toRegionId] ?: return@forEach
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.88f),
                        start = Offset(a.atlasX * size.width, a.atlasY * size.height),
                        end = Offset(b.atlasX * size.width, b.atlasY * size.height),
                        strokeWidth = 4.2f,
                        pathEffect = dashEffect
                    )
                }
            }

            // Real sculpted miniature island nodes floating in the ocean
            val nodeCardBg = if (darkTheme) Color(0xEE111827) else Color(0xF6FFFFFF)
            val nodeCardBorder = TacticalBorder
            world.regions.forEach { region ->
                val pinCount = world.pins.count { it.regionId == region.id && (gmView || it.discovered) }
                val secretCount = world.pins.count { it.regionId == region.id && it.category.secretByDefault }
                val cx = (region.atlasX * wPx).roundToInt()
                val cy = (region.atlasY * hPx).roundToInt()
                val previewBmp = previews[region.id]

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (cx - 145).coerceIn(10, (wPx - 295).toInt().coerceAtLeast(10)),
                                (cy - 120).coerceIn(10, (hPx - 220).toInt().coerceAtLeast(10))
                            )
                        }
                        .width(156.dp)
                        .clickable { onOpenRegion(region.id) }
                        .testTag("atlas_region_node_${region.orderIndex}")
                ) {
                    if (previewBmp != null) {
                        Image(
                            bitmap = previewBmp,
                            contentDescription = "${region.name} island preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(78.dp)
                        )
                    } else {
                        Spacer(Modifier.height(72.dp))
                    }
                    Surface(
                        color = nodeCardBg,
                        shadowElevation = 6.dp,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, nodeCardBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(region.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TacticalEmerald.copy(alpha = 0.16f)).padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text("${region.exploredPercent()}%", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = TacticalEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                "${region.silhouette.label} · Lv ${region.minLevel}–${region.maxLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerCyan,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$pinCount POIs · ${region.routeLabels.size} Rts${if (gmView && secretCount > 0) " · $secretCount ★" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                fontSize = 10.sp
                            )
                        }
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
                    Text("${region.name} (${region.exploredPercent()}%)", maxLines = 1)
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
    onSendEncounterToArena: (Int, Int) -> Unit,
    onUpdateExploration: (ByteArray, Int, Int) -> Unit,
    onChallengeLeader: (String, List<LeaderPokemonSlot>) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var mapBitmap by remember(region.id, darkTheme) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(region.id, region.seed, darkTheme) {
        mapBitmap = RegionBitmapRenderer.renderCached(region, darkTheme)
    }

    // Local fast state for Fog of War and Party Token (synced cleanly to Room)
    var localFog by remember(region.id) { mutableStateOf(region.fogOfWar) }
    var partyX by remember(region.id) { mutableIntStateOf(region.partyX.coerceIn(0, (region.width - 1).coerceAtLeast(0))) }
    var partyY by remember(region.id) { mutableIntStateOf(region.partyY.coerceIn(0, (region.height - 1).coerceAtLeast(0))) }
    var fogRevision by remember(region.id) { mutableIntStateOf(0) }

    val workingRegion = remember(region, localFog, partyX, partyY) {
        region.copy(fogOfWar = localFog, partyX = partyX, partyY = partyY)
    }
    val fogBitmap = remember(region.id, fogRevision, gmView, darkTheme) {
        RegionBitmapRenderer.renderFogBitmap(workingRegion, gmView, darkTheme)
    }
    val exploredPct = remember(region.id, fogRevision) {
        FogMask.exploredPercent(localFog, region.width * region.height)
    }

    var scale by remember(region.id) { mutableFloatStateOf(1f) }
    var pan by remember(region.id) { mutableStateOf(Offset.Zero) }
    var layerFilter by remember { mutableStateOf(PinLayerFilter.ALL) }
    var toolMode by remember { mutableStateOf(AtlasToolMode.INSPECT) }
    var fogRevealMode by remember { mutableStateOf(true) }
    var fogBrushRadius by remember { mutableIntStateOf(2) }
    var showDirectory by remember { mutableStateOf(false) }

    // Travel planner state
    var activePlan by remember(region.id) { mutableStateOf<TravelPlan?>(null) }
    var planStepIdx by remember(region.id) { mutableIntStateOf(0) }

    // Dialog states
    var inspectedTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastRoll by remember { mutableStateOf<RolledEncounter?>(null) }
    var rollCounter by remember { mutableLongStateOf(1L) }
    var dossierPin by remember { mutableStateOf<TtrpgPin?>(null) }
    var editingPin by remember { mutableStateOf<Pair<TtrpgPin, Boolean>?>(null) }

    LaunchedEffect(gmView) {
        if (!gmView && toolMode == AtlasToolMode.FOG) toolMode = AtlasToolMode.INSPECT
    }

    val starterPin = remember(world.pins, region.id) {
        world.pins.firstOrNull { it.regionId == region.id && it.category == TtrpgPinCategory.TOWN }
    }
    val regionPins = remember(world.pins, region.id) {
        world.pins.filter { it.regionId == region.id }
    }
    val visiblePins = remember(regionPins, gmView, layerFilter) {
        regionPins
            .filter { gmView || it.discovered }
            .filter { pin ->
                when (layerFilter) {
                    PinLayerFilter.ALL -> true
                    PinLayerFilter.TOWNS -> pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP)
                    PinLayerFilter.GYMS -> pin.category in setOf(TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE)
                    PinLayerFilter.DUNGEONS -> pin.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.DANGER)
                    PinLayerFilter.ROUTES -> pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.LEAGUE)
                    PinLayerFilter.SECRETS -> pin.category in setOf(TtrpgPinCategory.SHRINE, TtrpgPinCategory.ROAMING)
                    PinLayerFilter.NOTES -> pin.category in setOf(TtrpgPinCategory.GM_NOTE, TtrpgPinCategory.QUEST)
                }
            }
    }
    val showRoutes = layerFilter == PinLayerFilter.ALL || layerFilter == PinLayerFilter.ROUTES

    fun commitExploration(nextFog: ByteArray, nextPx: Int, nextPy: Int) {
        localFog = nextFog
        partyX = nextPx
        partyY = nextPy
        fogRevision++
        onUpdateExploration(nextFog, nextPx, nextPy)
    }

    fun movePartyAndReveal(tx: Int, ty: Int, revealRadius: Int = 3) {
        val nextFog = FogMask.paintCircle(localFog, region.width, region.height, tx, ty, revealRadius, reveal = true)
        commitExploration(nextFog, tx, ty)
    }

    val pulse = rememberInfiniteTransition(label = "atlas_beacon")
    val beaconPhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "beacon_phase"
    )
    val routeDash = remember(beaconPhase) {
        PathEffect.dashPathEffect(floatArrayOf(12f, 8f), -beaconPhase * 40f)
    }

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
                Text(
                    "${region.silhouette.label} · ${region.namingCulture.displayName} · $exploredPct% explored · ${if (gmView) "GM" else "Player"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (gmView) TacticalAmber else TacticalEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { showDirectory = true }, modifier = Modifier.testTag("atlas_directory_btn")) {
                Icon(Icons.Rounded.Search, contentDescription = "Location directory", tint = ScannerCyan)
            }
            IconButton(onClick = onToggleGmView, modifier = Modifier.testTag("atlas_gm_toggle_btn")) {
                Icon(if (gmView) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle GM view", tint = if (gmView) TacticalAmber else SlateMuted)
            }
            IconButton(onClick = { scale = 1f; pan = Offset.Zero }) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset zoom", tint = SlateMuted)
            }
        }

        // Layer Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp),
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

        // Contextual tool banner (Fog brush or Travel hint or Pin hint)
        AnimatedVisibility(visible = toolMode == AtlasToolMode.FOG && gmView) {
            Row(
                modifier = Modifier.fillMaxWidth().background(TacticalPanel).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = fogRevealMode, onClick = { fogRevealMode = true }, label = { Text("Reveal") })
                FilterChip(selected = !fogRevealMode, onClick = { fogRevealMode = false }, label = { Text("Hide") })
                listOf(1 to "S", 2 to "M", 4 to "L").forEach { (r, lbl) ->
                    FilterChip(selected = fogBrushRadius == r, onClick = { fogBrushRadius = r }, label = { Text(lbl) })
                }
                TextButton(onClick = {
                    commitExploration(FogMask.allRevealed(region.width * region.height), partyX, partyY)
                    onShowMessage("Revealed entire region!")
                }) { Text("Reveal All") }
                TextButton(onClick = {
                    val reset = FogMask.paintCircle(FogMask.allHidden(region.width * region.height), region.width, region.height, partyX, partyY, 4, reveal = true)
                    commitExploration(reset, partyX, partyY)
                    onShowMessage("Fog reset around Party")
                }) { Text("Reset") }
            }
        }

        AnimatedVisibility(visible = toolMode == AtlasToolMode.PIN) {
            Box(modifier = Modifier.fillMaxWidth().background(SensorCrimson.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Tap any tile to drop a custom GM pin.", style = MaterialTheme.typography.labelMedium, color = SensorCrimson, fontWeight = FontWeight.SemiBold)
            }
        }

        AnimatedVisibility(visible = toolMode == AtlasToolMode.TRAVEL && activePlan == null) {
            Box(modifier = Modifier.fillMaxWidth().background(ScannerCyan.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Tap any destination tile to plan a route from the Party Token.", style = MaterialTheme.typography.labelMedium, color = ScannerCyan, fontWeight = FontWeight.SemiBold)
            }
        }

        // Interactive 60 FPS Pan & Pinch-Zoom Map Viewport
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(if (darkTheme) Color(0xFF0A1D36) else Color(0xFF15528A))
        ) {
            val viewW = constraints.maxWidth.toFloat()
            val viewH = constraints.maxHeight.toFloat()
            val aspect = region.width.toFloat() / region.height.toFloat().coerceAtLeast(1f)
            val baseDrawW = min(viewW, viewH * aspect)
            val baseDrawH = baseDrawW / aspect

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
            val routeTextPaint = remember {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 16f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    textAlign = android.graphics.Paint.Align.CENTER
                }
            }
            val routeBgPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.FILL } }
            val routeStrokePaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 2.2f } }
            val routeRect = remember { android.graphics.RectF() }

            // Smooth focus callback used by Location Directory
            var pendingFocus by remember { mutableStateOf<Pair<Int, Int>?>(null) }
            LaunchedEffect(pendingFocus) {
                val target = pendingFocus ?: return@LaunchedEffect
                val targetScale = 2.4f
                val drawW = baseDrawW * targetScale
                val drawH = baseDrawH * targetScale
                val normX = (target.first + 0.5f) / region.width - 0.5f
                val normY = (target.second + 0.5f) / region.height - 0.5f
                scale = targetScale
                pan = Offset(-normX * drawW, -normY * drawH)
                pendingFocus = null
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
                    .pointerInput(region.id, visiblePins, toolMode, fogRevealMode, fogBrushRadius, scale, pan, partyX, partyY) {
                        detectTapGestures { tap ->
                            val drawW = baseDrawW * scale
                            val drawH = baseDrawH * scale
                            val imgLeft = (viewW - drawW) / 2f + pan.x
                            val imgTop = (viewH - drawH) / 2f + pan.y
                            val tileW = drawW / region.width
                            val tileH = drawH / region.height
                            val tx = ((tap.x - imgLeft) / tileW).toInt()
                            val ty = ((tap.y - imgTop) / tileH).toInt()

                            when (toolMode) {
                                AtlasToolMode.FOG -> {
                                    if (gmView && region.inBounds(tx, ty)) {
                                        val next = FogMask.paintCircle(localFog, region.width, region.height, tx, ty, fogBrushRadius, fogRevealMode)
                                        commitExploration(next, partyX, partyY)
                                    }
                                }
                                AtlasToolMode.TRAVEL -> {
                                    if (region.inBounds(tx, ty)) {
                                        val plan = WorldTravelPlanner.planRoute(workingRegion, partyX, partyY, tx, ty)
                                        if (plan != null) {
                                            activePlan = plan
                                            planStepIdx = 0
                                        } else {
                                            onShowMessage("No reachable path to that tile.")
                                        }
                                    }
                                }
                                AtlasToolMode.PIN -> {
                                    if (region.inBounds(tx, ty)) {
                                        toolMode = AtlasToolMode.INSPECT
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
                                    }
                                }
                                AtlasToolMode.INSPECT -> {
                                    val hit = visiblePins.minByOrNull { pin ->
                                        val px = imgLeft + (pin.tileX + 0.5f) * tileW
                                        val py = imgTop + (pin.tileY + 0.5f) * tileH
                                        hypot((tap.x - px).toDouble(), (tap.y - py).toDouble())
                                    }?.takeIf { pin ->
                                        val px = imgLeft + (pin.tileX + 0.5f) * tileW
                                        val py = imgTop + (pin.tileY + 0.5f) * tileH
                                        hypot((tap.x - px).toDouble(), (tap.y - py).toDouble()) <= 46.0
                                    }
                                    if (hit != null) {
                                        val hasDossier = hit.category in setOf(
                                            TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE,
                                            TtrpgPinCategory.CITY, TtrpgPinCategory.TOWN,
                                            TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP
                                        )
                                        if (hasDossier) {
                                            dossierPin = hit
                                        } else {
                                            editingPin = hit to false
                                        }
                                    } else if (region.inBounds(tx, ty)) {
                                        lastRoll = null
                                        inspectedTile = tx to ty
                                    }
                                }
                            }
                        }
                    }
            ) {
                val drawW = baseDrawW * scale
                val drawH = baseDrawH * scale
                val imgLeft = (size.width - drawW) / 2f + pan.x
                val imgTop = (size.height - drawH) / 2f + pan.y
                val tileW = drawW / region.width
                val tileH = drawH / region.height

                // 1. Crisp rounded-coastline terrain bitmap
                mapBitmap?.let { bmp ->
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                    )
                }

                // 2. Fog of War mist overlay
                drawImage(
                    image = fogBitmap,
                    dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                )

                // 3. Planned Travel Route (animated marching path line)
                activePlan?.let { plan ->
                    if (plan.path.size >= 2) {
                        val path = Path().apply {
                            val first = plan.path.first()
                            moveTo(imgLeft + (first.x + 0.5f) * tileW, imgTop + (first.y + 0.5f) * tileH)
                            for (i in 1 until plan.path.size) {
                                val st = plan.path[i]
                                lineTo(imgLeft + (st.x + 0.5f) * tileW, imgTop + (st.y + 0.5f) * tileH)
                            }
                        }
                        drawPath(path, Color.Black.copy(alpha = 0.45f), style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(path, Color(0xFF38BDF8), style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = routeDash))
                        val dest = plan.path.last()
                        drawCircle(Color(0xFF38BDF8), 10f, Offset(imgLeft + (dest.x + 0.5f) * tileW, imgTop + (dest.y + 0.5f) * tileH))
                        drawCircle(Color.White, 5f, Offset(imgLeft + (dest.x + 0.5f) * tileW, imgTop + (dest.y + 0.5f) * tileH))
                    }
                }

                // 4. Numbered Route Plaques
                if (showRoutes && region.routeLabels.isNotEmpty()) {
                    val nativeCanvas = drawContext.canvas.nativeCanvas
                    val showAllRoutes = layerFilter == PinLayerFilter.ROUTES || scale >= 1.35f
                    region.routeLabels.forEachIndexed { idx, rl ->
                        if (!gmView && !workingRegion.isExplored(rl.tileX, rl.tileY)) return@forEachIndexed
                        if (!showAllRoutes && idx % 2 != 0 && !rl.name.contains("Victory", ignoreCase = true)) return@forEachIndexed
                        val rx = imgLeft + (rl.tileX + 0.5f) * tileW
                        val ry = imgTop + (rl.tileY + 0.5f) * tileH
                        if (rx < -80f || rx > size.width + 80f || ry < -40f || ry > size.height + 40f) return@forEachIndexed

                        val isVictory = rl.name.contains("Victory", ignoreCase = true)
                        val plaqueText = when {
                            isVictory -> "Victory Rd"
                            rl.isSea -> "SR${rl.number}"
                            else -> "R${rl.number}"
                        }
                        val tSize = (15f + (scale - 1f) * 2.2f).coerceIn(14f, 22f)
                        routeTextPaint.textSize = tSize
                        val textW = routeTextPaint.measureText(plaqueText)
                        val padH = 9f
                        val halfH = tSize * 0.72f
                        routeRect.set(rx - textW / 2f - padH, ry - halfH, rx + textW / 2f + padH, ry + halfH)

                        routeBgPaint.color = when {
                            isVictory -> android.graphics.Color.rgb(254, 243, 199)
                            rl.isSea -> android.graphics.Color.rgb(224, 242, 254)
                            else -> android.graphics.Color.argb(244, 255, 255, 255)
                        }
                        routeStrokePaint.color = when {
                            isVictory -> android.graphics.Color.rgb(180, 83, 9)
                            rl.isSea -> android.graphics.Color.rgb(2, 132, 199)
                            else -> android.graphics.Color.rgb(30, 58, 138)
                        }
                        routeTextPaint.color = routeStrokePaint.color

                        nativeCanvas.drawRoundRect(routeRect, halfH, halfH, routeBgPaint)
                        nativeCanvas.drawRoundRect(routeRect, halfH, halfH, routeStrokePaint)
                        nativeCanvas.drawText(plaqueText, rx, ry + tSize * 0.34f, routeTextPaint)
                    }
                }

                // 5. Visible POI markers + pulsing beacons
                visiblePins.forEach { pin ->
                    if (!gmView && !workingRegion.isExplored(pin.tileX, pin.tileY) && pin.category != TtrpgPinCategory.TOWN) return@forEach
                    val px = imgLeft + (pin.tileX + 0.5f) * tileW
                    val py = imgTop + (pin.tileY + 0.5f) * tileH
                    if (px < -80f || px > size.width + 80f || py < -80f || py > size.height + 80f) return@forEach

                    val pinColor = Color(pin.category.colorArgb)
                    val radius = (12f + (scale - 1f) * 2.2f).coerceIn(11f, 22f)
                    if (pin.category == TtrpgPinCategory.SHRINE || pin.category == TtrpgPinCategory.ROAMING) {
                        val pulseR = radius + beaconPhase * 22f
                        drawCircle(pinColor.copy(alpha = (1f - beaconPhase) * 0.65f), pulseR, Offset(px, py), style = Stroke(3f))
                    }
                    drawCircle(Color.Black.copy(alpha = 0.35f), radius + 2.5f, Offset(px, py + 2.5f))
                    drawCircle(if (!pin.discovered) Color(0xFFFEF3C7) else Color.White, radius + 2.5f, Offset(px, py))
                    drawCircle(pinColor, radius, Offset(px, py))

                    codePaint.textSize = (radius * 1.05f).coerceIn(14f, 24f)
                    drawContext.canvas.nativeCanvas.drawText(pin.category.code.take(1), px, py + codePaint.textSize * 0.35f, codePaint)

                    val showLabel = scale >= 1.75f || pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.LEAGUE)
                    if (showLabel) {
                        labelPaint.textSize = (18f + (scale - 1f) * 2.5f).coerceIn(18f, 28f)
                        drawContext.canvas.nativeCanvas.drawText(pin.title, px, py + radius + 20f, labelPaint)
                    }
                }

                // 6. Live pulsing Party Token!
                val ptx = imgLeft + (partyX + 0.5f) * tileW
                val pty = imgTop + (partyY + 0.5f) * tileH
                val pr = (13f + (scale - 1f) * 2.0f).coerceIn(13f, 24f)
                drawCircle(Color(0xFFF59E0B).copy(alpha = (1f - beaconPhase) * 0.8f), pr + beaconPhase * 18f, Offset(ptx, pty), style = Stroke(3.5f))
                drawCircle(Color.Black.copy(alpha = 0.45f), pr + 3f, Offset(ptx, pty + 3f))
                drawCircle(Color.White, pr + 3f, Offset(ptx, pty))
                drawCircle(Color(0xFFE11D48), pr, Offset(ptx, pty))
                drawCircle(Color.White, pr * 0.38f, Offset(ptx, pty))
            }

            if (mapBitmap == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
            }

            // Floating Travel Planner Bar when a route is plotted
            activePlan?.let { plan ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TacticalSurface.copy(alpha = 0.96f),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp)
                        .border(1.dp, ScannerCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Route: ${plan.tileCount} tiles · ${plan.estimatedDays} day${if (plan.estimatedDays == 1f) "" else "s"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IceWhite
                                )
                                Text(
                                    "Cost ${String.format("%.1f", plan.totalMoveCost)} · ${plan.dangerRating}${if (plan.usesWater) " · Sea Crossing" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (plan.dangerRating) {
                                        "Perilous" -> SensorCrimson
                                        "Moderate" -> TacticalAmber
                                        else -> TacticalEmerald
                                    }
                                )
                            }
                            TextButton(onClick = { activePlan = null; planStepIdx = 0 }) {
                                Text("Clear")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val nextIdx = (planStepIdx + 1).coerceAtMost(plan.path.lastIndex)
                                    val step = plan.path[nextIdx]
                                    planStepIdx = nextIdx
                                    movePartyAndReveal(step.x, step.y, revealRadius = 3)
                                    val chance = WorldTravelPlanner.encounterChancePct(workingRegion, step.x, step.y)
                                    if (chance > 0 && Random.nextInt(100) < chance) {
                                        val diff = WorldAtlasGenerator.terrainDifficulty(workingRegion, step.x, step.y, starterPin)
                                        val table = PokemonEcologyEngine.buildEncounterTable(
                                            allPokemon = allPokemon,
                                            biome = workingRegion.biomeAt(step.x, step.y),
                                            regionMinLevel = region.minLevel,
                                            regionMaxLevel = region.maxLevel,
                                            tileDifficulty = diff,
                                            allowedGens = world.allowedGenerations,
                                            seed = System.nanoTime()
                                        )
                                        lastRoll = PokemonEcologyEngine.rollEncounter(table, workingRegion.biomeAt(step.x, step.y).displayName, System.nanoTime())
                                        inspectedTile = step.x to step.y
                                        onShowMessage("Wild encounter on the road!")
                                    }
                                    if (nextIdx >= plan.path.lastIndex) {
                                        activePlan = null
                                        planStepIdx = 0
                                        onShowMessage("Party arrived at destination!")
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_travel_step_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                            ) {
                                Text("Step (+1)", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val revealedFog = FogMask.paintPath(localFog, region.width, region.height, plan.path.map { it.x to it.y }, radius = 2)
                                    val dest = plan.path.last()
                                    commitExploration(revealedFog, dest.x, dest.y)
                                    activePlan = null
                                    planStepIdx = 0
                                    onShowMessage("Party marched to (${dest.x}, ${dest.y})!")
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_travel_walk_all_btn")
                            ) {
                                Text("Walk All", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (showDirectory) {
                LocationDirectoryDialog(
                    region = workingRegion,
                    pins = regionPins,
                    gmView = gmView,
                    onJumpToTile = { tx, ty ->
                        scale = 2.4f
                        val drawW = baseDrawW * 2.4f
                        val drawH = baseDrawH * 2.4f
                        pan = Offset(
                            -((tx + 0.5f) / region.width - 0.5f) * drawW,
                            -((ty + 0.5f) / region.height - 0.5f) * drawH
                        )
                    },
                    onDismiss = { showDirectory = false }
                )
            }
        }

        // Crisp Mode Dock (Inspect / Travel / Fog / Pin) + zoom readout
        Surface(color = TacticalSurface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val modes = if (gmView) AtlasToolMode.entries else listOf(AtlasToolMode.INSPECT, AtlasToolMode.TRAVEL, AtlasToolMode.PIN)
                modes.forEach { mode ->
                    val active = toolMode == mode
                    val icon = when (mode) {
                        AtlasToolMode.INSPECT -> Icons.Rounded.TouchApp
                        AtlasToolMode.TRAVEL -> Icons.Rounded.DirectionsWalk
                        AtlasToolMode.FOG -> Icons.Rounded.Cloud
                        AtlasToolMode.PIN -> Icons.Rounded.AddLocationAlt
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) ScannerCyan.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                toolMode = mode
                                if (mode != AtlasToolMode.TRAVEL) activePlan = null
                            }
                            .testTag("atlas_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.height(48.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(icon, contentDescription = mode.label, tint = if (active) ScannerCyan else SlateMuted, modifier = Modifier.size(18.dp))
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ScannerCyan else SlateMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    // Tile Encounter Inspector Dialog
    inspectedTile?.let { (tx, ty) ->
        val difficulty = remember(region.id, tx, ty, starterPin) {
            WorldAtlasGenerator.terrainDifficulty(workingRegion, tx, ty, starterPin)
        }
        val table = remember(region.id, tx, ty, allPokemon.size, world.allowedGenerations) {
            PokemonEcologyEngine.buildEncounterTable(
                allPokemon = allPokemon,
                biome = workingRegion.biomeAt(tx, ty),
                regionMinLevel = region.minLevel,
                regionMaxLevel = region.maxLevel,
                tileDifficulty = difficulty,
                allowedGens = world.allowedGenerations,
                seed = region.seed xor ((tx * 73856093L) xor (ty * 19349663L))
            )
        }
        TileInspectorDialog(
            region = workingRegion,
            tileX = tx,
            tileY = ty,
            table = table,
            lastRoll = lastRoll,
            shinyMode = shinyMode,
            onRoll = {
                rollCounter++
                lastRoll = PokemonEcologyEngine.rollEncounter(
                    table = table,
                    biomeName = workingRegion.biomeAt(tx, ty).displayName,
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
                    title = "${workingRegion.biomeAt(tx, ty).shortLabel} Camp",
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

    // Living Location Dossier (Gym Leaders, Champions, Badges, Services & 1-tap Arena Challenge)
    dossierPin?.let { pin ->
        val resolvedDossier = remember(pin.id, region.seed, allPokemon.size) {
            pin.dossier ?: LocationLoreEngine.buildDossierForPin(
                pin = pin,
                culture = region.namingCulture,
                regionSeed = region.seed,
                allPokemon = allPokemon,
                allowedGens = world.allowedGenerations
            )
        }
        if (resolvedDossier != null) {
            LocationDossierDialog(
                pin = pin,
                dossier = resolvedDossier,
                shinyMode = shinyMode,
                onMovePartyHere = {
                    movePartyAndReveal(pin.tileX, pin.tileY, revealRadius = 4)
                    dossierPin = null
                    onShowMessage("Party moved to ${pin.title}")
                },
                onChallengeLeader = { title, team ->
                    dossierPin = null
                    onChallengeLeader(title, team)
                },
                onOpenPokemonDossier = { id ->
                    dossierPin = null
                    onOpenPokemonDossier(id)
                },
                onEditPin = {
                    dossierPin = null
                    editingPin = pin to false
                },
                onDismiss = { dossierPin = null }
            )
        }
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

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.domain.AtlasArtStyle
import com.example.domain.AtlasMapLayer
import com.example.domain.AtlasOverviewMode
import com.example.domain.AtlasRenderStats
import com.example.domain.ChunkCoord
import com.example.domain.ChunkGridMath
import com.example.domain.DerivedLayerMap
import com.example.domain.DungeonGenerator
import com.example.domain.FerryVessel
import com.example.domain.FogMask
import com.example.domain.GeneratedDungeon
import com.example.domain.HabitatZoneEngine
import com.example.domain.LayerPortal
import com.example.domain.LeaderPokemonSlot
import com.example.domain.LocationLoreEngine
import com.example.domain.MassOutbreak
import com.example.domain.MultiLayerMapEngine
import com.example.domain.PerfMode
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.QuestStatus
import com.example.domain.RegionEcologyMap
import com.example.domain.RegionWeather
import com.example.domain.RegionalQuest
import com.example.domain.RegionalQuestEngine
import com.example.domain.ResolvedPerfProfile
import com.example.domain.RoamerAlert
import com.example.domain.RoamingActor
import com.example.domain.RolledEncounter
import com.example.domain.RulerMetrics
import com.example.domain.RulerPoint
import com.example.domain.TravelPlan
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasCodec
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldClockState
import com.example.domain.WorldSimulationEngine
import com.example.domain.WorldTravelPlanner
import com.example.ui.components.TacticalPanelCard
import com.example.ui.map.ChunkedAtlasRenderer
import com.example.ui.map.DevicePerfDetector
import com.example.ui.map.MapLod
import com.example.ui.map.PooledFogSurface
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    RULER("Ruler"),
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
    onUpdateWorldNotes: (String, String) -> Unit = { _, _ -> },
    onChallengeLeader: (String, List<LeaderPokemonSlot>) -> Unit = { _, _ -> },
    onSyncWeatherToArena: (RegionWeather) -> Unit = {},
    onShowMessage: (String) -> Unit,
    onSendEncounterPackToArena: (List<Int>, Int, String) -> Unit = { ids, lv, _ -> ids.firstOrNull()?.let { onSendEncounterToArena(it, lv) } },
    onAddExpeditionLog: (com.example.domain.ExpeditionLogEntry) -> Unit = {},
    onOpenCaptureCalculator: () -> Unit = {}
) {
    val context = LocalContext.current
    var showGenerateDialog by remember { mutableStateOf(false) }
    var gmView by remember { mutableStateOf(true) }
    var exportPendingJson by remember { mutableStateOf<String?>(null) }
    var worldClock by remember { mutableStateOf(WorldClockState()) }
    var perfMode by remember { mutableStateOf(DevicePerfDetector.loadPerfMode(context)) }
    var artStyle by remember { mutableStateOf(DevicePerfDetector.loadArtStyle(context)) }
    var overviewMode by remember { mutableStateOf(DevicePerfDetector.loadOverviewMode(context)) }
    var planetMigrationRev by remember { mutableIntStateOf(0) }
    val perfProfile = remember(perfMode) { DevicePerfDetector.resolveForDevice(context, perfMode) }
    val apiLevel = remember { android.os.Build.VERSION.SDK_INT }

    LaunchedEffect(worldClock.autoAdvance) {
        while (worldClock.autoAdvance) {
            delay(8_000L)
            worldClock = worldClock.advance(1)
        }
    }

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
                    clock = worldClock,
                    gmView = gmView,
                    darkTheme = darkTheme,
                    shinyMode = shinyMode,
                    perfMode = perfMode,
                    artStyle = artStyle,
                    perfProfile = perfProfile,
                    apiLevel = apiLevel,
                    allPokemon = allPokemon,
                    onUpdatePerfMode = {
                        perfMode = it
                        DevicePerfDetector.savePerfMode(context, it)
                    },
                    onUpdateArtStyle = {
                        artStyle = it
                        DevicePerfDetector.saveArtStyle(context, it)
                    },
                    onUpdateClock = { worldClock = it },
                    onToggleGmView = { gmView = !gmView },
                    onBackToAtlas = { onSelectRegion(null) },
                    onUpsertPin = { onUpsertPin(activeWorld.id, it) },
                    onDeletePin = { onDeletePin(activeWorld.id, it) },
                    onOpenPokemonDossier = onOpenPokemonDossier,
                    onSendEncounterToArena = { id, lv, w ->
                        onSyncWeatherToArena(w)
                        onSendEncounterToArena(id, lv)
                    },
                    onUpdateExploration = { fog, px, py ->
                        onUpdateExploration(activeWorld.id, activeRegion.id, fog, px, py)
                    },
                    onUpdateWorldNotes = { nextNotes ->
                        onUpdateWorldNotes(activeWorld.id, nextNotes)
                    },
                    onChallengeLeader = { title, team, w ->
                        onSyncWeatherToArena(w)
                        onChallengeLeader(title, team)
                    },
                    onSyncWeatherToArena = { w ->
                        onSyncWeatherToArena(w)
                        onShowMessage("Arena weather set to ${w.arenaWeather.label}")
                    },
                    onShowMessage = onShowMessage,
                    onSendEncounterPackToArena = onSendEncounterPackToArena,
                    onAddExpeditionLog = onAddExpeditionLog,
                    onOpenCaptureCalculator = onOpenCaptureCalculator
                )
            }
            activeWorld != null -> {
                val isPlanetMigrated = remember(activeWorld.id, planetMigrationRev) {
                    DevicePerfDetector.isWorldPlanetMigrated(context, activeWorld.id)
                }
                WorldAtlasOverview(
                    world = activeWorld,
                    clock = worldClock,
                    gmView = gmView,
                    darkTheme = darkTheme,
                    perfProfile = perfProfile,
                    overviewMode = overviewMode,
                    isMigratedLegacy = isPlanetMigrated,
                    onUpdateOverviewMode = { next ->
                        overviewMode = next
                        DevicePerfDetector.saveOverviewMode(context, next)
                    },
                    onMigrateToPlanet = {
                        DevicePerfDetector.markWorldPlanetMigrated(context, activeWorld.id)
                        planetMigrationRev++
                        onShowMessage("World synced to planetary latitude belts!")
                    },
                    onUpdateClock = { worldClock = it },
                    onSyncWeatherToArena = { w ->
                        onSyncWeatherToArena(w)
                        onShowMessage("Arena weather set to ${w.arenaWeather.label}")
                    },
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
                            Text("Sculpting smooth coasts, LOD tiles, gyms & weather", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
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
                Text("Living open-world Pokémon TTRPG cartography", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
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
                        "Create a linked multi-region world with illustrated towns & gyms, live weather, sailing ferries, roaming legends, mass outbreaks, procedural dungeons, and a ruler/mini-map — saved 100% offline.",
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
    clock: WorldClockState,
    gmView: Boolean,
    darkTheme: Boolean,
    perfProfile: ResolvedPerfProfile,
    overviewMode: AtlasOverviewMode,
    isMigratedLegacy: Boolean,
    onUpdateOverviewMode: (AtlasOverviewMode) -> Unit,
    onMigrateToPlanet: () -> Unit,
    onUpdateClock: (WorldClockState) -> Unit,
    onSyncWeatherToArena: (RegionWeather) -> Unit,
    onToggleGmView: () -> Unit,
    onBackToLibrary: () -> Unit,
    onOpenRegion: (String) -> Unit,
    onExportWorld: () -> Unit
) {
    var showClockDialog by remember { mutableStateOf(false) }
    var previews by remember(world.id, darkTheme) { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(world.id, darkTheme, overviewMode) {
        if (overviewMode == AtlasOverviewMode.FLAT) {
            previews = buildMap {
                world.regions.forEach { r ->
                    put(r.id, RegionBitmapRenderer.renderPreviewCached(r, darkTheme))
                }
            }
        }
    }

    val firstWeather = world.regions.firstOrNull()?.let {
        WorldSimulationEngine.weatherForRegion(it, clock.hour, clock.dayCount, clock.lockedWeather)
    } ?: RegionWeather.CLEAR

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToLibrary) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to worlds", tint = IceWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(world.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${world.regions.size} regions · ${clock.formattedClock} · ${overviewMode.shortLabel}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
            IconButton(
                onClick = { onUpdateOverviewMode(overviewMode.next()) },
                modifier = Modifier.testTag("atlas_overview_mode_toggle")
            ) {
                Icon(
                    if (overviewMode == AtlasOverviewMode.GLOBE) Icons.Rounded.Map else Icons.Rounded.Public,
                    contentDescription = if (overviewMode == AtlasOverviewMode.GLOBE) "Switch to Flat Chart" else "Switch to 3D Globe",
                    tint = ScannerCyan
                )
            }
            IconButton(onClick = onToggleGmView) {
                Icon(if (gmView) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle GM view", tint = if (gmView) TacticalAmber else SlateMuted)
            }
            IconButton(onClick = onExportWorld) {
                Icon(Icons.Rounded.Upload, contentDescription = "Export JSON", tint = ScannerCyan)
            }
        }

        if (overviewMode == AtlasOverviewMode.GLOBE) {
            PlanetGlobeOverview(
                world = world,
                clock = clock,
                darkTheme = darkTheme,
                perfProfile = perfProfile,
                isMigratedLegacy = isMigratedLegacy,
                onMigrateToPlanet = onMigrateToPlanet,
                onOpenRegion = onOpenRegion,
                onSwitchToFlat = { onUpdateOverviewMode(AtlasOverviewMode.FLAT) },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        } else {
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

                // Isolated animated ocean links & sailing ferries canvas (no parent recomposition!)
                OverviewLinksOverlay(world = world, clock = clock, enableLiveLoop = perfProfile.enableLiveLoop)

                // Real transparent miniature island previews with weather chip
                val nodeCardBg = if (darkTheme) Color(0xEE111827) else Color(0xF6FFFFFF)
                world.regions.forEach { region ->
                    val pinCount = world.pins.count { it.regionId == region.id && (gmView || it.discovered) }
                    val secretCount = world.pins.count { it.regionId == region.id && it.category.secretByDefault }
                    val regionWeather = WorldSimulationEngine.weatherForRegion(region, clock.hour, clock.dayCount, clock.lockedWeather)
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
                            modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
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
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Lv ${region.minLevel}–${region.maxLevel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ScannerCyan,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(regionWeather.shortCode, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                }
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

                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = TacticalSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, ScannerCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateOverviewMode(AtlasOverviewMode.GLOBE) }
                            .testTag("atlas_flat_to_globe_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = "3D Globe view", tint = ScannerCyan, modifier = Modifier.size(16.dp))
                            Text("Globe", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ScannerCyan)
                        }
                    }
                    WorldClockWeatherPill(
                        clock = clock,
                        weather = firstWeather,
                        onClick = { showClockDialog = true }
                    )
                }

                // Ambient time-of-day wash
                if (clock.timeOfDay.tintAlpha > 0f) {
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .background(Color(clock.timeOfDay.tintArgb).copy(alpha = clock.timeOfDay.tintAlpha * 0.55f))
                    )
                }
            }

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

    if (showClockDialog) {
        WorldClockWeatherDialog(
            clock = clock,
            effectiveWeather = firstWeather,
            onUpdateClock = onUpdateClock,
            onSyncWeatherToArena = onSyncWeatherToArena,
            onDismiss = { showClockDialog = false }
        )
    }
}

/** Isolated GPU-layered animation leaf composable with zero per-frame allocations. */
@Composable
private fun OverviewLinksOverlay(
    world: TtrpgWorld,
    clock: WorldClockState,
    enableLiveLoop: Boolean = true
) {
    val animPhase: Float
    val dashSlot: Int
    if (enableLiveLoop) {
        val pulse = rememberInfiniteTransition(label = "atlas_ovr_anim")
        val p by pulse.animateFloat(
            initialValue = 0f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
            label = "ferry_phase"
        )
        val d by pulse.animateFloat(
            initialValue = 0f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "dash_slot"
        )
        animPhase = p
        dashSlot = d.toInt() and 7
    } else {
        animPhase = 0.25f
        dashSlot = 0
    }
    val regionById = remember(world.regions) { world.regions.associateBy { it.id } }
    // Pre-baked 8-slot PathEffect ring buffer (zero native PathEffect allocations per frame!)
    val dashRing = remember {
        Array(8) { i -> PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -(i * 3f)) }
    }
    // Single reusable ferry hull Path (zero Path allocations per ferry per frame!)
    val scratchHull = remember { Path() }

    Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
        val gridColor = Color.White.copy(alpha = 0.08f)
        for (i in 1..5) {
            val x = size.width * (i / 6f)
            val y = size.height * (i / 6f)
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        val cr = Offset(size.width - 54f, size.height - 54f)
        drawCircle(Color.White.copy(alpha = 0.14f), 28f, cr, style = Stroke(2f))
        drawCircle(Color.White.copy(alpha = 0.28f), 14f, cr, style = Stroke(1.2f))
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cr.x, cr.y - 26f), Offset(cr.x, cr.y + 26f), 2.2f)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cr.x - 26f, cr.y), Offset(cr.x + 26f, cr.y), 2.2f)

        val dash = dashRing[dashSlot]
        world.links.forEach { link ->
            val a = regionById[link.fromRegionId] ?: return@forEach
            val b = regionById[link.toRegionId] ?: return@forEach
            drawLine(
                color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                start = Offset(a.atlasX * size.width, a.atlasY * size.height),
                end = Offset(b.atlasX * size.width, b.atlasY * size.height),
                strokeWidth = 4f,
                pathEffect = dash
            )
        }

        // Animated sailing ferry boats along overview sea lanes (reusing scratchHull)
        val ferries = WorldSimulationEngine.computeOverviewFerries(world, clock.hour, animPhase)
        ferries.forEach { v ->
            val fx = v.curX * size.width
            val fy = v.curY * size.height
            rotate(degrees = v.headingDeg, pivot = Offset(fx, fy)) {
                scratchHull.reset()
                scratchHull.moveTo(fx + 10f, fy)
                scratchHull.lineTo(fx - 7f, fy - 5f)
                scratchHull.lineTo(fx - 9f, fy)
                scratchHull.lineTo(fx - 7f, fy + 5f)
                scratchHull.close()
                drawPath(scratchHull, Color.White)
                drawPath(scratchHull, Color(0xFF0284C7), style = Stroke(2f))
                drawCircle(Color(0xFFE11D48), 2.6f, Offset(fx - 1f, fy))
            }
        }
    }
}

@Composable
private fun RegionMapExplorer(
    world: TtrpgWorld,
    region: TtrpgRegion,
    clock: WorldClockState,
    gmView: Boolean,
    darkTheme: Boolean,
    shinyMode: Boolean,
    perfMode: PerfMode,
    artStyle: AtlasArtStyle = AtlasArtStyle.PIXEL_DS,
    perfProfile: ResolvedPerfProfile,
    apiLevel: Int,
    allPokemon: List<PokemonSummary>,
    onUpdatePerfMode: (PerfMode) -> Unit,
    onUpdateArtStyle: (AtlasArtStyle) -> Unit = {},
    onUpdateClock: (WorldClockState) -> Unit,
    onToggleGmView: () -> Unit,
    onBackToAtlas: () -> Unit,
    onUpsertPin: (TtrpgPin) -> Unit,
    onDeletePin: (String) -> Unit,
    onOpenPokemonDossier: (Int) -> Unit,
    onSendEncounterToArena: (Int, Int, RegionWeather) -> Unit,
    onUpdateExploration: (ByteArray, Int, Int) -> Unit,
    onUpdateWorldNotes: (String) -> Unit,
    onChallengeLeader: (String, List<LeaderPokemonSlot>, RegionWeather) -> Unit,
    onSyncWeatherToArena: (RegionWeather) -> Unit,
    onShowMessage: (String) -> Unit,
    onSendEncounterPackToArena: (List<Int>, Int, String) -> Unit = { ids, lv, _ -> ids.firstOrNull()?.let { onSendEncounterToArena(it, lv, RegionWeather.CLEAR) } },
    onAddExpeditionLog: (com.example.domain.ExpeditionLogEntry) -> Unit = {},
    onOpenCaptureCalculator: () -> Unit = {}
) {
    val regionPins = remember(world.pins, region.id) {
        world.pins.filter { it.regionId == region.id }
    }
    var activeLayer by remember(region.id) { mutableStateOf(AtlasMapLayer.SURFACE) }
    var scale by remember(region.id) { mutableFloatStateOf(1f) }
    var pan by remember(region.id) { mutableStateOf(Offset.Zero) }
    val activeLod = remember(scale) { MapLod.forScale(scale) }

    // Lazily derived vertical layers & symmetrical portals (zero DB overhead!)
    val surfacePortals = remember(region.id, region.seed, regionPins.size) {
        MultiLayerMapEngine.buildSurfacePortals(region, regionPins)
    }
    val skyLayer = remember(region.id, region.seed, regionPins.size, activeLayer == AtlasMapLayer.SKY) {
        if (activeLayer == AtlasMapLayer.SKY) MultiLayerMapEngine.buildLayer(region, regionPins, AtlasMapLayer.SKY) else null
    }
    val underLayer = remember(region.id, region.seed, regionPins.size, activeLayer == AtlasMapLayer.UNDERGROUND) {
        if (activeLayer == AtlasMapLayer.UNDERGROUND) MultiLayerMapEngine.buildLayer(region, regionPins, AtlasMapLayer.UNDERGROUND) else null
    }
    val activeDerivedLayer = when (activeLayer) {
        AtlasMapLayer.SKY -> skyLayer
        AtlasMapLayer.UNDERGROUND -> underLayer
        AtlasMapLayer.SURFACE -> null
    }
    val activePortals: List<LayerPortal> = when (activeLayer) {
        AtlasMapLayer.SURFACE -> surfacePortals
        AtlasMapLayer.SKY -> skyLayer?.portals.orEmpty()
        AtlasMapLayer.UNDERGROUND -> underLayer?.portals.orEmpty()
    }

    // Apply chunk cache byte budget whenever performance profile changes
    LaunchedEffect(perfProfile) {
        ChunkedAtlasRenderer.applyBudget(perfProfile.maxChunkCacheBytes)
    }

    // Always-present opaque RGB_565 full-region base bitmap so NO box ever cuts off at any zoom
    var fallbackBitmap by remember(region.id, darkTheme) { mutableStateOf<ImageBitmap?>(null) }
    var miniMapBitmap by remember(region.id, activeLayer, darkTheme) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(region.id, region.seed, activeLayer, activeDerivedLayer, darkTheme) {
        if (activeLayer == AtlasMapLayer.SURFACE) {
            val base = RegionBitmapRenderer.renderOpaqueBaseCached(region, darkTheme)
            fallbackBitmap = base
            miniMapBitmap = RegionBitmapRenderer.renderPreviewCached(region, darkTheme)
        } else {
            miniMapBitmap = ChunkedAtlasRenderer.renderLayerMiniMap(region, activeDerivedLayer, activeLayer, darkTheme)
        }
    }

    // Non-cancelling priority chunk streaming scheduler (panning/zooming never aborts in-flight chunks!)
    val streamScope = rememberCoroutineScope()
    var chunkRevision by remember(region.id) { mutableIntStateOf(0) }
    var visibleChunkCoords by remember(region.id) { mutableStateOf<List<ChunkCoord>>(emptyList()) }
    val inFlightChunkKeys = remember(region.id, region.seed, activeLayer, darkTheme) { HashSet<String>() }
    val liveActorPhase = remember(region.id) { mutableFloatStateOf(0f) }
    var activeSeason by remember(region.id) { mutableStateOf(com.example.domain.WorldSeason.forDay(clock.dayCount)) }

    val foamEnabled = artStyle == AtlasArtStyle.PIXEL_DS && perfProfile.enableFoamFrames && perfProfile.enableLiveLoop
    var foamFrame by remember(region.id) { mutableIntStateOf(0) }
    LaunchedEffect(foamEnabled) {
        if (!foamEnabled) {
            foamFrame = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(1_150L)
            foamFrame = foamFrame xor 1
        }
    }

    LaunchedEffect(region.id, region.seed, activeLayer, activeDerivedLayer, activeLod, darkTheme, perfProfile, visibleChunkCoords, regionPins.size, artStyle, activeSeason, clock.timeOfDay, foamFrame) {
        if (visibleChunkCoords.isEmpty()) return@LaunchedEffect
        val rgb565 = perfProfile.useRgb565Chunks
        for (cc in visibleChunkCoords) {
            val key = ChunkedAtlasRenderer.keyFor(
                region = region, layer = activeLayer, coord = cc, lod = activeLod,
                pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                foamFrame = if (foamEnabled) foamFrame else 0
            )
            if (ChunkedAtlasRenderer.getIfCached(key) != null || !inFlightChunkKeys.add(key)) continue
            val dlSnapshot = activeDerivedLayer
            val layerSnapshot = activeLayer
            val lodSnapshot = activeLod
            val darkSnapshot = darkTheme
            val profileSnapshot = perfProfile
            val pinsSnapshot = regionPins
            val styleSnapshot = artStyle
            val seasonSnapshot = activeSeason
            val todSnapshot = clock.timeOfDay
            val foamSnapshot = if (foamEnabled) foamFrame else 0
            streamScope.launch {
                try {
                    ChunkedAtlasRenderer.renderChunkCached(
                        region = region,
                        derivedLayer = dlSnapshot,
                        pins = pinsSnapshot,
                        layer = layerSnapshot,
                        coord = cc,
                        lod = lodSnapshot,
                        darkTheme = darkSnapshot,
                        profile = profileSnapshot,
                        artStyle = styleSnapshot,
                        season = seasonSnapshot,
                        timeOfDay = todSnapshot,
                        foamFrame = foamSnapshot
                    )
                    chunkRevision++
                } finally {
                    inFlightChunkKeys.remove(key)
                }
            }
        }
    }

    // Dirty-rect pooled Fog of War surface scaled to performance profile
    var localFog by remember(region.id) { mutableStateOf(region.fogOfWar) }
    var partyX by remember(region.id) { mutableIntStateOf(region.partyX.coerceIn(0, (region.width - 1).coerceAtLeast(0))) }
    var partyY by remember(region.id) { mutableIntStateOf(region.partyY.coerceIn(0, (region.height - 1).coerceAtLeast(0))) }
    var fogRevision by remember(region.id) { mutableIntStateOf(0) }
    val workingRegion = remember(region, localFog, partyX, partyY) {
        region.copy(fogOfWar = localFog, partyX = partyX, partyY = partyY)
    }
    val pooledFog = remember(region.id, region.width, region.height, perfProfile.fogCellPx) {
        PooledFogSurface(region.width, region.height, cellPx = perfProfile.fogCellPx)
    }
    LaunchedEffect(region.id, gmView, darkTheme, perfProfile.fogCellPx) {
        pooledFog.syncFull(workingRegion, gmView, darkTheme)
        fogRevision++
    }
    val exploredPct = remember(region.id, fogRevision) {
        FogMask.exploredPercent(localFog, region.width * region.height)
    }

    // Dynamic living world weather & rotating mass outbreaks
    val effectiveWeather = remember(region.id, clock.hour, clock.dayCount, clock.lockedWeather) {
        WorldSimulationEngine.weatherForRegion(region, clock.hour, clock.dayCount, clock.lockedWeather)
    }
    val outbreaks = remember(region.id, clock.hour / 6, clock.dayCount, allPokemon.size, world.allowedGenerations) {
        WorldSimulationEngine.computeOutbreaks(world, region, clock.hour, clock.dayCount, allPokemon)
    }

    // Regional Quests, NPCs & Bounty Board (persisted inside world.gmNotes footer tag)
    var questRefreshNonce by remember(region.id) { mutableIntStateOf(0) }
    var questStatuses by remember(world.id, world.gmNotes) {
        mutableStateOf(RegionalQuestEngine.decodeFromWorldNotes(world.gmNotes))
    }
    val regionQuests = remember(region.id, regionPins.size, allPokemon.size, questStatuses, questRefreshNonce) {
        RegionalQuestEngine.generateQuests(world, region, regionPins, allPokemon, questStatuses, questRefreshNonce)
    }
    val activeQuestCount = remember(regionQuests) { regionQuests.count { it.status == QuestStatus.ACTIVE } }

    // Connected Biome Habitat Zones (computed once per region & cached)
    val ecologyMap = remember(region.id, region.seed, allPokemon.size, world.allowedGenerations) {
        HabitatZoneEngine.getOrBuild(workingRegion, allPokemon, world.allowedGenerations)
    }

    // Live Roamer Alert state (surface top pill when weather/time aligns or party draws near)
    var showHabitatZones by remember { mutableStateOf(false) }
    var dismissedAlertId by remember(region.id, clock.hour / 3, effectiveWeather) { mutableStateOf<String?>(null) }
    val activeRoamersForAlerts = remember(region.id, clock.hour, effectiveWeather, allPokemon.size, world.allowedGenerations, ecologyMap) {
        WorldSimulationEngine.computeRoamers(world, workingRegion, clock.hour, 0f, allPokemon, effectiveWeather, ecologyMap)
    }
    val topRoamerAlert = remember(activeRoamersForAlerts, partyX, partyY, dismissedAlertId, gmView) {
        if (!gmView) null
        else WorldSimulationEngine.computeRoamerAlerts(activeRoamersForAlerts, partyX, partyY)
            .firstOrNull { "${it.roamerId}_${it.reason}" != dismissedAlertId }
    }

    var layerFilter by remember { mutableStateOf(PinLayerFilter.ALL) }
    var showFilterStrip by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showLayerMenu by remember { mutableStateOf(false) }
    var showQuestBoard by remember { mutableStateOf(false) }
    var showPerfDialog by remember { mutableStateOf(false) }
    var toolMode by remember { mutableStateOf(AtlasToolMode.INSPECT) }
    var fogRevealMode by remember { mutableStateOf(true) }
    var fogBrushRadius by remember { mutableIntStateOf(2) }
    var showDirectory by remember { mutableStateOf(false) }
    var showClockDialog by remember { mutableStateOf(false) }
    var showSpeciesFinder by remember { mutableStateOf(false) }
    var finderPokemon by remember(region.id) { mutableStateOf<PokemonSummary?>(null) }
    val finderHit = remember(finderPokemon, region.id, regionPins, ecologyMap, activeRoamersForAlerts) {
        finderPokemon?.let { p ->
            com.example.domain.SpeciesFinderEngine.findInRegion(p.id, regionPins, ecologyMap, activeRoamersForAlerts)
        }
    }

    // Travel & Ruler states
    var activePlan by remember(region.id) { mutableStateOf<TravelPlan?>(null) }
    var planStepIdx by remember(region.id) { mutableIntStateOf(0) }
    var rulerPoints by remember(region.id) { mutableStateOf<List<RulerPoint>>(emptyList()) }
    val rulerSummary = remember(workingRegion, rulerPoints) { RulerMetrics.measure(workingRegion, rulerPoints) }

    // Dialog states
    var inspectedTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var inspectedLayerTile by remember { mutableStateOf<Triple<AtlasMapLayer, Int, Int>?>(null) }
    var pendingFocusTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastRoll by remember { mutableStateOf<RolledEncounter?>(null) }
    var rollCounter by remember { mutableLongStateOf(1L) }
    var dossierPin by remember { mutableStateOf<TtrpgPin?>(null) }
    var editingPin by remember { mutableStateOf<Pair<TtrpgPin, Boolean>?>(null) }
    var activeDungeon by remember { mutableStateOf<GeneratedDungeon?>(null) }
    var inspectedActor by remember { mutableStateOf<LivingActorInspection?>(null) }

    val nearbyPortal = remember(activePortals, partyX, partyY) {
        activePortals.firstOrNull { kotlin.math.abs(it.tileX - partyX) <= 2 && kotlin.math.abs(it.tileY - partyY) <= 2 }
    }

    LaunchedEffect(gmView) {
        if (!gmView && toolMode == AtlasToolMode.FOG) toolMode = AtlasToolMode.INSPECT
    }

    val starterPin = remember(regionPins) { regionPins.firstOrNull { it.category == TtrpgPinCategory.TOWN } }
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
    val showRoutes = activeLayer == AtlasMapLayer.SURFACE && (layerFilter == PinLayerFilter.ALL || layerFilter == PinLayerFilter.ROUTES)

    fun commitExplorationDirty(nextFog: ByteArray, nextPx: Int, nextPy: Int, minX: Int, minY: Int, maxX: Int, maxY: Int) {
        localFog = nextFog
        partyX = nextPx
        partyY = nextPy
        val updated = region.copy(fogOfWar = nextFog, partyX = nextPx, partyY = nextPy)
        if (pooledFog.needsFullSync(gmView, darkTheme)) {
            pooledFog.syncFull(updated, gmView, darkTheme)
        } else {
            pooledFog.repaintDirty(updated, minX, minY, maxX, maxY)
        }
        fogRevision++
        onUpdateExploration(nextFog, nextPx, nextPy)
    }

    fun movePartyAndReveal(tx: Int, ty: Int, revealRadius: Int = 3) {
        val nextFog = FogMask.paintCircle(localFog, region.width, region.height, tx, ty, revealRadius, reveal = true)
        commitExplorationDirty(
            nextFog, tx, ty,
            tx - revealRadius - 1, ty - revealRadius - 1,
            tx + revealRadius + 1, ty + revealRadius + 1
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Unified Slim Command Bar (less clutter, maximum map canvas)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TacticalSurface)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToAtlas) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to atlas", tint = IceWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    region.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$exploredPct% · ${effectiveWeather.shortCode} · ${perfProfile.effectiveTierName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (gmView) TacticalAmber else TacticalEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Compact Layer Switcher Chip (Surface / Sky / Underground)
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when (activeLayer) {
                        AtlasMapLayer.SKY -> ScannerCyan.copy(alpha = 0.16f)
                        AtlasMapLayer.UNDERGROUND -> TacticalAmber.copy(alpha = 0.16f)
                        AtlasMapLayer.SURFACE -> TacticalPanel
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showLayerMenu = true }
                        .testTag("atlas_layer_switcher")
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Layers,
                            contentDescription = "Switch map layer",
                            tint = when (activeLayer) {
                                AtlasMapLayer.SKY -> ScannerCyan
                                AtlasMapLayer.UNDERGROUND -> TacticalAmber
                                AtlasMapLayer.SURFACE -> IceWhite
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            activeLayer.code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                    }
                }
                DropdownMenu(expanded = showLayerMenu, onDismissRequest = { showLayerMenu = false }) {
                    AtlasMapLayer.entries.forEach { lyr ->
                        DropdownMenuItem(
                            text = { Text(lyr.label, fontWeight = if (activeLayer == lyr) FontWeight.Bold else FontWeight.Normal) },
                            onClick = {
                                activeLayer = lyr
                                showLayerMenu = false
                                inspectedTile = null
                                inspectedLayerTile = null
                            }
                        )
                    }
                }
            }
            // Compact Clock/Weather trigger
            IconButton(onClick = { showClockDialog = true }, modifier = Modifier.testTag("atlas_clock_compact_btn")) {
                Icon(weatherIcon(effectiveWeather), contentDescription = "Clock & Weather (${clock.formattedClock})", tint = ScannerCyan)
            }
            // Quest & Bounty Board trigger with active badge
            Box {
                IconButton(onClick = { showQuestBoard = true }, modifier = Modifier.testTag("atlas_quest_board_btn")) {
                    Icon(Icons.Rounded.Assignment, contentDescription = "Quest & Bounty Board", tint = if (activeQuestCount > 0) TacticalAmber else IceWhite)
                }
                if (activeQuestCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SensorCrimson,
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)
                    ) {
                        Text(
                            "$activeQuestCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            // Overflow Menu (Directory, Filter Strip, GM View, Reset Zoom, Eco Mode)
            Box {
                IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.testTag("atlas_overflow_menu_btn")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More map options", tint = SlateMuted)
                }
                DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Search Directory") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showDirectory = true }
                    )
                    DropdownMenuItem(
                        text = { Text(if (showFilterStrip) "Hide Pin Filters" else "Show Pin Filters") },
                        leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null) },
                        onClick = { showOverflowMenu = false; showFilterStrip = !showFilterStrip }
                    )
                    DropdownMenuItem(
                        text = { Text("Species Finder") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ScannerCyan) },
                        onClick = { showOverflowMenu = false; showSpeciesFinder = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Season: ${activeSeason.displayName} (tap to cycle)") },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = TacticalAmber) },
                        onClick = {
                            activeSeason = activeSeason.next()
                            onShowMessage("${activeSeason.displayName}: ${activeSeason.ecologyNote}")
                            showOverflowMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (showHabitatZones) "Hide Habitat Borders" else "Show Habitat Borders") },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = TacticalEmerald) },
                        onClick = { showOverflowMenu = false; showHabitatZones = !showHabitatZones }
                    )
                    DropdownMenuItem(
                        text = { Text(if (gmView) "Switch to Player View" else "Switch to GM View") },
                        leadingIcon = { Icon(if (gmView) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null) },
                        onClick = { showOverflowMenu = false; onToggleGmView() }
                    )
                    DropdownMenuItem(
                        text = { Text("Reset Zoom") },
                        leadingIcon = { Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null) },
                        onClick = { showOverflowMenu = false; scale = 1f; pan = Offset.Zero }
                    )
                    DropdownMenuItem(
                        text = { Text("Style: ${artStyle.shortLabel} (tap to toggle)") },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ScannerCyan) },
                        onClick = {
                            val next = artStyle.next()
                            onUpdateArtStyle(next)
                            onShowMessage("Map style: ${next.label}")
                            showOverflowMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Perf & Style: ${perfProfile.effectiveTierName}") },
                        leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, tint = TacticalEmerald) },
                        onClick = { showOverflowMenu = false; showPerfDialog = true }
                    )
                }
            }
        }

        // Collapsible Layer Filter Chips (hidden by default for clean canvas!)
        AnimatedVisibility(visible = showFilterStrip && activeLayer == AtlasMapLayer.SURFACE) {
            Row(
                modifier = Modifier.fillMaxWidth().background(TacticalSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PinLayerFilter.entries.forEach { f ->
                    FilterChip(selected = layerFilter == f, onClick = { layerFilter = f }, label = { Text(f.label) })
                }
            }
        }

        // Contextual banners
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
                    commitExplorationDirty(FogMask.allRevealed(region.width * region.height), partyX, partyY, 0, 0, region.width - 1, region.height - 1)
                    onShowMessage("Revealed entire region!")
                }) { Text("Reveal All") }
                TextButton(onClick = {
                    val reset = FogMask.paintCircle(FogMask.allHidden(region.width * region.height), region.width, region.height, partyX, partyY, 4, reveal = true)
                    commitExplorationDirty(reset, partyX, partyY, 0, 0, region.width - 1, region.height - 1)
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

        // Layered Zero-Jank Map Viewport
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(
                    when (activeLayer) {
                        AtlasMapLayer.SKY -> if (darkTheme) Color(0xFF0C2D57) else Color(0xFF7DD3FC)
                        AtlasMapLayer.UNDERGROUND -> if (darkTheme) Color(0xFF0F172A) else Color(0xFF334155)
                        AtlasMapLayer.SURFACE -> if (darkTheme) Color(0xFF0A1D36) else Color(0xFF15528A)
                    }
                )
        ) {
            val viewW = constraints.maxWidth.toFloat()
            val viewH = constraints.maxHeight.toFloat()
            val aspect = region.width.toFloat() / region.height.toFloat().coerceAtLeast(1f)
            val baseDrawW = min(viewW, viewH * aspect)
            val baseDrawH = baseDrawW / aspect
            val drawW = baseDrawW * scale
            val drawH = baseDrawH * scale
            val imgLeft = (viewW - drawW) / 2f + pan.x
            val imgTop = (viewH - drawH) / 2f + pan.y
            val tileW = drawW / region.width
            val tileH = drawH / region.height

            val focusTile: (Int, Int, Float) -> Unit = { tx, ty, targetScale ->
                val dw = baseDrawW * targetScale
                val dh = baseDrawH * targetScale
                scale = targetScale
                pan = Offset(
                    -((tx + 0.5f) / region.width - 0.5f) * dw,
                    -((ty + 0.5f) / region.height - 0.5f) * dh
                )
            }
            val visNormLeft = (-imgLeft / drawW).coerceIn(0f, 1f)
            val visNormTop = (-imgTop / drawH).coerceIn(0f, 1f)
            val visNormRight = ((viewW - imgLeft) / drawW).coerceIn(0f, 1f)
            val visNormBottom = ((viewH - imgTop) / drawH).coerceIn(0f, 1f)
            val neededChunks = remember(region.width, region.height, visNormLeft, visNormTop, visNormRight, visNormBottom, perfProfile.prefetchRing) {
                val raw = ChunkGridMath.visibleChunks(
                    regionWidth = region.width,
                    regionHeight = region.height,
                    chunkTiles = perfProfile.chunkTileCount,
                    normLeft = visNormLeft,
                    normTop = visNormTop,
                    normRight = visNormRight,
                    normBottom = visNormBottom,
                    prefetchRing = perfProfile.prefetchRing
                )
                // Sort center-out so chunks nearest the user's focus appear first
                val centerTileX = ((visNormLeft + visNormRight) * 0.5f) * region.width
                val centerTileY = ((visNormTop + visNormBottom) * 0.5f) * region.height
                val ct = perfProfile.chunkTileCount.toFloat()
                raw.sortedBy { cc ->
                    val dx = (cc.cx + 0.5f) * ct - centerTileX
                    val dy = (cc.cy + 0.5f) * ct - centerTileY
                    dx * dx + dy * dy
                }
            }
            LaunchedEffect(neededChunks) { visibleChunkCoords = neededChunks }

            LaunchedEffect(pendingFocusTile) {
                val target = pendingFocusTile ?: return@LaunchedEffect
                focusTile(target.first, target.second, 2.2f)
                pendingFocusTile = null
            }

            // Up-to-date gesture state refs eliminate stale closures during fast pinch/pan
            val latestScale by rememberUpdatedState(scale)
            val latestPan by rememberUpdatedState(pan)
            val latestImgLeft by rememberUpdatedState(imgLeft)
            val latestImgTop by rememberUpdatedState(imgTop)
            val latestTileW by rememberUpdatedState(tileW)
            val latestTileH by rememberUpdatedState(tileH)
            val latestLayer by rememberUpdatedState(activeLayer)
            val latestWeather by rememberUpdatedState(effectiveWeather)
            val latestClockHour by rememberUpdatedState(clock.hour)
            val latestGmView by rememberUpdatedState(gmView)

            // Layer 1 & 2: Opaque Full-Region Base + Seamless Edge-Snapped Chunks + Dirty-Rect Fog
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(region.id, viewW, viewH) {
                        detectTransformGestures { centroid, gesturePan, zoomChange, _ ->
                            val curScale = latestScale
                            val curPan = latestPan
                            val newScale = (curScale * zoomChange).coerceIn(1f, 6.5f)
                            val appliedZoom = newScale / curScale
                            val nextPan = (curPan - centroid) * appliedZoom + centroid + gesturePan
                            val maxPanX = (baseDrawW * (newScale - 1f) * 0.65f) + viewW * 0.25f
                            val maxPanY = (baseDrawH * (newScale - 1f) * 0.65f) + viewH * 0.25f
                            scale = newScale
                            pan = Offset(nextPan.x.coerceIn(-maxPanX, maxPanX), nextPan.y.coerceIn(-maxPanY, maxPanY))
                        }
                    }
                    .pointerInput(region.id, visiblePins, toolMode, fogRevealMode, fogBrushRadius, partyX, partyY, outbreaks, rulerPoints, ecologyMap) {
                        detectTapGestures { tap ->
                            val curLeft = latestImgLeft
                            val curTop = latestImgTop
                            val curTileW = latestTileW
                            val curTileH = latestTileH
                            val curLayer = latestLayer
                            val curHour = latestClockHour
                            val curWeather = latestWeather
                            val curGm = latestGmView
                            val phase = liveActorPhase.floatValue
                            val tx = ((tap.x - curLeft) / curTileW).toInt()
                            val ty = ((tap.y - curTop) / curTileH).toInt()
                            when (toolMode) {
                                AtlasToolMode.FOG -> {
                                    if (curGm && region.inBounds(tx, ty)) {
                                        val next = FogMask.paintCircle(localFog, region.width, region.height, tx, ty, fogBrushRadius, fogRevealMode)
                                        commitExplorationDirty(
                                            next, partyX, partyY,
                                            tx - fogBrushRadius - 1, ty - fogBrushRadius - 1,
                                            tx + fogBrushRadius + 1, ty + fogBrushRadius + 1
                                        )
                                    }
                                }
                                AtlasToolMode.TRAVEL -> {
                                    if (region.inBounds(tx, ty)) {
                                        val plan = WorldTravelPlanner.planRoute(workingRegion, partyX, partyY, tx, ty)
                                        if (plan != null) {
                                            activePlan = plan
                                            planStepIdx = 0
                                        } else onShowMessage("No reachable path to that tile.")
                                    }
                                }
                                AtlasToolMode.RULER -> {
                                    if (region.inBounds(tx, ty)) {
                                        rulerPoints = rulerPoints + RulerPoint(tx, ty)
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
                                    // 1. Check outbreak tap (Surface only)
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val hitOb = outbreaks.firstOrNull { ob ->
                                            val ox = curLeft + (ob.tileX + 0.5f) * curTileW
                                            val oy = curTop + (ob.tileY + 0.5f) * curTileH
                                            hypot((tap.x - ox).toDouble(), (tap.y - oy).toDouble()) <= 40.0
                                        }
                                        if (hitOb != null && (curGm || workingRegion.isExplored(hitOb.tileX, hitOb.tileY))) {
                                            inspectedActor = LivingActorInspection.Outbreak(hitOb)
                                            return@detectTapGestures
                                        }
                                    }
                                    // 2. Check live Roaming Legendary tap using EXACT rendered phase
                                    if (curLayer == AtlasMapLayer.SURFACE && curGm) {
                                        val roamers = WorldSimulationEngine.computeRoamers(world, workingRegion, curHour, phase, allPokemon, curWeather, ecologyMap)
                                        val hitRoamer = roamers.firstOrNull { r ->
                                            val rx = curLeft + r.curX * curTileW
                                            val ry = curTop + r.curY * curTileH
                                            hypot((tap.x - rx).toDouble(), (tap.y - ry).toDouble()) <= 46.0
                                        }
                                        if (hitRoamer != null) {
                                            inspectedActor = LivingActorInspection.Roamer(hitRoamer)
                                            return@detectTapGestures
                                        }
                                    }
                                    // 3. Check POI pin tap
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val hit = visiblePins.minByOrNull { pin ->
                                            val px = curLeft + (pin.tileX + 0.5f) * curTileW
                                            val py = curTop + (pin.tileY + 0.5f) * curTileH
                                            hypot((tap.x - px).toDouble(), (tap.y - py).toDouble())
                                        }?.takeIf { pin ->
                                            val px = curLeft + (pin.tileX + 0.5f) * curTileW
                                            val py = curTop + (pin.tileY + 0.5f) * curTileH
                                            hypot((tap.x - px).toDouble(), (tap.y - py).toDouble()) <= 44.0
                                        }
                                        if (hit != null) {
                                            val hasDossier = hit.category in setOf(
                                                TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE,
                                                TtrpgPinCategory.CITY, TtrpgPinCategory.TOWN,
                                                TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP
                                            )
                                            if (hasDossier) dossierPin = hit else editingPin = hit to false
                                            return@detectTapGestures
                                        }
                                    }
                                    // 4. Check live Ferry tap using EXACT rendered phase
                                    if (curLayer == AtlasMapLayer.SURFACE) {
                                        val ferries = WorldSimulationEngine.computeRegionFerries(region, regionPins, curHour, phase)
                                        val hitFerry = ferries.firstOrNull { v ->
                                            val fx = curLeft + v.curX * curTileW
                                            val fy = curTop + v.curY * curTileH
                                            hypot((tap.x - fx).toDouble(), (tap.y - fy).toDouble()) <= 44.0
                                        }
                                        if (hitFerry != null) {
                                            inspectedActor = LivingActorInspection.Ferry(hitFerry)
                                            return@detectTapGestures
                                        }
                                    }
                                    if (curLayer != AtlasMapLayer.SURFACE) {
                                        if (region.inBounds(tx, ty)) {
                                            inspectedLayerTile = Triple(curLayer, tx, ty)
                                        }
                                        return@detectTapGestures
                                    }
                                    if (region.inBounds(tx, ty)) {
                                        lastRoll = null
                                        inspectedTile = tx to ty
                                    }
                                }
                            }
                        }
                    }
            ) {
                val imgFilter = if (artStyle == AtlasArtStyle.PIXEL_DS) FilterQuality.None else FilterQuality.Low
                // Opaque full-region base guarantees ZERO cutoff or blank boxes anywhere on screen
                if (activeLayer == AtlasMapLayer.SURFACE) {
                    fallbackBitmap?.let { bmp ->
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                            dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                            filterQuality = imgFilter
                        )
                    }
                }
                // Edge-snapped chunk blits from byte-budgeted LRU cache (zero 1px seams!)
                if (chunkRevision >= 0) {
                    val rgb565 = perfProfile.useRgb565Chunks
                    val activeFoam = if (foamEnabled) foamFrame else 0
                    for (cc in neededChunks) {
                        val key = ChunkedAtlasRenderer.keyFor(
                            region = region, layer = activeLayer, coord = cc, lod = activeLod,
                            pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                            artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                            foamFrame = activeFoam
                        )
                        // Fallback to frame 0 during brief 2-frame foam transitions so no chunk flickers!
                        val chunkImg = ChunkedAtlasRenderer.getIfCached(key)
                            ?: (if (activeFoam == 1) {
                                ChunkedAtlasRenderer.getIfCached(
                                    ChunkedAtlasRenderer.keyFor(
                                        region = region, layer = activeLayer, coord = cc, lod = activeLod,
                                        pinCount = regionPins.size, darkTheme = darkTheme, rgb565 = rgb565,
                                        artStyle = artStyle, season = activeSeason, timeOfDay = clock.timeOfDay,
                                        foamFrame = 0
                                    )
                                )
                            } else null)
                            ?: continue
                        val b = ChunkGridMath.chunkBounds(cc, region.width, region.height, perfProfile.chunkTileCount)
                        val dstX = (imgLeft + b.startX * tileW).roundToInt()
                        val dstY = (imgTop + b.startY * tileH).roundToInt()
                        val dstRight = (imgLeft + b.endX * tileW).roundToInt()
                        val dstBottom = (imgTop + b.endY * tileH).roundToInt()
                        drawImage(
                            image = chunkImg,
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize((dstRight - dstX).coerceAtLeast(1), (dstBottom - dstY).coerceAtLeast(1)),
                            filterQuality = imgFilter
                        )
                    }
                }
                // Surface Fog of War dirty-rect bitmap
                if (activeLayer == AtlasMapLayer.SURFACE && fogRevision >= 0) {
                    drawImage(
                        image = pooledFog.imageBitmap,
                        dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                        filterQuality = imgFilter
                    )
                }
            }

            // Layer 3: Allocation-Free Viewport-Culled Animated Overlay
            RegionLiveOverlay(
                world = world,
                region = workingRegion,
                ecologyMap = ecologyMap,
                showHabitatZones = showHabitatZones,
                activeLayer = activeLayer,
                activePortals = activePortals,
                regionPins = regionPins,
                visiblePins = visiblePins,
                outbreaks = if (activeLayer == AtlasMapLayer.SURFACE) outbreaks else emptyList(),
                clock = clock,
                weather = effectiveWeather,
                gmView = gmView,
                showRoutes = showRoutes,
                showAllRouteLabels = layerFilter == PinLayerFilter.ROUTES || scale >= 1.35f,
                scale = scale,
                imgLeft = imgLeft,
                imgTop = imgTop,
                tileW = tileW,
                tileH = tileH,
                partyX = partyX,
                partyY = partyY,
                activePlan = activePlan,
                rulerPoints = rulerPoints,
                perfProfile = perfProfile,
                allPokemon = allPokemon,
                liveActorPhaseOut = liveActorPhase,
                activeSeason = activeSeason,
                finderHit = finderHit,
                artStyle = artStyle
            )

            // Floating HUD Bottom-Left: Pixel Compass Rose + Dynamic Scale Bar
            CompassRoseAndScaleBar(
                tileScreenPx = tileW,
                artStyle = artStyle,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 74.dp)
            )

            // Floating HUD Top-Left: Mini-Map (compact, single corner widget — no duplicate clock pill!)
            AtlasMiniMap(
                previewBitmap = miniMapBitmap,
                fogBitmap = if (activeLayer == AtlasMapLayer.SURFACE && fogRevision >= 0) pooledFog.imageBitmap else null,
                regionWidth = region.width,
                regionHeight = region.height,
                partyX = partyX,
                partyY = partyY,
                outbreaks = if (activeLayer == AtlasMapLayer.SURFACE) outbreaks else emptyList(),
                viewportNormLeft = visNormLeft,
                viewportNormTop = visNormTop,
                viewportNormRight = visNormRight,
                viewportNormBottom = visNormBottom,
                onTapNormalized = { nx, ny ->
                    focusTile((nx * region.width).toInt().coerceIn(0, region.width - 1), (ny * region.height).toInt().coerceIn(0, region.height - 1), scale.coerceAtLeast(1.8f))
                },
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            )

            // Live Roamer Sighting Alert Pill (top-right, 1-tap focus to live roamer location)
            if (activeLayer == AtlasMapLayer.SURFACE && topRoamerAlert != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TacticalSurface.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            1.dp,
                            if (topRoamerAlert.isPeak) TacticalAmber else ScannerCyan.copy(alpha = 0.7f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            val live = WorldSimulationEngine.computeRoamers(
                                world, workingRegion, clock.hour, liveActorPhase.floatValue, allPokemon, effectiveWeather, ecologyMap
                            ).firstOrNull { it.id == topRoamerAlert.roamerId }
                            if (live != null) {
                                focusTile(live.tileX, live.tileY, 2.2f)
                                inspectedActor = LivingActorInspection.Roamer(live)
                            } else {
                                focusTile(topRoamerAlert.tileX, topRoamerAlert.tileY, 2.2f)
                            }
                        }
                        .testTag("atlas_roamer_alert_pill")
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.padding(end = 4.dp)) {
                            Text(
                                topRoamerAlert.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (topRoamerAlert.isPeak) TacticalAmber else ScannerCyan,
                                maxLines = 1
                            )
                            Text(
                                topRoamerAlert.reason,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = SlateMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { dismissedAlertId = "${topRoamerAlert.roamerId}_${topRoamerAlert.reason}" }
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Dismiss sighting", tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Contextual 1-tap Portal Jump Pill when party stands near a Sky/Underground portal
            if (nearbyPortal != null && toolMode != AtlasToolMode.RULER && activePlan == null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TacticalSurface.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, TacticalAmber.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .clickable {
                            activeLayer = nearbyPortal.toLayer
                            onShowMessage("Entered ${nearbyPortal.toLayer.label} via ${nearbyPortal.label}")
                        }
                        .testTag("atlas_portal_jump_pill")
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(18.dp))
                        Text(
                            "Enter ${nearbyPortal.toLayer.shortLabel} (${nearbyPortal.label})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Floating Ruler Measurement Bar
            if (toolMode == AtlasToolMode.RULER) {
                RulerMeasurementBar(
                    summary = rulerSummary,
                    onConvertToRoute = {
                        val dest = rulerPoints.lastOrNull() ?: return@RulerMeasurementBar
                        val plan = WorldTravelPlanner.planRoute(workingRegion, partyX, partyY, dest.x, dest.y)
                        if (plan != null) {
                            activePlan = plan
                            planStepIdx = 0
                            toolMode = AtlasToolMode.TRAVEL
                            rulerPoints = emptyList()
                        } else {
                            onShowMessage("No reachable A* route to endpoint.")
                        }
                    },
                    onClear = { rulerPoints = emptyList() },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp)
                )
            }

            // Floating Travel Planner Bar
            activePlan?.let { plan ->
                if (toolMode != AtlasToolMode.RULER) {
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
                                TextButton(onClick = { activePlan = null; planStepIdx = 0 }) { Text("Clear") }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val nextIdx = (planStepIdx + 1).coerceAtMost(plan.path.lastIndex)
                                        val step = plan.path[nextIdx]
                                        planStepIdx = nextIdx
                                        movePartyAndReveal(step.x, step.y, revealRadius = 3)
                                        val ob = outbreaks.firstOrNull { kotlin.math.abs(it.tileX - step.x) + kotlin.math.abs(it.tileY - step.y) <= 1 }
                                        val chance = WorldTravelPlanner.encounterChancePct(workingRegion, step.x, step.y) + if (ob != null) 25 else 0
                                        if (chance > 0 && Random.nextInt(100) < chance) {
                                            val diff = WorldAtlasGenerator.terrainDifficulty(workingRegion, step.x, step.y, starterPin)
                                            val table = PokemonEcologyEngine.buildEncounterTable(
                                                allPokemon = allPokemon,
                                                biome = workingRegion.biomeAt(step.x, step.y),
                                                regionMinLevel = region.minLevel,
                                                regionMaxLevel = region.maxLevel,
                                                tileDifficulty = diff,
                                                allowedGens = world.allowedGenerations,
                                                seed = System.nanoTime(),
                                                timeOfDay = clock.timeOfDay,
                                                weather = effectiveWeather,
                                                activeOutbreak = ob
                                            )
                                            lastRoll = PokemonEcologyEngine.rollEncounter(
                                                table,
                                                workingRegion.biomeAt(step.x, step.y).displayName,
                                                System.nanoTime(),
                                                shinyMultiplier = ob?.shinyMultiplier ?: 1
                                            )
                                            inspectedTile = step.x to step.y
                                            onShowMessage(if (ob != null) "Mass Outbreak encounter!" else "Wild encounter on the road!")
                                        }
                                        if (nextIdx >= plan.path.lastIndex) {
                                            activePlan = null
                                            planStepIdx = 0
                                            onShowMessage("Party arrived at destination!")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_travel_step_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                                ) { Text("Step (+1)", fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = {
                                        val revealedFog = FogMask.paintPath(localFog, region.width, region.height, plan.path.map { it.x to it.y }, radius = 2)
                                        val dest = plan.path.last()
                                        commitExplorationDirty(revealedFog, dest.x, dest.y, 0, 0, region.width - 1, region.height - 1)
                                        activePlan = null
                                        planStepIdx = 0
                                        onShowMessage("Party marched to (${dest.x}, ${dest.y})!")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_travel_walk_all_btn")
                                ) { Text("Walk All", fontWeight = FontWeight.Bold) }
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
                    onJumpToTile = { tx, ty -> focusTile(tx, ty, 2.5f) },
                    onDismiss = { showDirectory = false }
                )
            }
        }

        // Bottom Mode Dock (Inspect / Travel / Ruler / Fog / Pin)
        Surface(color = TacticalSurface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val modes = if (gmView) AtlasToolMode.entries else listOf(AtlasToolMode.INSPECT, AtlasToolMode.TRAVEL, AtlasToolMode.RULER, AtlasToolMode.PIN)
                modes.forEach { mode ->
                    val active = toolMode == mode
                    val icon = when (mode) {
                        AtlasToolMode.INSPECT -> Icons.Rounded.TouchApp
                        AtlasToolMode.TRAVEL -> Icons.Rounded.DirectionsWalk
                        AtlasToolMode.RULER -> Icons.Rounded.Straighten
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
                                if (mode != AtlasToolMode.RULER) rulerPoints = emptyList()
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

    if (showClockDialog) {
        WorldClockWeatherDialog(
            clock = clock,
            effectiveWeather = effectiveWeather,
            onUpdateClock = onUpdateClock,
            onSyncWeatherToArena = onSyncWeatherToArena,
            onDismiss = { showClockDialog = false }
        )
    }

    if (showQuestBoard) {
        QuestBoardDialog(
            regionName = region.name,
            quests = regionQuests,
            shinyMode = shinyMode,
            onSetStatus = { q, nextStatus ->
                val updated = questStatuses.toMutableMap()
                updated[q.id] = nextStatus
                questStatuses = updated
                onUpdateWorldNotes(RegionalQuestEngine.encodeIntoWorldNotes(world.gmNotes, updated))
                onShowMessage(
                    when (nextStatus) {
                        QuestStatus.ACTIVE -> "Accepted: ${q.title}"
                        QuestStatus.COMPLETED -> "Completed: ${q.title} (+${q.rewardText})"
                        QuestStatus.AVAILABLE -> "Reopened: ${q.title}"
                    }
                )
            },
            onJumpToQuest = { q ->
                showQuestBoard = false
                activeLayer = q.targetLayer
                pendingFocusTile = q.targetX to q.targetY
                onShowMessage("Focused ${q.title} (${q.targetLayer.shortLabel})")
            },
            onBattleTarget = { id, lv ->
                showQuestBoard = false
                onSendEncounterToArena(id, lv, effectiveWeather)
            },
            onRefreshBoard = {
                questRefreshNonce++
                onShowMessage("Posted fresh regional bounties!")
            },
            onDismiss = { showQuestBoard = false }
        )
    }

    if (showPerfDialog) {
        PerformanceProfileDialog(
            selectedMode = perfMode,
            resolved = perfProfile,
            cacheBytes = ChunkedAtlasRenderer.cacheUsageBytes(),
            apiLevel = apiLevel,
            artStyle = artStyle,
            onSelectArtStyle = {
                onUpdateArtStyle(it)
                onShowMessage("Map style: ${it.label}")
            },
            onSelectMode = {
                onUpdatePerfMode(it)
                onShowMessage("Performance mode: ${it.shortLabel}")
            },
            onTrimNow = {
                ChunkedAtlasRenderer.trimMemory()
                RegionBitmapRenderer.trimMemory()
                onShowMessage("Map cache trimmed!")
            },
            onDismiss = { showPerfDialog = false }
        )
    }

    inspectedLayerTile?.let { (lyr, lx, ly) ->
        val dl = if (lyr == AtlasMapLayer.SKY) skyLayer else underLayer
        if (dl != null) {
            val tk = dl.tileAt(lx, ly)
            val portal = dl.portalAt(lx, ly, tolerance = 1)
            val enc = remember(lyr, lx, ly, allPokemon.size, world.allowedGenerations) {
                MultiLayerMapEngine.buildLayerEncounterTable(
                    allPokemon = allPokemon,
                    tile = tk,
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    allowedGens = world.allowedGenerations,
                    seed = region.seed xor (lx * 92837111L) xor (ly * 689287499L)
                )
            }
            LayerTileInspectorDialog(
                layer = lyr,
                tileX = lx,
                tileY = ly,
                tileKind = tk,
                portal = portal,
                encounters = enc,
                shinyMode = shinyMode,
                onJumpPortal = { p ->
                    inspectedLayerTile = null
                    activeLayer = p.toLayer
                    pendingFocusTile = p.tileX to p.tileY
                    onShowMessage("Returned to ${p.toLayer.label}")
                },
                onBattleEncounter = { id, lv ->
                    inspectedLayerTile = null
                    onSendEncounterToArena(id, lv, effectiveWeather)
                },
                onOpenDossier = { id ->
                    inspectedLayerTile = null
                    onOpenPokemonDossier(id)
                },
                onDismiss = { inspectedLayerTile = null }
            )
        }
    }

    inspectedActor?.let { actor ->
        LivingActorDialog(
            actor = actor,
            shinyMode = shinyMode,
            weather = effectiveWeather,
            onBoardFerry = { dx, dy ->
                movePartyAndReveal(dx, dy, revealRadius = 4)
                pendingFocusTile = dx to dy
                onShowMessage("Ferry docked! Party arrived at port.")
            },
            onSendToArena = onSendEncounterToArena,
            onOpenDossier = onOpenPokemonDossier,
            onDismiss = { inspectedActor = null }
        )
    }

    inspectedTile?.let { (tx, ty) ->
        val difficulty = remember(region.id, tx, ty, starterPin) {
            WorldAtlasGenerator.terrainDifficulty(workingRegion, tx, ty, starterPin)
        }
        val activeOb = remember(outbreaks, tx, ty) {
            outbreaks.firstOrNull { kotlin.math.abs(it.tileX - tx) + kotlin.math.abs(it.tileY - ty) <= 1 }
        }
        val zone = remember(ecologyMap, tx, ty) { ecologyMap.zoneAt(tx, ty) }
        val borderNeighbor = remember(ecologyMap, tx, ty) { ecologyMap.compatibleBorderNeighbor(tx, ty) }
        val isBorder = remember(ecologyMap, tx, ty) { ecologyMap.isBiomeBorder(tx, ty) }
        val table = remember(zone, borderNeighbor, difficulty, clock.timeOfDay, effectiveWeather, activeOb) {
            if (zone != null) {
                PokemonEcologyEngine.buildZoneEncounterTable(
                    zone = zone,
                    borderNeighbor = borderNeighbor,
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    tileDifficulty = difficulty,
                    timeOfDay = clock.timeOfDay,
                    weather = effectiveWeather,
                    activeOutbreak = activeOb
                )
            } else {
                PokemonEcologyEngine.buildEncounterTable(
                    allPokemon = allPokemon,
                    biome = workingRegion.biomeAt(tx, ty),
                    regionMinLevel = region.minLevel,
                    regionMaxLevel = region.maxLevel,
                    tileDifficulty = difficulty,
                    allowedGens = world.allowedGenerations,
                    seed = region.seed xor workingRegion.biomeAt(tx, ty).ordinal.toLong(),
                    timeOfDay = clock.timeOfDay,
                    weather = effectiveWeather,
                    activeOutbreak = activeOb
                )
            }
        }
        TileInspectorDialog(
            region = workingRegion,
            tileX = tx,
            tileY = ty,
            table = table,
            lastRoll = lastRoll,
            shinyMode = shinyMode,
            habitatZone = zone,
            isBorderTile = isBorder,
            season = activeSeason,
            onRoll = {
                rollCounter++
                lastRoll = PokemonEcologyEngine.rollEncounter(
                    table = table,
                    biomeName = zone?.name ?: workingRegion.biomeAt(tx, ty).displayName,
                    seed = System.nanoTime() xor (rollCounter * 9973L),
                    shinyMultiplier = activeOb?.shinyMultiplier ?: 1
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
                    title = "${zone?.name ?: workingRegion.biomeAt(tx, ty).shortLabel} Camp",
                    recommendedLevel = (region.minLevel + (region.maxLevel - region.minLevel) * difficulty).toInt(),
                    discovered = true
                ) to true
            },
            onOpenDossier = { id -> inspectedTile = null; onOpenPokemonDossier(id) },
            onSendToArena = { id, lv -> inspectedTile = null; onSendEncounterToArena(id, lv, effectiveWeather) },
            onLaunchPack = { ids, lv, label -> inspectedTile = null; onSendEncounterPackToArena(ids, lv, label) },
            onLogDiscovery = { placeName ->
                onAddExpeditionLog(
                    com.example.domain.ExpeditionLogEntry(
                        worldId = world.id,
                        regionName = "${region.name} · $placeName",
                        dayNumber = clock.dayCount,
                        seasonName = activeSeason.displayName,
                        category = com.example.domain.ExpeditionLogCategory.DISCOVERY,
                        title = "Surveyed $placeName",
                        body = "Biome: ${workingRegion.biomeAt(tx, ty).displayName}, elevation ${workingRegion.elevationAt(tx, ty)}m.",
                        tileX = tx,
                        tileY = ty
                    )
                )
            },
            onOpenCaptureCalc = { inspectedTile = null; onOpenCaptureCalculator() },
            onDismiss = { inspectedTile = null }
        )
    }

    if (showSpeciesFinder) {
        SpeciesFinderSheet(
            allPokemon = allPokemon,
            activeHitName = finderPokemon?.displayName,
            activeHitCount = finderHit?.totalHits ?: 0,
            shinyMode = shinyMode,
            onSelectSpecies = { p ->
                finderPokemon = p
                val hit = com.example.domain.SpeciesFinderEngine.findInRegion(p.id, regionPins, ecologyMap, activeRoamersForAlerts)
                when {
                    hit.matchingZones.isNotEmpty() -> {
                        val z = hit.matchingZones.first()
                        pendingFocusTile = z.centroidX.toInt() to z.centroidY.toInt()
                        onShowMessage("Found ${p.displayName} in ${hit.totalHits} habitat/spot(s)")
                    }
                    hit.matchingShrines.isNotEmpty() -> {
                        val s = hit.matchingShrines.first()
                        pendingFocusTile = s.tileX to s.tileY
                        onShowMessage("${p.displayName} shrine located at ${s.title}")
                    }
                    hit.matchingRoamers.isNotEmpty() -> {
                        val r = hit.matchingRoamers.first()
                        pendingFocusTile = r.tileX to r.tileY
                        onShowMessage("${p.displayName} is roaming nearby!")
                    }
                    else -> onShowMessage("No sightings of ${p.displayName} in ${region.name}")
                }
            },
            onClearFilter = { finderPokemon = null },
            onDismiss = { showSpeciesFinder = false }
        )
    }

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
        val canExplore = pin.category in setOf(TtrpgPinCategory.LEAGUE, TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE)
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
                    onChallengeLeader(title, team, effectiveWeather)
                },
                onExploreDungeon = if (canExplore) {
                    {
                        dossierPin = null
                        activeDungeon = DungeonGenerator.generateDungeon(pin, workingRegion, allPokemon, world.allowedGenerations)
                    }
                } else null,
                onOpenPokemonDossier = { id -> dossierPin = null; onOpenPokemonDossier(id) },
                onEditPin = { dossierPin = null; editingPin = pin to false },
                onDismiss = { dossierPin = null }
            )
        }
    }

    editingPin?.let { (pin, isNew) ->
        val canExplore = pin.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE, TtrpgPinCategory.LEAGUE, TtrpgPinCategory.DANGER)
        PinEditorDialog(
            initialPin = pin,
            isNew = isNew,
            onSave = { updated -> onUpsertPin(updated); editingPin = null },
            onDelete = if (!isNew) { { onDeletePin(pin.id); editingPin = null } } else null,
            onOpenPokemon = { id -> editingPin = null; onOpenPokemonDossier(id) },
            onBattlePokemon = { id, lv -> editingPin = null; onSendEncounterToArena(id, lv, effectiveWeather) },
            onExploreDungeon = if (canExplore) {
                {
                    editingPin = null
                    activeDungeon = DungeonGenerator.generateDungeon(pin, workingRegion, allPokemon, world.allowedGenerations)
                }
            } else null,
            onDismiss = { editingPin = null }
        )
    }

    activeDungeon?.let { dungeon ->
        DungeonExplorerDialog(
            dungeon = dungeon,
            gmView = gmView,
            onChallengeBoss = { title, roster ->
                activeDungeon = null
                onChallengeLeader(title, roster, effectiveWeather)
            },
            onShowMessage = onShowMessage,
            onDismiss = { activeDungeon = null }
        )
    }
}

/**
 * Isolated viewport-culled live animation layer:
 * renders ferries, roaming legendaries, outbreaks, routes, pins, party beacon,
 * ruler polyline, atmospheric time-of-day tint & animated weather particles without
 * ever recomposing the heavy static terrain or UI controls!
 */
@Composable
private fun RegionLiveOverlay(
    world: TtrpgWorld,
    region: TtrpgRegion,
    ecologyMap: RegionEcologyMap,
    showHabitatZones: Boolean,
    activeLayer: AtlasMapLayer,
    activePortals: List<LayerPortal>,
    regionPins: List<TtrpgPin>,
    visiblePins: List<TtrpgPin>,
    outbreaks: List<MassOutbreak>,
    clock: WorldClockState,
    weather: RegionWeather,
    gmView: Boolean,
    showRoutes: Boolean,
    showAllRouteLabels: Boolean,
    scale: Float,
    imgLeft: Float,
    imgTop: Float,
    tileW: Float,
    tileH: Float,
    partyX: Int,
    partyY: Int,
    activePlan: TravelPlan?,
    rulerPoints: List<RulerPoint>,
    perfProfile: ResolvedPerfProfile,
    allPokemon: List<PokemonSummary>,
    liveActorPhaseOut: androidx.compose.runtime.MutableFloatState,
    activeSeason: com.example.domain.WorldSeason = com.example.domain.WorldSeason.SPRING,
    finderHit: com.example.domain.SpeciesFinderHit? = null,
    artStyle: AtlasArtStyle = AtlasArtStyle.PIXEL_DS
) {
    // Demand-gated ticker: 0% idle CPU in Ultra Perf mode!
    var animClockMs by remember { mutableLongStateOf(0L) }
    val shouldTick = perfProfile.enableLiveLoop && perfProfile.animationIntervalMs > 0L
    LaunchedEffect(shouldTick, perfProfile.animationIntervalMs) {
        AtlasRenderStats.isIdleLoopSleeping = !shouldTick
        if (!shouldTick) return@LaunchedEffect
        val step = perfProfile.animationIntervalMs.coerceAtLeast(16L)
        while (true) {
            delay(step)
            animClockMs += step
        }
    }
    val beaconPhase = if (shouldTick) (animClockMs % 1800L) / 1800f else 0f
    val actorPhase = if (shouldTick) (animClockMs % 18000L) / 9000f else 0f
    liveActorPhaseOut.floatValue = actorPhase
    // Pre-baked PathEffect ring buffer: ZERO native allocations per frame across all tiers!
    val routeDashRing = remember {
        Array(8) { i ->
            PathEffect.dashPathEffect(floatArrayOf(12f, 8f), -(i * 5f))
        }
    }
    val routeDash = routeDashRing[(beaconPhase * 8f).toInt() and 7]
    val rulerDash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f) }
    val roamerPathDash = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val scratchPath = remember { Path() }
    val labelPaint = remember {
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

    val amberCol = TacticalAmber
    val emeraldCol = TacticalEmerald
    val cyanCol = ScannerCyan
    val crimsonCol = SensorCrimson

    Canvas(modifier = Modifier.fillMaxSize()) {
        // 0. Optional Habitat Zone boundary contour lines (zero per-frame allocation)
        if (showHabitatZones && activeLayer == AtlasMapLayer.SURFACE) {
            val segs = ecologyMap.boundarySegments
            val lineCol = emeraldCol.copy(alpha = 0.58f)
            var i = 0
            while (i + 3 < segs.size) {
                val x0 = imgLeft + segs[i] * tileW
                val y0 = imgTop + segs[i + 1] * tileH
                val x1 = imgLeft + segs[i + 2] * tileW
                val y1 = imgTop + segs[i + 3] * tileH
                if (x1 >= -8f && x0 <= size.width + 8f && y1 >= -8f && y0 <= size.height + 8f) {
                    drawLine(lineCol, Offset(x0, y0), Offset(x1, y1), strokeWidth = 1.6f)
                }
                i += 4
            }
        }

        // 1. Subtle atmospheric wash (Pixel DS already bakes real Season & Time palettes directly into sprites!)
        if (activeLayer == AtlasMapLayer.SURFACE && perfProfile.enableAmbientFx) {
            if (artStyle != AtlasArtStyle.PIXEL_DS) {
                if (activeSeason.terrainTintArgb != 0L) {
                    drawRect(Color(activeSeason.terrainTintArgb))
                }
                if (clock.timeOfDay.tintAlpha > 0f) {
                    drawRect(Color(clock.timeOfDay.tintArgb).copy(alpha = clock.timeOfDay.tintAlpha))
                }
            }
            if (weather.tintAlpha > 0f) {
                drawRect(Color(weather.tintArgb).copy(alpha = weather.tintAlpha))
            }
            // Drifting DS pixel cloud shadows gliding across the landscape
            if (artStyle == AtlasArtStyle.PIXEL_DS && perfProfile.enableCloudShadows) {
                val shadowCol = Color(0xFF0E1D33).copy(alpha = 0.08f)
                val drift = (actorPhase * size.width * 1.4f)
                for (ci in 0 until 3) {
                    val cw = (110f + ci * 42f)
                    val ch = (42f + ci * 14f)
                    val cx = ((ci * 260f + drift) % (size.width + cw)) - cw
                    val cy = 90f + ci * (size.height * 0.28f)
                    drawRect(shadowCol, Offset(cx, cy), androidx.compose.ui.geometry.Size(cw, ch))
                    drawRect(shadowCol, Offset(cx + 18f, cy - 12f), androidx.compose.ui.geometry.Size(cw * 0.65f, 12f))
                }
            }
        }

        // 1b. Species & Zone Finder highlight beacons
        if (activeLayer == AtlasMapLayer.SURFACE && finderHit != null && !finderHit.isEmpty) {
            val pulse = if (shouldTick) 1f + 0.18f * kotlin.math.sin(beaconPhase * 6.28f).toFloat() else 1f
            finderHit.matchingZones.forEach { z ->
                val cx = imgLeft + (z.centroidX + 0.5f) * tileW
                val cy = imgTop + (z.centroidY + 0.5f) * tileH
                drawCircle(cyanCol.copy(alpha = 0.22f), radius = (tileW * 2.2f * pulse).coerceAtLeast(18f), center = Offset(cx, cy))
                drawCircle(cyanCol, radius = (tileW * 1.4f).coerceAtLeast(12f), center = Offset(cx, cy), style = Stroke(width = 3f))
            }
            finderHit.matchingShrines.forEach { pin ->
                val cx = imgLeft + (pin.tileX + 0.5f) * tileW
                val cy = imgTop + (pin.tileY + 0.5f) * tileH
                drawCircle(amberCol, radius = (tileW * 1.6f * pulse).coerceAtLeast(14f), center = Offset(cx, cy), style = Stroke(width = 3.5f))
            }
        }

        // 2. Capped weather particles (crisp pixel blocks in Pixel DS mode; 0 in Ultra Perf!)
        val maxP = perfProfile.weatherParticleCap
        if (activeLayer == AtlasMapLayer.SURFACE && maxP > 0) {
            if (weather == RegionWeather.RAIN || weather == RegionWeather.STORM) {
                val dropColor = Color(0xFFBAE6FD).copy(alpha = if (weather == RegionWeather.STORM) 0.55f else 0.36f)
                val count = (if (weather == RegionWeather.STORM) maxP else (maxP * 2) / 3).coerceAtLeast(1)
                for (i in 0 until count) {
                    val fx = (((i * 73f + beaconPhase * 220f) % size.width))
                    val fy = (((i * 117f + beaconPhase * 520f) % size.height))
                    if (artStyle == AtlasArtStyle.PIXEL_DS) {
                        // Crisp stepped pixel rain dash
                        drawRect(dropColor, Offset(fx, fy), androidx.compose.ui.geometry.Size(3f, 8f))
                        drawRect(dropColor, Offset(fx - 3f, fy + 8f), androidx.compose.ui.geometry.Size(3f, 8f))
                    } else {
                        drawLine(dropColor, Offset(fx, fy), Offset(fx - 8f, fy + 22f), strokeWidth = 1.6f)
                    }
                }
            } else if (weather == RegionWeather.SNOW) {
                for (i in 0 until maxP) {
                    val fx = (((i * 91f + beaconPhase * 80f) % size.width))
                    val fy = (((i * 133f + beaconPhase * 240f) % size.height))
                    if (artStyle == AtlasArtStyle.PIXEL_DS) {
                        val sz = if ((i and 1) == 0) 5f else 3f
                        drawRect(Color.White.copy(alpha = 0.72f), Offset(fx, fy), androidx.compose.ui.geometry.Size(sz, sz))
                    } else {
                        drawCircle(Color.White.copy(alpha = 0.55f), 2.5f, Offset(fx, fy))
                    }
                }
            } else if (weather == RegionWeather.SAND) {
                for (i in 0 until (maxP / 2).coerceAtLeast(1)) {
                    val fx = (((i * 107f + beaconPhase * 380f) % size.width))
                    val fy = (((i * 89f + beaconPhase * 40f) % size.height))
                    if (artStyle == AtlasArtStyle.PIXEL_DS) {
                        drawRect(Color(0xFFFDE68A).copy(alpha = 0.42f), Offset(fx, fy), androidx.compose.ui.geometry.Size(14f, 3f))
                    } else {
                        drawLine(Color(0xFFFDE68A).copy(alpha = 0.32f), Offset(fx, fy), Offset(fx + 26f, fy + 3f), strokeWidth = 2f)
                    }
                }
            }
        }

        // 2b. Sky / Underground Portal Diamonds across active layer (reusing scratchPath)
        activePortals.forEach { p ->
            val px = imgLeft + (p.tileX + 0.5f) * tileW
            val py = imgTop + (p.tileY + 0.5f) * tileH
            if (px < -40f || px > size.width + 40f || py < -40f || py > size.height + 40f) return@forEach
            val pColor = if (p.toLayer == AtlasMapLayer.SKY) cyanCol else amberCol
            val d = 8f
            scratchPath.reset()
            scratchPath.moveTo(px, py - d); scratchPath.lineTo(px + d, py); scratchPath.lineTo(px, py + d); scratchPath.lineTo(px - d, py); scratchPath.close()
            drawPath(scratchPath, Color.White)
            drawPath(scratchPath, pColor, style = Stroke(2.2f))
        }

        // 3. Planned Travel Route (reuses scratchPath)
        activePlan?.let { plan ->
            if (plan.path.size >= 2) {
                scratchPath.reset()
                scratchPath.moveTo(imgLeft + (plan.path[0].x + 0.5f) * tileW, imgTop + (plan.path[0].y + 0.5f) * tileH)
                for (i in 1 until plan.path.size) {
                    scratchPath.lineTo(imgLeft + (plan.path[i].x + 0.5f) * tileW, imgTop + (plan.path[i].y + 0.5f) * tileH)
                }
                drawPath(scratchPath, Color.Black.copy(alpha = 0.45f), style = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(scratchPath, Color(0xFF38BDF8), style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = routeDash))
                val dest = plan.path.last()
                drawCircle(Color(0xFF38BDF8), 10f, Offset(imgLeft + (dest.x + 0.5f) * tileW, imgTop + (dest.y + 0.5f) * tileH))
                drawCircle(Color.White, 5f, Offset(imgLeft + (dest.x + 0.5f) * tileW, imgTop + (dest.y + 0.5f) * tileH))
            }
        }

        // 4. Multi-point Ruler polyline (reuses scratchPath & rulerDash)
        if (rulerPoints.isNotEmpty()) {
            if (rulerPoints.size >= 2) {
                scratchPath.reset()
                scratchPath.moveTo(imgLeft + (rulerPoints[0].x + 0.5f) * tileW, imgTop + (rulerPoints[0].y + 0.5f) * tileH)
                for (i in 1 until rulerPoints.size) {
                    scratchPath.lineTo(imgLeft + (rulerPoints[i].x + 0.5f) * tileW, imgTop + (rulerPoints[i].y + 0.5f) * tileH)
                }
                drawPath(scratchPath, Color.Black.copy(alpha = 0.4f), style = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(scratchPath, amberCol, style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = rulerDash))
            }
            rulerPoints.forEachIndexed { idx, pt ->
                val cx = imgLeft + (pt.x + 0.5f) * tileW
                val cy = imgTop + (pt.y + 0.5f) * tileH
                drawCircle(Color.White, 9f, Offset(cx, cy))
                drawCircle(if (idx == 0) emeraldCol else amberCol, 6f, Offset(cx, cy))
            }
        }

        // 5. Viewport-culled Route Plaques
        if (showRoutes && region.routeLabels.isNotEmpty()) {
            val nativeCanvas = drawContext.canvas.nativeCanvas
            region.routeLabels.forEachIndexed { idx, rl ->
                if (!gmView && !region.isExplored(rl.tileX, rl.tileY)) return@forEachIndexed
                if (!showAllRouteLabels && idx % 2 != 0 && !rl.name.contains("Victory", ignoreCase = true)) return@forEachIndexed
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

        // 6. Viewport-culled Mass Outbreaks
        outbreaks.forEach { ob ->
            if (!gmView && !region.isExplored(ob.tileX, ob.tileY)) return@forEach
            val ox = imgLeft + (ob.tileX + 0.5f) * tileW
            val oy = imgTop + (ob.tileY + 0.5f) * tileH
            if (ox < -60f || ox > size.width + 60f || oy < -60f || oy > size.height + 60f) return@forEach
            drawCircle(amberCol.copy(alpha = (1f - beaconPhase) * 0.7f), 14f + beaconPhase * 24f, Offset(ox, oy), style = Stroke(3f))
            drawCircle(Color.White, 10f, Offset(ox, oy))
            drawCircle(emeraldCol, 7.5f, Offset(ox, oy))
        }

        // 7-9. Surface-only ferries, roaming legendaries, and POI markers
        if (activeLayer == AtlasMapLayer.SURFACE) {
            // 7. Animated Ferry Vessels sailing between Harbor Ports (reuses scratchPath)
            val ferries = WorldSimulationEngine.computeRegionFerries(region, regionPins, clock.hour, actorPhase)
            ferries.forEach { v ->
                val fx = imgLeft + v.curX * tileW
                val fy = imgTop + v.curY * tileH
                if (fx < -40f || fx > size.width + 40f || fy < -40f || fy > size.height + 40f) return@forEach
                rotate(degrees = v.headingDeg, pivot = Offset(fx, fy)) {
                    scratchPath.reset()
                    scratchPath.moveTo(fx + 10f, fy)
                    scratchPath.lineTo(fx - 7f, fy - 5f)
                    scratchPath.lineTo(fx - 9f, fy)
                    scratchPath.lineTo(fx - 7f, fy + 5f)
                    scratchPath.close()
                    drawPath(scratchPath, Color.White)
                    drawPath(scratchPath, Color(0xFF0284C7), style = Stroke(2f))
                    drawCircle(crimsonCol, 2.5f, Offset(fx - 1f, fy))
                }
            }

            // 8. Authentic Roaming Legendary Actors (habitat routes, boosted aura on weather/time match)
            if (gmView) {
                val roamers = WorldSimulationEngine.computeRoamers(world, region, clock.hour, actorPhase, allPokemon, weather, ecologyMap)
                roamers.forEach { r ->
                    val auraColor = if (r.isPeakActivity) amberCol else if (r.isBoosted) emeraldCol else cyanCol
                    // Faint patrol loop when zoomed in or boosted
                    if ((scale >= 1.25f || r.isBoosted) && r.pathWaypoints.size >= 3) {
                        scratchPath.reset()
                        scratchPath.moveTo(imgLeft + r.pathWaypoints[0].first * tileW, imgTop + r.pathWaypoints[0].second * tileH)
                        for (wi in 1 until r.pathWaypoints.size) {
                            scratchPath.lineTo(imgLeft + r.pathWaypoints[wi].first * tileW, imgTop + r.pathWaypoints[wi].second * tileH)
                        }
                        scratchPath.close()
                        drawPath(scratchPath, auraColor.copy(alpha = if (r.isBoosted) 0.28f else 0.14f), style = Stroke(1.8f, pathEffect = roamerPathDash))
                    }
                    r.trail.forEachIndexed { idx, (tx, ty) ->
                        val ax = imgLeft + tx * tileW
                        val ay = imgTop + ty * tileH
                        drawCircle(auraColor.copy(alpha = (0.65f - idx * 0.095f).coerceAtLeast(0.08f)), 4.6f - idx * 0.55f, Offset(ax, ay))
                    }
                    val rx = imgLeft + r.curX * tileW
                    val ry = imgTop + r.curY * tileH
                    if (rx in -48f..(size.width + 48f) && ry in -48f..(size.height + 48f)) {
                        val pulseMax = if (r.isPeakActivity) 26f else if (r.isBoosted) 20f else 15f
                        drawCircle(auraColor.copy(alpha = (1f - beaconPhase) * if (r.isBoosted) 0.9f else 0.65f), 11f + beaconPhase * pulseMax, Offset(rx, ry), style = Stroke(if (r.isBoosted) 3f else 2.2f))
                        drawCircle(Color.White, 9.5f, Offset(rx, ry))
                        drawCircle(auraColor, 6.5f, Offset(rx, ry))
                        labelPaint.textSize = (15f + (scale - 1f) * 1.8f).coerceIn(14f, 20f)
                        drawContext.canvas.nativeCanvas.drawText(r.displayName, rx, ry - 14f, labelPaint)
                    }
                }
            }

            // 9. Viewport-culled POI Markers (subtle rings at HIGH LOD so illustrated buildings shine through!)
            visiblePins.forEach { pin ->
                if (!gmView && !region.isExplored(pin.tileX, pin.tileY) && pin.category != TtrpgPinCategory.TOWN) return@forEach
                val px = imgLeft + (pin.tileX + 0.5f) * tileW
                val py = imgTop + (pin.tileY + 0.5f) * tileH
                if (px < -80f || px > size.width + 80f || py < -80f || py > size.height + 80f) return@forEach

                val pinColor = Color(pin.category.colorArgb)
                val isBuildingLod = (artStyle == AtlasArtStyle.PIXEL_DS && scale >= 1.25f) ||
                    (scale >= 2.35f && pin.category in setOf(
                        TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE, TtrpgPinCategory.CITY,
                        TtrpgPinCategory.TOWN, TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE
                    ))
                val radius = (11f + (scale - 1f) * 2.0f).coerceIn(11f, 20f)
                if (pin.category == TtrpgPinCategory.SHRINE || pin.category == TtrpgPinCategory.ROAMING) {
                    drawCircle(pinColor.copy(alpha = (1f - beaconPhase) * 0.65f), radius + beaconPhase * 22f, Offset(px, py), style = Stroke(3f))
                }
                if (!isBuildingLod) {
                    drawCircle(Color.Black.copy(alpha = 0.35f), radius + 2.5f, Offset(px, py + 2.5f))
                    drawCircle(if (!pin.discovered) Color(0xFFFEF3C7) else Color.White, radius + 2.5f, Offset(px, py))
                    drawCircle(pinColor, radius, Offset(px, py))
                    codePaint.textSize = (radius * 1.05f).coerceIn(14f, 22f)
                    drawContext.canvas.nativeCanvas.drawText(pin.category.code.take(1), px, py + codePaint.textSize * 0.35f, codePaint)
                } else {
                    drawCircle(pinColor, 8.5f, Offset(px + tileW * 0.32f, py - tileH * 0.32f))
                    drawCircle(Color.White, 8.5f, Offset(px + tileW * 0.32f, py - tileH * 0.32f), style = Stroke(1.6f))
                }

                val showLabel = scale >= 1.75f || pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.LEAGUE)
                if (showLabel) {
                    labelPaint.textSize = (18f + (scale - 1f) * 2.2f).coerceIn(18f, 26f)
                    val ly = if (isBuildingLod) py + tileH * 0.56f else py + radius + 20f
                    drawContext.canvas.nativeCanvas.drawText(pin.title, px, ly, labelPaint)
                }
            }
        } else {
            // Sky & Underground portal names
            labelPaint.textSize = (16f + (scale - 1f) * 2f).coerceIn(16f, 22f)
            activePortals.forEach { p ->
                val px = imgLeft + (p.tileX + 0.5f) * tileW
                val py = imgTop + (p.tileY + 0.5f) * tileH
                if (px in -80f..(size.width + 80f) && py in -40f..(size.height + 40f)) {
                    drawContext.canvas.nativeCanvas.drawText(p.label, px, py + 24f, labelPaint)
                }
            }
        }

        // 10. Pulsing Party Token
        val ptx = imgLeft + (partyX + 0.5f) * tileW
        val pty = imgTop + (partyY + 0.5f) * tileH
        val pr = (13f + (scale - 1f) * 1.8f).coerceIn(13f, 22f)
        drawCircle(Color(0xFFF59E0B).copy(alpha = (1f - beaconPhase) * 0.8f), pr + beaconPhase * 18f, Offset(ptx, pty), style = Stroke(3.5f))
        drawCircle(Color.Black.copy(alpha = 0.45f), pr + 3f, Offset(ptx, pty + 3f))
        drawCircle(Color.White, pr + 3f, Offset(ptx, pty))
        drawCircle(Color(0xFFE11D48), pr, Offset(ptx, pty))
        drawCircle(Color.White, pr * 0.38f, Offset(ptx, pty))
    }
}

package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DexTacticsViewModel
import com.example.ui.MainTab
import com.example.ui.SubScreen
import com.example.ui.screens.AtlasScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.PokedexScreen
import com.example.ui.screens.PokemonDossierScreen
import com.example.ui.screens.TeamDetailScreen
import com.example.ui.screens.TeamMemberEditorScreen
import com.example.ui.screens.TeamsListScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TypesScreen
import com.example.ui.theme.DexTacticsTheme
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.ScannerCyanContainer
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SensorCrimsonContainer
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val vm: DexTacticsViewModel = viewModel()
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
            val largeText by vm.largeText.collectAsStateWithLifecycle()
            val colorBlindTypes by vm.colorBlindTypes.collectAsStateWithLifecycle()
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose { }
            }
            DexTacticsTheme(
                darkTheme = darkTheme,
                largeText = largeText,
                colorBlindTypes = colorBlindTypes
            ) {
                DexTacticsApp(viewModel = vm)
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val navDestinations = listOf(
    NavDestination(MainTab.POKEDEX, Icons.Rounded.CatchingPokemon, Icons.Outlined.CatchingPokemon, "nav_pokedex"),
    NavDestination(MainTab.TEAMS, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_teams"),
    NavDestination(MainTab.BATTLE, Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment, "nav_battle"),
    NavDestination(MainTab.ATLAS, Icons.Rounded.Public, Icons.Outlined.Public, "nav_atlas"),
    NavDestination(MainTab.TOOLS, Icons.Rounded.CompareArrows, Icons.Outlined.CompareArrows, "nav_tools"),
    NavDestination(MainTab.TYPES, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_types")
)

@Composable
fun DexTacticsApp(
    viewModel: DexTacticsViewModel = viewModel()
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val toolsTab by viewModel.toolsTab.collectAsStateWithLifecycle()
    val subScreen by viewModel.subScreen.collectAsStateWithLifecycle()
    val filteredPokemon by viewModel.filteredPokemon.collectAsStateWithLifecycle()
    val allPokemon by viewModel.allPokemonIndex.collectAsStateWithLifecycle()
    val cachedCount by viewModel.cachedCount.collectAsStateWithLifecycle()
    val isIndexLoading by viewModel.isIndexLoading.collectAsStateWithLifecycle()
    val indexError by viewModel.indexError.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val fullSyncState by viewModel.fullSyncState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val evolutionChain by viewModel.evolutionChain.collectAsStateWithLifecycle()
    val evoLoading by viewModel.evoLoading.collectAsStateWithLifecycle()
    val inspectedMove by viewModel.inspectedMove.collectAsStateWithLifecycle()
    val moveLoading by viewModel.moveLoading.collectAsStateWithLifecycle()
    val abilityIndex by viewModel.abilityIndex.collectAsStateWithLifecycle()
    val moveIndex by viewModel.moveIndex.collectAsStateWithLifecycle()
    val wikiLoading by viewModel.wikiLoading.collectAsStateWithLifecycle()
    val inspectedAbility by viewModel.inspectedAbility.collectAsStateWithLifecycle()
    val abilityLoading by viewModel.abilityLoading.collectAsStateWithLifecycle()
    val teams by viewModel.teams.collectAsStateWithLifecycle()
    val arenaState by viewModel.arenaState.collectAsStateWithLifecycle()
    val arenaLoadingNote by viewModel.arenaLoadingNote.collectAsStateWithLifecycle()
    val compareA by viewModel.compareA.collectAsStateWithLifecycle()
    val compareB by viewModel.compareB.collectAsStateWithLifecycle()
    val speedEntries by viewModel.speedEntries.collectAsStateWithLifecycle()
    val speedTrickRoom by viewModel.speedTrickRoom.collectAsStateWithLifecycle()
    val selectedAttackType by viewModel.selectedAttackType.collectAsStateWithLifecycle()
    val defenderType1 by viewModel.defenderType1.collectAsStateWithLifecycle()
    val defenderType2 by viewModel.defenderType2.collectAsStateWithLifecycle()
    val shinyMode by viewModel.shinyMode.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val largeText by viewModel.largeText.collectAsStateWithLifecycle()
    val colorBlindTypes by viewModel.colorBlindTypes.collectAsStateWithLifecycle()
    val recentPokemon by viewModel.recentPokemon.collectAsStateWithLifecycle()
    val userMetaMap by viewModel.userMetaMap.collectAsStateWithLifecycle()
    val battleReplays by viewModel.battleReplays.collectAsStateWithLifecycle()
    val allCachedMoves by viewModel.allCachedMoves.collectAsStateWithLifecycle()
    val pendingArenaEditor by viewModel.pendingArenaEditor.collectAsStateWithLifecycle()
    val ttrpgWorlds by viewModel.ttrpgWorlds.collectAsStateWithLifecycle()
    val activeWorldId by viewModel.activeWorldId.collectAsStateWithLifecycle()
    val activeRegionId by viewModel.activeRegionId.collectAsStateWithLifecycle()
    val isGeneratingWorld by viewModel.isGeneratingWorld.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        val useRail = maxWidth >= 720.dp
        val showChrome = subScreen == SubScreen.None

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = IceWhite,
                        contentColor = TacticalSurface,
                        actionColor = ScannerCyanContainer
                    )
                }
            },
            bottomBar = {
                if (!useRail && showChrome) {
                    DaylightBottomNav(currentTab = currentTab, onSelectTab = viewModel::selectTab)
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && showChrome) {
                    NavigationRail(containerColor = TacticalSurface, contentColor = IceWhite, modifier = Modifier.fillMaxHeight()) {
                        navDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.tab.label) },
                                label = { Text(dest.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                                    selectedTextColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                                    indicatorColor = if (dest.tab == MainTab.BATTLE) SensorCrimsonContainer else ScannerCyanContainer,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                    VerticalDivider(color = TacticalBorder)
                }

                val tabStateHolder = rememberSaveableStateHolder()
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = Pair(currentTab, subScreen),
                        transitionSpec = {
                            val enteringSub = targetState.second != SubScreen.None && initialState.second == SubScreen.None
                            val exitingSub = targetState.second == SubScreen.None && initialState.second != SubScreen.None
                            when {
                                enteringSub -> (slideInHorizontally(tween(220)) { it / 6 } + fadeIn(tween(180))) togetherWith fadeOut(tween(120))
                                exitingSub -> fadeIn(tween(140)) togetherWith (slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(140)))
                                else -> fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                            }
                        },
                        label = "main_nav_transition"
                    ) { (tab, sub) ->
                        tabStateHolder.SaveableStateProvider(key = if (sub == SubScreen.None) "tab_${tab.name}" else "sub_${sub.hashCode()}") {
                        when (sub) {
                            is SubScreen.PokemonDossier -> {
                                PokemonDossierScreen(
                                    pokemonId = sub.pokemonId,
                                    detailState = detailState,
                                    evolutionChain = evolutionChain,
                                    evoLoading = evoLoading,
                                    userMeta = userMetaMap[sub.pokemonId],
                                    shinyMode = shinyMode,
                                    teams = teams,
                                    inspectedMove = inspectedMove,
                                    moveLoading = moveLoading,
                                    onBack = { viewModel.navigateBack() },
                                    onRetry = { viewModel.loadPokemonDetail(sub.pokemonId, force = true) },
                                    onToggleShiny = viewModel::toggleShinyMode,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onSaveNote = viewModel::savePersonalNote,
                                    onSwitchForm = viewModel::switchDossierForm,
                                    onSelectEvolution = viewModel::openPokemonDossier,
                                    onInspectMove = viewModel::inspectMove,
                                    onClearInspectedMove = viewModel::clearInspectedMove,
                                    onSendToCalc = viewModel::sendAttackerToCalc,
                                    onAddToTeam = viewModel::addPokemonToTeam,
                                    onCreateTeamAndAdd = viewModel::createTeamWithPokemon,
                                    onSendToArena = viewModel::sendDossierToArena
                                )
                            }

                            is SubScreen.TeamDetail -> {
                                val team = teams.firstOrNull { it.id == sub.teamId }
                                if (team != null) {
                                    TeamDetailScreen(
                                        team = team,
                                        allPokemon = allPokemon,
                                        onBack = { viewModel.navigateBack() },
                                        onRenameTeam = { name, notes -> viewModel.renameTeam(team, name, notes) },
                                        onHealTeam = { viewModel.healTeam(team) },
                                        onAddPokemonById = { id -> viewModel.addPokemonByIdToTeam(team.id, id) },
                                        onEditMember = { memberId -> viewModel.openMemberEditor(team.id, memberId) },
                                        onAdjustHp = viewModel::adjustMemberHp,
                                        onRemoveMember = viewModel::removeMember,
                                        onLoadTeamToArena = { side -> viewModel.loadTeamIntoArena(side, team) },
                                        onLoadTeamToSpeed = {
                                            viewModel.loadTeamIntoSpeedTracker(team, "A")
                                            viewModel.selectTab(MainTab.TOOLS)
                                            viewModel.selectToolsTab(com.example.ui.ToolsTab.SPEED)
                                        },
                                        onDuplicateMember = viewModel::duplicateMember,
                                        onMoveMember = { from, to -> viewModel.moveMember(team, from, to) },
                                        onUpdateTeamMeta = { fld, tags, fav -> viewModel.updateTeamMeta(team, fld, tags, fav) },
                                        onUndoTeamChange = viewModel::undoLastTeamChange
                                    )
                                } else {
                                    LaunchedEffect(Unit) { viewModel.navigateBack() }
                                }
                            }

                            is SubScreen.MemberEditor -> {
                                val member = teams.firstOrNull { it.id == sub.teamId }
                                    ?.members?.firstOrNull { it.id == sub.memberId }
                                if (member != null) {
                                    TeamMemberEditorScreen(
                                        member = member,
                                        detailState = detailState,
                                        onBack = { viewModel.navigateBack() },
                                        onSave = { updated -> viewModel.updateMember(updated, returnToTeam = true) }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { viewModel.navigateBack() }
                                }
                            }

                            SubScreen.None -> when (tab) {
                                MainTab.POKEDEX -> PokedexScreen(
                                    pokemonList = filteredPokemon,
                                    recentPokemon = recentPokemon,
                                    totalIndexedCount = allPokemon.size,
                                    cachedCount = cachedCount,
                                    isLoading = isIndexLoading,
                                    errorMessage = indexError,
                                    filterState = filterState,
                                    fullSyncState = fullSyncState,
                                    shinyMode = shinyMode,
                                    darkTheme = darkTheme,
                                    onToggleDarkTheme = viewModel::toggleDarkTheme,
                                    onToggleShiny = viewModel::toggleShinyMode,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPauseFullSync = viewModel::pauseFullSync,
                                    onResumeFullSync = viewModel::startOrResumeFullSync,
                                    onDismissSyncBanner = viewModel::dismissSyncBanner,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onGenSelect = viewModel::updateGenFilter,
                                    onTypeToggle = viewModel::toggleFilterType,
                                    onSortSelect = viewModel::updateSortMode,
                                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                                    onToggleCachedOnly = viewModel::toggleCachedOnly,
                                    onStatThresholdsChange = viewModel::updateStatThresholds,
                                    onResetAdvanced = viewModel::resetAdvancedFilters,
                                    onRefresh = { viewModel.refreshIndex(force = true) },
                                    onPokemonClick = viewModel::openPokemonDossier
                                )

                                MainTab.TEAMS -> TeamsListScreen(
                                    teams = teams,
                                    onCreateTeam = { name, notes -> viewModel.createTeam(name, notes, openAfter = true) },
                                    onOpenTeam = viewModel::openTeamDetail,
                                    onDeleteTeam = viewModel::deleteTeam,
                                    onDuplicateTeam = viewModel::duplicateTeam,
                                    onToggleFavorite = viewModel::toggleTeamFavorite,
                                    onImportShowdown = viewModel::importShowdownTeam
                                )

                                MainTab.BATTLE -> BattleScreen(
                                    arenaState = arenaState,
                                    loadingNote = arenaLoadingNote,
                                    shinyMode = shinyMode,
                                    teams = teams,
                                    allPokemon = allPokemon,
                                    onToggleShiny = viewModel::toggleShinyMode,
                                    onSetFormat = viewModel::setBattleFormat,
                                    onAddUnitByDexId = viewModel::addUnitToArenaByDexId,
                                    onLoadTeam = viewModel::loadTeamIntoArena,
                                    onRemoveUnit = viewModel::removeArenaUnit,
                                    onUpdateUnitItem = viewModel::updateArenaUnitItem,
                                    onUpdateUnitTera = viewModel::updateArenaUnitTera,
                                    onUpdateTwoVsOneBalance = viewModel::updateTwoVsOneBalance,
                                    onUpdateRuleset = viewModel::updateBattleRuleset,
                                    onSetAiDifficulty = viewModel::setAiDifficulty,
                                    onTogglePassAndPlay = viewModel::togglePassAndPlay,
                                    onSetAnimationSpeed = viewModel::setAnimationSpeed,
                                    onSetRngSeed = viewModel::setArenaRngSeed,
                                    onApplyGameMaster = viewModel::applyGameMasterState,
                                    onStartBattle = viewModel::startBattle,
                                    onExitToSetup = viewModel::exitBattleToSetup,
                                    onSelectAction = viewModel::selectBattleAction,
                                    onSetSelectingSlot = viewModel::setSelectingSlot,
                                    onExecuteTurn = viewModel::executeArenaTurn,
                                    onUndoTurn = viewModel::undoLastTurn,
                                    onSaveReplay = viewModel::saveCurrentReplay,
                                    onForcedSwitch = viewModel::applyForcedSwitch,
                                    onSetWeather = viewModel::setArenaFieldWeather,
                                    onSetTerrain = viewModel::setArenaFieldTerrain,
                                    onToggleTrickRoom = viewModel::toggleArenaTrickRoom,
                                    onToggleHazard = viewModel::toggleHazard,
                                    onTogglePreview = viewModel::toggleDamagePreview,
                                    onInflictStatus = viewModel::inflictStatusOnSlot,
                                    pendingArenaEditor = pendingArenaEditor,
                                    onEditLobbyUnit = viewModel::openArenaEditUnit,
                                    onSwitchEditorForm = viewModel::switchArenaEditorForm,
                                    onDismissEditor = viewModel::dismissArenaEditor,
                                    onQuickAddEditor = viewModel::quickAddArenaUnit,
                                    onConfirmEditor = viewModel::confirmArenaUnitSetup,
                                    onSaveEditorToTeam = viewModel::saveConfiguredUnitToTeam
                                )

                                MainTab.ATLAS -> AtlasScreen(
                                    worlds = ttrpgWorlds,
                                    activeWorldId = activeWorldId,
                                    activeRegionId = activeRegionId,
                                    isGenerating = isGeneratingWorld,
                                    allPokemon = allPokemon,
                                    darkTheme = darkTheme,
                                    shinyMode = shinyMode,
                                    onSelectWorld = viewModel::selectAtlasWorld,
                                    onSelectRegion = viewModel::selectAtlasRegion,
                                    onGenerateWorld = viewModel::generateTtrpgWorld,
                                    onDeleteWorld = viewModel::deleteTtrpgWorld,
                                    onImportWorldJson = viewModel::importTtrpgWorldJson,
                                    onUpsertPin = viewModel::upsertTtrpgPin,
                                    onDeletePin = viewModel::deleteTtrpgPin,
                                    onOpenPokemonDossier = viewModel::openPokemonDossier,
                                    onSendEncounterToArena = viewModel::sendEncounterToArena,
                                    onUpdateExploration = viewModel::updateRegionExploration,
                                    onChallengeLeader = viewModel::challengeLeaderInArena,
                                    onShowMessage = viewModel::showToastMessage
                                )

                                MainTab.TOOLS -> ToolsScreen(
                                    activeTab = toolsTab,
                                    onSelectTab = viewModel::selectToolsTab,
                                    allPokemon = allPokemon,
                                    teams = teams,
                                    shinyMode = shinyMode,
                                    compareA = compareA,
                                    compareB = compareB,
                                    onPickCompare = viewModel::pickCompareUnit,
                                    onUpdateCompare = viewModel::updateCompareUnit,
                                    onOpenInCalc = viewModel::sendToDamageCalc,
                                    speedEntries = speedEntries,
                                    speedTrickRoom = speedTrickRoom,
                                    onAddSpeedByDex = viewModel::addSpeedEntryByDexId,
                                    onLoadTeamToSpeed = viewModel::loadTeamIntoSpeedTracker,
                                    onUpdateSpeedEntry = viewModel::updateSpeedEntry,
                                    onRemoveSpeedEntry = viewModel::removeSpeedEntry,
                                    onToggleSpeedTrickRoom = viewModel::toggleSpeedTrickRoom,
                                    onClearSpeed = viewModel::clearSpeedTracker,
                                    replays = battleReplays,
                                    onDeleteReplay = viewModel::deleteReplay,
                                    abilityIndex = abilityIndex,
                                    moveIndex = moveIndex,
                                    cachedMoves = allCachedMoves,
                                    wikiLoading = wikiLoading,
                                    inspectedAbility = inspectedAbility,
                                    abilityLoading = abilityLoading,
                                    inspectedMove = inspectedMove,
                                    moveLoading = moveLoading,
                                    onInspectAbility = viewModel::inspectAbility,
                                    onClearAbility = viewModel::clearInspectedAbility,
                                    onInspectMove = viewModel::inspectMove,
                                    onClearMove = viewModel::clearInspectedMove,
                                    hasActiveBattle = arenaState.isBattleActive,
                                    onLoadFromBattle = viewModel::loadBattleIntoDamageCalc,
                                    onImportReplayJson = viewModel::importSingleReplayJson,
                                    darkTheme = darkTheme,
                                    largeText = largeText,
                                    colorBlindTypes = colorBlindTypes,
                                    onToggleDarkTheme = viewModel::toggleDarkTheme,
                                    onToggleLargeText = viewModel::toggleLargeText,
                                    onToggleColorBlindTypes = viewModel::toggleColorBlindTypes,
                                    onPlayPuzzle = viewModel::loadPuzzleIntoArena,
                                    onAddDraftToBattle = { id ->
                                        viewModel.addUnitToArenaByDexId(com.example.domain.BattleSideId.SIDE_A, id, 0)
                                        viewModel.selectTab(MainTab.BATTLE)
                                    },
                                    onExportBackupJson = viewModel::exportBackupJson,
                                    onImportBackupJson = viewModel::importBackupJson
                                )

                                MainTab.TYPES -> TypesScreen(
                                    selectedAttackType = selectedAttackType,
                                    defenderType1 = defenderType1,
                                    defenderType2 = defenderType2,
                                    onSelectAttackType = viewModel::selectAttackType,
                                    onToggleDefenderType = viewModel::toggleDefenderType,
                                    onClearDefenderTypes = viewModel::clearDefenderTypes
                                )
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
private fun DaylightBottomNav(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Column {
        HorizontalDivider(color = TacticalBorder, thickness = 1.dp)
        NavigationBar(
            containerColor = TacticalSurface,
            contentColor = IceWhite,
            windowInsets = WindowInsets.navigationBars
        ) {
            navDestinations.forEach { dest ->
                val selected = currentTab == dest.tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(dest.tab) },
                    icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.tab.label) },
                    label = { Text(dest.tab.label, maxLines = 1, softWrap = false) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                        selectedTextColor = if (dest.tab == MainTab.BATTLE) SensorCrimson else ScannerCyan,
                        indicatorColor = if (dest.tab == MainTab.BATTLE) SensorCrimsonContainer else ScannerCyanContainer,
                        unselectedIconColor = SlateMuted,
                        unselectedTextColor = SlateMuted
                    ),
                    modifier = Modifier.testTag(dest.tag)
                )
            }
        }
    }
}

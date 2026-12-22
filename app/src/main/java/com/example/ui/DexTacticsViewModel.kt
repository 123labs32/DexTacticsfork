package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DexRepository
import com.example.data.local.DexDatabase
import com.example.data.local.PokemonUserMetaEntity
import com.example.data.remote.PokeApiService
import com.example.domain.AbilityDetail
import com.example.domain.AbilityIndexItem
import com.example.domain.BattleAction
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleEventTone
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleNarrativeEvent
import com.example.domain.BattleReplayModel
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.EvolutionNode
import com.example.domain.GenFilter
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.MoveDetail
import com.example.domain.MoveIndexItem
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonDetail
import com.example.domain.PokemonSummary
import com.example.domain.SideHazards
import com.example.domain.SpeedTrackerEntry
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.domain.artworkUrlFor
import com.example.domain.toDisplayTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    POKEDEX("Dex"),
    TEAMS("Teams"),
    BATTLE("Battle"),
    TOOLS("Tools"),
    TYPES("Types")
}

enum class ToolsTab(val label: String) {
    CALC("Calc"),
    META("1vAll"),
    COMPARE("Compare"),
    SPEED("Speed"),
    REPLAYS("Replays"),
    ENCYCLOPEDIA("Wiki")
}

enum class DexSortMode(val label: String) {
    ID("#ID"),
    NAME("A-Z"),
    CACHED("Saved"),
    BST("BST"),
    SPEED("Speed"),
    ATK("Atk"),
    SPA("SpA"),
    HP("HP")
}

sealed interface SubScreen {
    data object None : SubScreen
    data class PokemonDossier(val pokemonId: Int) : SubScreen
    data class TeamDetail(val teamId: Long) : SubScreen
    data class MemberEditor(val teamId: Long, val memberId: Long) : SubScreen
}

sealed interface DetailLoadState {
    data object Idle : DetailLoadState
    data object Loading : DetailLoadState
    data class Success(val detail: PokemonDetail) : DetailLoadState
    data class Error(val message: String) : DetailLoadState
}

data class DexFilterState(
    val query: String = "",
    val genFilter: GenFilter = GenFilter.ALL,
    val typeFilter: PokeType? = null,
    val typeFilter2: PokeType? = null,
    val favoritesOnly: Boolean = false,
    val cachedOnly: Boolean = false,
    val minBst: Int = 0,
    val minSpe: Int = 0,
    val minAtk: Int = 0,
    val minSpa: Int = 0,
    val sortMode: DexSortMode = DexSortMode.ID
) {
    val hasAdvancedFilters: Boolean
        get() = typeFilter != null || typeFilter2 != null || minBst > 0 || minSpe > 0 || minAtk > 0 || minSpa > 0 || favoritesOnly || cachedOnly
}

enum class FullSyncStatus {
    IDLE,
    RUNNING,
    PAUSED,
    PARTIAL_ERROR,
    COMPLETED
}

data class FullSyncUiState(
    val status: FullSyncStatus = FullSyncStatus.IDLE,
    val completed: Int = 0,
    val total: Int = 1025,
    val failed: Int = 0,
    val dismissed: Boolean = false
) {
    val progress: Float
        get() = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val shouldShowBanner: Boolean
        get() = !dismissed && status != FullSyncStatus.IDLE && status != FullSyncStatus.COMPLETED
}

data class CompareUnit(
    val pokemonId: Int,
    val name: String,
    val types: List<PokeType>,
    val baseStats: StatsBlock,
    val level: Int = 50,
    val nature: Nature = Nature.HARDY,
    val ivs: StatsBlock = StatsBlock.MAX_IVS,
    val evs: StatsBlock = StatsBlock.ZERO_EVS,
    val heldItem: HeldItem = HeldItem.NONE,
    val teraType: PokeType? = null,
    val ability: String = ""
) {
    val stats: StatsBlock = MainlineMechanics.calculateStats(baseStats, ivs, evs, level, nature, pokemonId)
    val artworkUrl: String get() = artworkUrlFor(pokemonId, false)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(pokemonId, shiny)
}

@OptIn(FlowPreview::class)
class DexTacticsViewModel(application: Application) : AndroidViewModel(application) {

    private val database = DexDatabase.getInstance(application)
    private val repository = DexRepository(
        api = PokeApiService.create(application),
        dao = database.dexDao()
    )

    private val _currentTab = MutableStateFlow(MainTab.POKEDEX)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _toolsTab = MutableStateFlow(ToolsTab.CALC)
    val toolsTab: StateFlow<ToolsTab> = _toolsTab.asStateFlow()

    private val _subScreen = MutableStateFlow<SubScreen>(SubScreen.None)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Global Shiny Sprite Toggle
    private val _shinyMode = MutableStateFlow(false)
    val shinyMode: StateFlow<Boolean> = _shinyMode.asStateFlow()

    private val syncPrefs = application.getSharedPreferences("dextactics_sync_prefs", Context.MODE_PRIVATE)
    private var fullSyncJob: Job? = null

    private val _fullSyncState = MutableStateFlow(FullSyncUiState())
    val fullSyncState: StateFlow<FullSyncUiState> = _fullSyncState.asStateFlow()

    // Pokédex State
    private val _isIndexLoading = MutableStateFlow(false)
    val isIndexLoading: StateFlow<Boolean> = _isIndexLoading.asStateFlow()

    private val _indexError = MutableStateFlow<String?>(null)
    val indexError: StateFlow<String?> = _indexError.asStateFlow()

    private val _filterState = MutableStateFlow(DexFilterState())
    val filterState: StateFlow<DexFilterState> = _filterState.asStateFlow()

    val allPokemonIndex: StateFlow<List<PokemonSummary>> = repository.pokemonIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userMetaMap: StateFlow<Map<Int, PokemonUserMetaEntity>> = repository.userMetaMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val recentPokemon: StateFlow<List<PokemonSummary>> = repository.pokemonIndex
        .map { list ->
            list.filter { it.lastViewedAt > 0L }
                .sortedByDescending { it.lastViewedAt }
                .take(12)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedCount: StateFlow<Int> = repository.cachedDetailCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Debounced off-main-thread filtering for blazing-fast 1,025-species scrolling
    val filteredPokemon: StateFlow<List<PokemonSummary>> = combine(
        repository.pokemonIndex,
        _filterState.debounce(80)
    ) { list, filter ->
        val q = filter.query.trim().lowercase()
        val matched = list.filter { item ->
            val inGen = item.id in filter.genFilter.range
            val matchesQuery = q.isEmpty() ||
                item.displayName.lowercase().contains(q) ||
                item.apiName.contains(q) ||
                item.id.toString() == q.removePrefix("#") ||
                item.formattedId.contains(q)
            val matchesType1 = filter.typeFilter == null || filter.typeFilter in item.types
            val matchesType2 = filter.typeFilter2 == null || filter.typeFilter2 in item.types
            val matchesFav = !filter.favoritesOnly || item.isFavorite
            val matchesCached = !filter.cachedOnly || item.isCached
            val matchesBst = filter.minBst <= 0 || item.bst >= filter.minBst
            val matchesSpe = filter.minSpe <= 0 || item.baseStats.spe >= filter.minSpe
            val matchesAtk = filter.minAtk <= 0 || item.baseStats.atk >= filter.minAtk
            val matchesSpa = filter.minSpa <= 0 || item.baseStats.spa >= filter.minSpa
            inGen && matchesQuery && matchesType1 && matchesType2 &&
                matchesFav && matchesCached && matchesBst && matchesSpe && matchesAtk && matchesSpa
        }
        when (filter.sortMode) {
            DexSortMode.ID -> matched.sortedBy { it.id }
            DexSortMode.NAME -> matched.sortedBy { it.displayName }
            DexSortMode.CACHED -> matched.sortedWith(compareByDescending<PokemonSummary> { it.isCached }.thenBy { it.id })
            DexSortMode.BST -> matched.sortedWith(compareByDescending<PokemonSummary> { it.bst }.thenBy { it.id })
            DexSortMode.SPEED -> matched.sortedWith(compareByDescending<PokemonSummary> { it.baseStats.spe }.thenBy { it.id })
            DexSortMode.ATK -> matched.sortedWith(compareByDescending<PokemonSummary> { it.baseStats.atk }.thenBy { it.id })
            DexSortMode.SPA -> matched.sortedWith(compareByDescending<PokemonSummary> { it.baseStats.spa }.thenBy { it.id })
            DexSortMode.HP -> matched.sortedWith(compareByDescending<PokemonSummary> { it.baseStats.hp }.thenBy { it.id })
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Detail Dossier & Evolution Chain State
    private val _detailState = MutableStateFlow<DetailLoadState>(DetailLoadState.Idle)
    val detailState: StateFlow<DetailLoadState> = _detailState.asStateFlow()

    private val _evolutionChain = MutableStateFlow<EvolutionNode?>(null)
    val evolutionChain: StateFlow<EvolutionNode?> = _evolutionChain.asStateFlow()

    private val _evoLoading = MutableStateFlow(false)
    val evoLoading: StateFlow<Boolean> = _evoLoading.asStateFlow()

    private val _inspectedMove = MutableStateFlow<MoveDetail?>(null)
    val inspectedMove: StateFlow<MoveDetail?> = _inspectedMove.asStateFlow()

    private val _moveLoading = MutableStateFlow(false)
    val moveLoading: StateFlow<Boolean> = _moveLoading.asStateFlow()

    // Teams State
    val teams: StateFlow<List<TeamWithMembers>> = repository.teamsWithMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Playable Two-Sided Battle Arena State + Undo Snapshot Stack
    private val undoStack = ArrayDeque<BattleArenaState>()
    private val _arenaState = MutableStateFlow(BattleArenaState())
    val arenaState: StateFlow<BattleArenaState> = _arenaState.asStateFlow()

    private val _arenaLoadingNote = MutableStateFlow<String?>(null)
    val arenaLoadingNote: StateFlow<String?> = _arenaLoadingNote.asStateFlow()

    // Battle Replay Library
    val battleReplays: StateFlow<List<BattleReplayModel>> = repository.battleReplays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Comparator / Damage Calc State
    private val _compareA = MutableStateFlow<CompareUnit?>(null)
    val compareA: StateFlow<CompareUnit?> = _compareA.asStateFlow()

    private val _compareB = MutableStateFlow<CompareUnit?>(null)
    val compareB: StateFlow<CompareUnit?> = _compareB.asStateFlow()

    // Speed Tier Tracker State
    private var nextSpeedUid = 1L
    private val _speedEntries = MutableStateFlow<List<SpeedTrackerEntry>>(emptyList())
    val speedEntries: StateFlow<List<SpeedTrackerEntry>> = _speedEntries.asStateFlow()

    private val _speedTrickRoom = MutableStateFlow(false)
    val speedTrickRoom: StateFlow<Boolean> = _speedTrickRoom.asStateFlow()

    // Encyclopedia State (Abilities & Moves)
    val abilityIndex: StateFlow<List<AbilityIndexItem>> = repository.abilityIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moveIndex: StateFlow<List<MoveIndexItem>> = repository.moveIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _wikiLoading = MutableStateFlow(false)
    val wikiLoading: StateFlow<Boolean> = _wikiLoading.asStateFlow()

    private val _inspectedAbility = MutableStateFlow<AbilityDetail?>(null)
    val inspectedAbility: StateFlow<AbilityDetail?> = _inspectedAbility.asStateFlow()

    private val _abilityLoading = MutableStateFlow(false)
    val abilityLoading: StateFlow<Boolean> = _abilityLoading.asStateFlow()

    // Types Tab State
    private val _selectedAttackType = MutableStateFlow(PokeType.FIRE)
    val selectedAttackType: StateFlow<PokeType> = _selectedAttackType.asStateFlow()

    private val _defenderType1 = MutableStateFlow<PokeType?>(PokeType.GRASS)
    val defenderType1: StateFlow<PokeType?> = _defenderType1.asStateFlow()

    private val _defenderType2 = MutableStateFlow<PokeType?>(PokeType.STEEL)
    val defenderType2: StateFlow<PokeType?> = _defenderType2.asStateFlow()

    init {
        refreshIndex(force = false)
    }

    fun toggleShinyMode() {
        _shinyMode.update { !it }
    }

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
        _subScreen.value = SubScreen.None
        if (tab == MainTab.TOOLS && _toolsTab.value == ToolsTab.ENCYCLOPEDIA) {
            ensureEncyclopediaLoaded()
        }
    }

    fun selectToolsTab(tab: ToolsTab) {
        _toolsTab.value = tab
        if (tab == ToolsTab.ENCYCLOPEDIA) {
            ensureEncyclopediaLoaded()
        }
    }

    fun openPokemonDossier(pokemonId: Int) {
        _subScreen.value = SubScreen.PokemonDossier(pokemonId)
        _inspectedMove.value = null
        loadPokemonDetail(pokemonId, force = false)
        viewModelScope.launch { repository.recordRecentView(pokemonId) }
    }

    fun switchDossierForm(varietyId: Int) {
        _inspectedMove.value = null
        loadPokemonDetail(varietyId, force = false)
    }

    fun openTeamDetail(teamId: Long) {
        _currentTab.value = MainTab.TEAMS
        _subScreen.value = SubScreen.TeamDetail(teamId)
    }

    fun openMemberEditor(teamId: Long, memberId: Long) {
        val member = teams.value.firstOrNull { it.id == teamId }
            ?.members?.firstOrNull { it.id == memberId }
        if (member != null) {
            loadPokemonDetail(member.pokemonId, force = false)
        }
        _subScreen.value = SubScreen.MemberEditor(teamId, memberId)
    }

    fun navigateBack(): Boolean = when (val current = _subScreen.value) {
        is SubScreen.MemberEditor -> { _subScreen.value = SubScreen.TeamDetail(current.teamId); true }
        is SubScreen.TeamDetail, is SubScreen.PokemonDossier -> { _subScreen.value = SubScreen.None; true }
        SubScreen.None -> false
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    fun showMessage(msg: String) { _snackbarMessage.value = msg }

    // Favorites & Personal Notes
    fun toggleFavorite(pokemonId: Int) {
        viewModelScope.launch { repository.toggleFavorite(pokemonId) }
    }

    fun savePersonalNote(pokemonId: Int, note: String) {
        viewModelScope.launch {
            repository.savePersonalNote(pokemonId, note)
            _snackbarMessage.value = "Strategy note saved"
        }
    }

    // Pokédex Actions
    fun refreshIndex(force: Boolean = true) {
        viewModelScope.launch {
            _isIndexLoading.value = true
            _indexError.value = null
            val result = repository.ensureIndexLoaded(forceRefresh = force)
            result.onFailure {
                _indexError.value = "Unable to reach PokéAPI. Check your connection and retry."
            }
            _isIndexLoading.value = false
            if (result.isSuccess) {
                maybeStartOneTimeFullSync()
            }
        }
    }

    private fun maybeStartOneTimeFullSync() {
        val alreadyDone = syncPrefs.getBoolean(KEY_FULL_SYNC_DONE, false)
        if (alreadyDone) {
            _fullSyncState.value = FullSyncUiState(status = FullSyncStatus.COMPLETED)
            return
        }
        if (fullSyncJob?.isActive == true) return
        startOrResumeFullSync()
    }

    fun startOrResumeFullSync() {
        if (fullSyncJob?.isActive == true) return
        fullSyncJob = viewModelScope.launch {
            val allIds = (1..1025).toList()
            val cachedNow = repository.getCachedDetailIds().size
            _fullSyncState.value = FullSyncUiState(
                status = FullSyncStatus.RUNNING,
                completed = cachedNow,
                total = allIds.size,
                failed = 0,
                dismissed = false
            )
            val result = repository.downloadAllPokemonOnce(pokemonIds = allIds) { p ->
                _fullSyncState.update { prev ->
                    prev.copy(
                        status = if (p.isComplete) FullSyncStatus.COMPLETED else FullSyncStatus.RUNNING,
                        completed = p.completed,
                        total = p.total,
                        failed = p.failed
                    )
                }
            }
            result.onSuccess { final ->
                if (final.isComplete) {
                    syncPrefs.edit().putBoolean(KEY_FULL_SYNC_DONE, true).apply()
                    _fullSyncState.value = FullSyncUiState(
                        status = FullSyncStatus.COMPLETED,
                        completed = final.completed,
                        total = final.total,
                        failed = 0
                    )
                    _snackbarMessage.value = "All ${final.total} Pokémon saved offline!"
                } else {
                    _fullSyncState.value = FullSyncUiState(
                        status = FullSyncStatus.PARTIAL_ERROR,
                        completed = final.completed,
                        total = final.total,
                        failed = final.failed,
                        dismissed = false
                    )
                }
            }.onFailure {
                _fullSyncState.update { prev ->
                    prev.copy(status = FullSyncStatus.PARTIAL_ERROR, dismissed = false)
                }
            }
        }
    }

    fun pauseFullSync() {
        fullSyncJob?.cancel()
        fullSyncJob = null
        _fullSyncState.update { prev ->
            if (prev.status == FullSyncStatus.RUNNING) prev.copy(status = FullSyncStatus.PAUSED)
            else prev
        }
    }

    fun dismissSyncBanner() {
        _fullSyncState.update { it.copy(dismissed = true) }
    }

    companion object {
        private const val KEY_FULL_SYNC_DONE = "full_pokedex_sync_done_v1"
    }

    fun updateSearchQuery(query: String) { _filterState.update { it.copy(query = query) } }
    fun updateGenFilter(gen: GenFilter) { _filterState.update { it.copy(genFilter = gen) } }
    fun updateSortMode(mode: DexSortMode) { _filterState.update { it.copy(sortMode = mode) } }
    fun toggleFavoritesOnly() { _filterState.update { it.copy(favoritesOnly = !it.favoritesOnly) } }
    fun toggleCachedOnly() { _filterState.update { it.copy(cachedOnly = !it.cachedOnly) } }
    fun updateStatThresholds(minBst: Int, minSpe: Int, minAtk: Int, minSpa: Int) {
        _filterState.update { it.copy(minBst = minBst, minSpe = minSpe, minAtk = minAtk, minSpa = minSpa) }
    }
    fun resetAdvancedFilters() {
        _filterState.update {
            it.copy(
                typeFilter = null, typeFilter2 = null,
                favoritesOnly = false, cachedOnly = false,
                minBst = 0, minSpe = 0, minAtk = 0, minSpa = 0,
                sortMode = DexSortMode.ID
            )
        }
    }

    fun toggleFilterType(type: PokeType) {
        _filterState.update { s ->
            when {
                s.typeFilter == type -> s.copy(typeFilter = s.typeFilter2, typeFilter2 = null)
                s.typeFilter2 == type -> s.copy(typeFilter2 = null)
                s.typeFilter == null -> s.copy(typeFilter = type)
                s.typeFilter2 == null -> s.copy(typeFilter2 = type)
                else -> s.copy(typeFilter = s.typeFilter2, typeFilter2 = type)
            }
        }
    }

    fun loadPokemonDetail(pokemonId: Int, force: Boolean = false) {
        viewModelScope.launch {
            _detailState.value = DetailLoadState.Loading
            repository.getPokemonDetail(pokemonId, forceRefresh = force)
                .onSuccess { detail ->
                    _detailState.value = DetailLoadState.Success(detail)
                    val chainId = detail.evolutionChainId
                    if (chainId != null) {
                        _evoLoading.value = true
                        repository.getEvolutionChain(chainId)
                            .onSuccess { _evolutionChain.value = it }
                        _evoLoading.value = false
                    }
                }
                .onFailure {
                    _detailState.value = DetailLoadState.Error("Failed to load #$pokemonId from PokéAPI.")
                }
        }
    }

    fun inspectMove(apiName: String) {
        viewModelScope.launch {
            _moveLoading.value = true
            repository.getMoveDetail(apiName)
                .onSuccess { _inspectedMove.value = it }
                .onFailure { _snackbarMessage.value = "Could not load move details." }
            _moveLoading.value = false
        }
    }

    fun clearInspectedMove() { _inspectedMove.value = null }

    // Encyclopedia Actions
    fun ensureEncyclopediaLoaded() {
        viewModelScope.launch {
            _wikiLoading.value = true
            repository.ensureAbilityIndexLoaded()
            repository.ensureMoveIndexLoaded()
            _wikiLoading.value = false
        }
    }

    fun inspectAbility(apiName: String) {
        viewModelScope.launch {
            _abilityLoading.value = true
            repository.getAbilityDetail(apiName)
                .onSuccess { _inspectedAbility.value = it }
                .onFailure { _snackbarMessage.value = "Could not load ability details." }
            _abilityLoading.value = false
        }
    }

    fun clearInspectedAbility() { _inspectedAbility.value = null }

    // Team Actions
    fun createTeam(name: String, notes: String = "", openAfter: Boolean = false) {
        viewModelScope.launch {
            val id = repository.createTeam(name, notes)
            _snackbarMessage.value = "Squad created locally"
            if (openAfter) openTeamDetail(id)
        }
    }

    fun renameTeam(team: TeamWithMembers, newName: String, newNotes: String) {
        viewModelScope.launch {
            repository.renameTeam(team, newName, newNotes)
            _snackbarMessage.value = "Squad updated"
        }
    }

    fun deleteTeam(teamId: Long) {
        viewModelScope.launch {
            repository.deleteTeam(teamId)
            if (_subScreen.value is SubScreen.TeamDetail) _subScreen.value = SubScreen.None
            _snackbarMessage.value = "Squad deleted"
        }
    }

    fun addPokemonToTeam(
        teamId: Long,
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        ability: String,
        heldItem: HeldItem = HeldItem.NONE,
        teraType: PokeType? = null
    ) {
        viewModelScope.launch {
            repository.addPokemonToTeam(teamId, detail, level, nature, ivs, evs, ability, heldItem.id, teraType)
                .onSuccess {
                    val teamName = teams.value.firstOrNull { it.id == teamId }?.name ?: "Squad"
                    _snackbarMessage.value = "${detail.displayName} (Lv $level) added to $teamName"
                }
                .onFailure { _snackbarMessage.value = it.message ?: "Could not add Pokémon" }
        }
    }

    fun createTeamWithPokemon(
        teamName: String,
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        ability: String,
        heldItem: HeldItem = HeldItem.NONE,
        teraType: PokeType? = null
    ) {
        viewModelScope.launch {
            val teamId = repository.createTeam(teamName, "")
            repository.addPokemonToTeam(teamId, detail, level, nature, ivs, evs, ability, heldItem.id, teraType)
                .onSuccess { _snackbarMessage.value = "Created \"$teamName\" with ${detail.displayName}" }
                .onFailure { _snackbarMessage.value = it.message ?: "Could not add Pokémon" }
        }
    }

    fun addPokemonByIdToTeam(teamId: Long, pokemonId: Int) {
        viewModelScope.launch {
            repository.getPokemonDetail(pokemonId)
                .onSuccess { detail ->
                    repository.addPokemonToTeam(
                        teamId = teamId, detail = detail, level = 50, nature = Nature.HARDY,
                        ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
                        ability = detail.abilities.firstOrNull()?.name ?: "Standard"
                    ).onSuccess { _snackbarMessage.value = "${detail.displayName} joined the squad" }
                        .onFailure { _snackbarMessage.value = it.message ?: "Squad is full (max 6)" }
                }
                .onFailure { _snackbarMessage.value = "Could not fetch Pokémon data" }
        }
    }

    fun updateMember(member: TeamMemberModel, returnToTeam: Boolean = false) {
        viewModelScope.launch {
            repository.updateTeamMember(member)
            _snackbarMessage.value = "Build saved"
            if (returnToTeam) _subScreen.value = SubScreen.TeamDetail(member.teamId)
        }
    }

    fun adjustMemberHp(member: TeamMemberModel, delta: Int) {
        val newHp = (member.clampedCurrentHp + delta).coerceIn(0, member.calculatedStats.hp)
        viewModelScope.launch { repository.updateMemberHp(member.id, newHp) }
    }

    fun healTeam(team: TeamWithMembers) {
        viewModelScope.launch {
            repository.healEntireTeam(team)
            _snackbarMessage.value = "${team.name} restored to full HP"
        }
    }

    fun removeMember(member: TeamMemberModel) {
        viewModelScope.launch {
            repository.removeTeamMember(member)
            _snackbarMessage.value = "${member.displayLabel} removed"
        }
    }

    // Playable Two-Sided Battle Arena 2.0 (Concurrent move prefetching + Undo stack + Replays)
    private suspend fun buildBattleUnitFromDetail(
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        heldItem: HeldItem,
        teraType: PokeType?,
        preferredMoveNames: List<String> = emptyList(),
        nickname: String = "",
        abilityName: String? = null,
        linkedId: Long? = null
    ): BattleUnit {
        val chosenApiNames = preferredMoveNames.ifEmpty {
            detail.moves.filter { it.method == "Level Up" }.takeLast(4).map { it.apiName }
                .ifEmpty { detail.moves.take(4).map { it.apiName } }
        }.take(4)

        val moveMap = repository.getMovesConcurrently(chosenApiNames)
        val slots = chosenApiNames.map { mvName ->
            val info = moveMap[mvName]
            if (info != null) {
                BattleMoveSlot(
                    apiName = info.apiName,
                    displayName = info.displayName,
                    type = info.type,
                    category = info.category,
                    power = info.power,
                    accuracy = info.accuracy,
                    maxPp = info.pp ?: 15,
                    currentPp = info.pp ?: 15,
                    priority = info.priority,
                    targetApiName = info.targetApiName
                )
            } else {
                BattleMoveSlot(
                    apiName = mvName,
                    displayName = mvName.toDisplayTitle(),
                    type = detail.types.firstOrNull() ?: PokeType.NORMAL,
                    category = MoveCategory.PHYSICAL,
                    power = 75,
                    accuracy = 100,
                    maxPp = 15,
                    currentPp = 15
                )
            }
        }
        val stats = MainlineMechanics.calculateStats(detail.baseStats, ivs, evs, level, nature, detail.id)
        return BattleUnit(
            pokemonId = detail.id,
            name = nickname.ifBlank { detail.displayName },
            types = detail.types,
            level = level,
            nature = nature,
            ability = abilityName?.takeIf { it.isNotBlank() } ?: detail.abilities.firstOrNull()?.name ?: "Standard",
            baseStats = detail.baseStats,
            ivs = ivs,
            evs = evs,
            moves = slots,
            currentHp = stats.hp,
            heldItem = heldItem,
            teraType = teraType ?: detail.types.firstOrNull(),
            linkedTeamMemberId = linkedId
        )
    }

    fun setBattleFormat(format: BattleFormat) {
        _arenaState.update { it.copy(format = format, isBattleActive = false) }
    }

    fun addUnitToArenaByDexId(sideId: BattleSideId, pokemonId: Int) {
        viewModelScope.launch {
            _arenaLoadingNote.value = "Loading #$pokemonId..."
            repository.getPokemonDetail(pokemonId)
                .onSuccess { detail ->
                    val unit = buildBattleUnitFromDetail(
                        detail = detail, level = 50, nature = Nature.HARDY,
                        ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
                        heldItem = HeldItem.NONE, teraType = detail.types.firstOrNull()
                    )
                    _arenaState.update { s ->
                        val target = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
                        if (target.roster.size >= 6) return@update s
                        val updated = target.copy(roster = target.roster + unit)
                        if (sideId == BattleSideId.SIDE_A) s.copy(sideA = updated) else s.copy(sideB = updated)
                    }
                }
                .onFailure { _snackbarMessage.value = "Failed to load Pokémon #$pokemonId" }
            _arenaLoadingNote.value = null
        }
    }

    fun loadTeamIntoArena(sideId: BattleSideId, team: TeamWithMembers) {
        if (team.members.isEmpty()) return
        viewModelScope.launch {
            _arenaLoadingNote.value = "Loading ${team.name}..."
            val built = mutableListOf<BattleUnit>()
            for (m in team.members.take(6)) {
                val detail = repository.getPokemonDetail(m.pokemonId).getOrNull() ?: continue
                built.add(
                    buildBattleUnitFromDetail(
                        detail = detail, level = m.level, nature = m.nature,
                        ivs = m.ivs, evs = m.evs, heldItem = m.heldItemEnum,
                        teraType = m.teraType ?: m.types.firstOrNull(),
                        preferredMoveNames = m.moveApiNames,
                        nickname = m.displayLabel, abilityName = m.ability, linkedId = m.id
                    )
                )
            }
            if (built.isNotEmpty()) {
                _arenaState.update { s ->
                    val side = BattleSideState(id = sideId, trainerLabel = team.name, roster = built, activeIndex = 0)
                    if (sideId == BattleSideId.SIDE_A) s.copy(sideA = side, isBattleActive = false)
                    else s.copy(sideB = side, isBattleActive = false)
                }
                _currentTab.value = MainTab.BATTLE
                _subScreen.value = SubScreen.None
                _snackbarMessage.value = "${team.name} ready on ${if (sideId == BattleSideId.SIDE_A) "Blue Side" else "Red Side"}"
            }
            _arenaLoadingNote.value = null
        }
    }

    fun sendDossierToArena(
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        heldItem: HeldItem,
        teraType: PokeType?,
        sideId: BattleSideId
    ) {
        viewModelScope.launch {
            _arenaLoadingNote.value = "Preparing ${detail.displayName}..."
            val unit = buildBattleUnitFromDetail(detail, level, nature, ivs, evs, heldItem, teraType)
            _arenaState.update { s ->
                val target = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
                val newRoster = (target.roster + unit).take(6)
                val updated = target.copy(roster = newRoster, activeIndex = newRoster.lastIndex)
                if (sideId == BattleSideId.SIDE_A) s.copy(sideA = updated, isBattleActive = false)
                else s.copy(sideB = updated, isBattleActive = false)
            }
            _arenaLoadingNote.value = null
            _currentTab.value = MainTab.BATTLE
            _subScreen.value = SubScreen.None
        }
    }

    fun removeArenaUnit(sideId: BattleSideId, index: Int) {
        _arenaState.update { s ->
            val target = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
            val newRoster = target.roster.toMutableList().also { if (index in it.indices) it.removeAt(index) }
            val updated = target.copy(roster = newRoster, activeIndex = 0, activeIndex2 = null)
            if (sideId == BattleSideId.SIDE_A) s.copy(sideA = updated) else s.copy(sideB = updated)
        }
    }

    fun updateArenaUnitItem(sideId: BattleSideId, index: Int, item: HeldItem) {
        _arenaState.update { s ->
            val target = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
            val newRoster = target.roster.toMutableList()
            if (index in newRoster.indices) newRoster[index] = newRoster[index].copy(heldItem = item, itemConsumed = false)
            val updated = target.copy(roster = newRoster)
            if (sideId == BattleSideId.SIDE_A) s.copy(sideA = updated) else s.copy(sideB = updated)
        }
    }

    fun updateArenaUnitTera(sideId: BattleSideId, index: Int, tera: PokeType?) {
        _arenaState.update { s ->
            val target = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
            val newRoster = target.roster.toMutableList()
            if (index in newRoster.indices) newRoster[index] = newRoster[index].copy(teraType = tera)
            val updated = target.copy(roster = newRoster)
            if (sideId == BattleSideId.SIDE_A) s.copy(sideA = updated) else s.copy(sideB = updated)
        }
    }

    fun startBattle() {
        undoStack.clear()
        _arenaState.update { s ->
            val minNeeded = if (s.format == BattleFormat.DOUBLES) 2 else 1
            if (s.sideA.roster.size < minNeeded || s.sideB.roster.size < minNeeded) {
                _snackbarMessage.value = if (s.format == BattleFormat.DOUBLES) "Need at least 2 Pokémon per side for Doubles." else "Add at least 1 Pokémon to both sides."
                return@update s
            }
            fun healRoster(list: List<BattleUnit>) = list.map {
                it.copy(
                    currentHp = it.maxHp, status = MajorStatus.NONE, itemConsumed = false,
                    isTerastallized = false, isProtected = false, flashFireBoosted = false,
                    moves = it.moves.map { m -> m.copy(currentPp = m.maxPp) }
                ).resetStagesAndLock()
            }
            val healedA = healRoster(s.sideA.roster)
            val healedB = healRoster(s.sideB.roster)
            val lead2A = if (s.format == BattleFormat.DOUBLES && healedA.size >= 2) 1 else null
            val lead2B = if (s.format == BattleFormat.DOUBLES && healedB.size >= 2) 1 else null
            val startMsg = if (s.format == BattleFormat.DOUBLES) {
                "Doubles started! ${healedA[0].name} & ${healedA[1].name} vs ${healedB[0].name} & ${healedB[1].name}."
            } else {
                "Battle started! ${healedA[0].name} vs ${healedB[0].name}."
            }
            BattleArenaState(
                format = s.format,
                sideA = s.sideA.copy(roster = healedA, activeIndex = 0, activeIndex2 = lead2A, tailwindTurns = 0, reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0, hazards = SideHazards(), hasUsedTera = false),
                sideB = s.sideB.copy(roster = healedB, activeIndex = 0, activeIndex2 = lead2B, tailwindTurns = 0, reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0, hazards = SideHazards(), hasUsedTera = false),
                field = BattleFieldState(),
                isBattleActive = true,
                selectingSlot = BattleSlotId.A1,
                events = listOf(BattleNarrativeEvent(1L, 1, startMsg, BattleEventTone.NEUTRAL)),
                nextEventId = 2L,
                canUndo = false
            )
        }
    }

    fun exitBattleToSetup() {
        undoStack.clear()
        _arenaState.update { it.copy(isBattleActive = false, winner = null, canUndo = false) }
    }

    fun setArenaFieldWeather(weather: Weather) {
        _arenaState.update { it.copy(field = it.field.copy(weather = weather)) }
    }

    fun setArenaFieldTerrain(terrain: Terrain) {
        _arenaState.update { it.copy(field = it.field.copy(terrain = terrain)) }
    }

    fun toggleArenaTrickRoom() {
        _arenaState.update { s ->
            val next = if (s.field.trickRoomTurns > 0) 0 else 5
            s.copy(field = s.field.copy(trickRoomTurns = next))
        }
    }

    fun toggleHazard(sideId: BattleSideId, kind: String) {
        _arenaState.update { s ->
            val side = if (sideId == BattleSideId.SIDE_A) s.sideA else s.sideB
            val hz = side.hazards
            val updated = when (kind) {
                "SR" -> hz.copy(stealthRock = !hz.stealthRock)
                "SPK" -> hz.copy(spikesLayers = (hz.spikesLayers + 1) % 4)
                "TSPK" -> hz.copy(toxicSpikesLayers = (hz.toxicSpikesLayers + 1) % 3)
                "WEB" -> hz.copy(stickyWeb = !hz.stickyWeb)
                "CLEAR" -> SideHazards()
                else -> hz
            }
            val newSide = side.copy(hazards = updated)
            if (sideId == BattleSideId.SIDE_A) s.copy(sideA = newSide) else s.copy(sideB = newSide)
        }
    }

    fun toggleDamagePreview() {
        _arenaState.update { it.copy(showDamagePreview = !it.showDamagePreview) }
    }

    fun selectBattleAction(slotId: BattleSlotId, action: BattleAction) {
        _arenaState.update { s ->
            val nextActions = s.pendingActions.toMutableMap().apply { put(slotId, action) }
            val activeLiving = s.activeSlots().filter { s.unitAt(it)?.isFainted == false }
            val nextUnassigned = activeLiving.firstOrNull { !nextActions.containsKey(it) } ?: slotId
            s.copy(pendingActions = nextActions, selectingSlot = nextUnassigned)
        }
    }

    fun setSelectingSlot(slotId: BattleSlotId) {
        _arenaState.update { it.copy(selectingSlot = slotId) }
    }

    fun executeArenaTurn() {
        val current = _arenaState.value
        // Save immutable snapshot for instant Undo Turn
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(current.copy(canUndo = true))

        val actionsToRun = current.activeSlots().associateWith { slot ->
            current.pendingActions[slot] ?: BattleAction.Pass
        }
        val next = BattleEngine.resolveTurn(current, actionsToRun).copy(canUndo = undoStack.isNotEmpty())
        _arenaState.value = next
    }

    fun undoLastTurn() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        _arenaState.value = previous.copy(canUndo = undoStack.isNotEmpty(), pendingActions = emptyMap())
        _snackbarMessage.value = "Rewound to Turn ${previous.field.turnNumber}"
    }

    fun applyForcedSwitch(slotId: BattleSlotId, newIndex: Int) {
        _arenaState.update { BattleEngine.applyForcedSwitch(it, slotId, newIndex) }
    }

    fun inflictStatusOnSlot(slotId: BattleSlotId, status: MajorStatus) {
        _arenaState.update { s ->
            val side = s.sideOf(slotId)
            val idx = side.activeIndexFor(slotId.position) ?: return@update s
            val u = side.roster.getOrNull(idx) ?: return@update s
            val updated = side.roster.toMutableList()
            updated[idx] = u.copy(status = status, sleepTurnsLeft = if (status == MajorStatus.SLEEP) 2 else 0)
            val newSide = side.copy(roster = updated)
            if (slotId.side == BattleSideId.SIDE_A) s.copy(sideA = newSide) else s.copy(sideB = newSide)
        }
    }

    fun saveCurrentReplay() {
        val s = _arenaState.value
        if (s.events.isEmpty()) return
        val winnerLabel = when (s.winner) {
            BattleSideId.SIDE_A -> s.sideA.trainerLabel
            BattleSideId.SIDE_B -> s.sideB.trainerLabel
            null -> "In Progress"
        }
        viewModelScope.launch {
            repository.saveBattleReplay(
                title = "${s.sideA.trainerLabel} vs ${s.sideB.trainerLabel}",
                format = s.format.name,
                sideALabel = s.sideA.trainerLabel,
                sideBLabel = s.sideB.trainerLabel,
                winnerLabel = winnerLabel,
                turnCount = s.field.turnNumber,
                events = s.events
            )
            _snackbarMessage.value = "Replay saved locally"
        }
    }

    fun deleteReplay(replayId: Long) {
        viewModelScope.launch {
            repository.deleteBattleReplay(replayId)
            _snackbarMessage.value = "Replay deleted"
        }
    }

    // Comparator / Damage Calc Actions
    fun pickCompareUnit(slotIsA: Boolean, pokemonId: Int) {
        viewModelScope.launch {
            repository.getPokemonDetail(pokemonId)
                .onSuccess { d ->
                    val unit = CompareUnit(
                        pokemonId = d.id,
                        name = d.displayName,
                        types = d.types,
                        baseStats = d.baseStats,
                        ability = d.abilities.firstOrNull()?.name ?: ""
                    )
                    if (slotIsA) _compareA.value = unit else _compareB.value = unit
                }
                .onFailure { _snackbarMessage.value = "Failed to load #$pokemonId" }
        }
    }

    fun updateCompareUnit(slotIsA: Boolean, transform: (CompareUnit) -> CompareUnit) {
        if (slotIsA) _compareA.update { it?.let(transform) }
        else _compareB.update { it?.let(transform) }
    }

    fun sendToDamageCalc(attacker: CompareUnit, defender: CompareUnit) {
        _compareA.value = attacker
        _compareB.value = defender
        _currentTab.value = MainTab.TOOLS
        _toolsTab.value = ToolsTab.CALC
    }

    fun sendAttackerToCalc(attacker: CompareUnit) {
        _compareA.value = attacker
        _currentTab.value = MainTab.TOOLS
        _toolsTab.value = ToolsTab.CALC
        _subScreen.value = SubScreen.None
    }

    // Speed Tier Tracker Actions
    fun addSpeedEntryByDexId(pokemonId: Int, sideTag: String = "A") {
        viewModelScope.launch {
            repository.getPokemonDetail(pokemonId)
                .onSuccess { d ->
                    val entry = SpeedTrackerEntry(
                        uid = nextSpeedUid++, pokemonId = d.id, name = d.displayName,
                        types = d.types, baseSpeed = d.baseStats.spe, sideTag = sideTag
                    )
                    _speedEntries.update { it + entry }
                }
                .onFailure { _snackbarMessage.value = "Failed to load #$pokemonId" }
        }
    }

    fun loadTeamIntoSpeedTracker(team: TeamWithMembers, sideTag: String = "A") {
        val added = team.members.map { m ->
            SpeedTrackerEntry(
                uid = nextSpeedUid++, pokemonId = m.pokemonId, name = m.displayLabel,
                types = m.types, baseSpeed = m.baseStats.spe, level = m.level, nature = m.nature,
                speedIv = m.ivs.spe, speedEv = m.evs.spe,
                hasChoiceScarf = m.heldItemEnum == HeldItem.CHOICE_SCARF, sideTag = sideTag
            )
        }
        _speedEntries.update { it + added }
        _snackbarMessage.value = "Added ${added.size} units to Speed Tracker"
    }

    fun updateSpeedEntry(uid: Long, transform: (SpeedTrackerEntry) -> SpeedTrackerEntry) {
        _speedEntries.update { list -> list.map { if (it.uid == uid) transform(it) else it } }
    }

    fun removeSpeedEntry(uid: Long) { _speedEntries.update { list -> list.filterNot { it.uid == uid } } }
    fun toggleSpeedTrickRoom() { _speedTrickRoom.update { !it } }
    fun clearSpeedTracker() { _speedEntries.value = emptyList() }

    // Types Tab Actions
    fun selectAttackType(type: PokeType) { _selectedAttackType.value = type }
    fun toggleDefenderType(type: PokeType) {
        val t1 = _defenderType1.value
        val t2 = _defenderType2.value
        when {
            t1 == type -> { _defenderType1.value = t2; _defenderType2.value = null }
            t2 == type -> _defenderType2.value = null
            t1 == null -> _defenderType1.value = type
            t2 == null -> _defenderType2.value = type
            else -> { _defenderType1.value = t2; _defenderType2.value = type }
        }
    }
    fun clearDefenderTypes() { _defenderType1.value = null; _defenderType2.value = null }
}

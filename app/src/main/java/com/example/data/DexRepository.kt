package com.example.data

import com.example.data.local.AbilityCacheEntity
import com.example.data.local.AbilityIndexEntity
import com.example.data.local.BattleReplayEntity
import com.example.data.local.DexDao
import com.example.data.local.EvolutionChainEntity
import com.example.data.local.ExpeditionLogEntity
import com.example.data.local.MoveCacheEntity
import com.example.data.local.MoveIndexEntity
import com.example.data.local.PcBoxEntity
import com.example.data.local.PokemonDetailEntity
import com.example.data.local.PokemonIndexEntity
import com.example.data.local.PokemonUserMetaEntity
import com.example.data.local.SearchIndexFtsEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TeamMemberEntity
import com.example.data.local.BadgeCaseEntity
import com.example.data.local.TrainerProfileEntity
import com.example.data.local.TtrpgPinEntity
import com.example.data.local.TtrpgRegionEntity
import com.example.data.local.TtrpgWorldEntity
import com.example.data.remote.ChainLinkDto
import com.example.data.remote.EvolutionDetailDto
import com.example.data.remote.PokeApiService
import com.example.domain.AbilityDetail
import com.example.domain.AbilityEntry
import com.example.domain.AbilityIndexItem
import com.example.domain.BattleEventTone
import com.example.domain.BattleNarrativeEvent
import com.example.domain.BattleReplayModel
import com.example.domain.BattleStatKind
import com.example.domain.EvolutionNode
import com.example.domain.ExpeditionLogCategory
import com.example.domain.ExpeditionLogCodec
import com.example.domain.ExpeditionLogEntry
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.MoveDetail
import com.example.domain.MoveIndexItem
import com.example.domain.Nature
import com.example.domain.CampaignBadgeSlot
import com.example.domain.LivingDexStatus
import com.example.domain.PcBoxEntry
import com.example.domain.PokeType
import com.example.domain.TrainerProfile
import com.example.domain.PokemonDetail
import com.example.domain.PokemonGender
import com.example.domain.PokemonMoveEntry
import com.example.domain.PokemonSummary
import com.example.domain.PokemonVariety
import com.example.domain.StatStageChange
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.GridLayerCodec
import com.example.domain.RegionClimateBias
import com.example.domain.RegionNamingCulture
import com.example.domain.RegionSilhouette
import com.example.domain.RegionSizePreset
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgRegionLink
import com.example.domain.FogMask
import com.example.domain.TtrpgRouteLabel
import com.example.domain.WorldAtlasCodec
import com.example.domain.TtrpgWorld
import com.example.domain.toDisplayTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

data class FullSyncProgress(
    val total: Int,
    val completed: Int,
    val failed: Int,
    val isComplete: Boolean
)

class DexRepository(
    private val api: PokeApiService,
    private val dao: DexDao
) {
    // Preferred mainline version group order for accurate Serebii-style learnsets
    private val versionPriority = listOf(
        "scarlet-violet",
        "the-indigo-disk",
        "the-teal-mask",
        "sword-shield",
        "brilliant-diamond-and-shining-pearl",
        "ultra-sun-ultra-moon",
        "sun-moon",
        "omega-ruby-alpha-sapphire",
        "x-y"
    )

    private val typesCsvCache = java.util.concurrent.ConcurrentHashMap<String, List<PokeType>>(64)

    val pokemonIndex: Flow<List<PokemonSummary>> = combine(
        dao.observePokemonIndex(),
        dao.observeAllUserMeta()
    ) { rows, metaRows ->
        val metaMap = HashMap<Int, PokemonUserMetaEntity>(metaRows.size * 2)
        for (m in metaRows) metaMap[m.pokemonId] = m
        ArrayList<PokemonSummary>(rows.size).also { out ->
            for (row in rows) {
                val meta = metaMap[row.id]
                val types = typesCsvCache.getOrPut(row.typesCsv) { parseTypesCsv(row.typesCsv) }
                out.add(
                    PokemonSummary(
                        id = row.id,
                        apiName = row.apiName,
                        displayName = row.displayName,
                        types = types,
                        isCached = row.isCached,
                        bst = row.bst,
                        baseStats = StatsBlock(row.baseHp, row.baseAtk, row.baseDef, row.baseSpa, row.baseSpd, row.baseSpe),
                        isFavorite = meta?.isFavorite ?: false,
                        hasNote = !meta?.personalNote.isNullOrBlank(),
                        lastViewedAt = meta?.lastViewedAt ?: 0L
                    )
                )
            }
        }
    }.flowOn(Dispatchers.Default)

    val userMetaMap: Flow<Map<Int, PokemonUserMetaEntity>> = dao.observeAllUserMeta()
        .map { list -> list.associateBy { it.pokemonId } }
        .flowOn(Dispatchers.Default)

    val cachedDetailCount: Flow<Int> = dao.observeCachedDetailCount()

    val allCachedMoves: Flow<List<MoveDetail>> = dao.observeAllCachedMoves().map { rows ->
        rows.map { it.toDomain() }
    }.flowOn(Dispatchers.Default)

    val moveIndex: Flow<List<MoveIndexItem>> = dao.observeMoveIndex().map { rows ->
        rows.map { MoveIndexItem(it.apiName, it.displayName) }
    }.flowOn(Dispatchers.Default)

    val abilityIndex: Flow<List<AbilityIndexItem>> = dao.observeAbilityIndex().map { rows ->
        rows.map { AbilityIndexItem(it.apiName, it.displayName) }
    }.flowOn(Dispatchers.Default)

    val teamsWithMembers: Flow<List<TeamWithMembers>> = combine(
        dao.observeTeams(),
        dao.observeAllTeamMembers()
    ) { teams, allMembers ->
        val grouped = allMembers.groupBy { it.teamId }
        teams.map { team ->
            TeamWithMembers(
                id = team.id,
                name = team.name,
                notes = team.notes,
                updatedAt = team.updatedAt,
                members = grouped[team.id].orEmpty().map { it.toDomain() },
                folder = team.folder,
                tags = team.tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() },
                isFavorite = team.isFavorite,
                wins = team.wins,
                losses = team.losses
            )
        }
    }.flowOn(Dispatchers.Default)

    val battleReplays: Flow<List<BattleReplayModel>> = dao.observeBattleReplays().map { rows ->
        rows.map { r ->
            BattleReplayModel(
                id = r.id,
                title = r.title,
                format = r.format,
                sideALabel = r.sideALabel,
                sideBLabel = r.sideBLabel,
                winnerLabel = r.winnerLabel,
                turnCount = r.turnCount,
                createdAt = r.createdAt,
                events = deserializeEvents(r.eventsSerialized)
            )
        }
    }.flowOn(Dispatchers.Default)

    val ttrpgWorlds: Flow<List<TtrpgWorld>> = combine(
        dao.observeTtrpgWorlds(),
        dao.observeAllTtrpgRegions(),
        dao.observeAllTtrpgPins()
    ) { worlds, allRegions, allPins ->
        val regionsByWorld = allRegions.groupBy { it.worldId }
        val pinsByRegion = allPins.groupBy { it.regionId }
        worlds.map { w ->
            val rEntities = regionsByWorld[w.id].orEmpty()
            val regions = rEntities.map { it.toDomain() }
            val pins = rEntities.flatMap { r -> pinsByRegion[r.id].orEmpty().map { it.toDomain() } }
            TtrpgWorld(
                id = w.id,
                name = w.name,
                seed = w.seed,
                sizePreset = runCatching { RegionSizePreset.valueOf(w.sizePresetName) }
                    .getOrDefault(RegionSizePreset.STANDARD),
                allowedGenerations = w.allowedGensCsv.split(',')
                    .mapNotNull { it.trim().toIntOrNull() }.toSet().ifEmpty { (1..9).toSet() },
                gmNotes = w.gmNotes,
                createdAt = w.createdAt,
                updatedAt = w.updatedAt,
                regions = regions,
                links = deserializeLinks(w.linksSerialized),
                pins = pins
            )
        }
    }.flowOn(Dispatchers.Default)

    suspend fun ensureIndexLoaded(forceRefresh: Boolean = false): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                val existing = dao.getIndexCount()
                if (!forceRefresh && existing >= 1000) {
                    return@withContext Result.success(existing)
                }
                val response = api.getPokemonIndex(limit = 1025, offset = 0)
                val entities = response.results.mapIndexedNotNull { idx, item ->
                    val id = extractIdFromUrl(item.url) ?: (idx + 1)
                    if (id > 1025) return@mapIndexedNotNull null
                    PokemonIndexEntity(
                        id = id,
                        apiName = item.name,
                        displayName = formatPokemonName(item.name)
                    )
                }
                dao.insertIndexBatch(entities)
                Result.success(entities.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun ensureMoveIndexLoaded(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val existing = dao.getMoveIndexCount()
            if (existing >= 500) return@withContext Result.success(existing)
            val response = api.getMoveIndex(limit = 950, offset = 0)
            val entities = response.results.map {
                MoveIndexEntity(apiName = it.name, displayName = it.name.toDisplayTitle())
            }
            dao.insertMoveIndexBatch(entities)
            Result.success(entities.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureAbilityIndexLoaded(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val existing = dao.getAbilityIndexCount()
            if (existing >= 250) return@withContext Result.success(existing)
            val response = api.getAbilityIndex(limit = 400, offset = 0)
            val entities = response.results.map {
                AbilityIndexEntity(apiName = it.name, displayName = it.name.toDisplayTitle())
            }
            dao.insertAbilityIndexBatch(entities)
            Result.success(entities.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCachedDetailIds(): Set<Int> = withContext(Dispatchers.IO) {
        dao.getCachedDetailIds().toSet()
    }

    /**
     * Downloads every missing Pokémon (1..1025) once using bounded concurrency
     * and batched Room transactions so the UI stays fluid and resumes cleanly if interrupted.
     */
    suspend fun downloadAllPokemonOnce(
        pokemonIds: List<Int>,
        concurrency: Int = 8,
        batchSize: Int = 16,
        onProgress: (FullSyncProgress) -> Unit
    ): Result<FullSyncProgress> = withContext(Dispatchers.IO) {
        val targetIds = pokemonIds.distinct().filter { it in 1..1025 }.sorted()
        val total = targetIds.size
        if (total == 0) {
            return@withContext Result.failure(IllegalStateException("Pokédex index is empty."))
        }

        // Also warm up move & ability indexes once in parallel (non-fatal if offline)
        val cachedIds = dao.getCachedDetailIds().toSet()
        val missingIds = targetIds.filterNot { it in cachedIds }
        val alreadyDone = total - missingIds.size

        if (missingIds.isEmpty()) {
            val done = FullSyncProgress(total = total, completed = total, failed = 0, isComplete = true)
            onProgress(done)
            return@withContext Result.success(done)
        }

        val completedCounter = AtomicInteger(alreadyDone)
        val failedCounter = AtomicInteger(0)
        val pendingBatch = mutableListOf<PokemonDetailEntity>()
        val batchMutex = Mutex()
        val semaphore = Semaphore(concurrency)

        onProgress(FullSyncProgress(total = total, completed = alreadyDone, failed = 0, isComplete = false))

        try {
            coroutineScope {
                val moveIndexJob = async { runCatching { ensureMoveIndexLoaded() } }
                val abilityIndexJob = async { runCatching { ensureAbilityIndexLoaded() } }

                missingIds.map { id ->
                    async {
                        semaphore.withPermit {
                            try {
                                val entity = fetchPokemonDetailEntity(id)
                                val toFlush = batchMutex.withLock {
                                    pendingBatch.add(entity)
                                    if (pendingBatch.size >= batchSize) {
                                        val copy = pendingBatch.toList()
                                        pendingBatch.clear()
                                        copy
                                    } else null
                                }
                                if (toFlush != null) {
                                    dao.saveCachedPokemonBatch(toFlush)
                                }
                                val done = completedCounter.incrementAndGet()
                                val fail = failedCounter.get()
                                // Throttle UI updates slightly while staying crisp
                                if (done % 4 == 0 || done + fail >= total) {
                                    onProgress(FullSyncProgress(total, done, fail, false))
                                }
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (_: Exception) {
                                val fail = failedCounter.incrementAndGet()
                                val done = completedCounter.get()
                                if (fail % 2 == 0 || done + fail >= total) {
                                    onProgress(FullSyncProgress(total, done, fail, false))
                                }
                            }
                        }
                    }
                }.awaitAll()

                moveIndexJob.await()
                abilityIndexJob.await()
            }
        } catch (ce: CancellationException) {
            // Flush whatever finished before pause/cancellation so progress is preserved
            val remaining = batchMutex.withLock {
                val copy = pendingBatch.toList()
                pendingBatch.clear()
                copy
            }
            if (remaining.isNotEmpty()) {
                runCatching { dao.saveCachedPokemonBatch(remaining) }
            }
            throw ce
        }

        // Flush final partial batch
        val remaining = batchMutex.withLock {
            val copy = pendingBatch.toList()
            pendingBatch.clear()
            copy
        }
        if (remaining.isNotEmpty()) {
            dao.saveCachedPokemonBatch(remaining)
        }

        val finalDone = completedCounter.get()
        val finalFailed = failedCounter.get()
        val isComplete = finalFailed == 0 && finalDone >= total
        val finalProgress = FullSyncProgress(total, finalDone, finalFailed, isComplete)
        onProgress(finalProgress)
        Result.success(finalProgress)
    }

    suspend fun getPokemonDetail(id: Int, forceRefresh: Boolean = false): Result<PokemonDetail> =
        withContext(Dispatchers.IO) {
            try {
                if (!forceRefresh) {
                    dao.getCachedDetail(id)?.let { cached ->
                        if (cached.evolutionChainId != null && cached.varietiesSerialized.isNotBlank()) {
                            return@withContext Result.success(cached.toDomain())
                        }
                    }
                }
                val entity = fetchPokemonDetailEntity(id)
                dao.saveCachedPokemon(entity)
                Result.success(entity.toDomain())
            } catch (e: Exception) {
                dao.getCachedDetail(id)?.let { return@withContext Result.success(it.toDomain()) }
                Result.failure(e)
            }
        }

    private suspend fun fetchPokemonDetailEntity(id: Int): PokemonDetailEntity {
        val detailDto = api.getPokemonDetail(id)
        val speciesId = detailDto.species?.url?.let { extractIdFromUrl(it) } ?: id
        val speciesDto = runCatching { api.getPokemonSpecies(speciesId) }.getOrNull()

        val types = detailDto.types.sortedBy { it.slot }
            .mapNotNull { PokeType.fromApi(it.type.name) }
        val statMap = detailDto.stats.associate { it.stat.name to it.baseStat }
        val abilities = detailDto.abilities.sortedBy { it.slot }.map {
            AbilityEntry(name = it.ability.name.toDisplayTitle(), isHidden = it.isHidden)
        }

        // Pick latest mainline version group available for Serebii-accurate learnset
        val allVersions = detailDto.moves
            .flatMap { it.versionGroupDetails }
            .mapNotNull { it.versionGroup?.name }
            .toSet()
        val chosenVersion = versionPriority.firstOrNull { it in allVersions }
            ?: detailDto.moves.lastOrNull()?.versionGroupDetails?.lastOrNull()?.versionGroup?.name
            ?: ""

        val moves = detailDto.moves.mapNotNull { slot ->
            val chosenDetail = slot.versionGroupDetails
                .firstOrNull { it.versionGroup?.name == chosenVersion }
                ?: slot.versionGroupDetails.lastOrNull()
                ?: return@mapNotNull null
            PokemonMoveEntry(
                apiName = slot.move.name,
                displayName = slot.move.name.toDisplayTitle(),
                method = normalizeLearnMethod(chosenDetail.moveLearnMethod.name),
                levelLearnedAt = chosenDetail.levelLearnedAt
            )
        }.sortedWith(
            compareBy<PokemonMoveEntry>(
                {
                    when (it.method) {
                        "Level Up" -> 0
                        "TM" -> 1
                        "Egg" -> 2
                        "Tutor" -> 3
                        else -> 4
                    }
                },
                { it.levelLearnedAt },
                { it.displayName }
            )
        )

        val genus = speciesDto?.genera
            ?.firstOrNull { it.language.name == "en" }
            ?.genus ?: "Pokémon"
        val flavor = speciesDto?.flavorTextEntries
            ?.lastOrNull { it.language.name == "en" }
            ?.flavorText
            ?.replace(Regex("[\\n\\r\\u000c]+"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?: "No field entry logged for this specimen yet."
        val evoChainId = speciesDto?.evolutionChain?.url?.let { extractIdFromUrl(it) }

        val varieties = speciesDto?.varieties?.mapNotNull { v ->
            val vId = extractIdFromUrl(v.pokemon.url) ?: return@mapNotNull null
            PokemonVariety(
                id = vId,
                apiName = v.pokemon.name,
                label = formatVarietyLabel(v.pokemon.name, v.isDefault),
                isDefault = v.isDefault
            )
        }?.distinctBy { it.id }.orEmpty()

        return PokemonDetailEntity(
            id = detailDto.id,
            apiName = detailDto.name,
            displayName = formatPokemonName(detailDto.name),
            typesCsv = types.joinToString(",") { it.apiName },
            baseHp = statMap["hp"] ?: 50,
            baseAtk = statMap["attack"] ?: 50,
            baseDef = statMap["defense"] ?: 50,
            baseSpa = statMap["special-attack"] ?: 50,
            baseSpd = statMap["special-defense"] ?: 50,
            baseSpe = statMap["speed"] ?: 50,
            heightDecimeters = detailDto.height,
            weightHectograms = detailDto.weight,
            baseExperience = detailDto.baseExperience ?: 0,
            abilitiesSerialized = abilities.joinToString("||") { "${it.name}::${it.isHidden}" },
            movesSerialized = moves.joinToString("||") {
                "${it.apiName}::${it.displayName}::${it.method}::${it.levelLearnedAt}"
            },
            genus = genus,
            flavorText = flavor,
            evolutionChainId = evoChainId,
            speciesId = speciesId,
            learnsetVersion = chosenVersion.toDisplayTitle(),
            varietiesSerialized = varieties.joinToString("||") {
                "${it.id}::${it.apiName}::${it.label}::${it.isDefault}"
            },
            cachedAt = System.currentTimeMillis()
        )
    }

    // User Metadata (Favorites, Notes, Recent History)
    suspend fun toggleFavorite(pokemonId: Int) = withContext(Dispatchers.IO) {
        val current = dao.getUserMeta(pokemonId) ?: PokemonUserMetaEntity(pokemonId = pokemonId)
        dao.upsertUserMeta(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun savePersonalNote(pokemonId: Int, note: String) = withContext(Dispatchers.IO) {
        val current = dao.getUserMeta(pokemonId) ?: PokemonUserMetaEntity(pokemonId = pokemonId)
        dao.upsertUserMeta(current.copy(personalNote = note.trim()))
    }

    suspend fun recordRecentView(pokemonId: Int) = withContext(Dispatchers.IO) {
        val baseId = if (pokemonId <= 1025) pokemonId else dao.getCachedDetail(pokemonId)?.speciesId ?: pokemonId
        if (baseId > 1025) return@withContext
        val current = dao.getUserMeta(baseId) ?: PokemonUserMetaEntity(pokemonId = baseId)
        dao.upsertUserMeta(current.copy(lastViewedAt = System.currentTimeMillis()))
    }

    suspend fun getEvolutionChain(chainId: Int): Result<EvolutionNode> =
        withContext(Dispatchers.IO) {
            try {
                dao.getCachedEvolutionChain(chainId)?.let { cached ->
                    deserializeEvoTree(cached.serializedTree)?.let { return@withContext Result.success(it) }
                }
                val dto = api.getEvolutionChain(chainId)
                val root = dto.chain.toEvoNode(isRoot = true)
                dao.upsertEvolutionChain(
                    EvolutionChainEntity(
                        chainId = chainId,
                        serializedTree = serializeEvoTree(root),
                        cachedAt = System.currentTimeMillis()
                    )
                )
                Result.success(root)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getMoveDetail(apiName: String): Result<MoveDetail> =
        withContext(Dispatchers.IO) {
            try {
                dao.getCachedMove(apiName)?.let { cached ->
                    return@withContext Result.success(cached.toDomain())
                }
                val dto = api.getMoveDetail(apiName)
                val shortEff = dto.effectEntries
                    .firstOrNull { it.language.name == "en" }
                    ?.shortEffect
                    ?.replace("\$effect_chance", (dto.effectChance ?: 0).toString())
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    ?: "Standard battle technique."

                val meta = dto.meta
                val rawAilment = meta?.ailment?.name.orEmpty().lowercase()
                val ailmentApi = when (rawAilment) {
                    "burn", "paralysis", "poison", "bad-poison", "toxic", "sleep", "freeze" -> rawAilment
                    else -> ""
                }
                val isConfusion = rawAilment == "confusion"
                val isStatusMove = dto.damageClass.name.equals("status", ignoreCase = true)
                val targetSelfDefault = isStatusMove && dto.target?.name in setOf("user", "users-field", "user-or-ally", "user-and-allies")
                val statChance = (meta?.statChance ?: 0).let { if (it <= 0 && dto.statChanges.isNotEmpty()) 100 else it }
                val serializedChanges = dto.statChanges.mapNotNull { sc ->
                    val stat = BattleStatKind.fromApi(sc.stat.name) ?: return@mapNotNull null
                    if (sc.change == 0) null
                    else "${stat.name}:${sc.change}:$targetSelfDefault:$statChance"
                }.joinToString("||")

                val entity = MoveCacheEntity(
                    apiName = dto.name,
                    displayName = dto.name.toDisplayTitle(),
                    typeApiName = dto.type.name,
                    categoryApiName = dto.damageClass.name,
                    power = dto.power,
                    accuracy = dto.accuracy,
                    pp = dto.pp,
                    priority = dto.priority,
                    effectText = shortEff,
                    targetApiName = dto.target?.name ?: "selected-pokemon",
                    cachedAt = System.currentTimeMillis(),
                    ailmentApiName = ailmentApi,
                    ailmentChancePct = meta?.ailmentChance ?: 0,
                    inflictsConfusion = isConfusion,
                    flinchChancePct = meta?.flinchChance ?: 0,
                    statChancePct = statChance,
                    statChangesSerialized = serializedChanges,
                    minHits = (meta?.minHits ?: 1).coerceAtLeast(1),
                    maxHits = (meta?.maxHits ?: meta?.minHits ?: 1).coerceAtLeast(1),
                    drainPct = meta?.drain ?: 0,
                    healingPct = meta?.healing ?: 0,
                    critRate = meta?.critRate ?: 0,
                    categoryMeta = meta?.category?.name.orEmpty()
                )
                dao.upsertMove(entity)
                Result.success(entity.toDomain())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** Concurrent batch move loader for dramatically faster Battle Arena setup. */
    suspend fun getMovesConcurrently(apiNames: List<String>): Map<String, MoveDetail> = coroutineScope {
        apiNames.distinct().map { name ->
            async(Dispatchers.IO) {
                getMoveDetail(name).getOrNull()?.let { name to it }
            }
        }.awaitAll().filterNotNull().toMap()
    }

    suspend fun getAbilityDetail(apiName: String): Result<AbilityDetail> =
        withContext(Dispatchers.IO) {
            try {
                dao.getCachedAbility(apiName)?.let { cached ->
                    return@withContext Result.success(cached.toDomain())
                }
                val dto = api.getAbilityDetail(apiName)
                val enEntry = dto.effectEntries.firstOrNull { it.language.name == "en" }
                val flavor = dto.flavorTextEntries.lastOrNull { it.language.name == "en" }?.flavorText
                    ?.replace(Regex("[\\n\\r\\u000c]+"), " ")
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                val shortEff = enEntry?.shortEffect?.replace(Regex("\\s+"), " ")?.trim()
                    ?: flavor ?: "Passive ability."
                val fullEff = enEntry?.effect?.replace(Regex("\\s+"), " ")?.trim()
                    ?: flavor ?: shortEff
                val genLabel = dto.generation?.name?.replace("generation-", "Gen ")?.uppercase() ?: ""

                val entity = AbilityCacheEntity(
                    apiName = dto.name,
                    displayName = dto.name.toDisplayTitle(),
                    shortEffect = shortEff,
                    fullEffect = fullEff,
                    generation = genLabel,
                    cachedAt = System.currentTimeMillis()
                )
                dao.upsertAbility(entity)
                Result.success(entity.toDomain())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // Replays CRUD
    suspend fun saveBattleReplay(
        title: String,
        format: String,
        sideALabel: String,
        sideBLabel: String,
        winnerLabel: String,
        turnCount: Int,
        events: List<BattleNarrativeEvent>
    ): Long = withContext(Dispatchers.IO) {
        dao.insertReplay(
            BattleReplayEntity(
                title = title.trim().ifBlank { "$sideALabel vs $sideBLabel" },
                format = format,
                sideALabel = sideALabel,
                sideBLabel = sideBLabel,
                winnerLabel = winnerLabel,
                turnCount = turnCount,
                eventsSerialized = serializeEvents(events.reversed())
            )
        )
    }

    suspend fun deleteBattleReplay(replayId: Long) = withContext(Dispatchers.IO) {
        dao.deleteReplay(replayId)
    }

    // Team CRUD
    suspend fun createTeam(name: String, notes: String = ""): Long =
        withContext(Dispatchers.IO) {
            dao.insertTeam(TeamEntity(name = name.trim().ifBlank { "Untitled Squad" }, notes = notes.trim()))
        }

    suspend fun renameTeam(team: TeamWithMembers, newName: String, newNotes: String) =
        withContext(Dispatchers.IO) {
            dao.updateTeam(
                TeamEntity(
                    id = team.id,
                    name = newName.trim().ifBlank { team.name },
                    notes = newNotes.trim(),
                    updatedAt = System.currentTimeMillis(),
                    folder = team.folder,
                    tagsCsv = team.tags.joinToString(","),
                    isFavorite = team.isFavorite,
                    wins = team.wins,
                    losses = team.losses
                )
            )
        }

    suspend fun updateTeamMeta(teamId: Long, folder: String, tags: List<String>, isFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            dao.updateTeamMeta(
                teamId = teamId,
                folder = folder.trim(),
                tagsCsv = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(","),
                isFavorite = isFavorite
            )
        }

    suspend fun recordTeamResult(teamId: Long, won: Boolean) = withContext(Dispatchers.IO) {
        dao.updateTeamRecord(teamId, if (won) 1 else 0, if (won) 0 else 1)
    }

    suspend fun deleteTeam(teamId: Long) = withContext(Dispatchers.IO) {
        dao.deleteTeam(teamId)
    }

    suspend fun addPokemonToTeam(
        teamId: Long,
        detail: PokemonDetail,
        level: Int,
        nature: Nature,
        ivs: StatsBlock,
        evs: StatsBlock,
        ability: String,
        heldItem: String = "none",
        teraType: PokeType? = null,
        moves: List<String> = emptyList(),
        nickname: String = "",
        gender: PokemonGender = PokemonGender.UNKNOWN,
        isShiny: Boolean = false,
        formId: Int = detail.id,
        currentHpOverride: Int? = null,
        statPoints: StatsBlock = StatsBlock.ZERO_EVS
    ): Result<Long> = withContext(Dispatchers.IO) {
        val count = dao.getMemberCount(teamId)
        if (count >= 6) {
            return@withContext Result.failure(IllegalStateException("Squad already has 6 Pokémon."))
        }
        val calcStats = MainlineMechanics.calculateStats(
            base = detail.baseStats,
            ivs = ivs,
            evs = evs,
            level = level,
            nature = nature,
            pokemonId = detail.id
        )
        val defaultMoves = if (moves.isNotEmpty()) moves else {
            detail.moves.filter { it.method == "Level Up" }.takeLast(4).map { it.apiName }
                .ifEmpty { detail.moves.take(4).map { it.apiName } }
        }
        val entity = TeamMemberEntity(
            teamId = teamId,
            pokemonId = detail.id,
            apiName = detail.apiName,
            speciesName = detail.displayName,
            nickname = nickname.trim(),
            level = level.coerceIn(1, 100),
            natureName = nature.name,
            ability = ability.ifBlank { detail.abilities.firstOrNull()?.name ?: "Unknown" },
            heldItem = heldItem,
            teraTypeApi = teraType?.apiName ?: "",
            typesCsv = detail.types.joinToString(",") { it.apiName },
            baseStatsCsv = detail.baseStats.toCsv(),
            ivsCsv = ivs.toCsv(),
            evsCsv = evs.toCsv(),
            movesCsv = defaultMoves.take(4).joinToString(","),
            currentHp = (currentHpOverride ?: calcStats.hp).coerceIn(0, calcStats.hp),
            slotOrder = count,
            gender = gender.name,
            isShiny = isShiny,
            formId = formId,
            statPointsCsv = statPoints.toCsv()
        )
        val memberId = dao.insertTeamMember(entity)
        dao.touchTeam(teamId)
        Result.success(memberId)
    }

    suspend fun updateTeamMember(member: TeamMemberModel) = withContext(Dispatchers.IO) {
        dao.updateTeamMember(member.toEntity())
        dao.touchTeam(member.teamId)
    }

    suspend fun updateMemberHp(memberId: Long, newHp: Int) = withContext(Dispatchers.IO) {
        dao.updateMemberHp(memberId, newHp.coerceAtLeast(0))
    }

    suspend fun healEntireTeam(team: TeamWithMembers) = withContext(Dispatchers.IO) {
        team.members.forEach { member ->
            dao.updateMemberHp(member.id, member.calculatedStats.hp)
        }
        dao.touchTeam(team.id)
    }

    suspend fun removeTeamMember(member: TeamMemberModel) = withContext(Dispatchers.IO) {
        dao.deleteTeamMember(member.id)
        dao.touchTeam(member.teamId)
    }

    suspend fun duplicateTeam(team: TeamWithMembers): Long = withContext(Dispatchers.IO) {
        val newTeamId = dao.insertTeam(
            TeamEntity(
                name = "${team.name} (Copy)",
                notes = team.notes,
                folder = team.folder,
                tagsCsv = team.tags.joinToString(","),
                isFavorite = team.isFavorite,
                wins = 0,
                losses = 0
            )
        )
        team.members.forEachIndexed { idx, m ->
            dao.insertTeamMember(m.copy(id = 0L, teamId = newTeamId, slotOrder = idx).toEntity())
        }
        newTeamId
    }

    suspend fun duplicateMember(member: TeamMemberModel): Result<Long> = withContext(Dispatchers.IO) {
        val count = dao.getMemberCount(member.teamId)
        if (count >= 6) return@withContext Result.failure(IllegalStateException("Squad already has 6 Pokémon."))
        val newId = dao.insertTeamMember(member.copy(id = 0L, slotOrder = count).toEntity())
        dao.touchTeam(member.teamId)
        Result.success(newId)
    }

    suspend fun reorderTeamMembers(teamId: Long, orderedMembers: List<TeamMemberModel>) = withContext(Dispatchers.IO) {
        orderedMembers.forEachIndexed { idx, m ->
            dao.updateTeamMember(m.copy(slotOrder = idx).toEntity())
        }
        dao.touchTeam(teamId)
    }

    suspend fun insertRawMember(member: TeamMemberModel): Long = withContext(Dispatchers.IO) {
        val id = dao.insertTeamMember(member.toEntity())
        dao.touchTeam(member.teamId)
        id
    }

    private fun normalizeLearnMethod(raw: String): String = when (raw.lowercase()) {
        "level-up" -> "Level Up"
        "machine" -> "TM"
        "egg" -> "Egg"
        "tutor" -> "Tutor"
        else -> raw.toDisplayTitle()
    }

    private fun formatVarietyLabel(apiName: String, isDefault: Boolean): String {
        if (isDefault) return "Base"
        val parts = apiName.split('-')
        return when {
            "mega-x" in apiName -> "Mega X"
            "mega-y" in apiName -> "Mega Y"
            "mega" in apiName -> "Mega"
            "gmax" in apiName -> "Gigantamax"
            "alola" in apiName -> "Alolan"
            "galar" in apiName -> "Galarian"
            "hisui" in apiName -> "Hisuian"
            "paldea" in apiName -> "Paldean"
            parts.size > 1 -> parts.drop(1).joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }
            else -> apiName.toDisplayTitle()
        }
    }

    // Event serialization for Replays
    private fun serializeEvents(events: List<BattleNarrativeEvent>): String =
        events.joinToString(";;") { e ->
            val clean = e.text.replace("|", "/").replace(";;", ",")
            "${e.id}|${e.turn}|${e.tone.name}|$clean"
        }

    private fun deserializeEvents(raw: String): List<BattleNarrativeEvent> =
        raw.split(";;").filter { it.isNotBlank() }.mapNotNull { seg ->
            val p = seg.split("|", limit = 4)
            if (p.size < 4) null
            else BattleNarrativeEvent(
                id = p[0].toLongOrNull() ?: 0L,
                turn = p[1].toIntOrNull() ?: 1,
                tone = runCatching { BattleEventTone.valueOf(p[2]) }.getOrDefault(BattleEventTone.NEUTRAL),
                text = p[3]
            )
        }

    // Evolution Tree helpers
    private fun ChainLinkDto.toEvoNode(isRoot: Boolean): EvolutionNode {
        val id = extractIdFromUrl(species.url) ?: 0
        val label = if (isRoot) "Base" else formatEvoTrigger(evolutionDetails.firstOrNull())
        return EvolutionNode(
            speciesId = id,
            apiName = species.name,
            displayName = formatPokemonName(species.name),
            triggerLabel = label,
            evolvesTo = evolvesTo.map { it.toEvoNode(isRoot = false) }
        )
    }

    private fun formatEvoTrigger(d: EvolutionDetailDto?): String {
        if (d == null) return "Evolve"
        val parts = mutableListOf<String>()
        if (d.minLevel != null) parts.add("Lv ${d.minLevel}")
        if (d.item != null) parts.add(d.item.name.toDisplayTitle())
        if (d.heldItem != null) parts.add("Hold ${d.heldItem.name.toDisplayTitle()}")
        if (d.minHappiness != null) parts.add("Friendship")
        if (d.minAffection != null) parts.add("Affection")
        if (d.minBeauty != null) parts.add("Beauty")
        if (d.knownMove != null) parts.add("Knows ${d.knownMove.name.toDisplayTitle()}")
        if (!d.timeOfDay.isNullOrBlank()) parts.add(d.timeOfDay.toDisplayTitle())
        if (parts.isEmpty() && d.trigger != null) {
            parts.add(
                when (d.trigger.name) {
                    "trade" -> "Trade"
                    "use-item" -> "Item"
                    "level-up" -> "Level Up"
                    else -> d.trigger.name.toDisplayTitle()
                }
            )
        }
        return parts.joinToString(" · ").ifBlank { "Special" }
    }

    private fun serializeEvoTree(node: EvolutionNode): String {
        val safeTrigger = node.triggerLabel.replace("|", "/").replace("(", "[").replace(")", "]")
        val childrenStr = node.evolvesTo.joinToString(",") { serializeEvoTree(it) }
        return "${node.speciesId}|${node.apiName}|${node.displayName}|$safeTrigger($childrenStr)"
    }

    private fun deserializeEvoTree(raw: String): EvolutionNode? =
        runCatching { parseEvoNode(raw, intArrayOf(0)) }.getOrNull()

    private fun parseEvoNode(raw: String, cursor: IntArray): EvolutionNode {
        val parenIdx = raw.indexOf('(', cursor[0])
        val header = raw.substring(cursor[0], parenIdx)
        val segs = header.split('|')
        cursor[0] = parenIdx + 1
        val children = mutableListOf<EvolutionNode>()
        while (cursor[0] < raw.length && raw[cursor[0]] != ')') {
            children.add(parseEvoNode(raw, cursor))
            if (cursor[0] < raw.length && raw[cursor[0]] == ',') cursor[0]++
        }
        if (cursor[0] < raw.length && raw[cursor[0]] == ')') cursor[0]++
        return EvolutionNode(
            speciesId = segs[0].toInt(),
            apiName = segs[1],
            displayName = segs[2],
            triggerLabel = segs[3],
            evolvesTo = children
        )
    }

    // Mapping Helpers
    private fun extractIdFromUrl(url: String): Int? =
        url.trimEnd('/').substringAfterLast('/').toIntOrNull()

    private fun parseTypesCsv(csv: String): List<PokeType> =
        csv.split(',').mapNotNull { PokeType.fromApi(it) }

    private fun StatsBlock.toCsv(): String = "$hp,$atk,$def,$spa,$spd,$spe"

    private fun String.parseStatsCsv(): StatsBlock {
        val p = split(',').mapNotNull { it.toIntOrNull() }
        return if (p.size == 6) StatsBlock(p[0], p[1], p[2], p[3], p[4], p[5])
        else StatsBlock(50, 50, 50, 50, 50, 50)
    }

    private fun PokemonDetailEntity.toDomain(): PokemonDetail {
        val parsedAbilities = abilitiesSerialized.split("||")
            .filter { it.isNotBlank() }
            .map { part ->
                val segs = part.split("::")
                AbilityEntry(
                    name = segs.getOrElse(0) { "" },
                    isHidden = segs.getOrNull(1)?.toBoolean() ?: false
                )
            }
        val parsedMoves = movesSerialized.split("||")
            .filter { it.isNotBlank() }
            .mapNotNull { part ->
                val segs = part.split("::")
                if (segs.size < 4) null
                else PokemonMoveEntry(
                    apiName = segs[0],
                    displayName = segs[1],
                    method = segs[2],
                    levelLearnedAt = segs[3].toIntOrNull() ?: 0
                )
            }
        val parsedVarieties = varietiesSerialized.split("||")
            .filter { it.isNotBlank() }
            .mapNotNull { part ->
                val segs = part.split("::")
                val vid = segs.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                PokemonVariety(
                    id = vid,
                    apiName = segs.getOrElse(1) { "" },
                    label = segs.getOrElse(2) { "Form" },
                    isDefault = segs.getOrNull(3)?.toBoolean() ?: false
                )
            }
        return PokemonDetail(
            id = id,
            apiName = apiName,
            displayName = displayName,
            types = parseTypesCsv(typesCsv),
            baseStats = StatsBlock(baseHp, baseAtk, baseDef, baseSpa, baseSpd, baseSpe),
            heightDecimeters = heightDecimeters,
            weightHectograms = weightHectograms,
            abilities = parsedAbilities,
            moves = parsedMoves,
            genus = genus,
            flavorText = flavorText,
            baseExperience = baseExperience,
            evolutionChainId = evolutionChainId,
            speciesId = speciesId,
            learnsetVersion = learnsetVersion,
            varieties = parsedVarieties
        )
    }

    private fun parseAilmentApi(raw: String): MajorStatus = when (raw.lowercase()) {
        "burn" -> MajorStatus.BURN
        "paralysis" -> MajorStatus.PARALYSIS
        "poison" -> MajorStatus.POISON
        "bad-poison", "toxic" -> MajorStatus.TOXIC
        "sleep" -> MajorStatus.SLEEP
        "freeze" -> MajorStatus.FREEZE
        else -> MajorStatus.NONE
    }

    private fun parseStatChanges(raw: String): List<StatStageChange> {
        if (raw.isBlank()) return emptyList()
        return raw.split("||").mapNotNull { seg ->
            val p = seg.split(':')
            if (p.size < 2) return@mapNotNull null
            val stat = BattleStatKind.fromApi(p[0]) ?: return@mapNotNull null
            val stages = p[1].toIntOrNull() ?: return@mapNotNull null
            val self = p.getOrNull(2)?.toBooleanStrictOrNull() ?: true
            val chance = p.getOrNull(3)?.toIntOrNull() ?: 100
            StatStageChange(stat = stat, stages = stages, targetSelf = self, chancePct = chance)
        }
    }

    private fun MoveCacheEntity.toDomain(): MoveDetail = MoveDetail(
        apiName = apiName,
        displayName = displayName,
        type = PokeType.fromApi(typeApiName) ?: PokeType.NORMAL,
        category = MoveCategory.fromApi(categoryApiName),
        power = power,
        accuracy = accuracy,
        pp = pp,
        priority = priority,
        effectText = effectText,
        targetApiName = targetApiName,
        ailment = parseAilmentApi(ailmentApiName),
        ailmentChancePct = ailmentChancePct,
        inflictsConfusion = inflictsConfusion,
        flinchChancePct = flinchChancePct,
        statChancePct = statChancePct,
        statChanges = parseStatChanges(statChangesSerialized),
        minHits = minHits.coerceAtLeast(1),
        maxHits = maxHits.coerceAtLeast(minHits.coerceAtLeast(1)),
        drainPct = drainPct,
        healingPct = healingPct,
        critRate = critRate,
        categoryMeta = categoryMeta
    )

    private fun AbilityCacheEntity.toDomain(): AbilityDetail = AbilityDetail(
        apiName = apiName,
        displayName = displayName,
        shortEffect = shortEffect,
        fullEffect = fullEffect,
        generation = generation
    )

    private fun TeamMemberEntity.toDomain(): TeamMemberModel = TeamMemberModel(
        id = id,
        teamId = teamId,
        pokemonId = pokemonId,
        apiName = apiName,
        speciesName = speciesName,
        nickname = nickname,
        level = level,
        nature = Nature.fromName(natureName),
        ability = ability,
        heldItem = heldItem,
        teraType = PokeType.fromApi(teraTypeApi),
        types = parseTypesCsv(typesCsv),
        baseStats = baseStatsCsv.parseStatsCsv(),
        ivs = ivsCsv.parseStatsCsv(),
        evs = evsCsv.parseStatsCsv(),
        moveApiNames = movesCsv.split(',').filter { it.isNotBlank() },
        currentHp = currentHp,
        slotOrder = slotOrder,
        gender = PokemonGender.fromCode(gender),
        isShiny = isShiny,
        formId = if (formId > 0) formId else pokemonId,
        statPoints = statPointsCsv.parseStatsCsv()
    )

    private fun TeamMemberModel.toEntity(): TeamMemberEntity = TeamMemberEntity(
        id = id,
        teamId = teamId,
        pokemonId = pokemonId,
        apiName = apiName,
        speciesName = speciesName,
        nickname = nickname,
        level = level.coerceIn(1, 100),
        natureName = nature.name,
        ability = ability,
        heldItem = heldItem,
        teraTypeApi = teraType?.apiName ?: "",
        typesCsv = types.joinToString(",") { it.apiName },
        baseStatsCsv = baseStats.toCsv(),
        ivsCsv = ivs.toCsv(),
        evsCsv = evs.toCsv(),
        movesCsv = moveApiNames.take(4).joinToString(","),
        currentHp = currentHp.coerceAtLeast(0),
        slotOrder = slotOrder,
        gender = gender.name,
        isShiny = isShiny,
        formId = formId,
        statPointsCsv = statPoints.toCsv()
    )

    private fun formatPokemonName(raw: String): String = when (raw) {
        "nidoran-f" -> "Nidoran♀"
        "nidoran-m" -> "Nidoran♂"
        "mr-mime" -> "Mr. Mime"
        "mime-jr" -> "Mime Jr."
        "mr-rime" -> "Mr. Rime"
        "type-null" -> "Type: Null"
        "jangmo-o" -> "Jangmo-o"
        "hakamo-o" -> "Hakamo-o"
        "kommo-o" -> "Kommo-o"
        "ho-oh" -> "Ho-Oh"
        "porygon-z" -> "Porygon-Z"
        "tapu-koko" -> "Tapu Koko"
        "tapu-lele" -> "Tapu Lele"
        "tapu-bulu" -> "Tapu Bulu"
        "tapu-fini" -> "Tapu Fini"
        "flabebe" -> "Flabébé"
        "chi-yu" -> "Chi-Yu"
        "chien-pao" -> "Chien-Pao"
        "ting-lu" -> "Ting-Lu"
        "wo-chien" -> "Wo-Chien"
        else -> raw.toDisplayTitle()
    }

    // TTRPG World Atlas Persistence
    suspend fun saveTtrpgWorld(world: TtrpgWorld) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val worldEntity = TtrpgWorldEntity(
            id = world.id,
            name = world.name.trim().ifBlank { "Untitled World" },
            seed = world.seed,
            sizePresetName = world.sizePreset.name,
            allowedGensCsv = world.allowedGenerations.sorted().joinToString(","),
            linksSerialized = serializeLinks(world.links),
            gmNotes = world.gmNotes,
            createdAt = world.createdAt,
            updatedAt = now,
            generatorVersion = com.example.domain.PlanetaryWorldEngine.GENERATOR_VERSION
        )
        val regionEntities = world.regions.map { r ->
            TtrpgRegionEntity(
                id = r.id,
                worldId = world.id,
                orderIndex = r.orderIndex,
                name = r.name,
                seed = r.seed,
                width = r.width,
                height = r.height,
                climateName = r.climate.name,
                minLevel = r.minLevel,
                maxLevel = r.maxLevel,
                atlasX = r.atlasX,
                atlasY = r.atlasY,
                biomesEncoded = GridLayerCodec.encode(r.biomes),
                elevationsEncoded = GridLayerCodec.encode(r.elevations),
                riversEncoded = GridLayerCodec.encode(r.rivers),
                roadsEncoded = GridLayerCodec.encode(r.roads),
                namingCultureName = r.namingCulture.name,
                silhouetteName = r.silhouette.name,
                routeLabelsSerialized = serializeRouteLabels(r.routeLabels),
                fogEncoded = GridLayerCodec.encode(r.fogOfWar),
                partyX = r.partyX,
                partyY = r.partyY,
                fogBitsetBlob = com.example.domain.PlanetBlobCodec.encodeFogBitset(r.fogOfWar)
            )
        }
        val pinEntities = world.pins.map { it.toEntity() }
        dao.saveWorldGraph(worldEntity, regionEntities, pinEntities)
    }

    suspend fun deleteTtrpgWorld(worldId: String) = withContext(Dispatchers.IO) {
        dao.deleteTtrpgWorld(worldId)
    }

    suspend fun updateTtrpgWorldNotes(worldId: String, notes: String) = withContext(Dispatchers.IO) {
        dao.updateTtrpgWorldNotes(worldId, notes.trim())
    }

    suspend fun upsertTtrpgPin(worldId: String, pin: TtrpgPin) = withContext(Dispatchers.IO) {
        dao.upsertTtrpgPin(pin.toEntity())
        dao.touchTtrpgWorld(worldId)
    }

    suspend fun deleteTtrpgPin(worldId: String, pinId: String) = withContext(Dispatchers.IO) {
        dao.deleteTtrpgPin(pinId)
        dao.touchTtrpgWorld(worldId)
    }

    /** Rebuilds the Room v9 FTS4 index across Pokémon, Moves, Abilities, Regions, and Pins off the main thread. */
    suspend fun rebuildFtsIndex() = withContext(Dispatchers.IO) {
        val entries = ArrayList<SearchIndexFtsEntity>(2048)
        dao.getPokemonIndexSnapshot().forEach { p ->
            entries.add(
                SearchIndexFtsEntity(
                    docKey = "pokemon:${p.id}",
                    category = "POKEMON",
                    title = p.displayName,
                    subtitle = "#${p.id} · ${p.typesCsv.replace(",", " / ").uppercase()}"
                )
            )
        }
        dao.getMoveIndexSnapshot().forEach { m ->
            entries.add(
                SearchIndexFtsEntity(
                    docKey = "move:${m.apiName}",
                    category = "MOVE",
                    title = m.displayName,
                    subtitle = "Move · ${m.apiName}"
                )
            )
        }
        dao.getAbilityIndexSnapshot().forEach { a ->
            entries.add(
                SearchIndexFtsEntity(
                    docKey = "ability:${a.apiName}",
                    category = "ABILITY",
                    title = a.displayName,
                    subtitle = "Ability · ${a.apiName}"
                )
            )
        }
        val regionById = HashMap<String, TtrpgRegionEntity>()
        dao.getAllTtrpgRegionsSnapshot().forEach { r ->
            regionById[r.id] = r
            entries.add(
                SearchIndexFtsEntity(
                    docKey = "region:${r.worldId}:${r.id}",
                    category = "REGION",
                    title = r.name,
                    subtitle = "Lv ${r.minLevel}-${r.maxLevel} · ${r.climateName}"
                )
            )
        }
        dao.getAllTtrpgPinsSnapshot().forEach { pin ->
            val reg = regionById[pin.regionId]
            entries.add(
                SearchIndexFtsEntity(
                    docKey = "pin:${reg?.worldId.orEmpty()}:${pin.regionId}:${pin.id}",
                    category = "PIN",
                    title = pin.title,
                    subtitle = "${pin.categoryName} · ${reg?.name ?: "Region"} Lv ${pin.recommendedLevel}"
                )
            )
        }
        dao.clearFts()
        if (entries.isNotEmpty()) {
            entries.chunked(400).forEach { batch -> dao.insertFtsBatch(batch) }
        }
    }

    suspend fun ensureFtsIndexed() = withContext(Dispatchers.IO) {
        if (dao.countFtsRows() == 0) rebuildFtsIndex()
    }

    /** Safe prefix FTS4 search with token sanitization so punctuation never throws SQLiteException. */
    suspend fun searchGlobalFts(
        rawQuery: String,
        categoryFilter: String? = null,
        limit: Int = 50
    ): List<SearchIndexFtsEntity> = withContext(Dispatchers.IO) {
        val tokens = rawQuery.trim()
            .replace(Regex("[^A-Za-z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return@withContext emptyList()
        val matchExpr = tokens.joinToString(" ") { "$it*" }
        val hits = runCatching { dao.searchFts(matchExpr, limit * 2) }.getOrDefault(emptyList())
        val filtered = if (categoryFilter.isNullOrBlank() || categoryFilter == "ALL") hits
        else hits.filter { it.category.equals(categoryFilter, ignoreCase = true) }
        filtered.take(limit)
    }

    suspend fun updateRegionExploration(
        worldId: String,
        regionId: String,
        fogOfWar: ByteArray,
        partyX: Int,
        partyY: Int
    ) = withContext(Dispatchers.IO) {
        dao.updateRegionExploration(
            regionId = regionId,
            fogEncoded = GridLayerCodec.encode(fogOfWar),
            partyX = partyX,
            partyY = partyY
        )
        dao.touchTtrpgWorld(worldId)
    }

    private fun serializeLinks(links: List<TtrpgRegionLink>): String =
        links.joinToString(";;") { l ->
            "${l.fromRegionId}|${l.toRegionId}|${l.linkType.replace("|", "/")}"
        }

    private fun deserializeLinks(raw: String): List<TtrpgRegionLink> =
        raw.split(";;").filter { it.isNotBlank() }.mapNotNull { seg ->
            val p = seg.split('|')
            if (p.size < 3) null else TtrpgRegionLink(p[0], p[1], p[2])
        }

    private fun TtrpgRegionEntity.toDomain(): TtrpgRegion {
        val size = width * height
        return TtrpgRegion(
            id = id,
            worldId = worldId,
            orderIndex = orderIndex,
            name = name,
            seed = seed,
            width = width,
            height = height,
            climate = runCatching { RegionClimateBias.valueOf(climateName) }
                .getOrDefault(RegionClimateBias.TEMPERATE),
            minLevel = minLevel,
            maxLevel = maxLevel,
            atlasX = atlasX,
            atlasY = atlasY,
            biomes = GridLayerCodec.decode(biomesEncoded, size),
            elevations = GridLayerCodec.decode(elevationsEncoded, size),
            rivers = GridLayerCodec.decode(riversEncoded, size),
            roads = GridLayerCodec.decode(roadsEncoded, size),
            namingCulture = runCatching { RegionNamingCulture.valueOf(namingCultureName) }
                .getOrDefault(RegionNamingCulture.NATURE_COMPOUND),
            silhouette = runCatching { RegionSilhouette.valueOf(silhouetteName) }
                .getOrDefault(RegionSilhouette.CONTINENT_PENINSULA),
            routeLabels = deserializeRouteLabels(routeLabelsSerialized),
            fogOfWar = if (fogEncoded.isNotEmpty()) GridLayerCodec.decode(fogEncoded, size) else FogMask.allRevealed(size),
            partyX = if (partyX in 0 until width) partyX else width / 2,
            partyY = if (partyY in 0 until height) partyY else height / 2
        )
    }

    private fun serializeRouteLabels(labels: List<TtrpgRouteLabel>): String =
        labels.joinToString(";;") { rl ->
            "${rl.number}|${rl.name.replace("|", "/")}|${rl.isSea}|${rl.tileX}|${rl.tileY}"
        }

    private fun deserializeRouteLabels(raw: String): List<TtrpgRouteLabel> =
        raw.split(";;").filter { it.isNotBlank() }.mapNotNull { seg ->
            val p = seg.split('|')
            if (p.size < 5) null
            else TtrpgRouteLabel(
                number = p[0].toIntOrNull() ?: 1,
                name = p[1],
                isSea = p[2].toBooleanStrictOrNull() ?: false,
                tileX = p[3].toIntOrNull() ?: 0,
                tileY = p[4].toIntOrNull() ?: 0
            )
        }

    private fun TtrpgPinEntity.toDomain(): TtrpgPin {
        val cat = runCatching { TtrpgPinCategory.valueOf(categoryName) }
            .getOrDefault(TtrpgPinCategory.GM_NOTE)
        return TtrpgPin(
            id = id,
            regionId = regionId,
            tileX = tileX,
            tileY = tileY,
            category = cat,
            title = title,
            specialtyType = PokeType.fromApi(specialtyTypeApi),
            recommendedLevel = recommendedLevel,
            linkedPokemonIds = linkedPokemonIdsCsv.split(',').mapNotNull { it.trim().toIntOrNull() },
            note = note,
            discovered = discovered,
            dossier = WorldAtlasCodec.decodeDossier(dossierJson)
        )
    }

    private fun TtrpgPin.toEntity(): TtrpgPinEntity = TtrpgPinEntity(
        id = id,
        regionId = regionId,
        tileX = tileX,
        tileY = tileY,
        categoryName = category.name,
        title = title.trim().ifBlank { category.label },
        specialtyTypeApi = specialtyType?.apiName ?: "",
        recommendedLevel = recommendedLevel.coerceIn(1, 100),
        linkedPokemonIdsCsv = linkedPokemonIds.joinToString(","),
        note = note.trim(),
        discovered = discovered,
        dossierJson = WorldAtlasCodec.encodeDossier(dossier)
    )

    // Campaign PC Box
    val pcBoxEntries: Flow<List<PcBoxEntry>> = dao.observePcBox().map { list ->
        list.map { e ->
            PcBoxEntry(
                id = e.id,
                pokemonId = e.pokemonId,
                speciesName = e.speciesName,
                nickname = e.nickname,
                level = e.level,
                isShiny = e.isShiny,
                ballName = e.ballName,
                caughtLocation = e.caughtLocation,
                boxName = e.boxName,
                loyalty = e.loyalty,
                notes = e.notes,
                caughtAt = e.caughtAt
            )
        }
    }

    suspend fun upsertPcBoxEntry(entry: PcBoxEntry): Long = withContext(Dispatchers.IO) {
        dao.upsertPcBoxEntry(
            PcBoxEntity(
                id = entry.id,
                pokemonId = entry.pokemonId,
                speciesName = entry.speciesName,
                nickname = entry.nickname.trim(),
                level = entry.level.coerceIn(1, 100),
                isShiny = entry.isShiny,
                ballName = entry.ballName,
                caughtLocation = entry.caughtLocation.trim(),
                boxName = entry.boxName.ifBlank { "Box 1" },
                loyalty = entry.loyalty.coerceIn(0, 100),
                notes = entry.notes.trim(),
                caughtAt = entry.caughtAt
            )
        )
    }

    suspend fun deletePcBoxEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePcBoxEntry(id)
    }

    // Living Dex persistence
    suspend fun setDexStatus(pokemonId: Int, status: LivingDexStatus) = withContext(Dispatchers.IO) {
        val current = dao.getUserMeta(pokemonId) ?: PokemonUserMetaEntity(pokemonId = pokemonId)
        val caughtAt = if (status.isCaughtOrShiny && current.caughtAt == 0L) System.currentTimeMillis() else current.caughtAt
        dao.upsertUserMeta(current.copy(dexStatus = status.name, caughtAt = caughtAt))
    }

    suspend fun setDexStatusBatch(ids: Collection<Int>, status: LivingDexStatus) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        val updated = ids.distinct().map { id ->
            val current = dao.getUserMeta(id) ?: PokemonUserMetaEntity(pokemonId = id)
            current.copy(
                dexStatus = status.name,
                caughtAt = if (status.isCaughtOrShiny && current.caughtAt == 0L) now else current.caughtAt
            )
        }
        dao.upsertUserMetaBatch(updated)
    }

    // Trainer Profile & Badge Case
    val trainerProfile: Flow<TrainerProfile> = dao.observeTrainerProfile().map { entity ->
        if (entity == null) {
            TrainerProfile(startedAt = System.currentTimeMillis())
        } else {
            TrainerProfile(
                name = entity.name.ifBlank { "Ace Trainer" },
                pokeDollars = entity.pokeDollars.coerceAtLeast(0),
                earnedBadgeIds = entity.earnedBadgesCsv.split(',').filter { it.isNotBlank() }.toSet(),
                bagItems = ExpeditionLogCodec.decodeBagMap(entity.bagSerialized),
                trainerIdCode = entity.trainerIdCode,
                title = entity.title.ifBlank { "Ace Trainer" },
                motto = entity.motto,
                battleWins = entity.battleWins.coerceAtLeast(0),
                battleLosses = entity.battleLosses.coerceAtLeast(0),
                totalKos = entity.totalKos.coerceAtLeast(0),
                migrationsSeen = entity.migrationsSeen.coerceAtLeast(0),
                startedAt = entity.startedAt,
                badgeChimeEnabled = entity.badgeChimeEnabled,
                cardBackDefault = entity.cardBackDefault,
                badgePolishLevels = TrainerProfile.decodePolishMap(entity.badgePolishCsv)
            )
        }
    }

    suspend fun saveTrainerProfile(profile: TrainerProfile) = withContext(Dispatchers.IO) {
        dao.upsertTrainerProfile(
            TrainerProfileEntity(
                id = 1,
                name = profile.name.trim().ifBlank { "Ace Trainer" },
                pokeDollars = profile.pokeDollars.coerceAtLeast(0),
                earnedBadgesCsv = profile.earnedBadgeIds.sorted().joinToString(","),
                bagSerialized = ExpeditionLogCodec.encodeBagMap(profile.bagItems),
                trainerIdCode = profile.trainerIdCode,
                title = profile.title.trim().ifBlank { "Ace Trainer" },
                motto = profile.motto.trim().take(80),
                battleWins = profile.battleWins.coerceAtLeast(0),
                battleLosses = profile.battleLosses.coerceAtLeast(0),
                totalKos = profile.totalKos.coerceAtLeast(0),
                migrationsSeen = profile.migrationsSeen.coerceAtLeast(0),
                startedAt = if (profile.startedAt > 0L) profile.startedAt else System.currentTimeMillis(),
                badgeChimeEnabled = profile.badgeChimeEnabled,
                cardBackDefault = profile.cardBackDefault,
                badgePolishCsv = TrainerProfile.encodePolishMap(profile.badgePolishLevels)
            )
        )
    }

    val badgeCaseEntries: Flow<List<CampaignBadgeSlot>> = dao.observeBadgeCase().map { list ->
        list.map { e ->
            CampaignBadgeSlot(
                id = e.badgeId,
                title = e.title,
                type = PokeType.fromApi(e.typeApi) ?: PokeType.NORMAL,
                leaderName = e.leaderName,
                regionName = e.regionName,
                earned = e.earned,
                earnedAt = e.earnedAt,
                polishLevel = e.polishLevel.coerceIn(0, 3)
            )
        }
    }.flowOn(Dispatchers.Default)

    suspend fun upsertBadgeEntry(slot: CampaignBadgeSlot) = withContext(Dispatchers.IO) {
        dao.upsertBadgeEntry(
            BadgeCaseEntity(
                badgeId = slot.id,
                title = slot.title,
                typeApi = slot.type.apiName,
                leaderName = slot.leaderName,
                regionName = slot.regionName,
                earned = slot.earned,
                earnedAt = slot.earnedAt,
                polishLevel = slot.polishLevel.coerceIn(0, 3)
            )
        )
    }

    suspend fun upsertBadgeBatch(slots: List<CampaignBadgeSlot>) = withContext(Dispatchers.IO) {
        if (slots.isEmpty()) return@withContext
        dao.upsertBadgeBatch(
            slots.map { slot ->
                BadgeCaseEntity(
                    badgeId = slot.id,
                    title = slot.title,
                    typeApi = slot.type.apiName,
                    leaderName = slot.leaderName,
                    regionName = slot.regionName,
                    earned = slot.earned,
                    earnedAt = slot.earnedAt,
                    polishLevel = slot.polishLevel.coerceIn(0, 3)
                )
            }
        )
    }

    suspend fun updateBadgePolish(badgeId: String, level: Int) = withContext(Dispatchers.IO) {
        dao.updateBadgePolish(badgeId, level.coerceIn(0, 3))
    }

    suspend fun updateBadgeEarned(badgeId: String, earned: Boolean) = withContext(Dispatchers.IO) {
        dao.updateBadgeEarned(badgeId, earned, if (earned) System.currentTimeMillis() else 0L)
    }

    // Expedition / Hex-Crawl Campaign Log
    val expeditionLog: Flow<List<ExpeditionLogEntry>> = dao.observeExpeditionLog().map { list ->
        list.map { e ->
            ExpeditionLogEntry(
                id = e.id,
                worldId = e.worldId,
                regionName = e.regionName,
                dayNumber = e.dayNumber,
                seasonName = e.seasonName,
                category = runCatching { ExpeditionLogCategory.valueOf(e.categoryName) }
                    .getOrDefault(ExpeditionLogCategory.NOTE),
                title = e.title,
                body = e.body,
                tileX = e.tileX,
                tileY = e.tileY,
                createdAt = e.createdAt
            )
        }
    }

    suspend fun addExpeditionLog(entry: ExpeditionLogEntry): Long = withContext(Dispatchers.IO) {
        dao.insertExpeditionLog(
            ExpeditionLogEntity(
                id = entry.id,
                worldId = entry.worldId,
                regionName = entry.regionName,
                dayNumber = entry.dayNumber.coerceAtLeast(1),
                seasonName = entry.seasonName.ifBlank { "Spring" },
                categoryName = entry.category.name,
                title = entry.title.trim(),
                body = entry.body.trim(),
                tileX = entry.tileX,
                tileY = entry.tileY,
                createdAt = entry.createdAt
            )
        )
    }

    suspend fun deleteExpeditionLog(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteExpeditionLog(id)
    }
}


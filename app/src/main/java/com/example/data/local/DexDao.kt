package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DexDao {
    // Index queries
    @Query("SELECT * FROM pokemon_index ORDER BY id ASC")
    fun observePokemonIndex(): Flow<List<PokemonIndexEntity>>

    @Query("SELECT COUNT(*) FROM pokemon_index")
    suspend fun getIndexCount(): Int

    @Query("SELECT COUNT(*) FROM pokemon_detail_cache")
    fun observeCachedDetailCount(): Flow<Int>

    @Query("SELECT id FROM pokemon_detail_cache WHERE id BETWEEN 1 AND 1025")
    suspend fun getCachedDetailIds(): List<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIndexBatch(items: List<PokemonIndexEntity>)

    @Query(
        """
        UPDATE pokemon_index 
        SET typesCsv = :typesCsv, isCached = 1, 
            bst = :bst, baseHp = :hp, baseAtk = :atk, baseDef = :def, 
            baseSpa = :spa, baseSpd = :spd, baseSpe = :spe 
        WHERE id = :id
        """
    )
    suspend fun markIndexCached(
        id: Int,
        typesCsv: String,
        bst: Int,
        hp: Int,
        atk: Int,
        def: Int,
        spa: Int,
        spd: Int,
        spe: Int
    )

    // Detail cache queries
    @Query("SELECT * FROM pokemon_detail_cache WHERE id = :id LIMIT 1")
    suspend fun getCachedDetail(id: Int): PokemonDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDetail(detail: PokemonDetailEntity)

    // User metadata (Favorites, Notes, Recent History)
    @Query("SELECT * FROM pokemon_user_meta")
    fun observeAllUserMeta(): Flow<List<PokemonUserMetaEntity>>

    @Query("SELECT * FROM pokemon_user_meta WHERE pokemonId = :pokemonId LIMIT 1")
    suspend fun getUserMeta(pokemonId: Int): PokemonUserMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserMeta(meta: PokemonUserMetaEntity)

    // Evolution chain cache
    @Query("SELECT * FROM evolution_chain_cache WHERE chainId = :chainId LIMIT 1")
    suspend fun getCachedEvolutionChain(chainId: Int): EvolutionChainEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvolutionChain(entity: EvolutionChainEntity)

    // Move cache & index
    @Query("SELECT * FROM move_cache WHERE apiName = :apiName LIMIT 1")
    suspend fun getCachedMove(apiName: String): MoveCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMove(move: MoveCacheEntity)

    @Query("SELECT * FROM move_cache ORDER BY displayName ASC")
    fun observeAllCachedMoves(): Flow<List<MoveCacheEntity>>

    @Query("SELECT * FROM move_cache ORDER BY displayName ASC")
    suspend fun getAllCachedMoves(): List<MoveCacheEntity>

    @Query("SELECT * FROM move_index ORDER BY displayName ASC")
    fun observeMoveIndex(): Flow<List<MoveIndexEntity>>

    @Query("SELECT COUNT(*) FROM move_index")
    suspend fun getMoveIndexCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMoveIndexBatch(items: List<MoveIndexEntity>)

    // Ability index & cache
    @Query("SELECT * FROM ability_index ORDER BY displayName ASC")
    fun observeAbilityIndex(): Flow<List<AbilityIndexEntity>>

    @Query("SELECT COUNT(*) FROM ability_index")
    suspend fun getAbilityIndexCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAbilityIndexBatch(items: List<AbilityIndexEntity>)

    @Query("SELECT * FROM ability_cache WHERE apiName = :apiName LIMIT 1")
    suspend fun getCachedAbility(apiName: String): AbilityCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAbility(ability: AbilityCacheEntity)

    // Team queries
    @Query("SELECT * FROM teams ORDER BY updatedAt DESC")
    fun observeTeams(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM team_members ORDER BY teamId ASC, slotOrder ASC, id ASC")
    fun observeAllTeamMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT COUNT(*) FROM team_members WHERE teamId = :teamId")
    suspend fun getMemberCount(teamId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: TeamEntity): Long

    @Update
    suspend fun updateTeam(team: TeamEntity)

    @Query("UPDATE teams SET updatedAt = :timestamp WHERE id = :teamId")
    suspend fun touchTeam(teamId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE teams SET folder = :folder, tagsCsv = :tagsCsv, isFavorite = :isFavorite, updatedAt = :timestamp WHERE id = :teamId")
    suspend fun updateTeamMeta(
        teamId: Long,
        folder: String,
        tagsCsv: String,
        isFavorite: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE teams SET wins = wins + :winDelta, losses = losses + :lossDelta, updatedAt = :timestamp WHERE id = :teamId")
    suspend fun updateTeamRecord(
        teamId: Long,
        winDelta: Int,
        lossDelta: Int,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM teams WHERE id = :teamId")
    suspend fun deleteTeam(teamId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeamMember(member: TeamMemberEntity): Long

    @Update
    suspend fun updateTeamMember(member: TeamMemberEntity)

    @Query("UPDATE team_members SET currentHp = :hp WHERE id = :memberId")
    suspend fun updateMemberHp(memberId: Long, hp: Int)

    @Query("DELETE FROM team_members WHERE id = :memberId")
    suspend fun deleteTeamMember(memberId: Long)

    @Transaction
    suspend fun saveCachedPokemon(detail: PokemonDetailEntity) {
        upsertDetail(detail)
        val bst = detail.baseHp + detail.baseAtk + detail.baseDef + detail.baseSpa + detail.baseSpd + detail.baseSpe
        if (detail.id in 1..1025) {
            markIndexCached(
                id = detail.id,
                typesCsv = detail.typesCsv,
                bst = bst,
                hp = detail.baseHp,
                atk = detail.baseAtk,
                def = detail.baseDef,
                spa = detail.baseSpa,
                spd = detail.baseSpd,
                spe = detail.baseSpe
            )
        }
    }

    @Transaction
    suspend fun saveCachedPokemonBatch(details: List<PokemonDetailEntity>) {
        if (details.isEmpty()) return
        details.forEach { saveCachedPokemon(it) }
    }

    // Battle Replays
    @Query("SELECT * FROM battle_replays ORDER BY createdAt DESC LIMIT 40")
    fun observeBattleReplays(): Flow<List<BattleReplayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplay(replay: BattleReplayEntity): Long

    @Query("DELETE FROM battle_replays WHERE id = :replayId")
    suspend fun deleteReplay(replayId: Long)

    // Legacy battle logs
    @Query("SELECT * FROM battle_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeBattleLogs(): Flow<List<BattleLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBattleLog(log: BattleLogEntity)

    @Query("DELETE FROM battle_logs")
    suspend fun clearBattleLogs()

    // TTRPG World Atlas
    @Query("SELECT * FROM ttrpg_worlds ORDER BY updatedAt DESC")
    fun observeTtrpgWorlds(): Flow<List<TtrpgWorldEntity>>

    @Query("SELECT * FROM ttrpg_regions ORDER BY worldId ASC, orderIndex ASC")
    fun observeAllTtrpgRegions(): Flow<List<TtrpgRegionEntity>>

    @Query("SELECT * FROM ttrpg_pins ORDER BY regionId ASC, id ASC")
    fun observeAllTtrpgPins(): Flow<List<TtrpgPinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgWorld(world: TtrpgWorldEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgRegions(regions: List<TtrpgRegionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgPins(pins: List<TtrpgPinEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgPin(pin: TtrpgPinEntity)

    @Query("DELETE FROM ttrpg_pins WHERE id = :pinId")
    suspend fun deleteTtrpgPin(pinId: String)

    @Query("DELETE FROM ttrpg_worlds WHERE id = :worldId")
    suspend fun deleteTtrpgWorld(worldId: String)

    @Query("UPDATE ttrpg_worlds SET gmNotes = :notes, updatedAt = :timestamp WHERE id = :worldId")
    suspend fun updateTtrpgWorldNotes(worldId: String, notes: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE ttrpg_worlds SET updatedAt = :timestamp WHERE id = :worldId")
    suspend fun touchTtrpgWorld(worldId: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE ttrpg_regions SET fogEncoded = :fogEncoded, partyX = :partyX, partyY = :partyY WHERE id = :regionId")
    suspend fun updateRegionExploration(regionId: String, fogEncoded: String, partyX: Int, partyY: Int)

    @Transaction
    suspend fun saveWorldGraph(
        world: TtrpgWorldEntity,
        regions: List<TtrpgRegionEntity>,
        pins: List<TtrpgPinEntity>
    ) {
        upsertTtrpgWorld(world)
        upsertTtrpgRegions(regions)
        upsertTtrpgPins(pins)
    }

    // Campaign PC Box
    @Query("SELECT * FROM pc_box_entries ORDER BY boxName ASC, caughtAt DESC")
    fun observePcBox(): Flow<List<PcBoxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPcBoxEntry(entry: PcBoxEntity): Long

    @Query("DELETE FROM pc_box_entries WHERE id = :id")
    suspend fun deletePcBoxEntry(id: Long)

    // Living Dex batch upsert
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserMetaBatch(items: List<PokemonUserMetaEntity>)

    // Trainer Profile & Badge Case
    @Query("SELECT * FROM trainer_profile WHERE id = 1 LIMIT 1")
    fun observeTrainerProfile(): Flow<TrainerProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainerProfile(profile: TrainerProfileEntity)

    @Query("SELECT * FROM badge_case_entries ORDER BY badgeId ASC")
    fun observeBadgeCase(): Flow<List<BadgeCaseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBadgeEntry(entry: BadgeCaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBadgeBatch(entries: List<BadgeCaseEntity>)

    @Query("UPDATE badge_case_entries SET polishLevel = :polishLevel WHERE badgeId = :badgeId")
    suspend fun updateBadgePolish(badgeId: String, polishLevel: Int)

    @Query("UPDATE badge_case_entries SET earned = :earned, earnedAt = :earnedAt WHERE badgeId = :badgeId")
    suspend fun updateBadgeEarned(badgeId: String, earned: Boolean, earnedAt: Long)

    // Expedition / Hex-Crawl Campaign Log
    @Query("SELECT * FROM expedition_log ORDER BY createdAt DESC LIMIT 200")
    fun observeExpeditionLog(): Flow<List<ExpeditionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpeditionLog(entry: ExpeditionLogEntity): Long

    @Query("DELETE FROM expedition_log WHERE id = :id")
    suspend fun deleteExpeditionLog(id: Long)

    // FTS4 unified offline prefix search (Pokémon, moves, abilities, towns, notes)
    @Insert
    suspend fun insertFtsBatch(entries: List<SearchIndexFtsEntity>)

    @Query("DELETE FROM dex_search_fts")
    suspend fun clearFts()

    @Query("SELECT docKey, category, title, subtitle FROM dex_search_fts WHERE dex_search_fts MATCH :ftsQuery LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int = 40): List<SearchIndexFtsEntity>

    @Query("SELECT COUNT(*) FROM dex_search_fts")
    suspend fun countFtsRows(): Int

    @Query("SELECT * FROM pokemon_index ORDER BY id ASC")
    suspend fun getPokemonIndexSnapshot(): List<PokemonIndexEntity>

    @Query("SELECT * FROM move_index ORDER BY displayName ASC")
    suspend fun getMoveIndexSnapshot(): List<MoveIndexEntity>

    @Query("SELECT * FROM ability_index ORDER BY displayName ASC")
    suspend fun getAbilityIndexSnapshot(): List<AbilityIndexEntity>

    @Query("SELECT * FROM ttrpg_regions ORDER BY orderIndex ASC")
    suspend fun getAllTtrpgRegionsSnapshot(): List<TtrpgRegionEntity>

    @Query("SELECT * FROM ttrpg_pins ORDER BY title ASC")
    suspend fun getAllTtrpgPinsSnapshot(): List<TtrpgPinEntity>
}


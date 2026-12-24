package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pokemon_index",
    indices = [
        Index("displayName"),
        Index("apiName"),
        Index("bst"),
        Index("baseSpe"),
        Index("isCached"),
        Index(value = ["isCached", "bst"])
    ]
)
data class PokemonIndexEntity(
    @PrimaryKey val id: Int,
    val apiName: String,
    val displayName: String,
    val typesCsv: String = "",
    val isCached: Boolean = false,
    val bst: Int = 0,
    val baseHp: Int = 0,
    val baseAtk: Int = 0,
    val baseDef: Int = 0,
    val baseSpa: Int = 0,
    val baseSpd: Int = 0,
    val baseSpe: Int = 0
)

@Entity(
    tableName = "pokemon_detail_cache",
    indices = [Index("evolutionChainId")]
)
data class PokemonDetailEntity(
    @PrimaryKey val id: Int,
    val apiName: String,
    val displayName: String,
    val typesCsv: String,
    val baseHp: Int,
    val baseAtk: Int,
    val baseDef: Int,
    val baseSpa: Int,
    val baseSpd: Int,
    val baseSpe: Int,
    val heightDecimeters: Int,
    val weightHectograms: Int,
    val baseExperience: Int,
    val abilitiesSerialized: String,
    val movesSerialized: String,
    val genus: String,
    val flavorText: String,
    val evolutionChainId: Int? = null,
    val speciesId: Int = id,
    val learnsetVersion: String = "",
    val varietiesSerialized: String = "",
    val cachedAt: Long
)

@Entity(
    tableName = "pokemon_user_meta",
    indices = [Index("isFavorite"), Index("lastViewedAt"), Index("dexStatus")]
)
data class PokemonUserMetaEntity(
    @PrimaryKey val pokemonId: Int,
    val isFavorite: Boolean = false,
    val personalNote: String = "",
    val lastViewedAt: Long = 0L,
    val dexStatus: String = "UNSEEN",
    val caughtAt: Long = 0L
)

@Entity(tableName = "evolution_chain_cache")
data class EvolutionChainEntity(
    @PrimaryKey val chainId: Int,
    val serializedTree: String,
    val cachedAt: Long
)

@Entity(
    tableName = "move_cache",
    indices = [Index(value = ["typeApiName", "categoryApiName"])]
)
data class MoveCacheEntity(
    @PrimaryKey val apiName: String,
    val displayName: String,
    val typeApiName: String,
    val categoryApiName: String,
    val power: Int?,
    val accuracy: Int?,
    val pp: Int?,
    val priority: Int,
    val effectText: String,
    val targetApiName: String = "selected-pokemon",
    val cachedAt: Long,
    val ailmentApiName: String = "",
    val ailmentChancePct: Int = 0,
    val inflictsConfusion: Boolean = false,
    val flinchChancePct: Int = 0,
    val statChancePct: Int = 0,
    val statChangesSerialized: String = "",
    val minHits: Int = 1,
    val maxHits: Int = 1,
    val drainPct: Int = 0,
    val healingPct: Int = 0,
    val critRate: Int = 0,
    val categoryMeta: String = ""
)

@Entity(
    tableName = "move_index",
    indices = [Index("displayName")]
)
data class MoveIndexEntity(
    @PrimaryKey val apiName: String,
    val displayName: String
)

@Entity(
    tableName = "ability_index",
    indices = [Index("displayName")]
)
data class AbilityIndexEntity(
    @PrimaryKey val apiName: String,
    val displayName: String
)

@Entity(tableName = "ability_cache")
data class AbilityCacheEntity(
    @PrimaryKey val apiName: String,
    val displayName: String,
    val shortEffect: String,
    val fullEffect: String,
    val generation: String,
    val cachedAt: Long
)

@Entity(tableName = "teams")
data class TeamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val folder: String = "",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val wins: Int = 0,
    val losses: Int = 0
)

@Entity(
    tableName = "team_members",
    foreignKeys = [
        ForeignKey(
            entity = TeamEntity::class,
            parentColumns = ["id"],
            childColumns = ["teamId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("teamId"), Index(value = ["teamId", "slotOrder", "id"])]
)
data class TeamMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teamId: Long,
    val pokemonId: Int,
    val apiName: String,
    val speciesName: String,
    val nickname: String,
    val level: Int,
    val natureName: String,
    val ability: String,
    val heldItem: String,
    val teraTypeApi: String = "",
    val typesCsv: String,
    val baseStatsCsv: String,
    val ivsCsv: String,
    val evsCsv: String,
    val movesCsv: String,
    val currentHp: Int,
    val slotOrder: Int,
    val gender: String = "UNKNOWN",
    val isShiny: Boolean = false,
    val formId: Int = 0,
    val statPointsCsv: String = "0,0,0,0,0,0"
)

@Entity(
    tableName = "battle_replays",
    indices = [Index("createdAt")]
)
data class BattleReplayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val format: String, // "SINGLES" or "DOUBLES"
    val sideALabel: String,
    val sideBLabel: String,
    val winnerLabel: String,
    val turnCount: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val eventsSerialized: String,
    val seed: Long = 0L,
    val ruleset: String = "MAINLINE",
    val initialSnapshotJson: String = "",
    val actionsJson: String = ""
)

@Entity(tableName = "battle_logs")
data class BattleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val summary: String,
    val detail: String,
    val effectiveness: Double,
    val wasCrit: Boolean
)

@Entity(
    tableName = "ttrpg_worlds",
    indices = [Index("updatedAt")]
)
data class TtrpgWorldEntity(
    @PrimaryKey val id: String,
    val name: String,
    val seed: Long,
    val sizePresetName: String,
    val allowedGensCsv: String,
    val linksSerialized: String,
    val gmNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val generatorVersion: Int = 2,
    val planetSettingsJson: String = "",
    val regionIdMapBlob: ByteArray? = null
)

@Entity(
    tableName = "ttrpg_regions",
    foreignKeys = [
        ForeignKey(
            entity = TtrpgWorldEntity::class,
            parentColumns = ["id"],
            childColumns = ["worldId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("worldId"), Index(value = ["worldId", "orderIndex"])]
)
data class TtrpgRegionEntity(
    @PrimaryKey val id: String,
    val worldId: String,
    val orderIndex: Int,
    val name: String,
    val seed: Long,
    val width: Int,
    val height: Int,
    val climateName: String,
    val minLevel: Int,
    val maxLevel: Int,
    val atlasX: Float,
    val atlasY: Float,
    val biomesEncoded: String,
    val elevationsEncoded: String,
    val riversEncoded: String,
    val roadsEncoded: String,
    val namingCultureName: String = "NATURE_COMPOUND",
    val silhouetteName: String = "CONTINENT_PENINSULA",
    val routeLabelsSerialized: String = "",
    val fogEncoded: String = "",
    val partyX: Int = -1,
    val partyY: Int = -1,
    val tierName: String = "CONTINENT",
    val areaWeight: Float = 0f,
    val anchorLat: Float = 0f,
    val anchorLon: Float = 0f,
    val colorArgb: Int = 0,
    val fogBitsetBlob: ByteArray? = null,
    val isArchipelago: Boolean = false
)

@Entity(
    tableName = "ttrpg_pins",
    foreignKeys = [
        ForeignKey(
            entity = TtrpgRegionEntity::class,
            parentColumns = ["id"],
            childColumns = ["regionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("regionId"),
        Index("categoryName"),
        Index(value = ["regionId", "categoryName"]),
        Index(value = ["regionId", "discovered"])
    ]
)
data class TtrpgPinEntity(
    @PrimaryKey val id: String,
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val categoryName: String,
    val title: String,
    val specialtyTypeApi: String = "",
    val recommendedLevel: Int = 10,
    val linkedPokemonIdsCsv: String = "",
    val note: String = "",
    val discovered: Boolean = true,
    val dossierJson: String = ""
)

@Entity(
    tableName = "pc_box_entries",
    indices = [Index("boxName"), Index("pokemonId"), Index(value = ["boxName", "caughtAt"])]
)
data class PcBoxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pokemonId: Int,
    val speciesName: String,
    val nickname: String = "",
    val level: Int = 15,
    val isShiny: Boolean = false,
    val ballName: String = "Poke Ball",
    val caughtLocation: String = "",
    val boxName: String = "Box 1",
    val loyalty: Int = 70,
    val notes: String = "",
    val caughtAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trainer_profile")
data class TrainerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Ace Trainer",
    val pokeDollars: Int = 5000,
    val earnedBadgesCsv: String = "",
    val bagSerialized: String = "",
    val trainerIdCode: Int = 40712,
    val title: String = "Ace Trainer",
    val motto: String = "",
    val battleWins: Int = 0,
    val battleLosses: Int = 0,
    val totalKos: Int = 0,
    val migrationsSeen: Int = 0,
    val startedAt: Long = 0L,
    val badgeChimeEnabled: Boolean = true,
    val cardBackDefault: Boolean = false,
    val badgePolishCsv: String = ""
)

@Entity(
    tableName = "badge_case_entries",
    indices = [Index("earned")]
)
data class BadgeCaseEntity(
    @PrimaryKey val badgeId: String,
    val title: String,
    val typeApi: String,
    val leaderName: String = "",
    val regionName: String = "",
    val earned: Boolean = false,
    val earnedAt: Long = 0L,
    val polishLevel: Int = 0
)

@Entity(
    tableName = "expedition_log",
    indices = [Index("createdAt"), Index("worldId")]
)
data class ExpeditionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val worldId: String = "",
    val regionName: String = "",
    val dayNumber: Int = 1,
    val seasonName: String = "Spring",
    val categoryName: String = "NOTE",
    val title: String,
    val body: String = "",
    val tileX: Int = -1,
    val tileY: Int = -1,
    val createdAt: Long = System.currentTimeMillis()
)

@Fts4
@Entity(tableName = "dex_search_fts")
data class SearchIndexFtsEntity(
    val docKey: String,
    val category: String,
    val title: String,
    val subtitle: String
)

@Entity(
    tableName = "gm_encounter_cards",
    indices = [Index("updatedAt"), Index("categoryName")]
)
data class GmEncounterCardEntity(
    @PrimaryKey val id: String,
    val title: String,
    val categoryName: String = "WILD",
    val regionName: String = "",
    val biomeTag: String = "Grass",
    val weatherTag: String = "Clear",
    val targetLevel: Int = 25,
    val crScore: Int = 4,
    val notes: String = "",
    val lootText: String = "",
    val teamJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "initiative_entries",
    indices = [Index("sortOrder")]
)
data class InitiativeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val pokemonId: Int = 25,
    val level: Int = 50,
    val baseSpeed: Int = 90,
    val rawSpeed: Int = 110,
    val currentHp: Int = 100,
    val maxHp: Int = 100,
    val statusCode: String = "OK",
    val hasChoiceScarf: Boolean = false,
    val hasTailwind: Boolean = false,
    val speedStage: Int = 0,
    val sortOrder: Int = 0,
    val isActiveTurn: Boolean = false
)

@Entity(
    tableName = "nuzlocke_runs",
    indices = [Index("updatedAt"), Index("status")]
)
data class NuzlockeRunEntity(
    @PrimaryKey val id: String,
    val name: String,
    val regionId: String = "",
    val regionName: String = "Kanto",
    val duplicateClause: Boolean = true,
    val setMode: Boolean = true,
    val hardcoreLevelCap: Boolean = true,
    val levelCap: Int = 14,
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, FAILED
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "nuzlocke_encounters",
    foreignKeys = [
        ForeignKey(
            entity = NuzlockeRunEntity::class,
            parentColumns = ["id"],
            childColumns = ["runId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("runId"), Index("routeKey"), Index("status")]
)
data class NuzlockeEncounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val runId: String,
    val routeKey: String,
    val routeLabel: String,
    val pokemonId: Int = 0,
    val speciesName: String = "",
    val nickname: String = "",
    val status: String = "CAUGHT", // CAUGHT, MISSED, BOXED, DEAD
    val caughtLevel: Int = 5,
    val notes: String = "",
    val causeOfDefeat: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shiny_hunts",
    indices = [Index("status"), Index("startedAt")]
)
data class ShinyHuntEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pokemonId: Int,
    val speciesName: String,
    val method: String = "SHINY_CHARM", // BASE, SHINY_CHARM, MASUDA, OUTBREAK, CHAIN
    val currentCount: Int = 0,
    val charmActive: Boolean = false,
    val status: String = "ACTIVE", // ACTIVE, CAUGHT
    val notes: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val caughtAt: Long = 0L
)

@Entity(
    tableName = "gym_league_nodes",
    indices = [Index("regionKey"), Index("orderIndex")]
)
data class GymLeagueNodeEntity(
    @PrimaryKey val id: String,
    val regionKey: String,
    val orderIndex: Int,
    val tier: String = "GYM", // GYM, ELITE_FOUR, CHAMPION
    val title: String,
    val leaderName: String,
    val specialtyTypeApi: String = "normal",
    val levelCap: Int = 14,
    val teamJson: String = "[]",
    val wins: Int = 0,
    val losses: Int = 0,
    val cleared: Boolean = false,
    val clearedAt: Long = 0L
)

@Entity(
    tableName = "world_chronicle",
    indices = [Index("worldId"), Index("regionId"), Index("worldDay"), Index("createdAt")]
)
data class WorldChronicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val worldId: String,
    val regionId: String = "",
    val worldDay: Int = 1,
    val kind: String = "DISCOVERY",
    val title: String,
    val detail: String = "",
    val tileX: Int = -1,
    val tileY: Int = -1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "faction_states",
    indices = [Index("worldId"), Index("relation")]
)
data class FactionStateEntity(
    @PrimaryKey val id: String,
    val worldId: String,
    val name: String,
    val colorArgb: Long,
    val ethos: String = "",
    val centerLon: Float = 0f,
    val centerLat: Float = 0f,
    val strength: Int = 50,
    val relation: String = "NEUTRAL",
    val capitalName: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dungeon_progress",
    indices = [Index("regionId"), Index("pinId")]
)
data class DungeonProgressEntity(
    @PrimaryKey val id: String,
    val regionId: String,
    val pinId: String,
    val floorIndex: Int = 0,
    val playerX: Int = 0,
    val playerY: Int = 0,
    val keysHeld: Int = 0,
    val unlockedDoorsCsv: String = "",
    val openedChestsCsv: String = "",
    val activatedSwitchesCsv: String = "",
    val boulderOffsetsJson: String = "",
    val revealedFogHex: String = "",
    val bossDefeated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "region_painter_overrides",
    indices = [Index("updatedAt")]
)
data class RegionPainterOverrideEntity(
    @PrimaryKey val regionId: String,
    val elevDeltaRle: String = "",
    val biomeOverrideRle: String = "",
    val roadMaskRle: String = "",
    val riverMaskRle: String = "",
    val fogOverrideHex: String = "",
    val secretPinsJson: String = "",
    val revision: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)


package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PokemonIndexEntity::class,
        PokemonDetailEntity::class,
        PokemonUserMetaEntity::class,
        EvolutionChainEntity::class,
        MoveCacheEntity::class,
        MoveIndexEntity::class,
        AbilityIndexEntity::class,
        AbilityCacheEntity::class,
        TeamEntity::class,
        TeamMemberEntity::class,
        BattleReplayEntity::class,
        BattleLogEntity::class,
        TtrpgWorldEntity::class,
        TtrpgRegionEntity::class,
        TtrpgPinEntity::class,
        PcBoxEntity::class,
        TrainerProfileEntity::class,
        ExpeditionLogEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class DexDatabase : RoomDatabase() {
    abstract fun dexDao(): DexDao

    companion object {
        @Volatile
        private var INSTANCE: DexDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Move metadata enrichment
                db.execSQL("ALTER TABLE move_cache ADD COLUMN ailmentApiName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN ailmentChancePct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN inflictsConfusion INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN flinchChancePct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN statChancePct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN statChangesSerialized TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN minHits INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN maxHits INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN drainPct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN healingPct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN critRate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN categoryMeta TEXT NOT NULL DEFAULT ''")

                // Team folders, tags, favorites & win/loss record
                db.execSQL("ALTER TABLE teams ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teams ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teams ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE teams ADD COLUMN wins INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE teams ADD COLUMN losses INTEGER NOT NULL DEFAULT 0")

                // Team member gender, shiny, form & Champions stat points
                db.execSQL("ALTER TABLE team_members ADD COLUMN gender TEXT NOT NULL DEFAULT 'UNKNOWN'")
                db.execSQL("ALTER TABLE team_members ADD COLUMN isShiny INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE team_members ADD COLUMN formId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE team_members ADD COLUMN statPointsCsv TEXT NOT NULL DEFAULT '0,0,0,0,0,0'")

                // Replay seed & snapshot fields
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN seed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN ruleset TEXT NOT NULL DEFAULT 'MAINLINE'")
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN initialSnapshotJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN actionsJson TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `seed` INTEGER NOT NULL,
                        `sizePresetName` TEXT NOT NULL,
                        `allowedGensCsv` TEXT NOT NULL,
                        `linksSerialized` TEXT NOT NULL,
                        `gmNotes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ttrpg_regions` (
                        `id` TEXT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `seed` INTEGER NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `climateName` TEXT NOT NULL,
                        `minLevel` INTEGER NOT NULL,
                        `maxLevel` INTEGER NOT NULL,
                        `atlasX` REAL NOT NULL,
                        `atlasY` REAL NOT NULL,
                        `biomesEncoded` TEXT NOT NULL,
                        `elevationsEncoded` TEXT NOT NULL,
                        `riversEncoded` TEXT NOT NULL,
                        `roadsEncoded` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ttrpg_pins` (
                        `id` TEXT NOT NULL,
                        `regionId` TEXT NOT NULL,
                        `tileX` INTEGER NOT NULL,
                        `tileY` INTEGER NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `specialtyTypeApi` TEXT NOT NULL,
                        `recommendedLevel` INTEGER NOT NULL,
                        `linkedPokemonIdsCsv` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `discovered` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `namingCultureName` TEXT NOT NULL DEFAULT 'NATURE_COMPOUND'")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `silhouetteName` TEXT NOT NULL DEFAULT 'CONTINENT_PENINSULA'")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `routeLabelsSerialized` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `fogEncoded` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `partyX` INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `partyY` INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE `ttrpg_pins` ADD COLUMN `dossierJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pc_box_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `pokemonId` INTEGER NOT NULL,
                        `speciesName` TEXT NOT NULL,
                        `nickname` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `isShiny` INTEGER NOT NULL,
                        `ballName` TEXT NOT NULL,
                        `caughtLocation` TEXT NOT NULL,
                        `boxName` TEXT NOT NULL,
                        `loyalty` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `caughtAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trainer_profile` (
                        `id` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `pokeDollars` INTEGER NOT NULL,
                        `earnedBadgesCsv` TEXT NOT NULL,
                        `bagSerialized` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expedition_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `regionName` TEXT NOT NULL,
                        `dayNumber` INTEGER NOT NULL,
                        `seasonName` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `tileX` INTEGER NOT NULL,
                        `tileY` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
            }
        }

        fun getInstance(context: Context): DexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DexDatabase::class.java,
                    "dextactics.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}


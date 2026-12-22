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
        BattleLogEntity::class
    ],
    version = 4,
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

        fun getInstance(context: Context): DexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DexDatabase::class.java,
                    "dextactics.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

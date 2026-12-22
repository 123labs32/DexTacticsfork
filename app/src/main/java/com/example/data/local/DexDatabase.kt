package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 3,
    exportSchema = false
)
abstract class DexDatabase : RoomDatabase() {
    abstract fun dexDao(): DexDao

    companion object {
        @Volatile
        private var INSTANCE: DexDatabase? = null

        fun getInstance(context: Context): DexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DexDatabase::class.java,
                    "dextactics.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

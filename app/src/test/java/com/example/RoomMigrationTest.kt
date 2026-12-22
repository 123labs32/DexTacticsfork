package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DexDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationTest {

    @Test
    fun migration3To4_preservesExistingTeamsNotesAndReplays(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_3_4.db"
        context.deleteDatabase(dbName)

        // Create a real v3 schema database with saved user data
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")

                        // Seed user records that MUST survive migration
                        db.execSQL("INSERT INTO teams (id, name, notes, updatedAt) VALUES (1, 'Legacy Champions', 'Saved before upgrade', 1000)")
                        db.execSQL("INSERT INTO team_members (id, teamId, pokemonId, apiName, speciesName, nickname, level, natureName, ability, heldItem, teraTypeApi, typesCsv, baseStatsCsv, ivsCsv, evsCsv, movesCsv, currentHp, slotOrder) VALUES (1, 1, 445, 'garchomp', 'Garchomp', 'Chomp', 50, 'JOLLY', 'Rough Skin', 'focus_sash', 'ground', 'dragon,ground', '108,130,95,80,85,102', '31,31,31,31,31,31', '4,252,0,0,0,252', 'swords-dance,earthquake', 183, 0)")
                        db.execSQL("INSERT INTO pokemon_user_meta (pokemonId, isFavorite, personalNote, lastViewedAt) VALUES (445, 1, 'My ace dragon', 2000)")
                        db.execSQL("INSERT INTO battle_replays (id, title, format, sideALabel, sideBLabel, winnerLabel, turnCount, createdAt, eventsSerialized) VALUES (1, 'Old Clash', 'SINGLES', 'Blue', 'Red', 'Blue', 4, 3000, '1|1|NEUTRAL|Battle started!')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        // Re-open with Room v5 + explicit MIGRATION_3_4 & MIGRATION_4_5
        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_3_4, DexDatabase.MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        val note = dao.getUserMeta(445)
        assertTrue("Personal note must survive v3->v5 migration", note?.isFavorite == true && note.personalNote == "My ace dragon")

        val cursor = db.openHelper.readableDatabase.query("SELECT name, notes, folder, wins FROM teams WHERE id = 1")
        assertTrue(cursor.moveToFirst())
        assertEquals("Legacy Champions", cursor.getString(0))
        assertEquals("Saved before upgrade", cursor.getString(1))
        assertEquals("", cursor.getString(2))
        assertEquals(0, cursor.getInt(3))
        cursor.close()

        val replayCursor = db.openHelper.readableDatabase.query("SELECT title, ruleset, seed FROM battle_replays WHERE id = 1")
        assertTrue(replayCursor.moveToFirst())
        assertEquals("Old Clash", replayCursor.getString(0))
        assertEquals("MAINLINE", replayCursor.getString(1))
        assertEquals(0L, replayCursor.getLong(2))
        replayCursor.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration4To5_preservesExistingDataAndCreatesAtlasTables(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_4_5.db"
        context.deleteDatabase(dbName)

        // Create a v4 schema database containing user teams, notes, and replays
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")

                        db.execSQL("INSERT INTO teams (id, name, notes, updatedAt, folder, tagsCsv, isFavorite, wins, losses) VALUES (7, 'Campaign Party', 'Keep safe', 5000, 'TTRPG', 'adventure', 1, 3, 1)")
                        db.execSQL("INSERT INTO pokemon_user_meta (pokemonId, isFavorite, personalNote, lastViewedAt) VALUES (25, 1, 'Starter partner', 6000)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        assertEquals("Starter partner", dao.getUserMeta(25)?.personalNote)

        val tc = db.openHelper.readableDatabase.query("SELECT name, wins, losses FROM teams WHERE id = 7")
        assertTrue(tc.moveToFirst())
        assertEquals("Campaign Party", tc.getString(0))
        assertEquals(3, tc.getInt(1))
        assertEquals(1, tc.getInt(2))
        tc.close()

        // Verify new TTRPG atlas tables accept writes & reads cleanly
        dao.upsertTtrpgWorld(
            com.example.data.local.TtrpgWorldEntity(
                id = "w1",
                name = "Aetherion",
                seed = 123L,
                sizePresetName = "STANDARD",
                allowedGensCsv = "1,2,3",
                linksSerialized = "",
                gmNotes = "Session 1"
            )
        )
        val wc = db.openHelper.readableDatabase.query("SELECT name, seed FROM ttrpg_worlds WHERE id = 'w1'")
        assertTrue(wc.moveToFirst())
        assertEquals("Aetherion", wc.getString(0))
        assertEquals(123L, wc.getLong(1))
        wc.close()

        db.close()
        context.deleteDatabase(dbName)
    }
}


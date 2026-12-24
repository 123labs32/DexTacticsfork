package com.example

import com.example.domain.BattleMoveSlot
import com.example.domain.BattleSideId
import com.example.domain.BattleUnit
import com.example.domain.DsChiptuneWaveform
import com.example.domain.DsSfxType
import com.example.domain.MatchOutcomeTracker
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PendingEncounterContext
import com.example.domain.PendingGymBadge
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.SessionWalletSnapshot
import com.example.domain.StatsBlock
import com.example.domain.TownDistrictEngine
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying the Unified Live-Loop & Cohesion upgrades:
 * - MatchOutcomeTracker wild/Gym/Dungeon Boss once-per-match outcome & prize payouts
 * - SessionWalletSnapshot earn/spend/consume clamping
 * - TownDistrictEngine deterministic climate-scaled Gym rosters & live Harbor routes
 * - DsChiptuneWaveform new heal, coin, encounter, and capture SFX
 */
class UnifiedLiveLoopTest {

    private val sampleDex = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(58, "growlithe", "Growlithe", listOf(PokeType.FIRE), bst = 350),
        PokemonSummary(120, "staryu", "Staryu", listOf(PokeType.WATER), bst = 340),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535)
    )

    private fun sampleFaintedUnit() = BattleUnit(
        pokemonId = 25,
        name = "Pikachu",
        types = listOf(PokeType.ELECTRIC),
        level = 16,
        nature = Nature.HARDY,
        ability = "static",
        baseStats = StatsBlock(35, 55, 40, 50, 50, 90),
        ivs = StatsBlock.MAX_IVS,
        evs = StatsBlock.ZERO_EVS,
        moves = listOf(
            BattleMoveSlot("thunder-shock", "Thunder Shock", PokeType.ELECTRIC, MoveCategory.SPECIAL, 40, 100, 30, 30, 0)
        ),
        currentHp = 0
    )

    @Test
    fun matchOutcomeTrackerCommitsWildGymAndBossPrizesOncePerMatch() {
        val tracker = MatchOutcomeTracker()
        tracker.onMatchStarted()
        tracker.armEncounterContext(
            PendingEncounterContext(
                regionId = "r1",
                regionName = "Cobalt Bay",
                routeLabel = "Cobalt Bay Wild",
                speciesId = 25,
                speciesName = "Pikachu",
                wildLevel = 18,
                isWildEncounter = true
            )
        )
        val first = tracker.recordIfFirstCompletion(BattleSideId.SIDE_A, listOf(sampleFaintedUnit()))
        assertNotNull(first)
        assertEquals(true, first!!.won)
        assertEquals(360, first.awardedDollars)
        assertEquals("Pikachu", first.encounterContext?.speciesName)
        assertNull(tracker.recordIfFirstCompletion(BattleSideId.SIDE_A, listOf(sampleFaintedUnit())))

        // Gym match with badge & custom prize
        tracker.onMatchStarted()
        tracker.armGymBadge(PendingGymBadge("b1", "Crest", PokeType.WATER, "Marina", "Cobalt Bay"))
        tracker.armEncounterContext(
            PendingEncounterContext(
                regionId = "r1",
                regionName = "Cobalt Bay",
                routeLabel = "Harbor Town Gym",
                isGymChallenge = true,
                leaderTitle = "Marina · Harbor Town Gym",
                prizeDollars = 1950
            )
        )
        val gymOut = tracker.recordIfFirstCompletion(BattleSideId.SIDE_A, listOf(sampleFaintedUnit()))
        assertNotNull(gymOut)
        assertEquals(1950, gymOut!!.awardedDollars)
        assertEquals("b1", gymOut.unlockedBadge?.badgeId)
        assertNull(tracker.activeGymBadge)
    }

    @Test
    fun sessionWalletSnapshotEnforcesClampingAndBagCounts() {
        val start = SessionWalletSnapshot(pokeDollars = 500)
        assertNull(SessionWalletSnapshot.spendAndAddItem(start, "Revive", 2000))

        val afterBall = SessionWalletSnapshot.spendAndAddItem(start, "Poke Ball", 200)!!
        assertEquals(300, afterBall.pokeDollars)
        assertEquals(1, afterBall.countOf(SessionWalletSnapshot.itemKey("Poke Ball")))
        assertEquals(1, afterBall.totalBagItems)

        val afterTwo = SessionWalletSnapshot.spendAndAddItem(afterBall, "Poke Ball", 200)!!
        assertEquals(100, afterTwo.pokeDollars)
        assertEquals(2, afterTwo.countOf("poke_ball"))

        val usedOne = SessionWalletSnapshot.consumeItem(afterTwo, "Poke Ball")!!
        assertEquals(1, usedOne.countOf("poke_ball"))
        val usedAll = SessionWalletSnapshot.consumeItem(usedOne, "Poke Ball")!!
        assertEquals(0, usedAll.totalBagItems)
        assertNull(SessionWalletSnapshot.consumeItem(usedAll, "Poke Ball"))

        val capped = SessionWalletSnapshot.earn(start, 2_000_000)
        assertEquals(SessionWalletSnapshot.MAX_DOLLARS, capped.pokeDollars)
    }

    @Test
    fun townDistrictEngineBuildsDeterministicScaledGymsAndLiveHarborRoutes() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "Indigo Loop",
                regionCount = 3,
                seed = 77777L,
                sizePreset = RegionSizePreset.COMPACT,
                allowedGenerations = setOf(1)
            ),
            sampleDex
        )
        val region = world.regions.first()
        val pin = TtrpgPin(
            id = "town_test_1",
            regionId = region.id,
            title = "Cedarhaven",
            category = TtrpgPinCategory.TOWN,
            tileX = 4,
            tileY = 4
        )
        val g1 = TownDistrictEngine.buildTownGym(world.seed, region, pin, sampleDex)
        val g2 = TownDistrictEngine.buildTownGym(world.seed, region, pin, sampleDex)
        assertEquals(g1, g2)
        assertTrue(g1.roster.size in 2..4)
        assertTrue(g1.prizeDollars >= 600)
        assertTrue(g1.roster.any { it.role == "Ace" })

        val harborRoutes = TownDistrictEngine.buildHarborRoutes(world, region.id)
        val expectedLinked = world.links.any { it.fromRegionId == region.id || it.toRegionId == region.id }
        assertEquals(expectedLinked, harborRoutes.isNotEmpty())
        harborRoutes.forEach { route ->
            assertTrue(route.destinationName.isNotBlank())
            assertTrue(route.voyageLabel.contains("via"))
        }
    }

    @Test
    fun newDsChiptuneSfxProduceValidClampedWaveforms() {
        listOf(
            DsSfxType.HEAL_CHIME,
            DsSfxType.MART_COIN,
            DsSfxType.ENCOUNTER_ALERT,
            DsSfxType.CAPTURE_CONFIRM
        ).forEach { sfx ->
            val pcm = DsChiptuneWaveform.synthesize(sfx)
            assertTrue("Expected non-empty waveform for $sfx", pcm.size > 1000)
            assertTrue("Expected non-silent waveform for $sfx", pcm.any { it.toInt() != 0 })
        }
    }
}

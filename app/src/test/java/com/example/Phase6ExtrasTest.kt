package com.example

import com.example.domain.BackupCodec
import com.example.domain.BattleAction
import com.example.domain.BattleEngine
import com.example.domain.BattleEventTone
import com.example.domain.BattleNarrativeEvent
import com.example.domain.BattlePuzzles
import com.example.domain.BattleReplayModel
import com.example.domain.BattleSideId
import com.example.domain.BattleSlotId
import com.example.domain.DraftPoolBuilder
import com.example.domain.LocalStatsCalculator
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonGender
import com.example.domain.PokemonSummary
import com.example.domain.ReplayCodec
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Phase6ExtrasTest {

    private fun sampleTeam() = TeamWithMembers(
        id = 1L,
        name = "Sun Core",
        notes = "VGC test",
        updatedAt = 555L,
        folder = "Competitive",
        tags = listOf("sun", "doubles"),
        isFavorite = true,
        wins = 7,
        losses = 3,
        members = listOf(
            TeamMemberModel(
                id = 10L,
                teamId = 1L,
                pokemonId = 445,
                apiName = "garchomp",
                speciesName = "Garchomp",
                nickname = "",
                level = 50,
                nature = Nature.JOLLY,
                ability = "Rough Skin",
                heldItem = "LIFE_ORB",
                teraType = PokeType.GROUND,
                types = listOf(PokeType.DRAGON, PokeType.GROUND),
                baseStats = StatsBlock(108, 130, 95, 80, 85, 102),
                ivs = StatsBlock.MAX_IVS,
                evs = StatsBlock(0, 252, 0, 0, 4, 252),
                moveApiNames = listOf("earthquake", "dragon-claw", "protect", "swords-dance"),
                currentHp = 183,
                slotOrder = 0,
                gender = PokemonGender.MALE,
                isShiny = true
            )
        )
    )

    private fun sampleReplay() = BattleReplayModel(
        id = 5L,
        title = "Blue vs Red",
        format = "SINGLES",
        sideALabel = "Blue",
        sideBLabel = "Red",
        winnerLabel = "Blue",
        turnCount = 4,
        createdAt = 123456L,
        events = listOf(
            BattleNarrativeEvent(1L, 1, "Weavile used Ice Shard!", BattleEventTone.SUPER),
            BattleNarrativeEvent(2L, 1, "Garchomp fainted!", BattleEventTone.KO)
        )
    )

    @Test
    fun battlePuzzlesExistAndFirstStrikeIsSolvableInOneTurn() {
        val puzzles = BattlePuzzles.all()
        assertTrue(puzzles.size >= 4)
        val first = puzzles.first()
        val res = BattleEngine.resolveTurn(
            first.initialState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertEquals(BattleSideId.SIDE_A, res.winner)
    }

    @Test
    fun draftPoolBuilderIsDeterministicAndUnique() {
        val index = (1..40).map { id ->
            PokemonSummary(
                id = id,
                apiName = "mon-$id",
                displayName = "Mon$id",
                types = emptyList()
            )
        }
        val poolA = DraftPoolBuilder.buildDraftPool(index, poolSize = 12, seed = 777L)
        val poolB = DraftPoolBuilder.buildDraftPool(index, poolSize = 12, seed = 777L)
        assertEquals(12, poolA.size)
        assertEquals(12, poolA.map { it.id }.toSet().size)
        assertEquals(poolA.map { it.id }, poolB.map { it.id })
    }

    @Test
    fun localStatsCalculatorComputesUsageAndWinRates() {
        val summary = LocalStatsCalculator.compute(listOf(sampleTeam()), listOf(sampleReplay()))
        assertEquals(1, summary.totalTeams)
        assertEquals(1, summary.totalReplays)
        assertEquals(7, summary.totalWinsRecorded)
        assertEquals(3, summary.totalLossesRecorded)
        assertEquals(4.0, summary.avgTurnsPerReplay, 0.01)
        assertEquals("Garchomp", summary.topPokemon.first().label)
        assertEquals(70, summary.teamWinRates.first().count)
        assertTrue(summary.topMoves.any { it.label.equals("Earthquake", ignoreCase = true) })
    }

    @Test
    fun replayCodecAndBackupCodecRoundTripCleanly() {
        val rep = sampleReplay()
        val repJson = ReplayCodec.exportReplay(rep)
        val importedRep = ReplayCodec.importReplay(repJson).getOrThrow()
        assertEquals(rep.title, importedRep.title)
        assertEquals(rep.winnerLabel, importedRep.winnerLabel)
        assertEquals(rep.events.size, importedRep.events.size)
        assertEquals(BattleEventTone.KO, importedRep.events[1].tone)

        val team = sampleTeam()
        val backupJson = BackupCodec.exportBackup(listOf(team), listOf(rep), exportedAt = 999L)
        val restored = BackupCodec.importBackup(backupJson).getOrThrow()
        assertEquals(999L, restored.exportedAt)
        assertEquals(1, restored.teams.size)
        assertEquals(1, restored.replays.size)
        val rTeam = restored.teams.first()
        assertEquals("Sun Core", rTeam.name)
        assertEquals("Competitive", rTeam.folder)
        assertEquals(listOf("sun", "doubles"), rTeam.tags)
        assertTrue(rTeam.isFavorite)
        assertEquals(7, rTeam.wins)
        assertEquals(3, rTeam.losses)
        val rMem = rTeam.members.first()
        assertNotNull(rMem)
        assertEquals(Nature.JOLLY, rMem.nature)
        assertEquals(252, rMem.evs.spe)
        assertEquals(true, rMem.isShiny)
    }
}

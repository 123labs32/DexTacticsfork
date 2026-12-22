package com.example

import com.example.domain.BattleAction
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleRngState
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.StatsBlock
import com.example.domain.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2SkipTest {

    private fun tackle() = BattleMoveSlot("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 35)

    private fun unit(name: String, types: List<PokeType> = listOf(PokeType.NORMAL), status: MajorStatus = MajorStatus.NONE): BattleUnit {
        val base = StatsBlock(90, 90, 90, 90, 90, 90)
        val hp = MainlineMechanics.calculateStats(base, StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, 50, Nature.HARDY, 1).hp
        return BattleUnit(1, name, types, 50, Nature.HARDY, "Overgrow", base, StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(tackle()), hp, status = status)
    }

    @Test
    fun skip_usesNoPpAndOtherUnitActsNormally() {
        val a = unit("A")
        val b = unit("B")
        val state = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(a)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(b)),
            isBattleActive = true,
            rng = BattleRngState(seed = 55L)
        )
        val after = BattleEngine.resolveTurn(state, mapOf(BattleSlotId.A1 to BattleAction.Pass, BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(35, after.sideA.activeUnit!!.moves[0].currentPp)
        assertEquals(34, after.sideB.activeUnit!!.moves[0].currentPp)
        assertTrue(after.sideA.activeUnit!!.currentHp < a.maxHp)
        assertEquals(b.maxHp, after.sideB.activeUnit!!.currentHp)
        assertTrue(after.events.any { "skipped its turn (no pp used)" in it.text.lowercase() })
        assertEquals(2, after.field.turnNumber)
    }

    @Test
    fun allActiveSkip_advancesWeatherStatusTimersAndUsesNoPp_singlesAndDoubles() {
        val a1 = unit("Burned", status = MajorStatus.BURN)
        val b1 = unit("Normal")
        val singles = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(a1), reflectTurns = 5, tailwindTurns = 4),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(b1), lightScreenTurns = 5),
            field = BattleFieldState(weather = Weather.SAND, trickRoomTurns = 5, turnNumber = 1),
            isBattleActive = true
        )
        val afterSingles = BattleEngine.resolveTurn(singles, mapOf(BattleSlotId.A1 to BattleAction.Pass, BattleSlotId.B1 to BattleAction.Pass))
        assertEquals(2, afterSingles.field.turnNumber)
        assertEquals(4, afterSingles.field.trickRoomTurns)
        assertEquals(4, afterSingles.sideA.reflectTurns)
        assertEquals(3, afterSingles.sideA.tailwindTurns)
        assertEquals(4, afterSingles.sideB.lightScreenTurns)
        assertTrue(afterSingles.sideA.activeUnit!!.currentHp < a1.maxHp)
        assertTrue(afterSingles.sideB.activeUnit!!.currentHp < b1.maxHp)
        assertEquals(35, afterSingles.sideA.activeUnit!!.moves[0].currentPp)
        assertEquals(35, afterSingles.sideB.activeUnit!!.moves[0].currentPp)

        // Doubles: all 4 skip
        val a2 = unit("A2")
        val b2 = unit("B2")
        val doubles = BattleArenaState(
            format = BattleFormat.DOUBLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(a1, a2), activeIndex = 0, activeIndex2 = 1),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(b1, b2), activeIndex = 0, activeIndex2 = 1),
            field = BattleFieldState(weather = Weather.SAND, turnNumber = 1),
            isBattleActive = true
        )
        val actions = mapOf(
            BattleSlotId.A1 to BattleAction.Pass,
            BattleSlotId.A2 to BattleAction.Pass,
            BattleSlotId.B1 to BattleAction.Pass,
            BattleSlotId.B2 to BattleAction.Pass
        )
        val afterDoubles = BattleEngine.resolveTurn(doubles, actions)
        assertEquals(2, afterDoubles.field.turnNumber)
        assertEquals(4, afterDoubles.events.count { "skipped its turn" in it.text.lowercase() })
        assertTrue(afterDoubles.sideA.unitFor(1)!!.currentHp < a2.maxHp)
    }

    @Test
    fun seededRng_producesIdenticalReplayAfterUndoSnapshot() {
        val state = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(unit("A"))),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(unit("B"))),
            isBattleActive = true,
            rng = BattleRngState(seed = 987654321L)
        )
        val run1 = BattleEngine.resolveTurn(state, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        // Rewinding to immutable snapshot `state` yields exact identical HP, PP, RNG
        val run2 = BattleEngine.resolveTurn(state, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        assertEquals(run1.sideB.activeUnit!!.currentHp, run2.sideB.activeUnit!!.currentHp)
        assertEquals(run1.rng, run2.rng)
    }
}

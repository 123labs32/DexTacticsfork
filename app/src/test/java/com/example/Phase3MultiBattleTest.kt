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
import com.example.domain.BattleTrainerState
import com.example.domain.BattleUnit
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.StatsBlock
import com.example.domain.healthyBenchForPosition
import com.example.domain.withSoloBoostIfApplicable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3MultiBattleTest {

    private fun testMove(
        apiName: String,
        displayName: String,
        type: PokeType = PokeType.NORMAL,
        category: MoveCategory = MoveCategory.PHYSICAL,
        power: Int? = 80,
        acc: Int? = 100
    ) = BattleMoveSlot(
        apiName = apiName,
        displayName = displayName,
        type = type,
        category = category,
        power = power,
        accuracy = acc,
        maxPp = 15,
        currentPp = 15
    )

    private fun unit(
        id: Int,
        name: String,
        hpBase: Int = 80,
        atkBase: Int = 100,
        speBase: Int = 90,
        types: List<PokeType> = listOf(PokeType.NORMAL),
        moves: List<BattleMoveSlot> = listOf(
            testMove("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 80, 100),
            testMove("reflect", "Reflect", PokeType.PSYCHIC, MoveCategory.STATUS, null, null),
            testMove("tailwind", "Tailwind", PokeType.FLYING, MoveCategory.STATUS, null, null),
            testMove("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100)
        )
    ) = BattleUnit(
        pokemonId = id,
        name = name,
        types = types,
        level = 50,
        nature = Nature.HARDY,
        ability = "pressure",
        baseStats = StatsBlock(hpBase, atkBase, 80, 80, 80, speBase),
        ivs = StatsBlock.MAX_IVS,
        evs = StatsBlock.ZERO_EVS,
        moves = moves,
        currentHp = 0
    ).let { it.copy(currentHp = it.maxHp) }

    private fun buildTwoVsOneState(soloBoostPct: Int = 0): BattleArenaState {
        val a1Units = listOf(unit(1, "A1-Lead", hpBase = 50, speBase = 120))
        val a2Units = listOf(
            unit(2, "A2-Lead", hpBase = 140, speBase = 100),
            unit(3, "A2-Bench", hpBase = 120, speBase = 80)
        )
        val bUnits = listOf(
            unit(4, "B-Boss1", hpBase = 90, atkBase = 130, speBase = 110).withSoloBoostIfApplicable(soloBoostPct),
            unit(5, "B-Boss2", hpBase = 90, atkBase = 130, speBase = 105).withSoloBoostIfApplicable(soloBoostPct)
        )
        val sideA = BattleSideState(
            id = BattleSideId.SIDE_A,
            trainerLabel = "Team A",
            roster = a1Units + a2Units,
            activeIndex = 0,
            activeIndex2 = 1,
            trainers = listOf(
                BattleTrainerState("A1", "Trainer A1", a1Units, activeIndex = 0, maxTeamSize = 3),
                BattleTrainerState("A2", "Trainer A2", a2Units, activeIndex = 0, maxTeamSize = 3)
            )
        )
        val sideB = BattleSideState(
            id = BattleSideId.SIDE_B,
            trainerLabel = "Solo B",
            roster = bUnits,
            activeIndex = 0,
            activeIndex2 = 1,
            trainers = listOf(
                BattleTrainerState("B", "Solo Boss B", bUnits, activeIndex = 0, activeIndex2 = 1, maxTeamSize = 6, statBoostPct = soloBoostPct)
            )
        )
        return BattleArenaState(
            format = BattleFormat.TWO_VS_ONE,
            sideA = sideA,
            sideB = sideB,
            field = BattleFieldState(),
            isBattleActive = true,
            rng = BattleRngState(42L)
        )
    }

    @Test
    fun twoVsOne_benchIsolation_preventsCrossTrainerSwitching() {
        val state = buildTwoVsOneState()
        assertTrue(state.sideA.healthyBenchForPosition(0, BattleFormat.TWO_VS_ONE).isEmpty())
        assertEquals(listOf(1), state.sideA.healthyBenchForPosition(1, BattleFormat.TWO_VS_ONE))

        // Attempt illegal switch for A1 into index 1 (which belongs to A2)
        val next = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.SwitchTo(1),
                BattleSlotId.A2 to BattleAction.Pass,
                BattleSlotId.B1 to BattleAction.Pass,
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        assertEquals("A1-Lead", next.unitAt(BattleSlotId.A1)?.name)
        assertTrue(next.events.any { it.text.contains("cannot switch", ignoreCase = true) })
    }

    @Test
    fun twoVsOne_sharedReflectAndTailwind_coverBothTrainers() {
        val state = buildTwoVsOneState()
        val afterSetup = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.UseMove(1), // Reflect
                BattleSlotId.A2 to BattleAction.UseMove(2), // Tailwind
                BattleSlotId.B1 to BattleAction.Pass,
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        assertTrue(afterSetup.sideA.reflectTurns > 0)
        assertTrue(afterSetup.sideA.tailwindTurns > 0)

        // With Tailwind active (even slower A2 outspeeds B1/B2), both A1 and A2 share the side effect
        val noScreen = afterSetup.copy(sideA = afterSetup.sideA.copy(reflectTurns = 0))
        val dmgWithReflect = BattleEngine.resolveTurn(
            afterSetup,
            mapOf(
                BattleSlotId.A1 to BattleAction.Pass,
                BattleSlotId.A2 to BattleAction.Pass,
                BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.A2),
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        val dmgNoReflect = BattleEngine.resolveTurn(
            noScreen,
            mapOf(
                BattleSlotId.A1 to BattleAction.Pass,
                BattleSlotId.A2 to BattleAction.Pass,
                BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.A2),
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        val hpWithReflect = dmgWithReflect.unitAt(BattleSlotId.A2)!!.currentHp
        val hpNoReflect = dmgNoReflect.unitAt(BattleSlotId.A2)!!.currentHp
        assertTrue("Reflect from A1 must reduce damage taken by A2", hpWithReflect > hpNoReflect)
    }

    @Test
    fun twoVsOne_eliminatedTrainer_leavesSlotEmptyWhileAllyContinuesToVictory() {
        var state = buildTwoVsOneState()
        // Faint A1 immediately on Turn 1 using both B1 & B2 attacks (give A1 1 HP)
        val lowA1 = state.sideA.trainers[0].roster[0].copy(currentHp = 1)
        val a1Tr = state.sideA.trainers[0].copy(roster = listOf(lowA1))
        state = state.copy(sideA = state.sideA.copy(trainers = listOf(a1Tr, state.sideA.trainers[1])))

        state = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.Pass,
                BattleSlotId.A2 to BattleAction.UseMove(0, targetSlot = BattleSlotId.B1),
                BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.A1),
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        // A1 has no bench so NO forced switch is queued for A1; A2 continues!
        assertTrue(state.unitAt(BattleSlotId.A1)?.isFainted == true)
        assertFalse(state.forcedSwitchSlots.contains(BattleSlotId.A1))
        assertEquals(null, state.winner)
        assertTrue(state.unitAt(BattleSlotId.A2)?.isFainted == false)

        // Finish battle through to winner
        var guard = 0
        while (state.winner == null && guard < 30) {
            guard++
            if (state.forcedSwitchSlots.isNotEmpty()) {
                val fs = state.forcedSwitchSlots.first()
                val nextIdx = state.sideOf(fs).healthyBenchForPosition(fs.position, state.format).first()
                state = BattleEngine.applyForcedSwitch(state, fs, nextIdx)
                continue
            }
            val targetA = listOf(BattleSlotId.A2, BattleSlotId.A1).first { state.unitAt(it)?.isFainted == false }
            val targetB = listOf(BattleSlotId.B1, BattleSlotId.B2).first { state.unitAt(it)?.isFainted == false }
            state = BattleEngine.resolveTurn(
                state,
                mapOf(
                    BattleSlotId.A1 to BattleAction.Pass,
                    BattleSlotId.A2 to BattleAction.UseMove(0, targetSlot = targetB),
                    BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = targetA),
                    BattleSlotId.B2 to BattleAction.UseMove(0, targetSlot = targetA)
                )
            )
        }
        assertNotNull("2v1 battle must conclude with a winner", state.winner)
    }

    @Test
    fun soloBoost_scalesHpAndDamageOutput() {
        val base = buildTwoVsOneState(soloBoostPct = 0)
        val boosted = buildTwoVsOneState(soloBoostPct = 25)
        val baseHp = base.unitAt(BattleSlotId.B1)!!.maxHp
        val boostedHp = boosted.unitAt(BattleSlotId.B1)!!.maxHp
        assertEquals((base.unitAt(BattleSlotId.B1)!!.stats.hp * 1.25).toInt(), boostedHp)
        assertTrue(boostedHp > baseHp)

        val baseRes = BattleEngine.resolveTurn(
            base,
            mapOf(
                BattleSlotId.A1 to BattleAction.Pass,
                BattleSlotId.A2 to BattleAction.Pass,
                BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.A2),
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        val boostedRes = BattleEngine.resolveTurn(
            boosted,
            mapOf(
                BattleSlotId.A1 to BattleAction.Pass,
                BattleSlotId.A2 to BattleAction.Pass,
                BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.A2),
                BattleSlotId.B2 to BattleAction.Pass
            )
        )
        val dmgBase = base.unitAt(BattleSlotId.A2)!!.currentHp - baseRes.unitAt(BattleSlotId.A2)!!.currentHp
        val dmgBoosted = boosted.unitAt(BattleSlotId.A2)!!.currentHp - boostedRes.unitAt(BattleSlotId.A2)!!.currentHp
        assertTrue("Boosted solo unit should deal more damage ($dmgBoosted vs $dmgBase)", dmgBoosted > dmgBase)
    }

    @Test
    fun multi2v2_isolatesBenchesOnBothSides() {
        val a1 = listOf(unit(1, "A1-0"), unit(2, "A1-1"))
        val a2 = listOf(unit(3, "A2-0"), unit(4, "A2-1"))
        val b1 = listOf(unit(5, "B1-0"), unit(6, "B1-1"))
        val b2 = listOf(unit(7, "B2-0"), unit(8, "B2-1"))

        val state = BattleArenaState(
            format = BattleFormat.MULTI_2V2,
            sideA = BattleSideState(
                id = BattleSideId.SIDE_A, trainerLabel = "Side A", roster = a1 + a2,
                trainers = listOf(
                    BattleTrainerState("A1", "A1", a1),
                    BattleTrainerState("A2", "A2", a2)
                )
            ),
            sideB = BattleSideState(
                id = BattleSideId.SIDE_B, trainerLabel = "Side B", roster = b1 + b2,
                trainers = listOf(
                    BattleTrainerState("B1", "B1", b1),
                    BattleTrainerState("B2", "B2", b2)
                )
            ),
            isBattleActive = true,
            rng = BattleRngState(7L)
        )
        assertEquals(listOf(1), state.sideA.healthyBenchForPosition(0, BattleFormat.MULTI_2V2))
        assertEquals(listOf(1), state.sideB.healthyBenchForPosition(1, BattleFormat.MULTI_2V2))

        val next = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.SwitchTo(1),
                BattleSlotId.A2 to BattleAction.Pass,
                BattleSlotId.B1 to BattleAction.Pass,
                BattleSlotId.B2 to BattleAction.SwitchTo(1)
            )
        )
        assertEquals("A1-1", next.unitAt(BattleSlotId.A1)?.name)
        assertEquals("A2-0", next.unitAt(BattleSlotId.A2)?.name)
        assertEquals("B1-0", next.unitAt(BattleSlotId.B1)?.name)
        assertEquals("B2-1", next.unitAt(BattleSlotId.B2)?.name)
    }
}

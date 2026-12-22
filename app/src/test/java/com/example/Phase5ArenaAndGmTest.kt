package com.example

import com.example.domain.AiDifficulty
import com.example.domain.BattleAction
import com.example.domain.BattleAi
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleRngState
import com.example.domain.BattleRulesetConfig
import com.example.domain.BattleRulesetHelper
import com.example.domain.BattleRulesetMode
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleStatKind
import com.example.domain.BattleUnit
import com.example.domain.ForceOutcome
import com.example.domain.GameMasterController
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.StatsBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5ArenaAndGmTest {

    private fun mv(
        apiName: String,
        displayName: String,
        type: PokeType = PokeType.NORMAL,
        category: MoveCategory = MoveCategory.PHYSICAL,
        power: Int? = 80,
        acc: Int? = 100,
        pp: Int = 15,
        priority: Int = 0
    ) = BattleMoveSlot(
        apiName = apiName,
        displayName = displayName,
        type = type,
        category = category,
        power = power,
        accuracy = acc,
        maxPp = pp,
        currentPp = pp,
        priority = priority
    )

    private fun unit(
        id: Int,
        name: String,
        types: List<PokeType> = listOf(PokeType.NORMAL),
        hpBase: Int = 100,
        atkBase: Int = 100,
        speBase: Int = 90,
        moves: List<BattleMoveSlot> = listOf(
            mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 80, 100),
            mv("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100),
            mv("protect", "Protect", PokeType.NORMAL, MoveCategory.STATUS, null, null, pp = 10, priority = 4),
            mv("astonish", "Astonish", PokeType.GHOST, MoveCategory.PHYSICAL, 30, 100)
        )
    ) = BattleUnit(
        pokemonId = id,
        name = name,
        types = types,
        level = 50,
        nature = Nature.HARDY,
        ability = "pressure",
        baseStats = StatsBlock(hpBase, atkBase, 90, 90, 90, speBase),
        ivs = StatsBlock.MAX_IVS,
        evs = StatsBlock.ZERO_EVS,
        moves = moves,
        currentHp = 0
    ).let { it.copy(currentHp = it.maxHp) }

    private fun singlesState(
        unitA: BattleUnit = unit(1, "Alpha", speBase = 120),
        unitB: BattleUnit = unit(2, "Bravo", speBase = 80),
        seed: Long = 42L,
        ruleset: BattleRulesetConfig = BattleRulesetConfig.DEFAULT
    ) = BattleArenaState(
        format = BattleFormat.SINGLES,
        sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(unitA), activeIndex = 0),
        sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(unitB), activeIndex = 0),
        field = BattleFieldState(),
        isBattleActive = true,
        rng = BattleRngState(seed = seed),
        ruleset = ruleset
    )

    @Test
    fun gmHpControlsFaintReviveAndStagesWorkAndLog() {
        var s = singlesState()
        val maxHp = s.unitAt(BattleSlotId.A1)!!.maxHp

        s = GameMasterController.adjustHpExact(s, BattleSlotId.A1, -30)
        assertEquals(maxHp - 30, s.unitAt(BattleSlotId.A1)!!.currentHp)

        s = GameMasterController.adjustHpPercent(s, BattleSlotId.A1, -10)
        assertTrue(s.unitAt(BattleSlotId.A1)!!.currentHp < maxHp - 30)

        s = GameMasterController.setHp(s, BattleSlotId.A1, 50)
        assertEquals(50, s.unitAt(BattleSlotId.A1)!!.currentHp)

        s = GameMasterController.faint(s, BattleSlotId.A1)
        assertTrue(s.unitAt(BattleSlotId.A1)!!.isFainted)

        s = GameMasterController.revive(s, BattleSlotId.A1, pct = 50)
        assertFalse(s.unitAt(BattleSlotId.A1)!!.isFainted)
        assertEquals(maxHp / 2, s.unitAt(BattleSlotId.A1)!!.currentHp)

        s = GameMasterController.setStage(s, BattleSlotId.A1, BattleStatKind.ATK, 6)
        assertEquals(6, s.unitAt(BattleSlotId.A1)!!.stageAtk)
        assertTrue(s.events.any { it.text.contains("[GM]") })

        s = GameMasterController.resetAll(s)
        assertTrue(s.gm.unitOverrides.isEmpty())
    }

    @Test
    fun gmTimedBonusesExpireAfterChosenTurnsAndRemainSeparateFromStages() {
        var s = singlesState()
        s = GameMasterController.addBonus(s, BattleSlotId.A1, BattleStatKind.ATK, flatDelta = 10, percentDelta = 50, turns = 1)
        assertEquals(0, s.unitAt(BattleSlotId.A1)!!.stageAtk)
        assertEquals(1, s.gm.bonusBadgesFor(BattleSlotId.A1).size)
        assertTrue(s.gm.bonusBadgesFor(BattleSlotId.A1).first().contains("+10/+50%"))

        val afterTurn1 = BattleEngine.resolveTurn(
            s,
            mapOf(BattleSlotId.A1 to BattleAction.Pass, BattleSlotId.B1 to BattleAction.Pass)
        )
        assertTrue(afterTurn1.gm.bonusBadgesFor(BattleSlotId.A1).isEmpty())
    }

    @Test
    fun gmForcedHitOverridesAccuracyButRespectsProtectAndImmunityUnlessBypassed() {
        val attacker = unit(
            1, "Attacker", speBase = 120,
            moves = listOf(
                mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 80, acc = 10),
                mv("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, acc = 100)
            )
        )
        val flyer = unit(2, "Flyer", types = listOf(PokeType.FLYING), speBase = 80)

        // Forced Hit makes 10%-accuracy Tackle connect
        var s = singlesState(attacker, flyer)
        s = GameMasterController.setAccuracyOverride(s, BattleSlotId.A1, ForceOutcome.FORCE_HIT)
        val hitRes = BattleEngine.resolveTurn(
            s,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertTrue(hitRes.unitAt(BattleSlotId.B1)!!.currentHp < flyer.maxHp)

        // Forced Hit does NOT bypass Protect unless bypassProtect = true
        var protState = singlesState(attacker, flyer)
        protState = GameMasterController.setAccuracyOverride(protState, BattleSlotId.A1, ForceOutcome.FORCE_HIT)
        val blocked = BattleEngine.resolveTurn(
            protState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(2))
        )
        assertEquals(flyer.maxHp, blocked.unitAt(BattleSlotId.B1)!!.currentHp)

        var bypassProt = GameMasterController.setBypassFlags(protState, BattleSlotId.A1, bypassProtect = true, bypassImmunity = false)
        val pierced = BattleEngine.resolveTurn(
            bypassProt,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(2))
        )
        assertTrue(pierced.unitAt(BattleSlotId.B1)!!.currentHp < flyer.maxHp)

        // Forced Hit does NOT bypass Ground-vs-Flying immunity unless bypassImmunity = true
        var immState = singlesState(attacker, flyer)
        immState = GameMasterController.setAccuracyOverride(immState, BattleSlotId.A1, ForceOutcome.FORCE_HIT)
        val noEffect = BattleEngine.resolveTurn(
            immState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(flyer.maxHp, noEffect.unitAt(BattleSlotId.B1)!!.currentHp)

        var bypassImm = GameMasterController.setBypassFlags(immState, BattleSlotId.A1, bypassProtect = false, bypassImmunity = true)
        val immunePierced = BattleEngine.resolveTurn(
            bypassImm,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertTrue(immunePierced.unitAt(BattleSlotId.B1)!!.currentHp < flyer.maxHp)
    }

    @Test
    fun gmForcedMissCritDamageRollAndSecondaryBehaveAsChosen() {
        val a = unit(1, "Alpha", speBase = 120)
        val b = unit(2, "Bravo", types = listOf(PokeType.WATER), speBase = 80, hpBase = 200)

        // Forced Miss
        val missBase = GameMasterController.setAccuracyOverride(singlesState(a, b), BattleSlotId.A1, ForceOutcome.FORCE_MISS)
        val missed = BattleEngine.resolveTurn(
            missBase,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(b.maxHp, missed.unitAt(BattleSlotId.B1)!!.currentHp)

        // Forced Damage Roll 0 vs 15
        val roll0State = GameMasterController.setRngOverrides(singlesState(a, b), BattleSlotId.A1, forceCrit = false, rollIndex = 0)
        val roll15State = GameMasterController.setRngOverrides(singlesState(a, b), BattleSlotId.A1, forceCrit = false, rollIndex = 15)
        val r0 = BattleEngine.resolveTurn(roll0State, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        val r15 = BattleEngine.resolveTurn(roll15State, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        val dmg0 = b.maxHp - r0.unitAt(BattleSlotId.B1)!!.currentHp
        val dmg15 = b.maxHp - r15.unitAt(BattleSlotId.B1)!!.currentHp
        assertTrue("Max roll ($dmg15) should exceed min roll ($dmg0)", dmg15 > dmg0)

        // Forced Crit exceeds non-crit max roll
        val critState = GameMasterController.setRngOverrides(singlesState(a, b), BattleSlotId.A1, forceCrit = true, rollIndex = 15)
        val critRes = BattleEngine.resolveTurn(critState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        val dmgCrit = b.maxHp - critRes.unitAt(BattleSlotId.B1)!!.currentHp
        assertTrue("Crit ($dmgCrit) should exceed normal max roll ($dmg15)", dmgCrit > dmg15)

        // Forced Secondary (Astonish flinches target)
        val flinchState = GameMasterController.setRngOverrides(singlesState(a, b), BattleSlotId.A1, forceSecondary = true)
        val flinchRes = BattleEngine.resolveTurn(flinchState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(3), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertTrue(flinchRes.events.any { it.text.contains("flinched", ignoreCase = true) })
        assertEquals(a.maxHp, flinchRes.unitAt(BattleSlotId.A1)!!.currentHp)
    }

    @Test
    fun gmForcedParalysisWakeThawAndSeededRngReproducibility() {
        val paraA = unit(1, "ParaMon", speBase = 120).copy(status = MajorStatus.PARALYSIS)
        val b = unit(2, "Target", speBase = 80)
        val fpState = GameMasterController.setRngOverrides(singlesState(paraA, b), BattleSlotId.A1, forceFullPar = true)
        val fpRes = BattleEngine.resolveTurn(fpState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        assertEquals(b.maxHp, fpRes.unitAt(BattleSlotId.B1)!!.currentHp)
        assertTrue(fpRes.events.any { it.text.contains("paralyzed", ignoreCase = true) })

        val sleepA = unit(1, "SleepMon", speBase = 120).copy(status = MajorStatus.SLEEP, sleepTurnsLeft = 3)
        val wakeState = GameMasterController.setRngOverrides(singlesState(sleepA, b), BattleSlotId.A1, forceWake = true)
        val wakeRes = BattleEngine.resolveTurn(wakeState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        assertEquals(MajorStatus.NONE, wakeRes.unitAt(BattleSlotId.A1)!!.status)
        assertTrue(wakeRes.unitAt(BattleSlotId.B1)!!.currentHp < b.maxHp)

        val frzA = unit(1, "IceMon", speBase = 120).copy(status = MajorStatus.FREEZE)
        val thawState = GameMasterController.setRngOverrides(singlesState(frzA, b), BattleSlotId.A1, forceThaw = true)
        val thawRes = BattleEngine.resolveTurn(thawState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass))
        assertEquals(MajorStatus.NONE, thawRes.unitAt(BattleSlotId.A1)!!.status)

        // Seeded RNG reproducibility
        val run1 = BattleEngine.resolveTurn(singlesState(seed = 98765L), mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        val run2 = BattleEngine.resolveTurn(singlesState(seed = 98765L), mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(run1.unitAt(BattleSlotId.B1)!!.currentHp, run2.unitAt(BattleSlotId.B1)!!.currentHp)
        assertEquals(run1.rng, run2.rng)
    }

    @Test
    fun championsRulesetPpCapsThresholdsAndSpValidation() {
        assertEquals(8, BattleRulesetHelper.championsMaxPp(5))
        assertEquals(12, BattleRulesetHelper.championsMaxPp(10))
        assertEquals(16, BattleRulesetHelper.championsMaxPp(15))
        assertEquals(20, BattleRulesetHelper.championsMaxPp(25))

        val champ = BattleRulesetConfig.CHAMPIONS_PRESET
        assertEquals(125, BattleRulesetHelper.fullParalysisThresholdPermille(champ))
        assertEquals(250, BattleRulesetHelper.fullParalysisThresholdPermille(BattleRulesetConfig.DEFAULT))
        assertEquals(0, BattleRulesetHelper.championsSleepWakePermille(0))
        assertEquals(333, BattleRulesetHelper.championsSleepWakePermille(1))
        assertEquals(1000, BattleRulesetHelper.championsSleepWakePermille(2))
        assertEquals(250, BattleRulesetHelper.championsFreezeThawPermille(0))
        assertEquals(1000, BattleRulesetHelper.championsFreezeThawPermille(2))

        assertTrue(BattleRulesetHelper.isValidChampionsSp(StatsBlock(32, 32, 2, 0, 0, 0)))
        assertFalse(BattleRulesetHelper.isValidChampionsSp(StatsBlock(33, 0, 0, 0, 0, 0)))
        assertFalse(BattleRulesetHelper.isValidChampionsSp(StatsBlock(32, 32, 10, 0, 0, 0)))
    }

    @Test
    fun battleAiReturnsLegalActionsAndAvoidsImmunityOnHard() {
        val aiUnit = unit(
            2, "AiMon",
            moves = listOf(
                mv("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100),
                mv("thunderbolt", "Thunderbolt", PokeType.ELECTRIC, MoveCategory.SPECIAL, 90, 100)
            )
        )
        val flyer = unit(1, "Flyer", types = listOf(PokeType.WATER, PokeType.FLYING))
        val s = singlesState(flyer, aiUnit)

        val (easyAct, _) = BattleAi.chooseAction(s, BattleSlotId.B1, AiDifficulty.EASY)
        val (normAct, _) = BattleAi.chooseAction(s, BattleSlotId.B1, AiDifficulty.NORMAL)
        val (hardAct, _) = BattleAi.chooseAction(s, BattleSlotId.B1, AiDifficulty.HARD)

        assertTrue(easyAct is BattleAction.UseMove)
        assertEquals(1, (normAct as BattleAction.UseMove).moveIndex)
        assertEquals(1, (hardAct as BattleAction.UseMove).moveIndex)
    }
}

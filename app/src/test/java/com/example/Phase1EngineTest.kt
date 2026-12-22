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
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.MoveEffectsCatalog
import com.example.domain.MoveSupportLevel
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.SideHazards
import com.example.domain.StatsBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1EngineTest {

    private fun splash() = BattleMoveSlot("splash", "Splash", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 40, 40)
    private fun tackle() = BattleMoveSlot("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 35)
    private fun astonish() = BattleMoveSlot("astonish", "Astonish", PokeType.GHOST, MoveCategory.PHYSICAL, 30, 100, 15, 15)
    private fun swordsDance() = BattleMoveSlot("swords-dance", "Swords Dance", PokeType.NORMAL, MoveCategory.STATUS, null, null, 20, 20)
    private fun protect() = BattleMoveSlot("protect", "Protect", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, 10, priority = 4)

    private fun makeUnit(
        id: Int = 25,
        name: String = "Unit",
        types: List<PokeType> = listOf(PokeType.NORMAL),
        ability: String = "Static",
        baseStats: StatsBlock = StatsBlock(80, 80, 80, 80, 80, 80),
        moves: List<BattleMoveSlot> = listOf(tackle()),
        item: HeldItem = HeldItem.NONE,
        canEvolve: Boolean = true
    ): BattleUnit {
        val calc = MainlineMechanics.calculateStats(baseStats, StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, 50, Nature.HARDY, id)
        return BattleUnit(id, name, types, 50, Nature.HARDY, ability, baseStats, StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, moves, calc.hp, heldItem = item, canEvolve = canEvolve)
    }

    @Test
    fun astonish_dealsDamageAndFlinchesAtApprox30PctWhenFaster() {
        var flinchedCount = 0
        val trials = 400
        for (seed in 1..trials) {
            val fast = makeUnit(name = "Gastly", types = listOf(PokeType.GHOST), baseStats = StatsBlock(60, 80, 60, 80, 60, 120), moves = listOf(astonish()))
            val slow = makeUnit(name = "Slowbro", types = listOf(PokeType.WATER), baseStats = StatsBlock(95, 75, 110, 100, 80, 30), moves = listOf(tackle()))
            val state = BattleArenaState(
                sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(fast)),
                sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(slow)),
                rng = BattleRngState(seed = seed.toLong() * 997L),
                isBattleActive = true
            )
            val after = BattleEngine.resolveTurn(state, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
            assertTrue("Astonish must deal damage", after.sideB.activeUnit!!.currentHp < slow.maxHp)
            if (after.events.any { "flinched" in it.text.lowercase() }) {
                flinchedCount++
                assertEquals("Flinched target must not deal damage back", fast.maxHp, after.sideA.activeUnit!!.currentHp)
            }
        }
        assertTrue("Expected ~30% flinch rate (got $flinchedCount/$trials)", flinchedCount in 80..170)
    }

    @Test
    fun astonish_blockedByInnerFocus() {
        val fast = makeUnit(name = "Gastly", baseStats = StatsBlock(60, 80, 60, 80, 60, 120), moves = listOf(astonish()))
        val focused = makeUnit(name = "Lucario", ability = "Inner Focus", baseStats = StatsBlock(80, 80, 80, 80, 80, 40), moves = listOf(tackle()))
        for (seed in 1..40) {
            val state = BattleArenaState(
                sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(fast)),
                sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(focused)),
                rng = BattleRngState(seed = seed.toLong() * 1337L),
                isBattleActive = true
            )
            val after = BattleEngine.resolveTurn(state, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
            assertFalse("Inner Focus must prevent flinch", after.events.any { "flinched and couldn't move" in it.text.lowercase() })
        }
    }

    @Test
    fun swordsDance_raisesAtkBy2VisiblyAndDoublesNextTurnDamage() {
        val uA = makeUnit(name = "Garchomp", moves = listOf(swordsDance(), tackle()), baseStats = StatsBlock(108, 130, 95, 80, 85, 102))
        val uB = makeUnit(name = "Snorlax", moves = listOf(splash()), baseStats = StatsBlock(160, 110, 85, 65, 110, 30))
        val baseState = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(uA)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(uB)),
            rng = BattleRngState(seed = 42L),
            isBattleActive = true
        )
        // Baseline hit without SD
        val unboosted = BattleEngine.resolveTurn(baseState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.UseMove(0)))
        val dmgBase = uB.maxHp - unboosted.sideB.activeUnit!!.currentHp

        // Turn 1: Swords Dance
        val afterSD = BattleEngine.resolveTurn(baseState, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(2, afterSD.sideA.activeUnit!!.stageAtk)
        assertTrue(afterSD.sideA.activeUnit!!.statStageChips().any { it.first == "+2 ATK" && it.second })

        // Turn 2: Boosted Tackle
        val boosted = BattleEngine.resolveTurn(afterSD, mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.UseMove(0)))
        val dmgBoosted = uB.maxHp - boosted.sideB.activeUnit!!.currentHp
        assertTrue("Expected +2 Atk damage ($dmgBoosted) to be ~2x baseline ($dmgBase)", dmgBoosted >= (dmgBase * 1.75).toInt())
    }

    @Test
    fun protect_blocksTurn1AndDecaysOnConsecutiveUse() {
        val atk = makeUnit(name = "Attacker", baseStats = StatsBlock(80, 100, 80, 80, 80, 50), moves = listOf(tackle()))
        val def = makeUnit(name = "Defender", baseStats = StatsBlock(80, 80, 80, 80, 80, 90), moves = listOf(protect()))
        val state = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(atk)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(def)),
            rng = BattleRngState(seed = 10L),
            isBattleActive = true
        )
        // First Protect always succeeds
        val t1 = BattleEngine.resolveTurn(state, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(def.maxHp, t1.sideB.activeUnit!!.currentHp)
        assertEquals(1, t1.sideB.activeUnit!!.consecutiveProtectCount)

        // Second consecutive Protect succeeds only ~33% of the time across seeds
        var successes = 0
        for (s in 1..300) {
            val t2 = BattleEngine.resolveTurn(
                t1.copy(rng = BattleRngState(seed = s.toLong() * 31337L)),
                mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
            )
            if (t2.sideB.activeUnit!!.currentHp == def.maxHp) successes++
        }
        assertTrue("Consecutive Protect should succeed ~1/3 (got $successes/300)", successes in 55..150)
    }

    @Test
    fun substituteLeechSeedTauntEncoreDisableYawnConfusionRoostRoarFakeOut_work() {
        val sub = BattleMoveSlot("substitute", "Substitute", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, 10)
        val seedMove = BattleMoveSlot("leech-seed", "Leech Seed", PokeType.GRASS, MoveCategory.STATUS, null, 100, 10, 10)
        val taunt = BattleMoveSlot("taunt", "Taunt", PokeType.DARK, MoveCategory.STATUS, null, 100, 20, 20)
        val encore = BattleMoveSlot("encore", "Encore", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 5, 5)
        val disable = BattleMoveSlot("disable", "Disable", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 20, 20)
        val yawn = BattleMoveSlot("yawn", "Yawn", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, 10)
        val confuse = BattleMoveSlot("confuse-ray", "Confuse Ray", PokeType.GHOST, MoveCategory.STATUS, null, 100, 10, 10)
        val roost = BattleMoveSlot("roost", "Roost", PokeType.FLYING, MoveCategory.STATUS, null, null, 5, 5)
        val roar = BattleMoveSlot("roar", "Roar", PokeType.NORMAL, MoveCategory.STATUS, null, null, 20, 20, priority = -6)
        val fakeOut = BattleMoveSlot("fake-out", "Fake Out", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 10, 10, priority = 3)

        // Substitute creates 25% HP decoy and absorbs Tackle
        val aSub = makeUnit(name = "A", moves = listOf(sub), baseStats = StatsBlock(100, 80, 80, 80, 80, 100))
        val bHit = makeUnit(name = "B", moves = listOf(tackle()), baseStats = StatsBlock(100, 50, 80, 80, 80, 50))
        val sSub = BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aSub)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bHit)), isBattleActive = true)
        val rSub = BattleEngine.resolveTurn(sSub, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(aSub.maxHp - (aSub.maxHp / 4), rSub.sideA.activeUnit!!.currentHp)
        assertTrue(rSub.sideA.activeUnit!!.substituteHp < aSub.maxHp / 4)

        // Leech Seed drains HP at end of turn
        val aSeed = makeUnit(name = "Bulba", types = listOf(PokeType.GRASS), moves = listOf(seedMove))
        val bNorm = makeUnit(name = "Norm", moves = listOf(splash()), baseStats = StatsBlock(100, 80, 80, 80, 80, 50))
        val rSeed = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aSeed)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bNorm)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(rSeed.sideB.activeUnit!!.leechSeeded)
        assertTrue(rSeed.sideB.activeUnit!!.currentHp < bNorm.maxHp)

        // Taunt blocks status move
        val aTaunt = makeUnit(name = "Grim", moves = listOf(taunt), baseStats = StatsBlock(80, 80, 80, 80, 80, 120))
        val bStatus = makeUnit(name = "Chans", moves = listOf(swordsDance()), baseStats = StatsBlock(80, 80, 80, 80, 80, 40))
        val rTaunt = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aTaunt)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bStatus)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(rTaunt.sideB.activeUnit!!.tauntTurns > 0)
        assertEquals(0, rTaunt.sideB.activeUnit!!.stageAtk)
        assertTrue(BattleEngine.isMoveBlockedForUnit(rTaunt.sideB.activeUnit!!, 0) != null)

        // Encore & Disable lock/disable last used move
        val aED = makeUnit(name = "A", moves = listOf(encore, disable), baseStats = StatsBlock(80, 80, 80, 80, 80, 120))
        val bED = makeUnit(name = "B", moves = listOf(tackle()), baseStats = StatsBlock(100, 50, 80, 80, 80, 40)).copy(lastUsedMoveIndex = 0)
        val rEnc = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aED)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bED)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(rEnc.sideB.activeUnit!!.encoreTurns > 0)
        val rDis = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aED)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bED)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(rDis.sideB.activeUnit!!.disableTurns > 0)
        assertEquals("Disabled", BattleEngine.isMoveBlockedForUnit(rDis.sideB.activeUnit!!, 0))

        // Yawn causes sleep on the following turn
        val aYawn = makeUnit(name = "Hippo", moves = listOf(yawn))
        val sYawn = BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aYawn)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bNorm)), isBattleActive = true)
        val rY1 = BattleEngine.resolveTurn(sYawn, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(1, rY1.sideB.activeUnit!!.yawnPending)
        val rY2 = BattleEngine.resolveTurn(rY1, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertEquals(MajorStatus.SLEEP, rY2.sideB.activeUnit!!.status)

        // Confusion Ray sets confusionTurns
        val aConf = makeUnit(name = "Ghost", moves = listOf(confuse))
        val rConf = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aConf)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bNorm)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(rConf.events.any { "became confused" in it.text.lowercase() })
        assertTrue(rConf.sideB.activeUnit!!.confusionTurns in 1..5)

        // Roost heals HP
        val bird = makeUnit(name = "Corviknight", types = listOf(PokeType.FLYING, PokeType.STEEL), moves = listOf(roost)).let { it.copy(currentHp = it.maxHp / 2) }
        val rRoost = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(bird)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bNorm)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(rRoost.sideA.activeUnit!!.currentHp > bird.currentHp)

        // Roar forces opponent bench switch and triggers Stealth Rock
        val aRoar = makeUnit(name = "A", moves = listOf(roar))
        val bBench = makeUnit(name = "Charizard", types = listOf(PokeType.FIRE, PokeType.FLYING), moves = listOf(splash()))
        val rRoar = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aRoar)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bNorm, bBench), hazards = SideHazards(stealthRock = true)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertEquals(1, rRoar.sideB.activeIndex)
        assertEquals(bBench.maxHp - (bBench.maxHp / 2), rRoar.sideB.activeUnit!!.currentHp)

        // Fake Out succeeds on turn 1 on field and fails on turn 2
        val aFO = makeUnit(name = "Incin", moves = listOf(fakeOut))
        val sFO = BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(aFO)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(bHit)), isBattleActive = true)
        val rFO1 = BattleEngine.resolveTurn(sFO, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertTrue(rFO1.sideB.activeUnit!!.currentHp < bHit.maxHp)
        assertEquals(aFO.maxHp, rFO1.sideA.activeUnit!!.currentHp)
        val rFO2 = BattleEngine.resolveTurn(rFO1, mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0)))
        assertTrue(rFO2.events.any { "fake out only works" in it.text.lowercase() })
    }

    @Test
    fun wideGuardAndQuickGuard_blockEligibleMovesInDoubles() {
        val wg = BattleMoveSlot("wide-guard", "Wide Guard", PokeType.ROCK, MoveCategory.STATUS, null, null, 10, 10, priority = 3)
        val qg = BattleMoveSlot("quick-guard", "Quick Guard", PokeType.FIGHTING, MoveCategory.STATUS, null, null, 15, 15, priority = 3)
        val eq = BattleMoveSlot("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100, 10, 10)
        val qa = BattleMoveSlot("quick-attack", "Quick Attack", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 30, 30, priority = 1)

        val a1 = makeUnit(name = "A1", moves = listOf(eq, qa))
        val a2 = makeUnit(name = "A2", moves = listOf(splash()))
        val b1 = makeUnit(name = "B1", moves = listOf(wg, qg))
        val b2 = makeUnit(name = "B2", moves = listOf(splash()))
        val state = BattleArenaState(
            format = BattleFormat.DOUBLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(a1, a2), activeIndex = 0, activeIndex2 = 1),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(b1, b2), activeIndex = 0, activeIndex2 = 1),
            isBattleActive = true
        )
        val afterWG = BattleEngine.resolveTurn(
            state,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.A2 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0), BattleSlotId.B2 to BattleAction.UseMove(0))
        )
        assertEquals(b1.maxHp, afterWG.sideB.unitFor(0)!!.currentHp)
        assertEquals(b2.maxHp, afterWG.sideB.unitFor(1)!!.currentHp)

        val afterQG = BattleEngine.resolveTurn(
            state,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(1, targetSlot = BattleSlotId.B2), BattleSlotId.A2 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(1), BattleSlotId.B2 to BattleAction.UseMove(0))
        )
        assertEquals(b2.maxHp, afterQG.sideB.unitFor(1)!!.currentHp)
    }

    @Test
    fun unsupportedStatusMove_logsClearlyWithoutFakeEffect() {
        val unknown = BattleMoveSlot("totally-obscure-status", "Obscure Move", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 10, 10)
        assertEquals(MoveSupportLevel.UNSUPPORTED, unknown.supportLevel)
        val a = makeUnit(name = "A", moves = listOf(unknown))
        val b = makeUnit(name = "B", moves = listOf(splash()))
        val after = BattleEngine.resolveTurn(
            BattleArenaState(sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(a)), sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(b)), isBattleActive = true),
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.UseMove(0))
        )
        assertTrue(after.events.any { "not yet simulated" in it.text.lowercase() })
        assertFalse(after.events.any { "took effect tactically" in it.text.lowercase() })
    }

    @Test
    fun assaultVestBlocksStatusAndEvioliteRespectsCanEvolve() {
        val vestUnit = makeUnit(name = "AV", moves = listOf(swordsDance()), item = HeldItem.ASSAULT_VEST)
        assertEquals("Blocked by Assault Vest", BattleEngine.isMoveBlockedForUnit(vestUnit, 0))

        val atk = StatsBlock(100, 120, 80, 80, 80, 80)
        val def = StatsBlock(100, 80, 100, 80, 100, 80)
        val dmgNoEviolite = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.NORMAL), def, listOf(PokeType.NORMAL), PokeType.NORMAL, MoveCategory.PHYSICAL, 80, defenderItem = HeldItem.EVIOLITE, defenderCanEvolve = false)
        val dmgWithEviolite = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.NORMAL), def, listOf(PokeType.NORMAL), PokeType.NORMAL, MoveCategory.PHYSICAL, 80, defenderItem = HeldItem.EVIOLITE, defenderCanEvolve = true)
        assertTrue("Eviolite must boost only unevolved Pokémon", dmgWithEviolite.maxDamage < dmgNoEviolite.maxDamage)
    }

    @Test
    fun stealthRock_coversAllTypeMatchupsFrom1_32To1_2() {
        val hp = 320
        assertEquals(10, MainlineMechanics.stealthRockDamage(hp, listOf(PokeType.FIGHTING, PokeType.STEEL))) // 1/32
        assertEquals(20, MainlineMechanics.stealthRockDamage(hp, listOf(PokeType.STEEL))) // 1/16
        assertEquals(40, MainlineMechanics.stealthRockDamage(hp, listOf(PokeType.NORMAL))) // 1/8
        assertEquals(80, MainlineMechanics.stealthRockDamage(hp, listOf(PokeType.FIRE))) // 1/4
        assertEquals(160, MainlineMechanics.stealthRockDamage(hp, listOf(PokeType.FIRE, PokeType.FLYING))) // 1/2
    }

    @Test
    fun coverageSummary_reportsCuratedMovesAbilitiesAndItems() {
        val summary = MoveEffectsCatalog.buildCoverageSummary()
        assertTrue(summary.fullMoves >= 80)
        assertTrue(summary.fullAbilities >= 45)
        assertTrue(summary.fullItems >= HeldItem.entries.size - 1)
    }
}

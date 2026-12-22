package com.example

import com.example.domain.BattleAction
import com.example.domain.BattleArenaState
import com.example.domain.BattleEngine
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.CompetitivePresets
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.SideHazards
import com.example.domain.StatsBlock
import com.example.domain.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MainlineMechanicsTest {

    @Test
    fun garchompLevel100Stats_matchMainlineFormula() {
        val base = StatsBlock(108, 130, 95, 80, 85, 102)
        val evs = StatsBlock(4, 252, 0, 0, 0, 252)
        val result = MainlineMechanics.calculateStats(base, StatsBlock.MAX_IVS, evs, 100, Nature.JOLLY, 445)
        assertEquals(358, result.hp)
        assertEquals(359, result.atk)
        assertEquals(226, result.def)
        assertEquals(176, result.spa)
        assertEquals(206, result.spd)
        assertEquals(333, result.spe)
    }

    @Test
    fun shedinjaHp_isAlwaysOne() {
        val base = StatsBlock(1, 90, 45, 30, 30, 40)
        val result = MainlineMechanics.calculateStats(base, StatsBlock.MAX_IVS, StatsBlock(hp = 252), 100, Nature.ADAMANT, 292)
        assertEquals(1, result.hp)
    }

    @Test
    fun typeEffectiveness_dualTypeCombinedCorrectly() {
        assertEquals(4.0, MainlineMechanics.effectiveness(PokeType.FIRE, listOf(PokeType.GRASS, PokeType.STEEL)), 0.001)
        assertEquals(0.0, MainlineMechanics.effectiveness(PokeType.GROUND, listOf(PokeType.FLYING, PokeType.STEEL)), 0.001)
        assertEquals(0.25, MainlineMechanics.effectiveness(PokeType.GRASS, listOf(PokeType.FIRE, PokeType.STEEL)), 0.001)
        assertEquals(0.0, MainlineMechanics.effectiveness(PokeType.DRAGON, listOf(PokeType.FAIRY)), 0.001)
    }

    @Test
    fun heldItemsAndTera_boostDamageCorrectly() {
        val atk = StatsBlock(150, 150, 100, 100, 100, 100)
        val def = StatsBlock(160, 80, 100, 80, 100, 90)
        val plain = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.FIRE), def, listOf(PokeType.GRASS), PokeType.FIRE, MoveCategory.PHYSICAL, 100)
        val banded = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.FIRE), def, listOf(PokeType.GRASS), PokeType.FIRE, MoveCategory.PHYSICAL, 100, attackerItem = HeldItem.CHOICE_BAND)
        val teraFire = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.FIRE), def, listOf(PokeType.GRASS), PokeType.FIRE, MoveCategory.PHYSICAL, 100, attackerTeraType = PokeType.FIRE)
        val orb = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.FIRE), def, listOf(PokeType.GRASS), PokeType.FIRE, MoveCategory.PHYSICAL, 100, attackerItem = HeldItem.LIFE_ORB, weather = Weather.SUN)

        assertTrue(banded.maxDamage > plain.maxDamage)
        assertEquals(2.0, teraFire.stabMultiplier, 0.001)
        assertTrue(teraFire.maxDamage > plain.maxDamage)
        assertTrue(orb.maxDamage > teraFire.maxDamage)
    }

    @Test
    fun effectiveSpeed_appliesScarfParalysisAndTailwind() {
        val raw = 200
        assertEquals(300, MainlineMechanics.calculateEffectiveSpeed(raw, heldItem = HeldItem.CHOICE_SCARF))
        assertEquals(100, MainlineMechanics.calculateEffectiveSpeed(raw, isParalyzed = true))
        assertEquals(400, MainlineMechanics.calculateEffectiveSpeed(raw, hasTailwind = true))
        assertEquals(300, MainlineMechanics.calculateEffectiveSpeed(raw, heldItem = HeldItem.CHOICE_SCARF, isParalyzed = true, hasTailwind = true))
    }

    @Test
    fun battleEngine_focusSashSurvivesFatalHitAtOneHp() {
        val nukeMove = BattleMoveSlot("flare-blitz", "Flare Blitz", PokeType.FIRE, MoveCategory.PHYSICAL, 200, 100, 15, 15)
        val weakMove = BattleMoveSlot("splash", "Splash", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 40, 40)

        val unitA = BattleUnit(
            pokemonId = 6, name = "Charizard", types = listOf(PokeType.FIRE), level = 100,
            nature = Nature.ADAMANT, ability = "Blaze", baseStats = StatsBlock(78, 160, 78, 109, 85, 100),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock(atk = 252, spe = 252), moves = listOf(nukeMove),
            currentHp = 297, heldItem = HeldItem.CHOICE_BAND
        )
        val unitB = BattleUnit(
            pokemonId = 1, name = "Bulbasaur", types = listOf(PokeType.GRASS), level = 50,
            nature = Nature.HARDY, ability = "Overgrow", baseStats = StatsBlock(45, 49, 49, 65, 65, 45),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS, moves = listOf(weakMove),
            currentHp = 120, heldItem = HeldItem.FOCUS_SASH
        )
        val arena = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(unitA)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(unitB)),
            field = BattleFieldState(),
            isBattleActive = true
        )

        val after = BattleEngine.resolveTurn(
            state = arena,
            actionA = BattleAction.UseMove(0),
            actionB = BattleAction.UseMove(0),
            random = Random(42)
        )
        val bAfter = after.sideB.activeUnit!!
        assertEquals(1, bAfter.currentHp)
        assertTrue(bAfter.itemConsumed)
        assertEquals(2, after.field.turnNumber)
    }

    @Test
    fun stealthRockAndSpikes_followMainlineFractionsAndImmunities() {
        assertEquals(150, MainlineMechanics.stealthRockDamage(300, listOf(PokeType.FIRE, PokeType.FLYING)))
        assertEquals(75, MainlineMechanics.stealthRockDamage(300, listOf(PokeType.FIRE)))
        assertEquals(37, MainlineMechanics.stealthRockDamage(300, listOf(PokeType.NORMAL)))
        assertEquals(18, MainlineMechanics.stealthRockDamage(300, listOf(PokeType.STEEL)))
        assertEquals(0, MainlineMechanics.stealthRockDamage(300, listOf(PokeType.FIRE, PokeType.FLYING), ignoresHazards = true))

        assertEquals(37, MainlineMechanics.spikesDamage(300, 1, listOf(PokeType.NORMAL)))
        assertEquals(50, MainlineMechanics.spikesDamage(300, 2, listOf(PokeType.NORMAL)))
        assertEquals(75, MainlineMechanics.spikesDamage(300, 3, listOf(PokeType.NORMAL)))
        assertEquals(0, MainlineMechanics.spikesDamage(300, 3, listOf(PokeType.FLYING)))
        assertEquals(0, MainlineMechanics.spikesDamage(300, 3, listOf(PokeType.GHOST), ability = "Levitate"))
    }

    @Test
    fun damageCalc_doublesSpreadAbilitiesAndHazardChip() {
        val atk = StatsBlock(150, 180, 100, 100, 100, 120)
        val def = StatsBlock(200, 80, 100, 80, 100, 90)
        val single = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.GROUND), def, listOf(PokeType.FIRE), PokeType.GROUND, MoveCategory.PHYSICAL, 100)
        val spread = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.GROUND), def, listOf(PokeType.FIRE), PokeType.GROUND, MoveCategory.PHYSICAL, 100, isSpreadMove = true, isDoubles = true)
        assertTrue(spread.spreadApplied)
        assertTrue(spread.maxDamage < single.maxDamage)

        val vsMultiscale = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.GROUND), def, listOf(PokeType.DRAGON), PokeType.GROUND, MoveCategory.PHYSICAL, 60, defenderAbility = "Multiscale", defenderAtFullHp = true)
        val normalHit = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.GROUND), def, listOf(PokeType.DRAGON), PokeType.GROUND, MoveCategory.PHYSICAL, 60)
        assertTrue(vsMultiscale.maxDamage < normalHit.maxDamage)

        val withTech = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.NORMAL), def, listOf(PokeType.NORMAL), PokeType.NORMAL, MoveCategory.PHYSICAL, 60, attackerAbility = "Technician")
        assertTrue(withTech.maxDamage > normalHit.maxDamage)

        val withoutChip = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.GROUND), StatsBlock(240, 80, 100, 80, 100, 90), listOf(PokeType.FIRE), PokeType.GROUND, MoveCategory.PHYSICAL, 80)
        val withChip = MainlineMechanics.calculateDamage(50, atk, listOf(PokeType.GROUND), StatsBlock(240, 80, 100, 80, 100, 90), listOf(PokeType.FIRE), PokeType.GROUND, MoveCategory.PHYSICAL, 80, priorResidualDamage = 60)
        assertTrue(withChip.ohkoChancePct >= withoutChip.ohkoChancePct)
    }

    @Test
    fun battleEngine_switchInHazardsIntimidateProtectAndRecoil() {
        val protect = BattleMoveSlot("protect", "Protect", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, 10, priority = 4)
        val braveBird = BattleMoveSlot("brave-bird", "Brave Bird", PokeType.FLYING, MoveCategory.PHYSICAL, 120, 100, 15, 15)
        val splash = BattleMoveSlot("splash", "Splash", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 40, 40)

        val leadA = BattleUnit(149, "Dragonite", listOf(PokeType.DRAGON, PokeType.FLYING), 50, Nature.ADAMANT, "Multiscale", StatsBlock(91, 134, 95, 100, 100, 80), StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(braveBird), 166)
        val intimA = BattleUnit(727, "Incineroar", listOf(PokeType.FIRE, PokeType.DARK), 50, Nature.CAREFUL, "Intimidate", StatsBlock(95, 115, 90, 80, 90, 60), StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(splash), 170)
        val foeB = BattleUnit(25, "Pikachu", listOf(PokeType.ELECTRIC), 50, Nature.JOLLY, "Static", StatsBlock(35, 55, 40, 50, 50, 90), StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(protect), 110)

        val start = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(leadA, intimA), hazards = SideHazards(stealthRock = true)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(foeB)),
            field = BattleFieldState(),
            isBattleActive = true
        )

        // Turn 1: Dragonite switches into Incineroar (takes Stealth Rock, lowers Pikachu's Atk via Intimidate)
        val afterSwitch = BattleEngine.resolveTurn(start, BattleAction.SwitchTo(1), BattleAction.UseMove(0), Random(7))
        assertTrue(afterSwitch.sideA.activeUnit!!.currentHp < afterSwitch.sideA.activeUnit!!.maxHp)
        assertEquals(-1, afterSwitch.sideB.activeUnit!!.stageAtk)

        // Turn 2: Protect blocks Brave Bird completely in Singles
        val start2 = BattleArenaState(
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(leadA)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(foeB)),
            field = BattleFieldState(),
            isBattleActive = true
        )
        val afterProtect = BattleEngine.resolveTurn(start2, BattleAction.UseMove(0), BattleAction.UseMove(0), Random(7))
        assertEquals(foeB.maxHp, afterProtect.sideB.activeUnit!!.currentHp)
    }

    @Test
    fun battleEngine_doubles2v2ResolvesAllFourSlotsAndSturdy() {
        val eq = BattleMoveSlot("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100, 10, 10)
        val splash = BattleMoveSlot("splash", "Splash", PokeType.NORMAL, MoveCategory.STATUS, null, 100, 40, 40)
        val a1 = BattleUnit(445, "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), 50, Nature.JOLLY, "Rough Skin", StatsBlock(108, 130, 95, 80, 85, 102), StatsBlock.MAX_IVS, StatsBlock(atk = 252, spe = 252), listOf(eq), 183)
        val a2 = BattleUnit(727, "Incineroar", listOf(PokeType.FIRE, PokeType.DARK), 50, Nature.CAREFUL, "Intimidate", StatsBlock(95, 115, 90, 80, 90, 60), StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(splash), 170)
        val b1 = BattleUnit(227, "Skarmory", listOf(PokeType.STEEL, PokeType.FLYING), 50, Nature.IMPISH, "Sturdy", StatsBlock(65, 80, 140, 40, 70, 70), StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(splash), 140)
        val b2 = BattleUnit(462, "Magnezone", listOf(PokeType.ELECTRIC, PokeType.STEEL), 50, Nature.MODEST, "Sturdy", StatsBlock(70, 70, 115, 130, 90, 60), StatsBlock.MAX_IVS, StatsBlock.ZERO_EVS, listOf(splash), 145)

        val state = BattleArenaState(
            format = BattleFormat.DOUBLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(a1, a2), activeIndex = 0, activeIndex2 = 1),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(b1, b2), activeIndex = 0, activeIndex2 = 1),
            field = BattleFieldState(),
            isBattleActive = true
        )
        val actions = mapOf(
            BattleSlotId.A1 to BattleAction.UseMove(0),
            BattleSlotId.A2 to BattleAction.UseMove(0),
            BattleSlotId.B1 to BattleAction.UseMove(0),
            BattleSlotId.B2 to BattleAction.UseMove(0)
        )
        val after = BattleEngine.resolveTurn(state, actions, Random(1))
        // Sturdy saves Magnezone from 4x Earthquake at 1 HP; Skarmory is Flying immune
        assertEquals(b1.maxHp, after.sideB.unitFor(0)!!.currentHp)
        assertEquals(1, after.sideB.unitFor(1)!!.currentHp)
        assertEquals(2, after.field.turnNumber)
    }

    @Test
    fun competitivePresets_areLegalForCuratedAndAutoSpecies() {
        val sampleIds = listOf(6, 94, 248, 445, 727, 887, 983, 987, 1000, 1, 25, 150, 500)
        sampleIds.forEach { id ->
            val presets = CompetitivePresets.presetsFor(id, StatsBlock(80, 100, 80, 90, 80, 95), PokeType.FIRE)
            assertTrue("Expected presets for #$id", presets.isNotEmpty())
            presets.forEach { p ->
                assertTrue("${p.label} exceeds 508 total EVs", p.evs.total <= 508)
                assertTrue("${p.label} has EV > 252", listOf(p.evs.hp, p.evs.atk, p.evs.def, p.evs.spa, p.evs.spd, p.evs.spe).all { it in 0..252 })
            }
        }
    }
}

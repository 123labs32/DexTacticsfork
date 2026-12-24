package com.example

import com.example.domain.CalcExtensions
import com.example.domain.DiceAdvantage
import com.example.domain.DiceDie
import com.example.domain.DiceEngine
import com.example.domain.DiceRollRequest
import com.example.domain.DsChiptuneWaveform
import com.example.domain.DsSfxType
import com.example.domain.GmEncounterCategory
import com.example.domain.GmEncounterCodec
import com.example.domain.GmEncounterSlot
import com.example.domain.HeldItem
import com.example.domain.InitiativeOrder
import com.example.domain.InitiativeStatus
import com.example.domain.InitiativeUnit
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.StatsBlock
import com.example.domain.SynergyGrade
import com.example.domain.TeamAnalyzer
import com.example.domain.TeamCoverageExtensions
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.Terrain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AllOutUpgradeTest {

    @Test
    fun calcExtensions_exactKoDpFactorsHazardsAndRecovery() {
        val guaranteed2Hko = CalcExtensions.computeExtendedKo(
            rolls = List(16) { 60 },
            defenderMaxHp = 100
        )
        assertEquals(0, guaranteed2Hko.ohkoChancePct)
        assertEquals(100, guaranteed2Hko.twoHitKoChancePct)

        // Entry hazard lowers start HP so 60 dmg now OHKOs? 100 - 50 = 50 <= 60
        val hazardOhko = CalcExtensions.computeExtendedKo(
            rolls = List(16) { 60 },
            defenderMaxHp = 100,
            entryHazardDamage = 50
        )
        assertEquals(100, hazardOhko.ohkoChancePct)
        assertEquals(50, hazardOhko.effectiveStartHp)

        // Leftovers heals 6 HP per turn, turning 51 dmg into non-2HKO? 100 - 51 = 49 + 6 = 55 - 51 = 4
        val savedByLefties = CalcExtensions.computeExtendedKo(
            rolls = List(16) { 51 },
            defenderMaxHp = 100,
            endOfTurnRecovery = CalcExtensions.leftoversRecovery(100, HeldItem.LEFTOVERS)
        )
        assertEquals(0, savedByLefties.twoHitKoChancePct)
        assertEquals(100, savedByLefties.threeHitKoChancePct)

        assertEquals(0, CalcExtensions.sandstormChip(160, listOf(PokeType.GROUND), "Rough Skin"))
        assertEquals(10, CalcExtensions.sandstormChip(160, listOf(PokeType.WATER), "Swift Swim"))
        assertEquals(0, CalcExtensions.grassyTerrainRecovery(160, Terrain.GRASSY, listOf(PokeType.FLYING)))
        assertEquals(10, CalcExtensions.grassyTerrainRecovery(160, Terrain.GRASSY, listOf(PokeType.GRASS)))
    }

    @Test
    fun calcExtensions_speedMatrixAndEvSolver() {
        val rows = CalcExtensions.buildSpeedScenarioMatrix(attackerRawSpe = 150, defenderRawSpe = 180, trickRoom = false)
        assertFalse(rows.first { it.label == "RAW" }.attackerMovesFirst)
        assertTrue(rows.first { it.label == "ATK SCARF" }.attackerMovesFirst)
        assertTrue(rows.first { it.label == "ATK WIND" }.attackerMovesFirst)

        val trRows = CalcExtensions.buildSpeedScenarioMatrix(attackerRawSpe = 150, defenderRawSpe = 180, trickRoom = true)
        assertTrue(trRows.first { it.label == "RAW" }.attackerMovesFirst)

        val evResult = CalcExtensions.computeEvsToOutspeed(
            baseSpeed = 100,
            level = 50,
            nature = Nature.JOLLY,
            ivSpe = 31,
            targetEffectiveSpeed = 150
        )
        assertNotNull(evResult.neededEvs)
        val needed = evResult.neededEvs!!
        assertTrue(needed in 0..252)
        assertTrue(needed % 4 == 0)
    }

    @Test
    fun dsChiptuneWaveform_synthesizesValidBoundedPcmForEverySfx() {
        DsSfxType.entries.forEach { sfx ->
            val pcm = DsChiptuneWaveform.synthesize(sfx)
            assertTrue("Expected non-empty PCM for $sfx", pcm.isNotEmpty())
            assertTrue("Expected audible peak for $sfx", pcm.any { it.toInt() != 0 })
        }
    }

    @Test
    fun diceEngine_handlesAdvantageDisadvantageAndDcChecks() {
        val adv = DiceEngine.roll(
            DiceRollRequest(die = DiceDie.D20, count = 1, modifier = 5, advantage = DiceAdvantage.ADVANTAGE, targetDc = 15),
            rng = Random(42)
        )
        assertEquals(1, adv.keptRolls.size)
        assertEquals(1, adv.droppedRolls.size)
        assertTrue(adv.keptRolls.first() >= adv.droppedRolls.first())
        assertEquals(adv.keptRolls.first() + 5, adv.total)
        assertEquals(adv.total >= 15, adv.dcPassed)

        val dis = DiceEngine.roll(
            DiceRollRequest(die = DiceDie.D12, count = 2, advantage = DiceAdvantage.DISADVANTAGE),
            rng = Random(99)
        )
        assertTrue(dis.keptRolls.sum() <= dis.droppedRolls.sum())
    }

    @Test
    fun gmEncounterCodec_roundTripsSlotsAndComputesCr() {
        val slots = listOf(
            GmEncounterSlot(445, "Garchomp", 48, "Boss"),
            GmEncounterSlot(448, "Lucario", 45, "Flank")
        )
        val json = GmEncounterCodec.serializeSlots(slots)
        val restored = GmEncounterCodec.parseSlots(json)
        assertEquals(slots, restored)

        val wildCr = GmEncounterCodec.computeCr(slots, 46, GmEncounterCategory.WILD)
        val bossCr = GmEncounterCodec.computeCr(slots, 46, GmEncounterCategory.BOSS)
        assertTrue(bossCr > wildCr)
    }

    @Test
    fun initiativeOrder_sortsAndWrapsWithTrickRoom() {
        val units = listOf(
            InitiativeUnit(1, "Slowking", 199, 50, 30, 50, 170, 170, sortOrder = 0, isActiveTurn = true),
            InitiativeUnit(2, "Dragapult", 887, 50, 142, 213, 163, 163, sortOrder = 1),
            InitiativeUnit(3, "Garchomp", 445, 50, 102, 169, 183, 183, status = InitiativeStatus.PAR, sortOrder = 2)
        )
        val normal = InitiativeOrder.sort(units, trickRoom = false)
        assertEquals(2L, normal.first().id) // Dragapult fastest
        assertEquals(1L, normal.last().id)  // Slowking slowest

        val tr = InitiativeOrder.sort(units, trickRoom = true)
        assertEquals(1L, tr.first().id) // Slowking fastest in Trick Room

        val nextId = InitiativeOrder.stepTurn(normal, forward = true)
        assertEquals(2L, nextId) // wraps from last (Slowking id=1) back to index 0 (Dragapult id=2)
    }

    @Test
    fun teamCoverageExtensions_matrixAutoFixAndShowdownValidation() {
        val team = TeamWithMembers(
            id = 1L,
            name = "Double Ground",
            notes = "",
            updatedAt = 1L,
            members = listOf(
                TeamMemberModel(
                    id = 10L, teamId = 1L, pokemonId = 445, apiName = "garchomp", speciesName = "Garchomp",
                    nickname = "", level = 50, nature = Nature.JOLLY, ability = "Rough Skin",
                    heldItem = "focus_sash", teraType = null, types = listOf(PokeType.DRAGON, PokeType.GROUND),
                    baseStats = StatsBlock(108, 130, 95, 80, 85, 102),
                    ivs = StatsBlock.MAX_IVS, evs = StatsBlock(4, 252, 0, 0, 0, 252),
                    moveApiNames = listOf("earthquake"), currentHp = 183, slotOrder = 0
                ),
                TeamMemberModel(
                    id = 11L, teamId = 1L, pokemonId = 330, apiName = "flygon", speciesName = "Flygon",
                    nickname = "", level = 50, nature = Nature.JOLLY, ability = "Levitate",
                    heldItem = "choice_scarf", teraType = null, types = listOf(PokeType.GROUND, PokeType.DRAGON),
                    baseStats = StatsBlock(80, 100, 80, 80, 80, 100),
                    ivs = StatsBlock.MAX_IVS, evs = StatsBlock(4, 252, 0, 0, 0, 252),
                    moveApiNames = listOf("earthquake"), currentHp = 155, slotOrder = 1
                )
            )
        )
        val report = TeamAnalyzer.analyze(team)
        val matrix = TeamCoverageExtensions.buildMatrix(team, report)
        assertEquals(18, matrix.rows.size)
        assertTrue("Both dragons should be weak to Ice", PokeType.ICE in matrix.unresistedTypes)
        assertTrue(matrix.synergyGrade in SynergyGrade.entries)

        val pool = listOf(
            PokemonSummary(212, "scizor", "Scizor", listOf(PokeType.BUG, PokeType.STEEL), true, 500, StatsBlock(70, 130, 100, 55, 80, 65)),
            PokemonSummary(149, "dragonite", "Dragonite", listOf(PokeType.DRAGON, PokeType.FLYING), true, 600, StatsBlock(91, 134, 95, 100, 100, 80))
        )
        val fixes = TeamCoverageExtensions.findAutoFixCandidates(team, matrix, pool)
        assertEquals(212, fixes.first().pokemon.id) // Scizor resists Ice & Fairy

        val validPaste = """
            Garchomp @ Focus Sash
            Ability: Rough Skin
            EVs: 252 Atk / 252 Spe / 4 HP
            Jolly Nature
            - Earthquake
            - Dragon Claw
        """.trimIndent()
        val parsedOk = TeamCoverageExtensions.validateAndParseShowdown(validPaste)
        assertFalse(parsedOk.hasErrors)
        assertEquals(1, parsedOk.sets.size)

        val emptyReport = TeamCoverageExtensions.validateAndParseShowdown("")
        assertTrue(emptyReport.hasErrors)
    }
}

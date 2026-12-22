package com.example

import com.example.domain.HeldItem
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonGender
import com.example.domain.QrMatrixEncoder
import com.example.domain.ShowdownCodec
import com.example.domain.StatsBlock
import com.example.domain.TeamAnalyzer
import com.example.domain.TeamMemberModel
import com.example.domain.TeamRulesetClause
import com.example.domain.TeamWithMembers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4TeamBuilderTest {

    private fun sampleMember(
        id: Long,
        pokemonId: Int,
        name: String,
        types: List<PokeType>,
        item: HeldItem = HeldItem.NONE,
        moves: List<String> = listOf("earthquake", "stealth-rock", "rapid-spin", "protect"),
        evs: StatsBlock = StatsBlock(4, 252, 0, 0, 0, 252),
        speBase: Int = 102
    ) = TeamMemberModel(
        id = id,
        teamId = 1L,
        pokemonId = pokemonId,
        apiName = name.lowercase(),
        speciesName = name,
        nickname = "",
        level = 50,
        nature = Nature.JOLLY,
        ability = "Sand Veil",
        heldItem = item.id,
        teraType = PokeType.GROUND,
        types = types,
        baseStats = StatsBlock(108, 130, 95, 80, 85, speBase),
        ivs = StatsBlock.MAX_IVS,
        evs = evs,
        moveApiNames = moves,
        currentHp = 184,
        slotOrder = id.toInt(),
        gender = PokemonGender.MALE,
        isShiny = true
    )

    @Test
    fun showdownCodec_roundTripPreservesAllFields() {
        val paste = """
            Chomp (Garchomp) (M) @ Focus Sash
            Ability: Rough Skin
            Level: 50
            Shiny: Yes
            Tera Type: Steel
            EVs: 4 HP / 252 Atk / 252 Spe
            Jolly Nature
            IVs: 0 SpA
            - Earthquake
            - Dragon Claw
            - Swords Dance
            - Protect
        """.trimIndent()

        val parsed = ShowdownCodec.parseTeam(paste)
        assertEquals(1, parsed.size)
        val set = parsed.first()
        assertEquals("Garchomp", set.speciesName)
        assertEquals("Chomp", set.nickname)
        assertEquals(PokemonGender.MALE, set.gender)
        assertEquals("Focus Sash", set.heldItemName)
        assertEquals(HeldItem.FOCUS_SASH, ShowdownCodec.matchHeldItem(set.heldItemName))
        assertEquals("Rough Skin", set.abilityName)
        assertEquals(50, set.level)
        assertTrue(set.isShiny)
        assertEquals(PokeType.STEEL, set.teraType)
        assertEquals(Nature.JOLLY, set.nature)
        assertEquals(252, set.evs.atk)
        assertEquals(0, set.ivs.spa)
        assertEquals(4, set.moveNames.size)

        val member = sampleMember(1L, 445, "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), HeldItem.FOCUS_SASH).copy(
            nickname = "Chomp", ability = "Rough Skin", teraType = PokeType.STEEL,
            moveApiNames = listOf("earthquake", "dragon-claw", "swords-dance", "protect")
        )
        val exported = ShowdownCodec.exportMember(member)
        assertTrue(exported.contains("Chomp (Garchomp) (M) @ Focus Sash"))
        assertTrue(exported.contains("Shiny: Yes"))
        assertTrue(exported.contains("Tera Type: Steel"))
        assertTrue(exported.contains("Jolly Nature"))
    }

    @Test
    fun teamAnalyzer_detectsClausesHazardsRolesAndSuggestions() {
        val m1 = sampleMember(1L, 445, "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), HeldItem.CHOICE_SCARF, listOf("earthquake", "stealth-rock"), speBase = 102)
        val m2 = sampleMember(2L, 445, "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), HeldItem.CHOICE_SCARF, listOf("dragon-claw", "protect"), evs = StatsBlock(252, 252, 100, 0, 0, 0), speBase = 102)
        val team = TeamWithMembers(1L, "Test", "", 0L, listOf(m1, m2))

        val vgc = TeamAnalyzer.analyze(team, TeamRulesetClause.VGC_OPEN)
        assertTrue(vgc.legalityWarnings.any { it.clause == "Species Clause" })
        assertTrue(vgc.legalityWarnings.any { it.clause == "Item Clause" })
        assertTrue(vgc.legalityWarnings.any { it.clause == "EV Limit" })
        assertTrue(vgc.hazardSetters.contains("Garchomp"))
        assertTrue(vgc.hazardRemovers.isEmpty())
        assertTrue(vgc.suggestions.isNotEmpty())
        assertTrue(vgc.suggestions.all { it.reason.isNotBlank() })

        val casual = TeamAnalyzer.analyze(team, TeamRulesetClause.CASUAL)
        assertFalse(casual.legalityWarnings.any { it.clause == "Species Clause" })
    }

    @Test
    fun teamAnalyzer_benchmarksWork() {
        val fast = TeamAnalyzer.evaluateOutspeedBenchmark(200, 169, "Garchomp")
        assertTrue(fast.passes)
        val slow = TeamAnalyzer.evaluateOutspeedBenchmark(120, 169, "Garchomp")
        assertFalse(slow.passes)

        val tank = TeamAnalyzer.evaluateSurvivalBenchmark(210, 150, listOf(PokeType.STEEL), attackerStat = 180, movePower = 100, moveType = PokeType.NORMAL, label = "Body Slam")
        assertTrue(tank.passes)
    }

    @Test
    fun qrMatrixEncoder_generatesValidSquareMatrixWithFinderPatterns() {
        val shortQr = QrMatrixEncoder.encode("DexTactics:Sample Team")
        assertEquals(shortQr.size, shortQr[0].size)
        assertTrue(shortQr.size >= 21)
        // Top-left finder corners must be dark
        assertTrue(shortQr[0][0])
        assertTrue(shortQr[0][6])
        assertTrue(shortQr[6][0])
        assertTrue(shortQr[3][3])

        val multiBlockQr = QrMatrixEncoder.encode("A".repeat(160))
        assertEquals(multiBlockQr.size, multiBlockQr[0].size)
        assertTrue(multiBlockQr.size >= 41) // version >= 6
    }
}

package com.example

import com.example.domain.BattleFieldState
import com.example.domain.BattleMoveHelpers
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleUnit
import com.example.domain.BreedingAndShinyEngine
import com.example.domain.GmCardQrCodec
import com.example.domain.GmEncounterCard
import com.example.domain.GmEncounterCategory
import com.example.domain.GmEncounterSlot
import com.example.domain.GymLeagueEngine
import com.example.domain.HeldItem
import com.example.domain.InvestmentMode
import com.example.domain.MajorStatus
import com.example.domain.MetaGauntlet
import com.example.domain.MoveCategory
import com.example.domain.MoveEffectsCatalog
import com.example.domain.MultiCalcAndOptimizer
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.ShinyHuntMethod
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.Terrain
import com.example.domain.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextGenExpansionTest {

    private fun testUnit(
        id: Int = 445,
        name: String = "Garchomp",
        types: List<PokeType> = listOf(PokeType.DRAGON, PokeType.GROUND),
        item: HeldItem = HeldItem.NONE,
        status: MajorStatus = MajorStatus.NONE,
        level: Int = 50,
        hp: Int = 183,
        stageDef: Int = 0
    ): BattleUnit {
        return BattleUnit(
            pokemonId = id,
            name = name,
            types = types,
            level = level,
            nature = Nature.JOLLY,
            ability = "Rough Skin",
            baseStats = StatsBlock(108, 130, 95, 80, 85, 102),
            ivs = StatsBlock.MAX_IVS,
            evs = StatsBlock(hp = 4, atk = 252, spe = 252),
            moves = emptyList(),
            currentHp = hp,
            heldItem = item,
            status = status,
            stageDef = stageDef
        )
    }

    @Test
    fun battleMoveHelpers_weatherBall_freezeDry_knockOff_storedPower() {
        val wb = BattleMoveSlot(
            apiName = "weather-ball",
            displayName = "Weather Ball",
            type = PokeType.NORMAL,
            category = MoveCategory.SPECIAL,
            power = 50,
            accuracy = 100,
            maxPp = 10,
            currentPp = 10,
            priority = 0
        )
        val sunField = BattleFieldState(weather = Weather.SUN)
        val rainField = BattleFieldState(weather = Weather.RAIN)
        val atk = testUnit()
        val defItem = testUnit(id = 149, name = "Dragonite", item = HeldItem.LEFTOVERS)

        assertEquals(PokeType.FIRE, BattleMoveHelpers.resolveEffectiveMoveType(wb, sunField))
        assertEquals(PokeType.WATER, BattleMoveHelpers.resolveEffectiveMoveType(wb, rainField))
        assertEquals(100, BattleMoveHelpers.resolveEffectivePower(wb, atk, defItem, sunField))

        val freezeDry = MoveEffectsCatalog.curatedSpec("freeze-dry")!!
        val effWaterFlying = BattleMoveHelpers.adjustedTypeEffectiveness(
            baseEff = 2.0,
            moveSpec = freezeDry,
            defenderTypes = listOf(PokeType.WATER, PokeType.FLYING)
        )
        assertEquals(4.0, effWaterFlying, 0.001)

        val knockOff = BattleMoveSlot(
            apiName = "knock-off",
            displayName = "Knock Off",
            type = PokeType.DARK,
            category = MoveCategory.PHYSICAL,
            power = 65,
            accuracy = 100,
            maxPp = 20,
            currentPp = 20,
            priority = 0
        )
        assertEquals(97, BattleMoveHelpers.resolveEffectivePower(knockOff, atk, defItem, BattleFieldState()))
        assertEquals(65, BattleMoveHelpers.resolveEffectivePower(knockOff, atk, atk, BattleFieldState()))

        val seismic = BattleMoveSlot(
            apiName = "seismic-toss",
            displayName = "Seismic Toss",
            type = PokeType.FIGHTING,
            category = MoveCategory.PHYSICAL,
            power = null,
            accuracy = 100,
            maxPp = 20,
            currentPp = 20,
            priority = 0
        )
        assertEquals(50, BattleMoveHelpers.fixedDamageOverride(seismic, atk, defItem))

        val tp = BattleMoveSlot(
            apiName = "terrain-pulse",
            displayName = "Terrain Pulse",
            type = PokeType.NORMAL,
            category = MoveCategory.SPECIAL,
            power = 50,
            accuracy = 100,
            maxPp = 10,
            currentPp = 10,
            priority = 0
        )
        assertEquals(PokeType.GRASS, BattleMoveHelpers.resolveEffectiveMoveType(tp, BattleFieldState(terrain = Terrain.GRASSY)))
        assertEquals(100, BattleMoveHelpers.resolveEffectivePower(tp, atk, defItem, BattleFieldState(terrain = Terrain.GRASSY)))
    }

    @Test
    fun multiCalcAndBulkOptimizer_classicEvAndChampionsSp() {
        assertEquals(0, MultiCalcAndOptimizer.spToEv(0))
        assertEquals(252, MultiCalcAndOptimizer.spToEv(32))
        assertEquals(32, MultiCalcAndOptimizer.evToSp(252))

        val member = TeamMemberModel(
            id = 1L,
            teamId = 1L,
            pokemonId = 445,
            apiName = "garchomp",
            speciesName = "Garchomp",
            nickname = "Chomp",
            level = 50,
            nature = Nature.JOLLY,
            ability = "Rough Skin",
            heldItem = HeldItem.LEFTOVERS.id,
            types = listOf(PokeType.DRAGON, PokeType.GROUND),
            baseStats = StatsBlock(108, 130, 95, 80, 85, 102),
            ivs = StatsBlock.MAX_IVS,
            evs = StatsBlock(hp = 4, atk = 252, spe = 252),
            moveApiNames = listOf("earthquake"),
            currentHp = 183,
            slotOrder = 0
        )
        val threats = MetaGauntlet.threats.take(3)
        val cells = MultiCalcAndOptimizer.evaluateSquadVsThreats(listOf(member), threats)
        assertEquals(3, cells.size)

        val optEv = MultiCalcAndOptimizer.optimizeDefensiveBulk(
            defenderBase = member.baseStats,
            defenderTypes = member.types,
            defenderNature = Nature.IMPISH,
            defenderLevel = 50,
            defenderItem = HeldItem.LEFTOVERS,
            defenderAbility = "Rough Skin",
            attackerLevel = 50,
            attackerStats = threats.first().statsAt50,
            attackerTypes = threats.first().types,
            attackerItem = threats.first().heldItem,
            attackerAbility = threats.first().ability,
            moveType = threats.first().types.first(),
            moveCategory = MoveCategory.PHYSICAL,
            movePower = 80,
            hitsToSurvive = 2,
            mode = InvestmentMode.CLASSIC_EV
        )
        assertTrue(optEv.totalInvestmentUsed <= 510)

        val optSp = MultiCalcAndOptimizer.optimizeDefensiveBulk(
            defenderBase = member.baseStats,
            defenderTypes = member.types,
            defenderNature = Nature.IMPISH,
            defenderLevel = 50,
            defenderItem = HeldItem.LEFTOVERS,
            defenderAbility = "Rough Skin",
            attackerLevel = 50,
            attackerStats = threats.first().statsAt50,
            attackerTypes = threats.first().types,
            attackerItem = threats.first().heldItem,
            attackerAbility = threats.first().ability,
            moveType = threats.first().types.first(),
            moveCategory = MoveCategory.PHYSICAL,
            movePower = 80,
            hitsToSurvive = 2,
            mode = InvestmentMode.CHAMPIONS_SP
        )
        assertTrue(optSp.optimalHpInvestment in 0..32)
        assertTrue(optSp.optimalDefInvestment in 0..32)
    }

    @Test
    fun breedingAndShinyEngine_compatibilityAndOdds() {
        val ditto = PokemonSummary(132, "ditto", "Ditto", listOf(PokeType.NORMAL))
        val charizard = PokemonSummary(6, "charizard", "Charizard", listOf(PokeType.FIRE, PokeType.FLYING))
        val dragonite = PokemonSummary(149, "dragonite", "Dragonite", listOf(PokeType.DRAGON, PokeType.FLYING))

        assertTrue(BreedingAndShinyEngine.checkCompatibility(charizard, ditto).compatible)
        assertFalse(BreedingAndShinyEngine.checkCompatibility(ditto, ditto).compatible)
        assertTrue(BreedingAndShinyEngine.checkCompatibility(charizard, dragonite).compatible)

        val odds = BreedingAndShinyEngine.computeShinyOdds(ShinyHuntMethod.MASUDA, charmActive = true, currentCount = 512)
        assertTrue(odds.denominator in 500..520)
        assertTrue(odds.cumulativeChancePct > 60.0)
        assertTrue(BreedingAndShinyEngine.ivInheritanceSummary(true, true, "Spe").contains("5 IVs"))
    }

    @Test
    fun gmCardQrCodec_roundTripAndValidation() {
        val card = GmEncounterCard(
            id = "c1",
            title = "Mt. Coronet Boss",
            category = GmEncounterCategory.BOSS,
            regionName = "Sinnoh",
            biomeTag = "Peak",
            weatherTag = "Snow",
            targetLevel = 52,
            crScore = 9,
            notes = "Bring fire types",
            lootText = "Master Ball",
            slots = listOf(
                GmEncounterSlot(445, "Garchomp", 52, "Ace"),
                GmEncounterSlot(448, "Lucario", 50, "Lead")
            ),
            updatedAt = 100L
        )
        val encoded = GmCardQrCodec.encode(card)
        assertTrue(encoded.startsWith("DT1|"))
        val matrix = GmCardQrCodec.encodeQrMatrix(card)
        assertTrue(matrix.isNotEmpty() && matrix.size == matrix[0].size)

        val decoded = GmCardQrCodec.decode(encoded).getOrThrow()
        assertEquals(card.title, decoded.title)
        assertEquals(card.category, decoded.category)
        assertEquals(2, decoded.slots.size)
        assertEquals(445, decoded.slots[0].pokemonId)

        assertTrue(GmCardQrCodec.decode("BAD|HEADER|STUFF").isFailure)
        assertTrue(GmCardQrCodec.decode("DT1|NoSlots|BOSS|Kanto|Grass|Clear|50|||").isFailure)
    }

    @Test
    fun gymLeagueEngine_defaultBracketAndLevelCaps() {
        val bracket = GymLeagueEngine.generateDefaultBracket("kanto")
        assertEquals(13, bracket.size)
        assertTrue(GymLeagueEngine.isNodeUnlocked(bracket, bracket[0]))
        assertFalse(GymLeagueEngine.isNodeUnlocked(bracket, bracket[1]))
        assertEquals(bracket[0].levelCap, GymLeagueEngine.nextLevelCap(bracket))

        val afterFirst = bracket.mapIndexed { idx, n -> if (idx == 0) n.copy(cleared = true) else n }
        assertTrue(GymLeagueEngine.isNodeUnlocked(afterFirst, afterFirst[1]))
        assertEquals(afterFirst[1].levelCap, GymLeagueEngine.nextLevelCap(afterFirst))
    }
}

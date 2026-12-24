package com.example

import com.example.domain.AiDifficulty
import com.example.domain.BattleAction
import com.example.domain.BattleAi
import com.example.domain.BattleArenaState
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleRngState
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.DsPixelChunkRasterizer
import com.example.domain.GlobeLayerMode
import com.example.domain.HdPlanetTextureBaker
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PlanetarySettings
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.StatsBlock
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Zero-regression checks for the ultra optimization pass:
 * flat O(1) type matrix, tightened HARD Battle AI, pooled HD texture baker, and pooled pixel rasterizer.
 */
class OptimizationZeroRegressionTest {

    private val sampleDex = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535)
    )

    private fun sampleWorld(seed: Long) = WorldAtlasGenerator.generateWorld(
        TtrpgWorldConfig(
            worldName = "OptWorld-$seed",
            regionCount = 3,
            seed = seed,
            sizePreset = RegionSizePreset.COMPACT,
            allowedGenerations = setOf(1)
        ),
        sampleDex
    )

    @Test
    fun flatTypeMatrixMatchesExpectedSingleDualDupImmunityQuadAndTripleMatchups() {
        // Empty defender
        assertEquals(1.0, MainlineMechanics.effectiveness(PokeType.FIRE, emptyList()), 0.0)

        // Single & duplicate-type deduplication
        assertEquals(2.0, MainlineMechanics.effectiveness(PokeType.ELECTRIC, listOf(PokeType.WATER)), 0.0)
        assertEquals(2.0, MainlineMechanics.effectiveness(PokeType.ELECTRIC, listOf(PokeType.WATER, PokeType.WATER)), 0.0)
        assertEquals(0.0, MainlineMechanics.effectiveness(PokeType.GROUND, listOf(PokeType.FLYING)), 0.0)
        assertEquals(0.0, MainlineMechanics.effectiveness(PokeType.NORMAL, listOf(PokeType.GHOST)), 0.0)
        assertEquals(0.0, MainlineMechanics.effectiveness(PokeType.GHOST, listOf(PokeType.NORMAL)), 0.0)
        assertEquals(0.0, MainlineMechanics.effectiveness(PokeType.DRAGON, listOf(PokeType.FAIRY)), 0.0)

        // Quad weak & quad resist
        assertEquals(4.0, MainlineMechanics.effectiveness(PokeType.FIRE, listOf(PokeType.GRASS, PokeType.BUG)), 0.0)
        assertEquals(4.0, MainlineMechanics.effectiveness(PokeType.GROUND, listOf(PokeType.FIRE, PokeType.STEEL)), 0.0)
        assertEquals(4.0, MainlineMechanics.effectiveness(PokeType.ICE, listOf(PokeType.DRAGON, PokeType.FLYING)), 0.0)
        assertEquals(0.25, MainlineMechanics.effectiveness(PokeType.FIRE, listOf(PokeType.WATER, PokeType.ROCK)), 0.0)
        assertEquals(0.25, MainlineMechanics.effectiveness(PokeType.GRASS, listOf(PokeType.FIRE, PokeType.STEEL)), 0.0)

        // 3-type defender path (deduplicated)
        assertEquals(8.0, MainlineMechanics.effectiveness(PokeType.FIRE, listOf(PokeType.GRASS, PokeType.BUG, PokeType.ICE)), 0.0)
        assertEquals(4.0, MainlineMechanics.effectiveness(PokeType.FIRE, listOf(PokeType.GRASS, PokeType.GRASS, PokeType.BUG)), 0.0)

        // Consistency across all 18x18 pairs
        for (atk in PokeType.entries) {
            for (def in PokeType.entries) {
                val single = MainlineMechanics.singleTypeEffectiveness(atk, def)
                val listOne = MainlineMechanics.effectiveness(atk, listOf(def))
                assertEquals(single, listOne, 0.0)
                assertTrue(single in setOf(0.0, 0.5, 1.0, 2.0))
            }
        }
    }

    private fun makeUnit(
        id: Int,
        name: String,
        types: List<PokeType>,
        moves: List<BattleMoveSlot>,
        heldItem: HeldItem = HeldItem.NONE,
        speBase: Int = 95
    ): BattleUnit = BattleUnit(
        pokemonId = id,
        name = name,
        types = types,
        level = 50,
        nature = Nature.HARDY,
        ability = "pressure",
        heldItem = heldItem,
        baseStats = StatsBlock(100, 100, 90, 100, 90, speBase),
        ivs = StatsBlock.MAX_IVS,
        evs = StatsBlock.ZERO_EVS,
        moves = moves,
        currentHp = 0
    ).let { it.copy(currentHp = it.maxHp) }

    private fun makeMove(
        apiName: String,
        name: String,
        type: PokeType,
        category: MoveCategory,
        power: Int?,
        acc: Int? = 100
    ) = BattleMoveSlot(
        apiName = apiName,
        displayName = name,
        type = type,
        category = category,
        power = power,
        accuracy = acc,
        maxPp = 15,
        currentPp = 15,
        priority = 0
    )

    @Test
    fun hardBattleAiIsDeterministicAndValidInSinglesAndDoubles() {
        val aiMain = makeUnit(
            id = 25,
            name = "Sparky",
            types = listOf(PokeType.ELECTRIC),
            heldItem = HeldItem.CHOICE_SPECS,
            moves = listOf(
                makeMove("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100),
                makeMove("thunderbolt", "Thunderbolt", PokeType.ELECTRIC, MoveCategory.SPECIAL, 90),
                makeMove("trick", "Trick", PokeType.PSYCHIC, MoveCategory.STATUS, null, null)
            )
        )
        val benchMon = makeUnit(
            id = 131,
            name = "Tide",
            types = listOf(PokeType.WATER, PokeType.ICE),
            moves = listOf(makeMove("ice-beam", "Ice Beam", PokeType.ICE, MoveCategory.SPECIAL, 90))
        )
        val foeWall = makeUnit(
            id = 242,
            name = "Wall",
            types = listOf(PokeType.WATER, PokeType.FLYING),
            heldItem = HeldItem.LEFTOVERS,
            moves = listOf(makeMove("surf", "Surf", PokeType.WATER, MoveCategory.SPECIAL, 90))
        )

        val singles = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(foeWall), activeIndex = 0),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(aiMain, benchMon), activeIndex = 0),
            field = BattleFieldState(),
            isBattleActive = true,
            rng = BattleRngState(seed = 1234L)
        )
        val (act1, rng1) = BattleAi.chooseAction(singles, BattleSlotId.B1, AiDifficulty.HARD)
        val (act2, rng2) = BattleAi.chooseAction(singles, BattleSlotId.B1, AiDifficulty.HARD)
        assertEquals(act1, act2)
        assertEquals(rng1, rng2)
        assertTrue(act1 is BattleAction.UseMove)
        assertTrue((act1 as BattleAction.UseMove).moveIndex != 0) // Never Earthquake into Flying!

        val doubles = BattleArenaState(
            format = BattleFormat.DOUBLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "Blue", listOf(foeWall, benchMon), activeIndex = 0, activeIndex2 = 1),
            sideB = BattleSideState(BattleSideId.SIDE_B, "Red", listOf(aiMain, benchMon), activeIndex = 0, activeIndex2 = 1),
            field = BattleFieldState(),
            isBattleActive = true,
            rng = BattleRngState(seed = 9876L)
        )
        val (dAct, _) = BattleAi.chooseAction(doubles, BattleSlotId.B1, AiDifficulty.HARD)
        assertTrue(dAct is BattleAction.UseMove || dAct is BattleAction.SwitchTo)
    }

    @Test
    fun pooledHdBakerProducesBitIdenticalResultsWithoutCrossSeedBleed() {
        val w1 = sampleWorld(10101L)
        val w2 = sampleWorld(20202L)
        val settings = PlanetarySettings(seaLevel = 0.50f, cloudDensity = 0.50f)

        val firstA = HdPlanetTextureBaker.bakeSync(w1, true, GlobeLayerMode.BIOMES, settings, 256, 128)
        val secondB = HdPlanetTextureBaker.bakeSync(w2, true, GlobeLayerMode.BIOMES, settings, 256, 128)
        val repeatA = HdPlanetTextureBaker.bakeSync(w1, true, GlobeLayerMode.BIOMES, settings, 256, 128)

        assertArrayEquals(firstA.albedoHeightArgb, repeatA.albedoHeightArgb)
        assertArrayEquals(firstA.normalWaterLightArgb, repeatA.normalWaterLightArgb)
        assertTrue(!firstA.albedoHeightArgb.contentEquals(secondB.albedoHeightArgb))

        HdPlanetTextureBaker.trimCaches()
        val afterTrimA = HdPlanetTextureBaker.bakeSync(w1, true, GlobeLayerMode.BIOMES, settings, 256, 128)
        assertArrayEquals(firstA.albedoHeightArgb, afterTrimA.albedoHeightArgb)
        assertArrayEquals(firstA.normalWaterLightArgb, afterTrimA.normalWaterLightArgb)
    }

    @Test
    fun pooledPixelRasterizerIsDeterministicAndSafeAfterTrim() {
        val world = sampleWorld(424242L)
        val region = world.regions.first()
        val sx = 0
        val sy = 0
        val ex = minOf(16, region.width)
        val ey = minOf(16, region.height)
        val pxW = (ex - sx) * DsPixelChunkRasterizer.TILE
        val pxH = (ey - sy) * DsPixelChunkRasterizer.TILE
        val waterDist = IntArray(region.width * region.height) { 4 }

        val buf1 = IntArray(pxW * pxH)
        val buf2 = IntArray(pxW * pxH)
        val regionPins = world.pins.filter { it.regionId == region.id }
        DsPixelChunkRasterizer.rasterizeSurfaceChunk(
            buf1, region, waterDist, regionPins, sx, sy, ex, ey,
            WorldSeason.SPRING, TimeOfDay.DAY, darkTheme = true,
            foamFrame = 0, allowNightWindowGlow = false, drawProps = true, drawLandmarks = true
        )
        DsPixelChunkRasterizer.trimCaches()
        DsPixelChunkRasterizer.rasterizeSurfaceChunk(
            buf2, region, waterDist, regionPins, sx, sy, ex, ey,
            WorldSeason.SPRING, TimeOfDay.DAY, darkTheme = true,
            foamFrame = 0, allowNightWindowGlow = false, drawProps = true, drawLandmarks = true
        )
        assertArrayEquals(buf1, buf2)
    }
}

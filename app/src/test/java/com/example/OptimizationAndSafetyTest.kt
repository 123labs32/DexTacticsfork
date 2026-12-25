package com.example

import com.example.domain.BattleFormat
import com.example.domain.BattleSideId
import com.example.domain.BattleSlotId
import com.example.domain.MainlineMechanics
import com.example.domain.MigrationCorridor
import com.example.domain.PerformanceGovernor
import com.example.domain.PokeType
import com.example.domain.WorldEventsAndBordersEngine
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class OptimizationAndSafetyTest {

    @Test
    fun battleSlotIdForSideReusesSingletonLists() {
        val a1 = BattleSlotId.forSide(BattleSideId.SIDE_A, BattleFormat.SINGLES)
        val a2 = BattleSlotId.forSide(BattleSideId.SIDE_A, BattleFormat.SINGLES)
        assertSame(a1, a2)
        assertEquals(listOf(BattleSlotId.A1), a1)

        val d1 = BattleSlotId.forSide(BattleSideId.SIDE_B, BattleFormat.DOUBLES)
        val d2 = BattleSlotId.forSide(BattleSideId.SIDE_B, BattleFormat.DOUBLES)
        assertSame(d1, d2)
        assertEquals(listOf(BattleSlotId.B1, BattleSlotId.B2), d1)
    }

    @Test
    fun cachedMatchupsStayAccurateAndConsistent() {
        val fireOff1 = MainlineMechanics.offensiveMatchups(PokeType.FIRE)
        val fireOff2 = MainlineMechanics.offensiveMatchups(PokeType.FIRE)
        assertSame(fireOff1, fireOff2)
        assertTrue(PokeType.GRASS in fireOff1[2.0].orEmpty())
        assertTrue(PokeType.WATER in fireOff1[0.5].orEmpty())

        val defWaterGround = MainlineMechanics.defensiveMatchups(listOf(PokeType.WATER, PokeType.GROUND))
        val defGroundWater = MainlineMechanics.defensiveMatchups(listOf(PokeType.GROUND, PokeType.WATER))
        assertSame(defWaterGround, defGroundWater)
        assertTrue(PokeType.GRASS in defWaterGround[4.0].orEmpty())
        assertTrue(PokeType.ELECTRIC in defWaterGround[0.0].orEmpty())

        val singleSteel = MainlineMechanics.defensiveMatchups(listOf(PokeType.STEEL))
        val dupSteel = MainlineMechanics.defensiveMatchups(listOf(PokeType.STEEL, PokeType.STEEL))
        assertSame(singleSteel, dupSteel)
        assertTrue(PokeType.POISON in singleSteel[0.0].orEmpty())
    }

    @Test
    fun zeroAllocMovingHerdsMatchesReferenceCoordinates() {
        val corridors = listOf(
            MigrationCorridor(
                fromZoneId = 1,
                toZoneId = 2,
                fromX = 10f, fromY = 12f,
                toX = 34f, toY = 26f,
                season = WorldSeason.AUTUMN,
                speciesHint = "Deerling"
            ),
            MigrationCorridor(
                fromZoneId = 3,
                toZoneId = 4,
                fromX = 4f, fromY = 20f,
                toX = 28f, toY = 8f,
                season = WorldSeason.SPRING,
                speciesHint = "Wingull"
            )
        )
        val phase = 0.73f
        val ref = WorldEventsAndBordersEngine.computeMovingHerds(corridors, WorldSeason.AUTUMN, phase)
        val buf = FloatArray(16)
        val count = WorldEventsAndBordersEngine.computeMovingHerdsInto(corridors, phase, buf)

        assertEquals(ref.size, count)
        for (i in 0 until count) {
            assertEquals(ref[i].tileX, buf[i * 2], 1e-4f)
            assertEquals(ref[i].tileY, buf[i * 2 + 1], 1e-4f)
        }
    }

    @Test
    fun formatMbUsesInvariantDecimalSeparatorAcrossLocales() {
        val prev = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            val text = PerformanceGovernor.formatMb(5L * 1024L * 1024L + 512L * 1024L)
            assertEquals("5.5 MB", text)
        } finally {
            Locale.setDefault(prev)
        }
    }
}

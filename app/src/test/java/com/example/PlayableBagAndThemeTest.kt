package com.example

import androidx.compose.ui.graphics.Color
import com.example.domain.BagCategory
import com.example.domain.BagItemCatalog
import com.example.domain.BagUseEngine
import com.example.domain.BattleUnit
import com.example.domain.MajorStatus
import com.example.domain.Nature
import com.example.domain.PokeBallType
import com.example.domain.PokeType
import com.example.domain.SessionWalletSnapshot
import com.example.domain.StatsBlock
import com.example.ui.theme.LightDexColors
import com.example.ui.theme.ObsidianDarkDexColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class PlayableBagAndThemeTest {

    private fun sampleUnit(
        hp: Int,
        status: MajorStatus = MajorStatus.NONE,
        pokemonId: Int = 25,
        name: String = "Pikachu",
        level: Int = 30
    ): BattleUnit = BattleUnit(
        pokemonId = pokemonId,
        name = name,
        types = listOf(PokeType.ELECTRIC),
        level = level,
        nature = Nature.HARDY,
        ability = "Static",
        baseStats = StatsBlock(hp = 35, atk = 55, def = 40, spa = 50, spd = 50, spe = 90),
        ivs = StatsBlock(31, 31, 31, 31, 31, 31),
        evs = StatsBlock(0, 0, 0, 0, 0, 0),
        moves = emptyList(),
        currentHp = hp,
        status = status
    )

    private fun relativeLuminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun bagCatalogCoversAllCategoriesAndNameLookup() {
        assertEquals(3, BagItemCatalog.forCategory(BagCategory.BALLS).size)
        assertEquals(3, BagItemCatalog.forCategory(BagCategory.MEDICINE).size)
        assertEquals(2, BagItemCatalog.forCategory(BagCategory.FIELD).size)

        assertNotNull(BagItemCatalog.find("Poke Ball"))
        assertNotNull(BagItemCatalog.find("super_potion"))
        assertNotNull(BagItemCatalog.find("Escape Rope"))
        assertNull(BagItemCatalog.find("non_existent_item"))
    }

    @Test
    fun potionAndSuperPotionClampAndRejectInvalidTargets() {
        val potion = BagItemCatalog.find("potion")!!
        val superPotion = BagItemCatalog.find("super_potion")!!

        val healed = BagUseEngine.applyMedicine(potion, currentHp = 40, maxHp = 100, unitName = "Pikachu")
        assertTrue(healed.applied)
        assertEquals(60, healed.newHp)
        assertEquals(20, healed.healedAmount)

        val clamped = BagUseEngine.applyMedicine(superPotion, currentHp = 85, maxHp = 100, unitName = "Pikachu")
        assertTrue(clamped.applied)
        assertEquals(100, clamped.newHp)
        assertEquals(15, clamped.healedAmount)

        val fullHp = BagUseEngine.applyMedicine(potion, currentHp = 100, maxHp = 100, unitName = "Pikachu")
        assertFalse(fullHp.applied)
        assertEquals(0, fullHp.healedAmount)

        val fainted = BagUseEngine.applyMedicine(potion, currentHp = 0, maxHp = 100, unitName = "Pikachu")
        assertFalse(fainted.applied)
        assertEquals(0, fainted.newHp)
    }

    @Test
    fun reviveOnlyWorksOnFaintedUnitsAndRestoresHalfHp() {
        val revive = BagItemCatalog.find("revive")!!

        val alive = BagUseEngine.applyMedicine(revive, currentHp = 12, maxHp = 100, unitName = "Pikachu")
        assertFalse(alive.applied)
        assertEquals(12, alive.newHp)

        val fainted = BagUseEngine.applyMedicine(revive, currentHp = 0, maxHp = 101, unitName = "Pikachu")
        assertTrue(fainted.applied)
        assertEquals(50, fainted.newHp)
        assertEquals(50, fainted.healedAmount)
    }

    @Test
    fun liveBallOddsRespondToBallTierHpAndStatus() {
        val healthy = sampleUnit(hp = 100, status = MajorStatus.NONE)
        val weakened = sampleUnit(hp = 10, status = MajorStatus.SLEEP)

        val pokeHealthy = BagUseEngine.computeLiveBallOdds(PokeBallType.POKE, healthy, turnNumber = 1)
        val ultraHealthy = BagUseEngine.computeLiveBallOdds(PokeBallType.ULTRA, healthy, turnNumber = 1)
        val ultraWeakSleep = BagUseEngine.computeLiveBallOdds(PokeBallType.ULTRA, weakened, turnNumber = 1)

        assertTrue(ultraHealthy.catchChancePct >= pokeHealthy.catchChancePct)
        assertTrue(ultraWeakSleep.catchChancePct > ultraHealthy.catchChancePct)

        val firstThrow = BagUseEngine.throwBall(PokeBallType.ULTRA, weakened, turnNumber = 1, seed = 42L)
        val repeatThrow = BagUseEngine.throwBall(PokeBallType.ULTRA, weakened, turnNumber = 1, seed = 42L)
        assertEquals(firstThrow.throwResult.caught, repeatThrow.throwResult.caught)
        assertEquals(firstThrow.throwResult.shakes, repeatThrow.throwResult.shakes)
        assertEquals(firstThrow.odds.catchChancePct, repeatThrow.odds.catchChancePct, 0.001)
    }

    @Test
    fun sessionWalletConsumesAtomicallyWithoutGoingNegative() {
        val start = SessionWalletSnapshot(pokeDollars = 1000, bagCounts = mapOf("potion" to 1))
        val afterFirst = SessionWalletSnapshot.consumeItem(start, "Potion")
        assertNotNull(afterFirst)
        assertEquals(0, afterFirst!!.countOf("potion"))
        assertEquals(0, afterFirst.totalBagItems)

        val doubleConsume = SessionWalletSnapshot.consumeItem(afterFirst, "Potion")
        assertNull(doubleConsume)

        val overSpend = SessionWalletSnapshot.spendAndAddItem(start, "Ultra Ball", 5000)
        assertNull(overSpend)
    }

    @Test
    fun primaryInkPassesWcagAaContrastInLightAndDarkThemes() {
        listOf("Light" to LightDexColors, "Dark" to ObsidianDarkDexColors).forEach { (label, palette) ->
            val bgRatio = contrastRatio(palette.inkPrimary, palette.bg)
            val surfaceRatio = contrastRatio(palette.inkPrimary, palette.surface)
            val panelRatio = contrastRatio(palette.inkPrimary, palette.panel)
            assertTrue("$label ink/bg contrast $bgRatio < 4.5", bgRatio >= 4.5)
            assertTrue("$label ink/surface contrast $surfaceRatio < 4.5", surfaceRatio >= 4.5)
            assertTrue("$label ink/panel contrast $panelRatio < 4.5", panelRatio >= 4.5)
        }
    }
}

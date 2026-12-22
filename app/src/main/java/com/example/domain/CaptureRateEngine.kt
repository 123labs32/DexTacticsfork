package com.example.domain

import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure Kotlin Gen 3-9 Poke Ball & Capture Rate engine (100% offline).
 * Uses curated catch rates for iconic/rare/starter/legendary species and accurate BST fallback otherwise.
 */
enum class PokeBallType(
    val displayName: String,
    val shortCode: String,
    val cost: Int,
    val hint: String
) {
    POKE("Poke Ball", "PKB", 200, "1× standard rate"),
    GREAT("Great Ball", "GRB", 600, "1.5× standard rate"),
    ULTRA("Ultra Ball", "ULB", 800, "2× standard rate"),
    MASTER("Master Ball", "MSB", 0, "Guaranteed catch (100%)"),
    QUICK("Quick Ball", "QKB", 1000, "5× on Turn 1"),
    TIMER("Timer Ball", "TMB", 1000, "Up to 4× by Turn 10+"),
    DUSK("Dusk Ball", "DSB", 1000, "3× at Night or in Caves"),
    NET("Net Ball", "NTB", 1000, "3.5× vs Bug or Water"),
    REPEAT("Repeat Ball", "RPB", 1000, "3.5× if already registered"),
    DIVE("Dive Ball", "DVB", 1000, "3.5× on Water / Underwater"),
    LUXURY("Luxury Ball", "LXB", 3000, "1×, doubles loyalty gain"),
    PREMIER("Premier Ball", "PMB", 200, "1× commemorative ball"),
    HEAL("Heal Ball", "HLB", 300, "1×, restores HP on catch"),
    LEVEL("Level Ball", "LVB", 0, "Up to 8× if your level is higher"),
    FAST("Fast Ball", "FSB", 0, "4× if base Speed ≥ 100"),
    HEAVY("Heavy Ball", "HVB", 0, "Bonus vs heavier Pokemon"),
    FRIEND("Friend Ball", "FRB", 0, "1×, starts loyalty at 200/255")
}

data class CaptureInput(
    val pokemonId: Int,
    val speciesName: String,
    val baseCatchRate: Int,
    val types: List<PokeType>,
    val baseSpeed: Int = 60,
    val hpPercent: Int = 100,          // 1..100
    val status: MajorStatus = MajorStatus.NONE,
    val ball: PokeBallType = PokeBallType.POKE,
    val turnNumber: Int = 1,
    val isNightOrCave: Boolean = false,
    val isWaterEncounter: Boolean = false,
    val alreadyCaught: Boolean = false,
    val targetLevel: Int = 20,
    val playerLevel: Int = 25,
    val weightKg: Double = 35.0
)

data class CaptureOddsResult(
    val modifiedA: Double,
    val effectiveBallMult: Double,
    val ballConditionActive: Boolean,
    val statusMult: Double,
    val singleShakeProb: Double,       // 0.0..1.0
    val catchChancePct: Double,        // 0.0..100.0
    val expectedBallsFor90Pct: Int,
    val guaranteed: Boolean
)

data class CaptureThrowResult(
    val shakes: Int,                   // 0..3
    val caught: Boolean,
    val criticalCapture: Boolean
)

object CaptureRateEngine {

    /** Curated offline catch rates for iconic, starter, pseudo-legendary, legendary, and mythical species. */
    private val curatedCatchRates = mapOf(
        // Starters
        1 to 45, 4 to 45, 7 to 45, 152 to 45, 155 to 45, 158 to 45,
        252 to 45, 255 to 45, 258 to 45, 387 to 45, 390 to 45, 393 to 45,
        495 to 45, 498 to 45, 501 to 45, 650 to 45, 653 to 45, 656 to 45,
        722 to 45, 725 to 45, 728 to 45, 810 to 45, 813 to 45, 816 to 45,
        906 to 45, 909 to 45, 912 to 45,
        // Common early-route classics
        10 to 255, 13 to 255, 16 to 255, 19 to 255, 25 to 190, 26 to 75,
        35 to 150, 39 to 170, 52 to 255, 58 to 190, 63 to 200, 66 to 180,
        74 to 255, 92 to 190, 94 to 45, 129 to 255, 130 to 45, 131 to 45,
        132 to 35, 133 to 45, 143 to 25,
        // Pseudo-legendary lines & fan favorites
        147 to 45, 148 to 45, 149 to 45, 246 to 45, 247 to 45, 248 to 45,
        280 to 235, 282 to 45, 304 to 180, 306 to 45, 359 to 30, 371 to 45,
        373 to 45, 374 to 3, 375 to 3, 376 to 3, 443 to 45, 445 to 45,
        447 to 75, 448 to 45, 570 to 75, 571 to 45, 633 to 45, 635 to 45,
        704 to 45, 706 to 45, 778 to 45, 782 to 45, 784 to 45, 885 to 45,
        887 to 45, 959 to 45, 996 to 45, 998 to 45,
        // Gen 1-3 Legendaries & Mythicals
        144 to 3, 145 to 3, 146 to 3, 150 to 3, 151 to 45,
        243 to 3, 244 to 3, 245 to 3, 249 to 3, 250 to 3, 251 to 45,
        377 to 3, 378 to 3, 379 to 3, 380 to 3, 381 to 3, 382 to 3, 383 to 3,
        384 to 45, 385 to 3, 386 to 3,
        // Gen 4-5 Legendaries & Mythicals
        480 to 3, 481 to 3, 482 to 3, 483 to 3, 484 to 3, 485 to 3, 486 to 3,
        487 to 3, 488 to 3, 489 to 30, 490 to 3, 491 to 3, 492 to 45, 493 to 3, 494 to 3,
        638 to 3, 639 to 3, 640 to 3, 641 to 3, 642 to 3, 643 to 3, 644 to 3,
        645 to 3, 646 to 3, 647 to 3, 648 to 3, 649 to 3,
        // Gen 6-9 Legendaries & Mythicals
        716 to 45, 717 to 45, 718 to 3, 719 to 3, 720 to 3, 721 to 3,
        785 to 3, 786 to 3, 787 to 3, 788 to 3, 789 to 45, 790 to 45,
        791 to 45, 792 to 45, 800 to 255, 801 to 3, 802 to 3, 807 to 3,
        888 to 10, 889 to 10, 890 to 255, 891 to 3, 892 to 3, 893 to 3,
        894 to 3, 895 to 3, 896 to 3, 897 to 3, 898 to 3,
        1007 to 3, 1008 to 3, 1014 to 3, 1015 to 3, 1016 to 3, 1017 to 5,
        1024 to 255, 1025 to 3
    )

    /** Returns an authentic offline catch rate (3..255) for any National Dex species. */
    fun estimateCatchRate(pokemonId: Int, bst: Int = 0): Int {
        curatedCatchRates[pokemonId]?.let { return it }
        if (pokemonId in PokemonEcologyEngine.legendaryAndMythicalIds) return 3
        return when {
            bst <= 0 -> 90
            bst <= 310 -> 255
            bst <= 360 -> 190
            bst <= 415 -> 120
            bst <= 475 -> 75
            bst <= 540 -> 45
            else -> 30
        }
    }

    fun statusMultiplier(status: MajorStatus): Double = when (status) {
        MajorStatus.SLEEP, MajorStatus.FREEZE -> 2.5
        MajorStatus.PARALYSIS, MajorStatus.BURN, MajorStatus.POISON, MajorStatus.TOXIC -> 1.5
        MajorStatus.NONE -> 1.0
    }

    fun effectiveBallMultiplier(input: CaptureInput): Pair<Double, Boolean> {
        val types = input.types
        return when (input.ball) {
            PokeBallType.POKE, PokeBallType.LUXURY, PokeBallType.PREMIER,
            PokeBallType.HEAL, PokeBallType.FRIEND -> 1.0 to false
            PokeBallType.GREAT -> 1.5 to true
            PokeBallType.ULTRA -> 2.0 to true
            PokeBallType.MASTER -> 255.0 to true
            PokeBallType.QUICK -> if (input.turnNumber <= 1) 5.0 to true else 1.0 to false
            PokeBallType.TIMER -> {
                val mult = (1.0 + ((input.turnNumber - 1).coerceAtLeast(0) * 0.3)).coerceAtMost(4.0)
                mult to (input.turnNumber > 1)
            }
            PokeBallType.DUSK -> if (input.isNightOrCave) 3.0 to true else 1.0 to false
            PokeBallType.NET -> {
                val hit = PokeType.BUG in types || PokeType.WATER in types
                (if (hit) 3.5 else 1.0) to hit
            }
            PokeBallType.REPEAT -> if (input.alreadyCaught) 3.5 to true else 1.0 to false
            PokeBallType.DIVE -> if (input.isWaterEncounter) 3.5 to true else 1.0 to false
            PokeBallType.LEVEL -> {
                val ratio = input.playerLevel.toDouble() / input.targetLevel.coerceAtLeast(1)
                when {
                    ratio >= 4.0 -> 8.0 to true
                    ratio >= 2.0 -> 4.0 to true
                    ratio > 1.0 -> 2.0 to true
                    else -> 1.0 to false
                }
            }
            PokeBallType.FAST -> if (input.baseSpeed >= 100) 4.0 to true else 1.0 to false
            PokeBallType.HEAVY -> 1.0 to false // flat bonus applied directly to catch rate below
        }
    }

    fun calculate(input: CaptureInput): CaptureOddsResult {
        if (input.ball == PokeBallType.MASTER) {
            return CaptureOddsResult(
                modifiedA = 255.0,
                effectiveBallMult = 255.0,
                ballConditionActive = true,
                statusMult = statusMultiplier(input.status),
                singleShakeProb = 1.0,
                catchChancePct = 100.0,
                expectedBallsFor90Pct = 1,
                guaranteed = true
            )
        }

        val maxHp = 300.0
        val curHp = (maxHp * input.hpPercent.coerceIn(1, 100) / 100.0).coerceAtLeast(1.0)
        val (ballMult, ballActive) = effectiveBallMultiplier(input)
        val statusMult = statusMultiplier(input.status)

        val heavyDelta = if (input.ball == PokeBallType.HEAVY) {
            when {
                input.weightKg >= 300.0 -> 30
                input.weightKg >= 200.0 -> 20
                input.weightKg >= 100.0 -> 0
                else -> -20
            }
        } else 0
        val effectiveRate = (input.baseCatchRate + heavyDelta).coerceIn(1, 255).toDouble()

        val rawA = (((3.0 * maxHp) - (2.0 * curHp)) * effectiveRate * ballMult) / (3.0 * maxHp) * statusMult
        val a = rawA.coerceIn(0.0, 255.0)
        if (a >= 255.0) {
            return CaptureOddsResult(a, ballMult, ballActive, statusMult, 1.0, 100.0, 1, true)
        }

        // Gen 6-9 shake formula
        val b = (65536.0 / (255.0 / a).pow(0.1875)).coerceIn(0.0, 65535.0)
        val shakeProb = (b / 65536.0).coerceIn(0.0, 1.0)
        val catchProb = shakeProb.pow(4.0).coerceIn(0.0, 1.0)
        val expectedBalls = if (catchProb >= 0.999) {
            1
        } else if (catchProb <= 0.0001) {
            999
        } else {
            ceil(ln(1.0 - 0.90) / ln(1.0 - catchProb)).toInt().coerceIn(1, 999)
        }

        return CaptureOddsResult(
            modifiedA = a,
            effectiveBallMult = ballMult,
            ballConditionActive = ballActive || (input.ball == PokeBallType.HEAVY && heavyDelta > 0),
            statusMult = statusMult,
            singleShakeProb = shakeProb,
            catchChancePct = ((catchProb * 1000.0).roundToInt() / 10.0),
            expectedBallsFor90Pct = expectedBalls,
            guaranteed = false
        )
    }

    /** Simulates an authentic 4-check Poke Ball shake throw. */
    fun simulateThrow(input: CaptureInput, seed: Long = System.nanoTime()): CaptureThrowResult {
        val odds = calculate(input)
        if (odds.guaranteed) return CaptureThrowResult(shakes = 3, caught = true, criticalCapture = false)
        val rng = Random(seed)
        val critChance = (odds.modifiedA / 255.0) * 0.12
        val isCrit = rng.nextDouble() < critChance
        if (isCrit) {
            val caught = rng.nextDouble() < odds.singleShakeProb
            return CaptureThrowResult(shakes = if (caught) 1 else 0, caught = caught, criticalCapture = true)
        }
        var passed = 0
        for (i in 0 until 4) {
            if (rng.nextDouble() < odds.singleShakeProb) passed++ else break
        }
        return when (passed) {
            4 -> CaptureThrowResult(shakes = 3, caught = true, criticalCapture = false)
            else -> CaptureThrowResult(shakes = passed.coerceIn(0, 3), caught = false, criticalCapture = false)
        }
    }
}

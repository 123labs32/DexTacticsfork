package com.example.domain

import kotlin.math.pow

/**
 * Pure Kotlin offline Breeding Egg-Group compatibility engine, IV inheritance simulator,
 * and Shiny Odds & binomial cumulative probability calculator.
 */
enum class EggGroup(val label: String) {
    MONSTER("Monster"),
    WATER_1("Water 1"),
    BUG("Bug"),
    FLYING("Flying"),
    FIELD("Field"),
    FAIRY("Fairy"),
    GRASS("Grass"),
    HUMAN_LIKE("Human-Like"),
    WATER_3("Water 3"),
    MINERAL("Mineral"),
    AMORPHOUS("Amorphous"),
    WATER_2("Water 2"),
    DITTO("Ditto"),
    DRAGON("Dragon"),
    NO_EGGS("Undiscovered")
}

data class EggSpeciesInfo(
    val pokemonId: Int,
    val name: String,
    val groups: Set<EggGroup>,
    val hatchCycles: Int = 20
)

data class CompatibilityResult(
    val compatible: Boolean,
    val sharedGroups: Set<EggGroup>,
    val bridgeChain: List<EggSpeciesInfo>,
    val hatchStepsApprox: Int,
    val note: String
)

enum class ShinyHuntMethod(val label: String, val baseDenominator: Int, val charmBonusRolls: Int) {
    BASE("Wild / Standard", 4096, 2),
    SHINY_CHARM("Shiny Charm", 4096, 2),
    MASUDA("Masuda Method", 683, 2),
    OUTBREAK("Mass Outbreak (60+)", 1024, 2),
    CHAIN("Chain Fishing / Radar", 512, 2);

    fun effectiveRolls(charmActive: Boolean): Int {
        val base = when (this) {
            BASE -> 1
            SHINY_CHARM -> 3
            MASUDA -> 6
            OUTBREAK -> 4
            CHAIN -> 8
        }
        return if (charmActive && this != BASE && this != SHINY_CHARM) base + charmBonusRolls else base
    }
}

data class ShinyOddsSnapshot(
    val method: ShinyHuntMethod,
    val charmActive: Boolean,
    val rolls: Int,
    val denominator: Int,
    val singleCheckProb: Double,
    val cumulativeChancePct: Double,
    val rollsFor50Pct: Int,
    val rollsFor90Pct: Int
)

enum class ShinyHuntStatus(val label: String) {
    ACTIVE("ACTIVE"),
    CAUGHT("CAUGHT");

    companion object {
        fun fromRaw(raw: String): ShinyHuntStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

data class ShinyHuntModel(
    val id: Long = 0,
    val pokemonId: Int,
    val speciesName: String,
    val method: ShinyHuntMethod = ShinyHuntMethod.SHINY_CHARM,
    val currentCount: Int = 0,
    val charmActive: Boolean = false,
    val status: ShinyHuntStatus = ShinyHuntStatus.ACTIVE,
    val notes: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val caughtAt: Long = 0L
)

object BreedingAndShinyEngine {

    // Deterministic offline taxonomy seed for iconic competitive & starter families
    private val curatedEggGroups: Map<Int, Set<EggGroup>> = mapOf(
        1 to setOf(EggGroup.MONSTER, EggGroup.GRASS), 2 to setOf(EggGroup.MONSTER, EggGroup.GRASS), 3 to setOf(EggGroup.MONSTER, EggGroup.GRASS),
        4 to setOf(EggGroup.MONSTER, EggGroup.DRAGON), 5 to setOf(EggGroup.MONSTER, EggGroup.DRAGON), 6 to setOf(EggGroup.MONSTER, EggGroup.DRAGON),
        7 to setOf(EggGroup.MONSTER, EggGroup.WATER_1), 8 to setOf(EggGroup.MONSTER, EggGroup.WATER_1), 9 to setOf(EggGroup.MONSTER, EggGroup.WATER_1),
        25 to setOf(EggGroup.FIELD, EggGroup.FAIRY), 26 to setOf(EggGroup.FIELD, EggGroup.FAIRY),
        39 to setOf(EggGroup.FAIRY), 52 to setOf(EggGroup.FIELD), 58 to setOf(EggGroup.FIELD), 59 to setOf(EggGroup.FIELD),
        65 to setOf(EggGroup.HUMAN_LIKE), 68 to setOf(EggGroup.HUMAN_LIKE), 94 to setOf(EggGroup.AMORPHOUS),
        130 to setOf(EggGroup.WATER_2, EggGroup.DRAGON), 132 to setOf(EggGroup.DITTO),
        133 to setOf(EggGroup.FIELD), 134 to setOf(EggGroup.FIELD), 135 to setOf(EggGroup.FIELD), 136 to setOf(EggGroup.FIELD),
        143 to setOf(EggGroup.MONSTER), 149 to setOf(EggGroup.WATER_1, EggGroup.DRAGON),
        150 to setOf(EggGroup.NO_EGGS), 151 to setOf(EggGroup.NO_EGGS),
        212 to setOf(EggGroup.BUG), 248 to setOf(EggGroup.MONSTER), 279 to setOf(EggGroup.WATER_1, EggGroup.FLYING),
        282 to setOf(EggGroup.HUMAN_LIKE, EggGroup.AMORPHOUS), 373 to setOf(EggGroup.DRAGON), 376 to setOf(EggGroup.MINERAL),
        445 to setOf(EggGroup.MONSTER, EggGroup.DRAGON), 448 to setOf(EggGroup.FIELD, EggGroup.HUMAN_LIKE),
        472 to setOf(EggGroup.BUG), 485 to setOf(EggGroup.NO_EGGS), 591 to setOf(EggGroup.GRASS),
        637 to setOf(EggGroup.BUG), 645 to setOf(EggGroup.NO_EGGS), 658 to setOf(EggGroup.WATER_1),
        727 to setOf(EggGroup.FIELD), 748 to setOf(EggGroup.WATER_1), 778 to setOf(EggGroup.AMORPHOUS),
        812 to setOf(EggGroup.FIELD, EggGroup.GRASS), 823 to setOf(EggGroup.FLYING), 887 to setOf(EggGroup.AMORPHOUS, EggGroup.DRAGON),
        983 to setOf(EggGroup.HUMAN_LIKE), 984 to setOf(EggGroup.NO_EGGS), 987 to setOf(EggGroup.NO_EGGS), 1000 to setOf(EggGroup.NO_EGGS)
    )

    val bridgeDirectory: List<EggSpeciesInfo> = listOf(
        EggSpeciesInfo(6, "Charizard", setOf(EggGroup.MONSTER, EggGroup.DRAGON), 20),
        EggSpeciesInfo(149, "Dragonite", setOf(EggGroup.WATER_1, EggGroup.DRAGON), 40),
        EggSpeciesInfo(279, "Pelipper", setOf(EggGroup.WATER_1, EggGroup.FLYING), 20),
        EggSpeciesInfo(448, "Lucario", setOf(EggGroup.FIELD, EggGroup.HUMAN_LIKE), 25),
        EggSpeciesInfo(282, "Gardevoir", setOf(EggGroup.HUMAN_LIKE, EggGroup.AMORPHOUS), 20),
        EggSpeciesInfo(887, "Dragapult", setOf(EggGroup.AMORPHOUS, EggGroup.DRAGON), 40),
        EggSpeciesInfo(812, "Rillaboom", setOf(EggGroup.FIELD, EggGroup.GRASS), 20),
        EggSpeciesInfo(3, "Venusaur", setOf(EggGroup.MONSTER, EggGroup.GRASS), 20),
        EggSpeciesInfo(25, "Pikachu", setOf(EggGroup.FIELD, EggGroup.FAIRY), 10),
        EggSpeciesInfo(9, "Blastoise", setOf(EggGroup.MONSTER, EggGroup.WATER_1), 20),
        EggSpeciesInfo(132, "Ditto", setOf(EggGroup.DITTO), 20)
    )

    fun eggGroupsFor(summary: PokemonSummary): Set<EggGroup> {
        curatedEggGroups[summary.id]?.let { return it }
        val inferred = mutableSetOf<EggGroup>()
        summary.types.forEach { t ->
            when (t) {
                PokeType.BUG -> inferred.add(EggGroup.BUG)
                PokeType.DRAGON -> inferred.add(EggGroup.DRAGON)
                PokeType.FAIRY -> inferred.add(EggGroup.FAIRY)
                PokeType.FLYING -> inferred.add(EggGroup.FLYING)
                PokeType.GRASS -> inferred.add(EggGroup.GRASS)
                PokeType.GHOST -> inferred.add(EggGroup.AMORPHOUS)
                PokeType.WATER -> inferred.add(EggGroup.WATER_1)
                PokeType.ROCK, PokeType.STEEL -> inferred.add(EggGroup.MINERAL)
                PokeType.FIGHTING -> inferred.add(EggGroup.HUMAN_LIKE)
                else -> {}
            }
        }
        return if (inferred.isEmpty()) setOf(EggGroup.FIELD) else inferred.take(2).toSet()
    }

    /**
     * Checks direct breeding compatibility OR runs a tiny BFS over [bridgeDirectory]
     * to find a 1-step bridge parent for egg-move chain breeding.
     */
    fun checkCompatibility(a: PokemonSummary, b: PokemonSummary): CompatibilityResult {
        val ga = eggGroupsFor(a)
        val gb = eggGroupsFor(b)
        if (EggGroup.NO_EGGS in ga || EggGroup.NO_EGGS in gb) {
            return CompatibilityResult(false, emptySet(), emptyList(), 0, "Undiscovered species cannot breed.")
        }
        if (EggGroup.DITTO in ga && EggGroup.DITTO in gb) {
            return CompatibilityResult(false, emptySet(), emptyList(), 0, "Two Ditto cannot breed together.")
        }
        if (EggGroup.DITTO in ga || EggGroup.DITTO in gb) {
            return CompatibilityResult(true, setOf(EggGroup.DITTO), emptyList(), 5120, "Compatible with Ditto (~5,120 steps).")
        }
        val shared = ga.intersect(gb)
        if (shared.isNotEmpty()) {
            return CompatibilityResult(
                compatible = true,
                sharedGroups = shared,
                bridgeChain = emptyList(),
                hatchStepsApprox = 5120,
                note = "Direct match via ${shared.joinToString(" / ") { it.label }}."
            )
        }
        // BFS for 1-bridge parent
        val bridge = bridgeDirectory.firstOrNull { cand ->
            EggGroup.DITTO !in cand.groups &&
                cand.groups.intersect(ga).isNotEmpty() &&
                cand.groups.intersect(gb).isNotEmpty()
        }
        return if (bridge != null) {
            CompatibilityResult(
                compatible = false,
                sharedGroups = emptySet(),
                bridgeChain = listOf(bridge),
                hatchStepsApprox = bridge.hatchCycles * 256,
                note = "Chain breed via ${bridge.name} (${bridge.groups.joinToString(" / ") { it.label }})."
            )
        } else {
            CompatibilityResult(
                compatible = false,
                sharedGroups = emptySet(),
                bridgeChain = emptyList(),
                hatchStepsApprox = 0,
                note = "No direct group overlap — pair either parent with Ditto."
            )
        }
    }

    /** Computes exact IV inheritance summary for Destiny Knot, Everstone, and Power Items. */
    fun ivInheritanceSummary(
        hasDestinyKnot: Boolean,
        hasEverstone: Boolean,
        powerItemStat: String?
    ): String {
        val inherited = if (hasDestinyKnot) 5 else 3
        val randoms = 6 - inherited
        val parts = mutableListOf<String>()
        parts.add("$inherited IVs from parents, $randoms rolled (0–31)")
        if (!powerItemStat.isNullOrBlank()) parts.add("$powerItemStat locked via Power Item")
        parts.add(if (hasEverstone) "Nature locked via Everstone" else "Nature randomized (1/25)")
        return parts.joinToString(" · ")
    }

    /**
     * Exact shiny odds and cumulative binomial probability across [currentCount] checks.
     */
    fun computeShinyOdds(
        method: ShinyHuntMethod,
        charmActive: Boolean,
        currentCount: Int
    ): ShinyOddsSnapshot {
        val rolls = method.effectiveRolls(charmActive)
        val p = 1.0 - (1.0 - 1.0 / 4096.0).pow(rolls)
        val denom = (1.0 / p).toInt().coerceAtLeast(1)
        val n = currentCount.coerceAtLeast(0)
        val cum = (1.0 - (1.0 - p).pow(n)) * 100.0
        val r50 = kotlin.math.ceil(kotlin.math.ln(0.5) / kotlin.math.ln(1.0 - p)).toInt().coerceAtLeast(1)
        val r90 = kotlin.math.ceil(kotlin.math.ln(0.1) / kotlin.math.ln(1.0 - p)).toInt().coerceAtLeast(1)
        return ShinyOddsSnapshot(
            method = method,
            charmActive = charmActive,
            rolls = rolls,
            denominator = denom,
            singleCheckProb = p,
            cumulativeChancePct = cum.coerceIn(0.0, 99.99),
            rollsFor50Pct = r50,
            rollsFor90Pct = r90
        )
    }
}

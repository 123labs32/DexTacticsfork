package com.example.domain

/**
 * Pure Kotlin generic trainer/slot model supporting:
 * - 1v1 Singles (1 trainer vs 1 trainer, 1 active slot each)
 * - 2v2 Doubles (1 trainer vs 1 trainer, 2 active slots each)
 * - 2v1 Team Boss (2 independent A trainers vs 1 solo B trainer with 2 active slots)
 * - 2v2 Multi (2 independent A trainers vs 2 independent B trainers)
 */
data class BattleTrainerState(
    val trainerId: String,
    val label: String,
    val roster: List<BattleUnit> = emptyList(),
    val activeIndex: Int = 0,
    val activeIndex2: Int? = null,
    val maxTeamSize: Int = 6,
    val statBoostPct: Int = 0
) {
    val allFainted: Boolean get() = roster.isEmpty() || roster.all { it.isFainted }
    val faintedCount: Int get() = roster.count { it.isFainted }

    fun activeIndexFor(slotOffset: Int): Int? = if (slotOffset == 0) activeIndex else activeIndex2
    fun unitFor(slotOffset: Int): BattleUnit? = activeIndexFor(slotOffset)?.let { roster.getOrNull(it) }

    fun healthyBenchIndices(dualActive: Boolean): List<Int> {
        val activeSet = buildSet {
            add(activeIndex)
            if (dualActive && activeIndex2 != null) add(activeIndex2)
        }
        return roster.indices.filter { it !in activeSet && !roster[it].isFainted }
    }
}

data class TwoVsOneBalanceConfig(
    val teamSizePerATrainer: Int = 3,
    val soloSideMaxSize: Int = 6,
    val soloStatBoostPct: Int = 0
) {
    companion object {
        val DEFAULT = TwoVsOneBalanceConfig(teamSizePerATrainer = 3, soloSideMaxSize = 6, soloStatBoostPct = 0)
    }
}

/**
 * Applies a boss/solo-side stat bonus percentage cleanly (used for 2v1 balance mode).
 * Boosts calculated stats via flat multiplier during combat without mutating base species data.
 */
fun BattleUnit.withSoloBoostIfApplicable(boostPct: Int): BattleUnit {
    if (boostPct <= 0) return this
    val factor = 1.0 + (boostPct / 100.0)
    val boostedHp = (stats.hp * factor).toInt().coerceAtLeast(1)
    return copy(maxHpBonusPct = boostPct, currentHp = boostedHp)
}

/** Helper to identify which trainer owns a given side position (0 or 1). */
fun BattleSideState.trainerOwnerIndex(pos: Int): Int =
    if (trainers.size >= 2) pos.coerceIn(0, trainers.lastIndex) else 0

/** Returns the effective list of trainers (wrapping legacy single-trainer roster if `trainers` is empty). */
fun BattleSideState.effectiveTrainers(): List<BattleTrainerState> =
    if (trainers.isNotEmpty()) trainers
    else listOf(
        BattleTrainerState(
            trainerId = "${id.name}_0",
            label = trainerLabel,
            roster = roster,
            activeIndex = activeIndex,
            activeIndex2 = activeIndex2
        )
    )

/** Returns the healthy bench indices strictly owned by the trainer controlling `pos`. */
fun BattleSideState.healthyBenchForPosition(pos: Int, format: BattleFormat): List<Int> {
    if (trainers.isEmpty()) return healthyBenchIndices(format)
    val tIdx = trainerOwnerIndex(pos)
    val trainer = trainers.getOrNull(tIdx) ?: return emptyList()
    val dualActive = trainers.size == 1 && format.activeSlots == 2
    return trainer.healthyBenchIndices(dualActive)
}

/** Returns the trainer controlling `pos` on this side. */
fun BattleSideState.trainerAt(pos: Int): BattleTrainerState {
    val list = effectiveTrainers()
    return list[trainerOwnerIndex(pos)]
}

/** Returns the slot-local index (0 or 1) inside the owning trainer's active slots. */
fun BattleSideState.localSlotOffset(pos: Int): Int =
    if (trainers.size >= 2) 0 else pos

/** Updates a specific trainer cleanly and keeps legacy mirror fields synchronized. */
fun BattleSideState.withUpdatedTrainer(trainerIdx: Int, updated: BattleTrainerState): BattleSideState {
    if (trainers.isEmpty()) {
        return copy(
            trainerLabel = updated.label,
            roster = updated.roster,
            activeIndex = updated.activeIndex,
            activeIndex2 = updated.activeIndex2
        )
    }
    val next = trainers.toMutableList()
    if (trainerIdx in next.indices) next[trainerIdx] = updated
    val combinedRoster = next.flatMap { it.roster }
    val first = next.firstOrNull()
    val second = next.getOrNull(1)
    return copy(
        trainers = next,
        roster = combinedRoster,
        activeIndex = first?.activeIndex ?: 0,
        activeIndex2 = if (second != null) (first?.roster?.size ?: 0) + second.activeIndex else first?.activeIndex2
    )
}

/** Returns true if every trainer on this side has zero living Pokémon. */
fun BattleSideState.allTrainersFainted(): Boolean =
    if (trainers.isEmpty()) allFainted else trainers.isNotEmpty() && trainers.all { it.allFainted }

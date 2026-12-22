package com.example.domain

/**
 * Pure Kotlin Battle Ruleset configuration:
 * - Mainline (default)
 * - Pokémon Champions-style (66 SP total / 32 per stat, revised paralysis/sleep/freeze/PP rules,
 *   all exposed as individual user toggles)
 * - Optional battle gimmicks behind explicit toggles (Mega, Z-Moves, Dynamax, Terastallization)
 */
enum class BattleRulesetMode(val label: String) {
    MAINLINE("Mainline"),
    CHAMPIONS("Champions")
}

data class BattleRulesetConfig(
    val mode: BattleRulesetMode = BattleRulesetMode.MAINLINE,
    val allowMegaEvolution: Boolean = false,
    val allowZMoves: Boolean = false,
    val allowDynamax: Boolean = false,
    val allowTerastallization: Boolean = true,
    // Champions-style rule toggles (each individually configurable)
    val championsStatPointsEnabled: Boolean = true,
    val championsParalysis125Pct: Boolean = true,
    val championsRevisedSleep: Boolean = true,
    val championsRevisedFreeze: Boolean = true,
    val championsPpCaps: Boolean = true
) {
    val isChampions: Boolean get() = mode == BattleRulesetMode.CHAMPIONS

    val use125PctParalysis: Boolean get() = isChampions && championsParalysis125Pct
    val useRevisedSleep: Boolean get() = isChampions && championsRevisedSleep
    val useRevisedFreeze: Boolean get() = isChampions && championsRevisedFreeze
    val useChampionsPpCaps: Boolean get() = isChampions && championsPpCaps
    val useStatPoints: Boolean get() = isChampions && championsStatPointsEnabled

    companion object {
        const val CHAMPIONS_TOTAL_SP = 66
        const val CHAMPIONS_MAX_STAT_SP = 32
        val DEFAULT = BattleRulesetConfig()
        val CHAMPIONS_PRESET = BattleRulesetConfig(mode = BattleRulesetMode.CHAMPIONS, allowMegaEvolution = true)
    }
}

object BattleRulesetHelper {
    /**
     * Pokémon Champions-style PP caps:
     * - base <= 5 (e.g. Protect/stall moves): max 8
     * - base <= 10: max 12
     * - base <= 15: max 16
     * - base >= 20: max 20
     */
    fun championsMaxPp(basePp: Int): Int = when {
        basePp <= 5 -> 8
        basePp <= 10 -> 12
        basePp <= 15 -> 16
        else -> 20
    }

    fun applyPpCapIfNeeded(move: BattleMoveSlot, ruleset: BattleRulesetConfig): BattleMoveSlot {
        if (!ruleset.useChampionsPpCaps) return move
        val cap = championsMaxPp(move.maxPp)
        return move.copy(maxPp = cap, currentPp = move.currentPp.coerceAtMost(cap))
    }

    fun isValidChampionsSp(sp: StatsBlock): Boolean {
        val values = listOf(sp.hp, sp.atk, sp.def, sp.spa, sp.spd, sp.spe)
        return values.all { it in 0..BattleRulesetConfig.CHAMPIONS_MAX_STAT_SP } &&
            values.sum() <= BattleRulesetConfig.CHAMPIONS_TOTAL_SP
    }

    /** Full paralysis roll threshold out of 1000 (125 = 12.5%, 250 = 25%). */
    fun fullParalysisThresholdPermille(ruleset: BattleRulesetConfig): Int =
        if (ruleset.use125PctParalysis) 125 else 250

    /**
     * Evaluates Champions revised sleep wake chance:
     * - Turn 1 asleep: never wakes (0%)
     * - Turn 2 asleep: 33.3% (333/1000)
     * - Turn 3+ asleep: guaranteed wake (1000/1000)
     */
    fun championsSleepWakePermille(sleepTurnsElapsed: Int): Int = when {
        sleepTurnsElapsed <= 0 -> 0
        sleepTurnsElapsed == 1 -> 333
        else -> 1000
    }

    /**
     * Evaluates Champions revised freeze thaw chance:
     * - Turns 1..2 frozen: 25% (250/1000)
     * - Turn 3+ frozen: guaranteed thaw (1000/1000)
     */
    fun championsFreezeThawPermille(freezeTurnsElapsed: Int): Int = when {
        freezeTurnsElapsed >= 2 -> 1000
        else -> 250
    }
}

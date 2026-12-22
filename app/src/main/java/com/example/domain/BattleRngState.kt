package com.example.domain

/**
 * Pure Kotlin immutable-state SplitMix64 PRNG so every battle turn,
 * Undo snapshot, replay, and puzzle is 100% deterministically reproducible.
 */
data class BattleRngState(
    val seed: Long = 0x5EED_CAFE_1234_5678L,
    val step: Long = 0L
) {
    fun nextLong(): Pair<Long, BattleRngState> {
        var z = seed + step * -7046029254386353131L + -7046029254386353131L
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        z = z xor (z ushr 31)
        return z to copy(step = step + 1L)
    }

    fun nextInt(bound: Int): Pair<Int, BattleRngState> {
        require(bound > 0) { "bound must be positive" }
        val (raw, next) = nextLong()
        val positive = raw ushr 1
        return (positive % bound.toLong()).toInt() to next
    }

    fun nextInt(from: Int, until: Int): Pair<Int, BattleRngState> {
        val (offset, next) = nextInt((until - from).coerceAtLeast(1))
        return (from + offset) to next
    }

    fun nextBoolean(): Pair<Boolean, BattleRngState> {
        val (raw, next) = nextLong()
        return ((raw and 1L) == 0L) to next
    }

    companion object {
        fun randomSeed(): BattleRngState = BattleRngState(seed = System.nanoTime() xor 0x2545F4914F6CDD1DL, step = 0L)
    }
}

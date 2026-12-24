package com.example.domain

/**
 * Pure deterministic helpers for advanced competitive move mechanics:
 * Weather Ball, Terrain Pulse, Freeze-Dry, Stored Power / Power Trip, Facade, Hex,
 * Acrobatics, Knock Off, Body Press, Foul Play, Psyshock, and fixed-damage attacks.
 */
object BattleMoveHelpers {

    fun resolveEffectiveMoveType(
        move: BattleMoveSlot,
        field: BattleFieldState
    ): PokeType {
        val spec = move.effectSpec
        if (spec.isWeatherBall) {
            return when (field.weather) {
                Weather.SUN -> PokeType.FIRE
                Weather.RAIN -> PokeType.WATER
                Weather.SAND -> PokeType.ROCK
                Weather.SNOW -> PokeType.ICE
                Weather.NONE -> move.type
            }
        }
        if (spec.isTerrainPulse) {
            return when (field.terrain) {
                Terrain.ELECTRIC -> PokeType.ELECTRIC
                Terrain.GRASSY -> PokeType.GRASS
                Terrain.PSYCHIC -> PokeType.PSYCHIC
                Terrain.MISTY -> PokeType.FAIRY
                Terrain.NONE -> move.type
            }
        }
        return move.type
    }

    fun resolveEffectivePower(
        move: BattleMoveSlot,
        attacker: BattleUnit,
        defender: BattleUnit,
        field: BattleFieldState
    ): Int {
        val spec = move.effectSpec
        var power = move.power ?: 0

        if (spec.isWeatherBall && field.weather != Weather.NONE) {
            power = 100
        }
        if (spec.isTerrainPulse && field.terrain != Terrain.NONE && BattleEffectsRegistry.isGrounded(attacker.effectiveTypes, attacker.ability)) {
            power = 100
        }
        if (spec.scalesWithPositiveStages) {
            power = 20 + 20 * attacker.positiveStageSum()
        }
        if (spec.doublesOnStatus && defender.status != MajorStatus.NONE) {
            power *= 2
        }
        if (spec.doublesOnBurnParPsn && attacker.status in setOf(MajorStatus.BURN, MajorStatus.PARALYSIS, MajorStatus.POISON, MajorStatus.TOXIC)) {
            power *= 2
        }
        if (spec.doublesIfNoItem && attacker.activeItem == HeldItem.NONE) {
            power *= 2
        }
        if (spec.isKnockOff && defender.activeItem != HeldItem.NONE) {
            power = (power * 3) / 2
        }
        return power
    }

    /**
     * Adjusts type effectiveness for special moves like Freeze-Dry (always 2× against Water).
     */
    fun adjustedTypeEffectiveness(
        baseEff: Double,
        moveSpec: MoveEffectSpec,
        defenderTypes: List<PokeType>
    ): Double {
        if (moveSpec.superEffectiveOnWater && PokeType.WATER in defenderTypes) {
            var mult = 1.0
            defenderTypes.forEach { t ->
                mult *= if (t == PokeType.WATER) 2.0 else MainlineMechanics.effectiveness(PokeType.ICE, listOf(t))
            }
            return mult
        }
        return baseEff
    }

    /**
     * Resolves attack/defense stat blocks and stages for Body Press, Foul Play, and Psyshock/Psystrike.
     */
    fun resolveCalcStats(
        move: BattleMoveSlot,
        attacker: BattleUnit,
        defender: BattleUnit,
        atkStatsBase: StatsBlock,
        defStatsBase: StatsBlock
    ): Pair<Pair<StatsBlock, Int>, Pair<StatsBlock, Int>> {
        val spec = move.effectSpec
        var atkStats = atkStatsBase
        var atkStage = if (move.category == MoveCategory.PHYSICAL) attacker.stageAtk else attacker.stageSpa
        var defStats = defStatsBase
        var defStage = if (move.category == MoveCategory.PHYSICAL) defender.stageDef else defender.stageSpd

        if (spec.usesDefForAtk) {
            atkStats = atkStats.copy(atk = attacker.stats.def)
            atkStage = attacker.stageDef
        }
        if (spec.usesTargetAtk) {
            atkStats = atkStats.copy(atk = defender.stats.atk)
            atkStage = defender.stageAtk
        }
        if (spec.targetsPhysicalDef) {
            defStats = defStats.copy(spd = defender.stats.def)
            defStage = defender.stageDef
        }
        return (atkStats to atkStage) to (defStats to defStage)
    }

    /**
     * Returns fixed damage override if the move ignores normal damage formula
     * (Seismic Toss, Night Shade, Endeavor, Final Gambit), or null to use normal calculation.
     */
    fun fixedDamageOverride(
        move: BattleMoveSlot,
        attacker: BattleUnit,
        defender: BattleUnit
    ): Int? {
        val spec = move.effectSpec
        return when {
            spec.fixedDamageLevelBased -> attacker.level.coerceAtLeast(1)
            spec.isEndeavor -> (defender.currentHp - attacker.currentHp).coerceAtLeast(0)
            spec.isFinalGambit -> attacker.currentHp.coerceAtLeast(1)
            else -> null
        }
    }
}

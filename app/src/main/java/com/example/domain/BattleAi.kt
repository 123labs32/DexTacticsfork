package com.example.domain

/**
 * Pure Kotlin offline battle AI opponent (Easy / Normal / Hard) while keeping full manual two-sided control.
 */
enum class AiDifficulty(val label: String) {
    OFF("Manual (2-Side)"),
    EASY("AI: Easy"),
    NORMAL("AI: Normal"),
    HARD("AI: Hard")
}

object BattleAi {

    fun chooseAction(
        state: BattleArenaState,
        slot: BattleSlotId,
        difficulty: AiDifficulty
    ): Pair<BattleAction, BattleRngState> {
        var rng = state.rng
        val unit = state.unitAt(slot)
        if (unit == null || unit.isFainted || difficulty == AiDifficulty.OFF) return BattleAction.Pass to rng

        val legalMoveIndices = unit.moves.indices.filter { BattleEngine.isMoveBlockedForUnit(unit, it) == null }
        val oppSideId = if (slot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A
        val oppSlots = BattleSlotId.forSide(oppSideId, state.format).filter { state.unitAt(it)?.isFainted == false }
        val targetSlot = oppSlots.firstOrNull()
        val targetUnit = targetSlot?.let { state.unitAt(it) }

        if (legalMoveIndices.isEmpty() || targetUnit == null || targetSlot == null) {
            val bench = state.sideOf(slot).healthyBenchForPosition(slot.position, state.format)
            return if (bench.isNotEmpty()) BattleAction.SwitchTo(bench.first()) to rng else BattleAction.Pass to rng
        }

        return when (difficulty) {
            AiDifficulty.EASY -> {
                val (idx, nextRng) = rng.nextInt(legalMoveIndices.size)
                rng = nextRng
                BattleAction.UseMove(legalMoveIndices[idx], targetSlot = targetSlot) to rng
            }
            AiDifficulty.NORMAL -> {
                // Score moves: avoid 0× immunity, prefer super effective, heal below 45% HP
                var bestIdx = legalMoveIndices.first()
                var bestTarget = targetSlot
                var bestScore = -100.0
                for (mIdx in legalMoveIndices) {
                    val mv = unit.moves[mIdx]
                    for (tSlot in oppSlots) {
                        val tu = state.unitAt(tSlot) ?: continue
                        val spec = mv.effectSpec
                        val score = when {
                            spec.healFraction > 0.0 && unit.currentHp < unit.maxHp * 0.45 -> 120.0
                            mv.category == MoveCategory.STATUS && spec.protectKind != ProtectKind.NONE && unit.consecutiveProtectCount == 0 -> 25.0
                            mv.category == MoveCategory.STATUS -> 15.0
                            else -> {
                                val prev = BattleEngine.previewDamage(
                                    attacker = unit,
                                    defender = tu,
                                    move = mv,
                                    field = state.field,
                                    defenderSide = state.sideOf(tSlot),
                                    isDoubles = state.format.isMultiOrDoubles,
                                    attackerSide = state.sideOf(slot)
                                )
                                if (prev.typeEffectiveness == 0.0) -50.0
                                else prev.maxPercent + (if (prev.maxDamage >= tu.currentHp) 50.0 else 0.0)
                            }
                        }
                        if (score > bestScore) {
                            bestScore = score
                            bestIdx = mIdx
                            bestTarget = tSlot
                        }
                    }
                }
                BattleAction.UseMove(bestIdx, targetSlot = bestTarget) to rng
            }
            AiDifficulty.HARD -> {
                // Evaluates KO potential, setup moves at high HP, healing, and switching out of terrible matchups
                var bestAction: BattleAction = BattleAction.UseMove(legalMoveIndices.first(), targetSlot = targetSlot)
                var bestScore = -200.0
                val hpRatio = unit.currentHp.toDouble() / unit.maxHp.toDouble()
                for (mIdx in legalMoveIndices) {
                    val mv = unit.moves[mIdx]
                    val spec = mv.effectSpec
                    for (tSlot in oppSlots) {
                        val tu = state.unitAt(tSlot) ?: continue
                        val score = when {
                            spec.healFraction > 0.0 && hpRatio < 0.5 -> 140.0
                            spec.statChanges.any { it.targetSelf && it.stages >= 2 } && hpRatio > 0.7 && unit.stageAtk < 2 && unit.stageSpa < 2 -> 95.0
                            spec.protectKind != ProtectKind.NONE && unit.status == MajorStatus.TOXIC -> 45.0
                            spec.protectKind != ProtectKind.NONE && unit.consecutiveProtectCount == 0 && hpRatio < 0.35 -> 60.0
                            spec.hazardToSet != null && !state.sideOf(tSlot).hazards.stealthRock && state.field.turnNumber <= 2 -> 75.0
                            mv.category == MoveCategory.STATUS -> 20.0
                            else -> {
                                val prev = BattleEngine.previewDamage(
                                    attacker = unit,
                                    defender = tu,
                                    move = mv,
                                    field = state.field,
                                    defenderSide = state.sideOf(tSlot),
                                    isDoubles = state.format.isMultiOrDoubles,
                                    attackerSide = state.sideOf(slot)
                                )
                                if (prev.typeEffectiveness == 0.0) -100.0
                                else {
                                    val koBonus = if (prev.minDamage >= tu.currentHp) 120.0
                                    else if (prev.maxDamage >= tu.currentHp) 70.0 else 0.0
                                    val accFactor = (mv.accuracy ?: 100) / 100.0
                                    (prev.maxPercent * accFactor) + koBonus
                                }
                            }
                        }
                        if (score > bestScore) {
                            bestScore = score
                            bestAction = BattleAction.UseMove(mIdx, targetSlot = tSlot)
                        }
                    }
                }
                bestAction to rng
            }
            AiDifficulty.OFF -> BattleAction.Pass to rng
        }
    }
}

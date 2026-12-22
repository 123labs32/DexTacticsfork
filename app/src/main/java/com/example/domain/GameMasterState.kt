package com.example.domain

/**
 * Pure Kotlin Game Master override state and controller.
 * Every override is immutable, included in Undo snapshots & replays, and logs a `[GM]` event.
 * Forced Hit overrides accuracy checks, NOT Protect or type immunity unless separately toggled.
 */
enum class ForceOutcome(val label: String) {
    NORMAL("Normal"),
    FORCE_HIT("Force Hit"),
    FORCE_MISS("Force Miss")
}

data class StatBonusMod(
    val id: Long,
    val stat: BattleStatKind,
    val flatDelta: Int = 0,
    val percentDelta: Int = 0,
    val turnsRemaining: Int? = null // null = persists until removed
) {
    fun badgeText(): String {
        val parts = buildList {
            if (flatDelta != 0) add(if (flatDelta > 0) "+$flatDelta" else "$flatDelta")
            if (percentDelta != 0) add(if (percentDelta > 0) "+$percentDelta%" else "$percentDelta%")
        }.joinToString("/")
        val dur = if (turnsRemaining != null) " (${turnsRemaining}t)" else ""
        return "GM ${stat.shortLabel} $parts$dur"
    }
}

data class GameMasterUnitOverride(
    val bonuses: List<StatBonusMod> = emptyList(),
    val forcedAccuracy: ForceOutcome = ForceOutcome.NORMAL,
    val moveAccuracyOverrides: Map<Int, ForceOutcome> = emptyMap(),
    val bypassProtect: Boolean = false,
    val bypassImmunity: Boolean = false,
    val forceCrit: Boolean? = null,
    val forceSecondary: Boolean? = null,
    val forceFullParalysis: Boolean? = null,
    val forceWakeUp: Boolean? = null,
    val forceThaw: Boolean? = null,
    val forcedDamageRollIndex: Int? = null // 0..15
)

data class GameMasterState(
    val turnWideAccuracy: ForceOutcome = ForceOutcome.NORMAL,
    val unitOverrides: Map<BattleSlotId, GameMasterUnitOverride> = emptyMap(),
    val nextBonusId: Long = 1L
) {
    fun overrideFor(slot: BattleSlotId): GameMasterUnitOverride =
        unitOverrides[slot] ?: GameMasterUnitOverride()

    /** Resolution precedence: per-move override -> per-unit override -> turn-wide override -> NORMAL. */
    fun effectiveAccuracyFor(slot: BattleSlotId, moveIndex: Int): ForceOutcome {
        val uo = unitOverrides[slot]
        val perMove = uo?.moveAccuracyOverrides?.get(moveIndex)
        if (perMove != null && perMove != ForceOutcome.NORMAL) return perMove
        val perUnit = uo?.forcedAccuracy
        if (perUnit != null && perUnit != ForceOutcome.NORMAL) return perUnit
        return turnWideAccuracy
    }

    /** Returns combined percentage multiplier for `stat` from active GM timed/persistent bonuses. */
    fun percentMultiplierFor(slot: BattleSlotId, stat: BattleStatKind): Double {
        val list = unitOverrides[slot]?.bonuses?.filter { it.stat == stat }.orEmpty()
        if (list.isEmpty()) return 1.0
        val totalPct = list.sumOf { it.percentDelta }
        return (1.0 + totalPct / 100.0).coerceAtLeast(0.1)
    }

    /** Returns combined flat bonus for `stat` from active GM bonuses. */
    fun flatDeltaFor(slot: BattleSlotId, stat: BattleStatKind): Int =
        unitOverrides[slot]?.bonuses?.filter { it.stat == stat }?.sumOf { it.flatDelta } ?: 0

    fun bonusBadgesFor(slot: BattleSlotId): List<String> =
        unitOverrides[slot]?.bonuses?.map { it.badgeText() }.orEmpty()

    fun tickTurnEnd(): GameMasterState {
        val updated = unitOverrides.mapValues { (_, uo) ->
            val kept = uo.bonuses.mapNotNull { mod ->
                when (mod.turnsRemaining) {
                    null -> mod
                    in 2..Int.MAX_VALUE -> mod.copy(turnsRemaining = mod.turnsRemaining - 1)
                    else -> null
                }
            }
            uo.copy(
                bonuses = kept,
                forcedAccuracy = ForceOutcome.NORMAL,
                moveAccuracyOverrides = emptyMap(),
                forceCrit = null,
                forceSecondary = null,
                forceFullParalysis = null,
                forceWakeUp = null,
                forceThaw = null,
                forcedDamageRollIndex = null
            )
        }
        return copy(turnWideAccuracy = ForceOutcome.NORMAL, unitOverrides = updated)
    }

    fun resetAll(): GameMasterState = GameMasterState()
}

object GameMasterController {

    private fun updateUnit(state: BattleArenaState, slot: BattleSlotId, logMsg: String, transform: (BattleUnit) -> BattleUnit): BattleArenaState {
        val side = state.sideOf(slot)
        val cur = side.unitFor(slot.position) ?: return state
        val next = transform(cur)
        val nextSide = if (side.trainers.isNotEmpty()) {
            val tIdx = side.trainerOwnerIndex(slot.position)
            val tr = side.trainers[tIdx]
            val localPos = side.localSlotOffset(slot.position)
            val idx = tr.activeIndexFor(localPos) ?: return state
            val roster = tr.roster.toMutableList()
            roster[idx] = next
            side.withUpdatedTrainer(tIdx, tr.copy(roster = roster))
        } else {
            val idx = side.activeIndexFor(slot.position) ?: return state
            val roster = side.roster.toMutableList()
            roster[idx] = next
            side.copy(roster = roster)
        }
        val ev = BattleNarrativeEvent(state.nextEventId, state.field.turnNumber, "[GM] $logMsg", BattleEventTone.ABILITY)
        return (if (slot.side == BattleSideId.SIDE_A) state.copy(sideA = nextSide) else state.copy(sideB = nextSide)).copy(
            events = listOf(ev) + state.events.take(199),
            nextEventId = state.nextEventId + 1L
        )
    }

    private fun updateOverride(state: BattleArenaState, slot: BattleSlotId, logMsg: String, transform: (GameMasterUnitOverride, Long) -> Pair<GameMasterUnitOverride, Long>): BattleArenaState {
        val cur = state.gm.overrideFor(slot)
        val (nextOv, nextId) = transform(cur, state.gm.nextBonusId)
        val nextMap = state.gm.unitOverrides.toMutableMap().apply { put(slot, nextOv) }
        val ev = BattleNarrativeEvent(state.nextEventId, state.field.turnNumber, "[GM] $logMsg", BattleEventTone.ABILITY)
        return state.copy(
            gm = state.gm.copy(unitOverrides = nextMap, nextBonusId = nextId),
            events = listOf(ev) + state.events.take(199),
            nextEventId = state.nextEventId + 1L
        )
    }

    fun setHp(state: BattleArenaState, slot: BattleSlotId, value: Int): BattleArenaState =
        updateUnit(state, slot, "${slot.label} HP set to $value") { u -> u.copy(currentHp = value.coerceIn(0, u.maxHp)) }

    fun adjustHpExact(state: BattleArenaState, slot: BattleSlotId, delta: Int): BattleArenaState =
        updateUnit(state, slot, "${slot.label} HP ${if (delta >= 0) "+" else ""}$delta") { u ->
            u.copy(currentHp = (u.currentHp + delta).coerceIn(0, u.maxHp))
        }

    fun adjustHpPercent(state: BattleArenaState, slot: BattleSlotId, pctDelta: Int): BattleArenaState =
        updateUnit(state, slot, "${slot.label} HP ${if (pctDelta >= 0) "+" else ""}$pctDelta%") { u ->
            val delta = ((u.maxHp * pctDelta) / 100.0).toInt()
            u.copy(currentHp = (u.currentHp + delta).coerceIn(0, u.maxHp))
        }

    fun faint(state: BattleArenaState, slot: BattleSlotId): BattleArenaState =
        updateUnit(state, slot, "${slot.label} fainted by GM") { u -> u.copy(currentHp = 0) }

    fun revive(state: BattleArenaState, slot: BattleSlotId, pct: Int = 100): BattleArenaState =
        updateUnit(state, slot, "${slot.label} revived to $pct% HP") { u ->
            val hp = ((u.maxHp * pct.coerceIn(1, 100)) / 100.0).toInt().coerceAtLeast(1)
            u.copy(currentHp = hp, status = MajorStatus.NONE)
        }

    fun setStage(state: BattleArenaState, slot: BattleSlotId, stat: BattleStatKind, value: Int): BattleArenaState =
        updateUnit(state, slot, "${slot.label} ${stat.shortLabel} stage set to ${value.coerceIn(-6, 6)}") { u ->
            val v = value.coerceIn(-6, 6)
            when (stat) {
                BattleStatKind.ATK -> u.copy(stageAtk = v)
                BattleStatKind.DEF -> u.copy(stageDef = v)
                BattleStatKind.SPA -> u.copy(stageSpa = v)
                BattleStatKind.SPD -> u.copy(stageSpd = v)
                BattleStatKind.SPE -> u.copy(stageSpe = v)
                BattleStatKind.ACC -> u.copy(stageAcc = v)
                BattleStatKind.EVA -> u.copy(stageEva = v)
            }
        }

    fun addBonus(state: BattleArenaState, slot: BattleSlotId, stat: BattleStatKind, flatDelta: Int, percentDelta: Int, turns: Int?): BattleArenaState =
        updateOverride(state, slot, "${slot.label} bonus ${stat.shortLabel} ${if (flatDelta != 0) "$flatDelta flat " else ""}${if (percentDelta != 0) "$percentDelta% " else ""}${if (turns != null) "for ${turns}t" else "permanent"}") { ov, id ->
            val mod = StatBonusMod(id, stat, flatDelta, percentDelta, turns)
            ov.copy(bonuses = ov.bonuses + mod) to (id + 1L)
        }

    fun clearBonuses(state: BattleArenaState, slot: BattleSlotId): BattleArenaState =
        updateOverride(state, slot, "${slot.label} GM stat bonuses cleared") { ov, id ->
            ov.copy(bonuses = emptyList()) to id
        }

    fun setAccuracyOverride(state: BattleArenaState, slot: BattleSlotId, outcome: ForceOutcome): BattleArenaState =
        updateOverride(state, slot, "${slot.label} accuracy -> ${outcome.label}") { ov, id ->
            ov.copy(forcedAccuracy = outcome) to id
        }

    fun setMoveAccuracyOverride(state: BattleArenaState, slot: BattleSlotId, moveIndex: Int, outcome: ForceOutcome): BattleArenaState =
        updateOverride(state, slot, "${slot.label} move #${moveIndex + 1} accuracy -> ${outcome.label}") { ov, id ->
            val next = ov.moveAccuracyOverrides.toMutableMap().apply { put(moveIndex, outcome) }
            ov.copy(moveAccuracyOverrides = next) to id
        }

    fun setTurnWideAccuracy(state: BattleArenaState, outcome: ForceOutcome): BattleArenaState {
        val ev = BattleNarrativeEvent(state.nextEventId, state.field.turnNumber, "[GM] Turn-wide accuracy -> ${outcome.label}", BattleEventTone.ABILITY)
        return state.copy(
            gm = state.gm.copy(turnWideAccuracy = outcome),
            events = listOf(ev) + state.events.take(199),
            nextEventId = state.nextEventId + 1L
        )
    }

    fun setBypassFlags(state: BattleArenaState, slot: BattleSlotId, bypassProtect: Boolean, bypassImmunity: Boolean): BattleArenaState =
        updateOverride(state, slot, "${slot.label} bypassProtect=$bypassProtect, bypassImmunity=$bypassImmunity") { ov, id ->
            ov.copy(bypassProtect = bypassProtect, bypassImmunity = bypassImmunity) to id
        }

    fun setRngOverrides(
        state: BattleArenaState,
        slot: BattleSlotId,
        forceCrit: Boolean? = null,
        forceSecondary: Boolean? = null,
        forceFullPar: Boolean? = null,
        forceWake: Boolean? = null,
        forceThaw: Boolean? = null,
        rollIndex: Int? = null
    ): BattleArenaState =
        updateOverride(state, slot, "${slot.label} RNG overrides updated") { ov, id ->
            ov.copy(
                forceCrit = forceCrit,
                forceSecondary = forceSecondary,
                forceFullParalysis = forceFullPar,
                forceWakeUp = forceWake,
                forceThaw = forceThaw,
                forcedDamageRollIndex = rollIndex?.coerceIn(0, 15)
            ) to id
        }

    fun setStatus(state: BattleArenaState, slot: BattleSlotId, status: MajorStatus): BattleArenaState =
        updateUnit(state, slot, "${slot.label} status -> ${status.displayName}") { u ->
            u.copy(status = status, sleepTurnsLeft = if (status == MajorStatus.SLEEP) 2 else 0, toxicCounter = 1)
        }

    fun setMovePp(state: BattleArenaState, slot: BattleSlotId, moveIndex: Int, pp: Int): BattleArenaState =
        updateUnit(state, slot, "${slot.label} move #${moveIndex + 1} PP -> $pp") { u ->
            val list = u.moves.toMutableList()
            if (moveIndex in list.indices) list[moveIndex] = list[moveIndex].copy(currentPp = pp.coerceIn(0, list[moveIndex].maxPp))
            u.copy(moves = list)
        }

    fun setAbility(state: BattleArenaState, slot: BattleSlotId, ability: String): BattleArenaState =
        updateUnit(state, slot, "${slot.label} ability -> $ability") { u -> u.copy(ability = ability.trim().ifBlank { u.ability }) }

    fun setHeldItem(state: BattleArenaState, slot: BattleSlotId, item: HeldItem): BattleArenaState =
        updateUnit(state, slot, "${slot.label} item -> ${item.displayName}") { u -> u.copy(heldItem = item, itemConsumed = false) }

    fun setTypes(state: BattleArenaState, slot: BattleSlotId, types: List<PokeType>): BattleArenaState =
        updateUnit(state, slot, "${slot.label} types -> ${types.joinToString("/") { it.displayName }}") { u ->
            u.copy(types = types.ifEmpty { u.types })
        }

    fun resetAll(state: BattleArenaState): BattleArenaState {
        val ev = BattleNarrativeEvent(state.nextEventId, state.field.turnNumber, "[GM] Reset all overrides", BattleEventTone.ABILITY)
        return state.copy(
            gm = state.gm.resetAll(),
            events = listOf(ev) + state.events.take(199),
            nextEventId = state.nextEventId + 1L
        )
    }
}

package com.example.domain

import kotlin.math.floor
import kotlin.math.pow
import kotlin.random.Random

enum class BattleSideId { SIDE_A, SIDE_B }

enum class BattleFormat(
    val label: String,
    val activeSlots: Int,
    val sideATrainers: Int = 1,
    val sideBTrainers: Int = 1
) {
    SINGLES("1v1 Singles", 1, 1, 1),
    DOUBLES("2v2 Doubles", 2, 1, 1),
    TWO_VS_ONE("2v1 Team", 2, 2, 1),
    MULTI_2V2("2v2 Multi", 2, 2, 2);

    val isMultiOrDoubles: Boolean get() = activeSlots == 2
}

enum class BattleSlotId(val side: BattleSideId, val position: Int, val label: String) {
    A1(BattleSideId.SIDE_A, 0, "A1"),
    A2(BattleSideId.SIDE_A, 1, "A2"),
    B1(BattleSideId.SIDE_B, 0, "B1"),
    B2(BattleSideId.SIDE_B, 1, "B2");

    companion object {
        fun forSide(side: BattleSideId, format: BattleFormat): List<BattleSlotId> = when (side) {
            BattleSideId.SIDE_A -> if (format.activeSlots == 1) listOf(A1) else listOf(A1, A2)
            BattleSideId.SIDE_B -> if (format.activeSlots == 1) listOf(B1) else listOf(B1, B2)
        }
    }
}

data class SideHazards(
    val stealthRock: Boolean = false,
    val spikesLayers: Int = 0,
    val toxicSpikesLayers: Int = 0,
    val stickyWeb: Boolean = false
) {
    val hasAny: Boolean get() = stealthRock || spikesLayers > 0 || toxicSpikesLayers > 0 || stickyWeb
    fun summaryChips(): List<String> = buildList {
        if (stealthRock) add("SR")
        if (spikesLayers > 0) add("SPK×$spikesLayers")
        if (toxicSpikesLayers > 0) add("TSPK×$toxicSpikesLayers")
        if (stickyWeb) add("WEB")
    }
}

data class BattleMoveSlot(
    val apiName: String,
    val displayName: String,
    val type: PokeType,
    val category: MoveCategory,
    val power: Int?,
    val accuracy: Int?,
    val maxPp: Int,
    val currentPp: Int,
    val priority: Int = 0,
    val targetApiName: String = "selected-pokemon",
    // PokéAPI enrichment metadata
    val ailment: MajorStatus = MajorStatus.NONE,
    val ailmentChancePct: Int = 0,
    val inflictsConfusion: Boolean = false,
    val flinchChancePct: Int = 0,
    val statChanges: List<StatStageChange> = emptyList(),
    val drainPct: Int = 0,
    val healingPct: Int = 0,
    val minHits: Int = 1,
    val maxHits: Int = 1,
    val critRate: Int = 0
) {
    val effectSpec: MoveEffectSpec get() = MoveEffectsCatalog.resolveSpec(this)
    val supportLevel: MoveSupportLevel get() = effectSpec.supportLevel
    val supportNote: String get() = effectSpec.supportNote

    val isSpreadMove: Boolean
        get() = effectSpec.isSpread ||
            targetApiName in setOf("all-opponents", "all-other-pokemon", "all-pokemon") ||
            BattleEffectsRegistry.isKnownSpreadMove(apiName)

    companion object {
        fun fromMoveDetail(detail: MoveDetail, overrideCurrentPp: Int? = null): BattleMoveSlot {
            val basePp = (detail.pp ?: 15).coerceAtLeast(1)
            return BattleMoveSlot(
                apiName = detail.apiName,
                displayName = detail.displayName,
                type = detail.type,
                category = detail.category,
                power = detail.power,
                accuracy = detail.accuracy,
                maxPp = basePp,
                currentPp = (overrideCurrentPp ?: basePp).coerceIn(0, basePp),
                priority = detail.priority,
                targetApiName = detail.targetApiName,
                ailment = detail.ailment,
                ailmentChancePct = detail.ailmentChancePct,
                inflictsConfusion = detail.inflictsConfusion,
                flinchChancePct = detail.flinchChancePct,
                statChanges = detail.statChanges,
                drainPct = detail.drainPct,
                healingPct = detail.healingPct,
                minHits = detail.minHits,
                maxHits = detail.maxHits,
                critRate = detail.critRate
            )
        }
    }
}

data class BattleUnit(
    val pokemonId: Int,
    val name: String,
    val types: List<PokeType>,
    val level: Int,
    val nature: Nature,
    val ability: String,
    val baseStats: StatsBlock,
    val ivs: StatsBlock,
    val evs: StatsBlock,
    val moves: List<BattleMoveSlot>,
    val currentHp: Int,
    val heldItem: HeldItem = HeldItem.NONE,
    val itemConsumed: Boolean = false,
    val teraType: PokeType? = null,
    val isTerastallized: Boolean = false,
    val status: MajorStatus = MajorStatus.NONE,
    val toxicCounter: Int = 1,
    val sleepTurnsLeft: Int = 0,
    val stageAtk: Int = 0,
    val stageDef: Int = 0,
    val stageSpa: Int = 0,
    val stageSpd: Int = 0,
    val stageSpe: Int = 0,
    val stageAcc: Int = 0,
    val stageEva: Int = 0,
    val lockedMoveIndex: Int? = null,
    val linkedTeamMemberId: Long? = null,
    val isProtected: Boolean = false,
    val protectKind: ProtectKind = ProtectKind.NONE,
    val consecutiveProtectCount: Int = 0,
    val flashFireBoosted: Boolean = false,
    // Phase 1 volatile states
    val flinched: Boolean = false,
    val hasActedThisTurn: Boolean = false,
    val substituteHp: Int = 0,
    val leechSeeded: Boolean = false,
    val tauntTurns: Int = 0,
    val encoreTurns: Int = 0,
    val encoredMoveIndex: Int? = null,
    val disableTurns: Int = 0,
    val disabledMoveIndex: Int? = null,
    val yawnPending: Int = 0, // 2 = drowsy now, 1 = falls asleep end of this turn
    val confusionTurns: Int = 0,
    val roostedThisTurn: Boolean = false,
    val chargingMoveIndex: Int? = null,
    val lastUsedMoveIndex: Int? = null,
    val turnsOnField: Int = 0,
    val helpingHandActive: Boolean = false,
    val gender: PokemonGender = PokemonGender.UNKNOWN,
    val isShiny: Boolean = false,
    val canEvolve: Boolean = true,
    val maxHpBonusPct: Int = 0
) {
    val stats: StatsBlock = MainlineMechanics.calculateStats(baseStats, ivs, evs, level, nature, pokemonId)

    val maxHp: Int
        get() = if (maxHpBonusPct > 0) (stats.hp * (1.0 + maxHpBonusPct / 100.0)).toInt().coerceAtLeast(1)
        else stats.hp.coerceAtLeast(1)
    val isFainted: Boolean get() = currentHp <= 0
    val effectiveTypes: List<PokeType>
        get() {
            val base = if (isTerastallized && teraType != null) listOf(teraType) else types
            if (!roostedThisTurn) return base
            val withoutFlying = base.filterNot { it == PokeType.FLYING }
            return withoutFlying.ifEmpty { listOf(PokeType.NORMAL) }
        }
    val activeItem: HeldItem get() = if (itemConsumed) HeldItem.NONE else heldItem
    fun displayArtwork(shiny: Boolean = isShiny): String = artworkUrlFor(pokemonId, shiny)
    val artworkUrl: String get() = artworkUrlFor(pokemonId, isShiny)

    val effectiveSpeed: Int
        get() = MainlineMechanics.calculateEffectiveSpeed(
            rawSpeed = stats.spe,
            stage = stageSpe,
            heldItem = activeItem,
            isParalyzed = status == MajorStatus.PARALYSIS,
            hasTailwind = false
        )

    fun stageFor(stat: BattleStatKind): Int = when (stat) {
        BattleStatKind.ATK -> stageAtk
        BattleStatKind.DEF -> stageDef
        BattleStatKind.SPA -> stageSpa
        BattleStatKind.SPD -> stageSpd
        BattleStatKind.SPE -> stageSpe
        BattleStatKind.ACC -> stageAcc
        BattleStatKind.EVA -> stageEva
    }

    fun withStageDelta(stat: BattleStatKind, delta: Int): Pair<BattleUnit, Int> {
        val current = stageFor(stat)
        val next = (current + delta).coerceIn(-6, 6)
        val applied = next - current
        val updated = when (stat) {
            BattleStatKind.ATK -> copy(stageAtk = next)
            BattleStatKind.DEF -> copy(stageDef = next)
            BattleStatKind.SPA -> copy(stageSpa = next)
            BattleStatKind.SPD -> copy(stageSpd = next)
            BattleStatKind.SPE -> copy(stageSpe = next)
            BattleStatKind.ACC -> copy(stageAcc = next)
            BattleStatKind.EVA -> copy(stageEva = next)
        }
        return updated to applied
    }

    /** Returns formatted stage badges like "+2 ATK", "-1 SPE" for the battle HUD. */
    fun statStageChips(): List<Pair<String, Boolean>> = buildList {
        BattleStatKind.entries.forEach { stat ->
            val v = stageFor(stat)
            if (v != 0) {
                val sign = if (v > 0) "+" else ""
                add("$sign$v ${stat.shortLabel}" to (v > 0))
            }
        }
    }

    /** Returns concise volatile status chips for the battle HUD. */
    fun volatileChips(): List<String> = buildList {
        if (isProtected) {
            add(
                when (protectKind) {
                    ProtectKind.SPIKY_SHIELD -> "SPIKY"
                    ProtectKind.KINGS_SHIELD -> "KING"
                    ProtectKind.BANEFUL_BUNKER -> "BUNKER"
                    else -> "PROT"
                }
            )
        }
        if (substituteHp > 0) add("SUB $substituteHp")
        if (leechSeeded) add("SEED")
        if (tauntTurns > 0) add("TAUNT $tauntTurns")
        if (encoreTurns > 0) add("ENC $encoreTurns")
        if (disableTurns > 0) add("DIS $disableTurns")
        if (yawnPending > 0) add("YAWN")
        if (confusionTurns > 0) add("CONF")
        if (roostedThisTurn) add("ROOST")
        if (helpingHandActive) add("HH 1.5×")
        if (chargingMoveIndex != null) add("CHRG")
    }

    fun resetStagesAndLock(): BattleUnit = copy(
        stageAtk = 0, stageDef = 0, stageSpa = 0, stageSpd = 0, stageSpe = 0,
        stageAcc = 0, stageEva = 0,
        lockedMoveIndex = null, toxicCounter = 1, isProtected = false,
        protectKind = ProtectKind.NONE, consecutiveProtectCount = 0,
        flinched = false, hasActedThisTurn = false,
        substituteHp = 0, leechSeeded = false, tauntTurns = 0,
        encoreTurns = 0, encoredMoveIndex = null,
        disableTurns = 0, disabledMoveIndex = null,
        yawnPending = 0, confusionTurns = 0, roostedThisTurn = false,
        chargingMoveIndex = null, lastUsedMoveIndex = null,
        turnsOnField = 0, helpingHandActive = false
    )
}

data class BattleSideState(
    val id: BattleSideId,
    val trainerLabel: String,
    val roster: List<BattleUnit>,
    val activeIndex: Int = 0,
    val activeIndex2: Int? = null, // Used in 2v2 Doubles
    val tailwindTurns: Int = 0,
    val reflectTurns: Int = 0,
    val lightScreenTurns: Int = 0,
    val auroraVeilTurns: Int = 0,
    val hazards: SideHazards = SideHazards(),
    val hasUsedTera: Boolean = false,
    val wideGuardActive: Boolean = false,
    val quickGuardActive: Boolean = false,
    val trainers: List<BattleTrainerState> = emptyList()
) {
    val activeUnit: BattleUnit? get() = unitFor(0)
    val activeUnit2: BattleUnit? get() = unitFor(1)

    fun activeIndexFor(pos: Int): Int? =
        if (trainers.isNotEmpty()) trainerAt(pos).activeIndexFor(localSlotOffset(pos))
        else if (pos == 0) activeIndex else activeIndex2

    fun unitFor(pos: Int): BattleUnit? =
        if (trainers.isNotEmpty()) trainerAt(pos).unitFor(localSlotOffset(pos))
        else activeIndexFor(pos)?.let { roster.getOrNull(it) }

    fun trainerLabelFor(pos: Int): String =
        if (trainers.isNotEmpty()) trainerAt(pos).label else trainerLabel

    fun healthyBenchIndices(format: BattleFormat): List<Int> {
        val activeSet = buildSet {
            add(activeIndex)
            if (format.activeSlots == 2 && activeIndex2 != null) add(activeIndex2)
        }
        return roster.indices.filter { it !in activeSet && !roster[it].isFainted }
    }

    val healthyBenchIndices: List<Int>
        get() = healthyBenchIndices(if (activeIndex2 != null) BattleFormat.DOUBLES else BattleFormat.SINGLES)

    val allFainted: Boolean get() =
        if (trainers.isNotEmpty()) trainers.all { it.allFainted }
        else roster.isNotEmpty() && roster.all { it.isFainted }

    val faintedCount: Int get() =
        if (trainers.isNotEmpty()) trainers.sumOf { it.faintedCount }
        else roster.count { it.isFainted }
}

sealed interface BattleAction {
    data class UseMove(
        val moveIndex: Int,
        val terastallize: Boolean = false,
        val targetSlot: BattleSlotId? = null
    ) : BattleAction
    data class SwitchTo(val unitIndex: Int) : BattleAction
    data object Pass : BattleAction
}

data class BattleFieldState(
    val weather: Weather = Weather.NONE,
    val terrain: Terrain = Terrain.NONE,
    val trickRoomTurns: Int = 0,
    val turnNumber: Int = 1
)

enum class BattleEventTone { NEUTRAL, SIDE_A, SIDE_B, SUPER, RESIST, ITEM, STATUS, KO, TERA, ABILITY, HAZARD }

data class BattleNarrativeEvent(
    val id: Long,
    val turn: Int,
    val text: String,
    val tone: BattleEventTone = BattleEventTone.NEUTRAL
)

data class BattleAnimCue(
    val sequence: Long = 0L,
    val attackerSlot: BattleSlotId? = null,
    val hitSlots: List<BattleSlotId> = emptyList(),
    val teraSlots: List<BattleSlotId> = emptyList(),
    val bannerText: String? = null
)

data class BattleArenaState(
    val format: BattleFormat = BattleFormat.SINGLES,
    val sideA: BattleSideState = BattleSideState(BattleSideId.SIDE_A, "Blue Side", emptyList()),
    val sideB: BattleSideState = BattleSideState(BattleSideId.SIDE_B, "Red Side", emptyList()),
    val field: BattleFieldState = BattleFieldState(),
    val isBattleActive: Boolean = false,
    val pendingActions: Map<BattleSlotId, BattleAction> = emptyMap(),
    val selectingSlot: BattleSlotId = BattleSlotId.A1,
    val forcedSwitchSlots: List<BattleSlotId> = emptyList(),
    val winner: BattleSideId? = null,
    val events: List<BattleNarrativeEvent> = emptyList(),
    val nextEventId: Long = 1L,
    val showDamagePreview: Boolean = true,
    val animCue: BattleAnimCue = BattleAnimCue(),
    val canUndo: Boolean = false,
    val rng: BattleRngState = BattleRngState(),
    val twoVsOneBalance: TwoVsOneBalanceConfig = TwoVsOneBalanceConfig.DEFAULT,
    val gm: GameMasterState = GameMasterState(),
    val ruleset: BattleRulesetConfig = BattleRulesetConfig.DEFAULT,
    val aiDifficulty: AiDifficulty = AiDifficulty.OFF,
    val passAndPlay: Boolean = false,
    val animationSpeed: Float = 1.0f
) {
    // Convenience properties for Singles backwards compatibility
    val pendingActionA: BattleAction? get() = pendingActions[BattleSlotId.A1]
    val pendingActionB: BattleAction? get() = pendingActions[BattleSlotId.B1]
    val mustSwitchA: Boolean get() = BattleSlotId.A1 in forcedSwitchSlots || BattleSlotId.A2 in forcedSwitchSlots
    val mustSwitchB: Boolean get() = BattleSlotId.B1 in forcedSwitchSlots || BattleSlotId.B2 in forcedSwitchSlots
    val selectingSide: BattleSideId get() = selectingSlot.side

    fun unitAt(slot: BattleSlotId): BattleUnit? {
        val side = if (slot.side == BattleSideId.SIDE_A) sideA else sideB
        return side.unitFor(slot.position)
    }

    fun sideOf(slot: BattleSlotId): BattleSideState =
        if (slot.side == BattleSideId.SIDE_A) sideA else sideB

    fun activeSlots(): List<BattleSlotId> =
        BattleSlotId.forSide(BattleSideId.SIDE_A, format) + BattleSlotId.forSide(BattleSideId.SIDE_B, format)

    fun allLivingSlotsReady(): Boolean {
        val needed = activeSlots().filter {
            unitAt(it)?.isFainted == false &&
                (aiDifficulty == AiDifficulty.OFF || it.side == BattleSideId.SIDE_A)
        }
        return needed.all { pendingActions.containsKey(it) }
    }
}

/**
 * Pure Kotlin data-driven battle engine supporting:
 * - 1v1 Singles AND 2v2 Doubles (spread 0.75× damage, redirection, Helping Hand, Wide/Quick Guard)
 * - MoveEffectsCatalog data-driven move execution (zero silent/fake fallbacks)
 * - Protect / Detect / Spiky Shield / King's Shield / Baneful Bunker (1/3^n decay)
 * - Substitute, Leech Seed, Taunt, Encore, Disable, Yawn, Confusion, Roost, Roar, Fake Out
 * - Multi-hit, charge moves, pivot switching, entry hazards, screens, Tailwind, Trick Room
 * - Seeded immutable BattleRngState for exact deterministic Undo & Replays
 */
object BattleEngine {

    fun isMoveBlockedForUnit(unit: BattleUnit, moveIndex: Int): String? {
        val move = unit.moves.getOrNull(moveIndex) ?: return "Missing move"
        if (move.currentPp <= 0) return "No PP left"
        if (unit.activeItem == HeldItem.ASSAULT_VEST && move.category == MoveCategory.STATUS) {
            return "Blocked by Assault Vest"
        }
        if (unit.tauntTurns > 0 && move.category == MoveCategory.STATUS) {
            return "Blocked by Taunt"
        }
        if (unit.disableTurns > 0 && unit.disabledMoveIndex == moveIndex) {
            return "Disabled"
        }
        if (unit.encoreTurns > 0 && unit.encoredMoveIndex != null && unit.encoredMoveIndex != moveIndex) {
            return "Locked by Encore"
        }
        if (unit.lockedMoveIndex != null && unit.lockedMoveIndex != moveIndex) {
            return "Locked by Choice item"
        }
        return null
    }

    fun previewDamage(
        attacker: BattleUnit,
        defender: BattleUnit,
        move: BattleMoveSlot,
        field: BattleFieldState,
        defenderSide: BattleSideState,
        terastallizeNow: Boolean = false,
        isDoubles: Boolean = false,
        attackerSide: BattleSideState? = null
    ): DamageResult {
        val atkTera = if (terastallizeNow && attacker.teraType != null) attacker.teraType
        else if (attacker.isTerastallized) attacker.teraType else null
        val defTera = if (defender.isTerastallized) defender.teraType else null
        val atkStage = if (move.category == MoveCategory.PHYSICAL) attacker.stageAtk else attacker.stageSpa
        val defStage = if (move.category == MoveCategory.PHYSICAL) defender.stageDef else defender.stageSpd
        val screen = defenderSide.auroraVeilTurns > 0 ||
            (move.category == MoveCategory.PHYSICAL && defenderSide.reflectTurns > 0) ||
            (move.category == MoveCategory.SPECIAL && defenderSide.lightScreenTurns > 0)

        return MainlineMechanics.calculateDamage(
            attackerLevel = attacker.level,
            attackerStats = attacker.stats,
            attackerTypes = attacker.types,
            defenderStats = defender.stats,
            defenderTypes = if (defender.roostedThisTurn) defender.effectiveTypes else defender.types,
            moveType = move.type,
            moveCategory = move.category,
            movePower = move.power ?: 0,
            attackStage = atkStage,
            defenseStage = defStage,
            weather = field.weather,
            terrain = field.terrain,
            isCritical = move.effectSpec.alwaysCrit,
            isBurned = attacker.status == MajorStatus.BURN,
            hasScreen = screen,
            attackerItem = attacker.activeItem,
            defenderItem = defender.activeItem,
            attackerPokemonId = attacker.pokemonId,
            attackerTeraType = atkTera,
            defenderTeraType = defTera,
            attackerAbility = attacker.ability,
            defenderAbility = defender.ability,
            defenderAtFullHp = defender.currentHp >= defender.maxHp,
            attackerFlashFire = attacker.flashFireBoosted,
            isSpreadMove = move.isSpreadMove,
            isDoubles = isDoubles,
            defenderCanEvolve = defender.canEvolve,
            helpingHandActive = attacker.helpingHandActive,
            supremeOverlordFainted = attackerSide?.faintedCount ?: 0
        )
    }

    /** Backwards-compatible Singles entry point used in unit tests and quick calls. */
    fun resolveTurn(
        state: BattleArenaState,
        actionA: BattleAction,
        actionB: BattleAction,
        random: Random = Random.Default
    ): BattleArenaState {
        val rngSeed = if (random === Random.Default) state.rng else BattleRngState(seed = random.nextLong())
        return resolveTurn(
            state = state.copy(rng = rngSeed),
            actions = mapOf(BattleSlotId.A1 to actionA, BattleSlotId.B1 to actionB)
        )
    }

    fun resolveTurn(
        state: BattleArenaState,
        actions: Map<BattleSlotId, BattleAction>,
        random: Random = Random.Default
    ): BattleArenaState {
        var rng = if (random === Random.Default) state.rng else BattleRngState(seed = random.nextLong())
        fun nextInt(bound: Int): Int {
            val (v, n) = rng.nextInt(bound)
            rng = n
            return v
        }
        fun nextInt(from: Int, until: Int): Int {
            val (v, n) = rng.nextInt(from, until)
            rng = n
            return v
        }
        fun nextBool(): Boolean {
            val (v, n) = rng.nextBoolean()
            rng = n
            return v
        }

        var sA = state.sideA.copy(wideGuardActive = false, quickGuardActive = false)
        var sB = state.sideB.copy(wideGuardActive = false, quickGuardActive = false)
        var field = state.field
        val format = state.format
        val isDoubles = format.isMultiOrDoubles
        val newEvents = mutableListOf<BattleNarrativeEvent>()
        var evId = state.nextEventId
        val turn = field.turnNumber
        val hitSlots = mutableListOf<BattleSlotId>()
        val teraSlots = mutableListOf<BattleSlotId>()
        val forcedSwitches = mutableListOf<BattleSlotId>()
        val redirectedTargetForSide = mutableMapOf<BattleSideId, BattleSlotId>()
        var primaryAttacker: BattleSlotId? = null
        var bannerText: String? = null

        fun log(text: String, tone: BattleEventTone = BattleEventTone.NEUTRAL) {
            newEvents.add(BattleNarrativeEvent(evId++, turn, text, tone))
        }

        fun getSide(id: BattleSideId): BattleSideState = if (id == BattleSideId.SIDE_A) sA else sB
        fun setSide(side: BattleSideState) { if (side.id == BattleSideId.SIDE_A) sA = side else sB = side }
        fun getUnit(slot: BattleSlotId): BattleUnit? = getSide(slot.side).unitFor(slot.position)
        fun setUnit(slot: BattleSlotId, unit: BattleUnit) {
            val side = getSide(slot.side)
            if (side.trainers.isNotEmpty()) {
                val tIdx = side.trainerOwnerIndex(slot.position)
                val trainer = side.trainers.getOrNull(tIdx) ?: return
                val localPos = side.localSlotOffset(slot.position)
                val idx = trainer.activeIndexFor(localPos) ?: return
                if (idx !in trainer.roster.indices) return
                val list = trainer.roster.toMutableList()
                list[idx] = unit
                setSide(side.withUpdatedTrainer(tIdx, trainer.copy(roster = list)))
            } else {
                val idx = side.activeIndexFor(slot.position) ?: return
                if (idx !in side.roster.indices) return
                val list = side.roster.toMutableList()
                list[idx] = unit
                setSide(side.copy(roster = list))
            }
        }
        fun switchUnitOnSlot(side: BattleSideState, pos: Int, newLocalIdx: Int, regenOutgoing: Boolean): Pair<BattleSideState, Pair<BattleUnit, Int>?> {
            if (side.trainers.isNotEmpty()) {
                val tIdx = side.trainerOwnerIndex(pos)
                val trainer = side.trainers.getOrNull(tIdx) ?: return side to null
                val localPos = side.localSlotOffset(pos)
                val oldIdx = trainer.activeIndexFor(localPos) ?: return side to null
                if (newLocalIdx !in trainer.roster.indices || trainer.roster[newLocalIdx].isFainted) return side to null
                val dualActive = side.trainers.size == 1 && format.activeSlots == 2
                val otherIdx = if (dualActive) trainer.activeIndexFor(1 - localPos) else null
                if (newLocalIdx == oldIdx || newLocalIdx == otherIdx) return side to null
                val list = trainer.roster.toMutableList()
                val outgoing = list[oldIdx]
                val regenHeal = if (regenOutgoing && !outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                list[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
                val updatedTrainer = if (localPos == 0) trainer.copy(roster = list, activeIndex = newLocalIdx)
                else trainer.copy(roster = list, activeIndex2 = newLocalIdx)
                return side.withUpdatedTrainer(tIdx, updatedTrainer) to (outgoing to regenHeal)
            } else {
                val oldIdx = side.activeIndexFor(pos) ?: return side to null
                if (newLocalIdx !in side.roster.indices || side.roster[newLocalIdx].isFainted) return side to null
                val otherActiveIdx = if (isDoubles) side.activeIndexFor(1 - pos) else null
                if (newLocalIdx == oldIdx || newLocalIdx == otherActiveIdx) return side to null
                val roster = side.roster.toMutableList()
                val outgoing = roster[oldIdx]
                val regenHeal = if (regenOutgoing && !outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
                val updatedSide = if (pos == 0) side.copy(roster = roster, activeIndex = newLocalIdx)
                else side.copy(roster = roster, activeIndex2 = newLocalIdx)
                return updatedSide to (outgoing to regenHeal)
            }
        }

        fun otherSideId(side: BattleSideId): BattleSideId =
            if (side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A

        fun applySwitchInEffects(slot: BattleSlotId) {
            var side = getSide(slot.side)
            var u = getUnit(slot) ?: return
            if (u.isFainted) return

            // 1. Entry Hazards
            val hz = side.hazards
            val ignores = BattleEffectsRegistry.ignoresHazardDamage(u)
            if (hz.stealthRock && !ignores) {
                val srDmg = MainlineMechanics.stealthRockDamage(u.maxHp, u.effectiveTypes, false)
                u = u.copy(currentHp = (u.currentHp - srDmg).coerceAtLeast(0))
                log("Pointed stones dug into ${u.name} (-$srDmg HP)!", BattleEventTone.HAZARD)
            }
            if (!u.isFainted && hz.spikesLayers > 0 && !ignores) {
                val spDmg = MainlineMechanics.spikesDamage(u.maxHp, hz.spikesLayers, u.effectiveTypes, u.ability, false)
                if (spDmg > 0) {
                    u = u.copy(currentHp = (u.currentHp - spDmg).coerceAtLeast(0))
                    log("${u.name} was hurt by Spikes (-$spDmg HP)!", BattleEventTone.HAZARD)
                }
            }
            if (!u.isFainted && hz.toxicSpikesLayers > 0 && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                if (PokeType.POISON in u.effectiveTypes) {
                    side = side.copy(hazards = hz.copy(toxicSpikesLayers = 0))
                    setSide(side)
                    log("${u.name} absorbed the Toxic Spikes!", BattleEventTone.HAZARD)
                } else if (!ignores && u.status == MajorStatus.NONE && PokeType.STEEL !in u.effectiveTypes) {
                    val st = if (hz.toxicSpikesLayers >= 2) MajorStatus.TOXIC else MajorStatus.POISON
                    u = u.copy(status = st, toxicCounter = 1)
                    log("${u.name} was poisoned by Toxic Spikes!", BattleEventTone.HAZARD)
                }
            }
            if (!u.isFainted && hz.stickyWeb && !ignores && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                val (webbed, _) = u.withStageDelta(BattleStatKind.SPE, -1)
                u = webbed
                log("${u.name} was caught in a Sticky Web (-1 Spe)!", BattleEventTone.HAZARD)
            }
            setUnit(slot, u)
            if (u.isFainted) {
                log("${u.name} fainted from hazards!", BattleEventTone.KO)
                return
            }

            // 2. Switch-in Ability Triggers
            val ab = BattleEffectsRegistry.normalizeAbility(u.ability)
            when (ab) {
                "intimidate" -> {
                    val foes = BattleSlotId.forSide(otherSideId(slot.side), format)
                    foes.forEach { foeSlot ->
                        val foe = getUnit(foeSlot) ?: return@forEach
                        if (!foe.isFainted) {
                            if (BattleEffectsRegistry.hasInnerFocus(foe.ability)) {
                                log("${foe.name}'s Inner Focus blocked Intimidate!", BattleEventTone.ABILITY)
                            } else {
                                val (dropped, delta) = foe.withStageDelta(BattleStatKind.ATK, -1)
                                setUnit(foeSlot, dropped)
                                if (delta < 0) log("${u.name}'s Intimidate lowered ${foe.name}'s Attack!", BattleEventTone.ABILITY)
                            }
                        }
                    }
                    bannerText = "${u.name}: Intimidate!"
                }
                "drought" -> { field = field.copy(weather = Weather.SUN); log("${u.name}'s Drought made the sunlight harsh!", BattleEventTone.ABILITY); bannerText = "Drought · Harsh Sun" }
                "drizzle" -> { field = field.copy(weather = Weather.RAIN); log("${u.name}'s Drizzle made it rain!", BattleEventTone.ABILITY); bannerText = "Drizzle · Rain" }
                "sand-stream" -> { field = field.copy(weather = Weather.SAND); log("${u.name}'s Sand Stream kicked up a sandstorm!", BattleEventTone.ABILITY); bannerText = "Sand Stream" }
                "snow-warning" -> { field = field.copy(weather = Weather.SNOW); log("${u.name}'s Snow Warning started a snowstorm!", BattleEventTone.ABILITY); bannerText = "Snow Warning" }
                "electric-surge" -> { field = field.copy(terrain = Terrain.ELECTRIC); log("${u.name}'s Electric Surge electrified the field!", BattleEventTone.ABILITY) }
                "grassy-surge" -> { field = field.copy(terrain = Terrain.GRASSY); log("${u.name}'s Grassy Surge grew lush grass!", BattleEventTone.ABILITY) }
                "psychic-surge" -> { field = field.copy(terrain = Terrain.PSYCHIC); log("${u.name}'s Psychic Surge made the field eerie!", BattleEventTone.ABILITY) }
                "misty-surge" -> { field = field.copy(terrain = Terrain.MISTY); log("${u.name}'s Misty Surge shrouded the field!", BattleEventTone.ABILITY) }
            }
        }

        fun applyStageChange(slot: BattleSlotId, stat: BattleStatKind, delta: Int, reason: String? = null) {
            val u = getUnit(slot) ?: return
            if (u.isFainted || delta == 0) return
            val (next, applied) = u.withStageDelta(stat, delta)
            setUnit(slot, next)
            val prefix = if (reason != null) "$reason: " else ""
            if (applied == 0) {
                val limit = if (delta > 0) "higher" else "lower"
                log("$prefix${u.name}'s ${stat.fullLabel} won't go any $limit!", BattleEventTone.NEUTRAL)
            } else {
                val desc = when {
                    applied >= 3 -> "drastically rose"
                    applied == 2 -> "sharply rose"
                    applied == 1 -> "rose"
                    applied == -1 -> "fell"
                    applied == -2 -> "harshly fell"
                    else -> "severely fell"
                }
                val sign = if (applied > 0) "+" else ""
                log("$prefix${u.name}'s ${stat.fullLabel} $desc ($sign$applied)!", BattleEventTone.STATUS)
            }
        }

        fun ruinMultipliers(atk: BattleUnit, def: BattleUnit, category: MoveCategory): Pair<Double, Double> {
            val activeUnits = state.activeSlots().mapNotNull { getUnit(it) }.filterNot { it.isFainted }
            var atkMult = 1.0
            var defMult = 1.0
            if (category == MoveCategory.PHYSICAL) {
                if (activeUnits.any { BattleEffectsRegistry.isTabletsOfRuin(it.ability) } && !BattleEffectsRegistry.isTabletsOfRuin(atk.ability)) atkMult *= 0.75
                if (activeUnits.any { BattleEffectsRegistry.isSwordOfRuin(it.ability) } && !BattleEffectsRegistry.isSwordOfRuin(def.ability)) defMult *= 0.75
            } else if (category == MoveCategory.SPECIAL) {
                if (activeUnits.any { BattleEffectsRegistry.isVesselOfRuin(it.ability) } && !BattleEffectsRegistry.isVesselOfRuin(atk.ability)) atkMult *= 0.75
                if (activeUnits.any { BattleEffectsRegistry.isBeadsOfRuin(it.ability) } && !BattleEffectsRegistry.isBeadsOfRuin(def.ability)) defMult *= 0.75
            }
            return atkMult to defMult
        }

        // Track whether each active unit used a protect move this turn (so consecutive counter resets properly)
        val usedProtectThisTurn = mutableSetOf<BattleSlotId>()

        // Clear per-turn transient flags
        state.activeSlots().forEach { slot ->
            getUnit(slot)?.let {
                setUnit(
                    slot,
                    it.copy(
                        isProtected = false,
                        protectKind = ProtectKind.NONE,
                        flinched = false,
                        hasActedThisTurn = false,
                        roostedThisTurn = false,
                        helpingHandActive = false
                    )
                )
            }
        }

        // 0. Log Pass / Skip actions cleanly (uses no PP)
        for (slot in state.activeSlots()) {
            val action = actions[slot]
            if (action is BattleAction.Pass) {
                val u = getUnit(slot) ?: continue
                if (!u.isFainted) {
                    val sideTone = if (slot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
                    log("${u.name} skipped its turn (no PP used).", sideTone)
                    setUnit(slot, u.copy(hasActedThisTurn = true))
                }
            }
        }

        // 1. Handle Switches first (including Regenerator healing + hazards + switch-in abilities)
        for (slot in state.activeSlots()) {
            val action = actions[slot] ?: continue
            if (action is BattleAction.SwitchTo) {
                val side = getSide(slot.side)
                val allowed = side.healthyBenchForPosition(slot.position, format)
                if (action.unitIndex !in allowed) {
                    val actorName = getUnit(slot)?.name ?: slot.label
                    log("$actorName cannot switch to that slot (different trainer or unavailable).", BattleEventTone.NEUTRAL)
                    continue
                }
                val (updatedSide, info) = switchUnitOnSlot(side, slot.position, action.unitIndex, regenOutgoing = true)
                if (info == null) continue
                val (outgoing, regenHeal) = info
                setSide(updatedSide)
                val incomingName = getUnit(slot)?.name ?: "Pokémon"
                val sideTone = if (slot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
                val tLabel = updatedSide.trainerLabelFor(slot.position)
                log("$tLabel withdrew ${outgoing.name} and sent out $incomingName!", sideTone)
                if (regenHeal > 0) log("${outgoing.name}'s Regenerator restored $regenHeal HP.", BattleEventTone.ABILITY)
                applySwitchInEffects(slot)
            }
        }

        // 2. Handle Terastallization flags before moves resolve
        for (slot in state.activeSlots()) {
            val action = actions[slot] ?: continue
            if (action is BattleAction.UseMove && action.terastallize) {
                val side = getSide(slot.side)
                val u = getUnit(slot) ?: continue
                val tera = u.teraType ?: continue
                if (!side.hasUsedTera && !u.isFainted) {
                    setUnit(slot, u.copy(isTerastallized = true))
                    setSide(getSide(slot.side).copy(hasUsedTera = true))
                    teraSlots.add(slot)
                    log("${u.name} Terastallized into ${tera.displayName} type!", BattleEventTone.TERA)
                }
            }
        }

        // 3. Sort active move execution order by priority (+Prankster), effective speed, Tailwind, Trick Room
        fun effectivePriority(slot: BattleSlotId, act: BattleAction): Int {
            if (act !is BattleAction.UseMove) return -99
            val u = getUnit(slot) ?: return -99
            val m = u.moves.getOrNull(act.moveIndex) ?: return -99
            var p = m.priority
            if (m.category == MoveCategory.STATUS && BattleEffectsRegistry.isPrankster(u.ability)) p += 1
            return p
        }

        fun effSpeed(slot: BattleSlotId): Int {
            val side = getSide(slot.side)
            val u = getUnit(slot) ?: return 0
            return MainlineMechanics.calculateEffectiveSpeed(
                rawSpeed = u.stats.spe,
                stage = u.stageSpe,
                heldItem = u.activeItem,
                isParalyzed = u.status == MajorStatus.PARALYSIS,
                hasTailwind = side.tailwindTurns > 0
            )
        }

        val orderedSlots = state.activeSlots().mapNotNull { slot ->
            val act = actions[slot] ?: return@mapNotNull null
            if (act is BattleAction.UseMove) Triple(slot, act, effectivePriority(slot, act)) else null
        }.sortedWith { a, b ->
            when {
                a.third != b.third -> b.third.compareTo(a.third)
                else -> {
                    val s1 = effSpeed(a.first)
                    val s2 = effSpeed(b.first)
                    if (s1 == s2) if (nextBool()) -1 else 1
                    else if (field.trickRoomTurns > 0) s1.compareTo(s2) else s2.compareTo(s1)
                }
            }
        }

        // 4. Resolve each move sequentially
        for ((orderIdx, entry) in orderedSlots.withIndex()) {
            val (actorSlot, action, movePrio) = entry
            var atk = getUnit(actorSlot) ?: continue
            if (atk.isFainted) continue
            val isLastActor = orderIdx == orderedSlots.lastIndex
            val sideTone = if (actorSlot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
            val oppSideId = otherSideId(actorSlot.side)

            // Resolve charging move override
            val actualMoveIndex = atk.chargingMoveIndex ?: if (atk.encoreTurns > 0 && atk.encoredMoveIndex != null) {
                atk.encoredMoveIndex
            } else action.moveIndex
            val move = atk.moves.getOrNull(actualMoveIndex) ?: continue
            val spec = move.effectSpec

            // Mark unit as having acted this turn
            setUnit(actorSlot, atk.copy(hasActedThisTurn = true))

            // Flinch check (before moving)
            if (atk.flinched) {
                log("${atk.name} flinched and couldn't move!", BattleEventTone.STATUS)
                continue
            }

            val atkGm = state.gm.overrideFor(actorSlot)

            // Status impediment checks (with GM overrides & Champions ruleset support)
            if (atk.status == MajorStatus.SLEEP) {
                val forceWake = atkGm.forceWakeUp
                val wakes = when {
                    forceWake == true -> true
                    forceWake == false -> false
                    state.ruleset.useRevisedSleep -> {
                        val elapsed = (3 - atk.sleepTurnsLeft).coerceAtLeast(0)
                        nextInt(1000) < BattleRulesetHelper.championsSleepWakePermille(elapsed)
                    }
                    else -> atk.sleepTurnsLeft <= 1
                }
                if (!wakes) {
                    setUnit(actorSlot, getUnit(actorSlot)!!.copy(sleepTurnsLeft = (atk.sleepTurnsLeft - 1).coerceAtLeast(0)))
                    log(
                        if (forceWake == false) "[GM] ${atk.name} remained asleep!" else "${atk.name} is fast asleep!",
                        BattleEventTone.STATUS
                    )
                    continue
                } else {
                    atk = getUnit(actorSlot)!!.copy(status = MajorStatus.NONE, sleepTurnsLeft = 0)
                    setUnit(actorSlot, atk)
                    log(
                        if (forceWake == true) "[GM] ${atk.name} woke up!" else "${atk.name} woke up!",
                        BattleEventTone.STATUS
                    )
                }
            } else if (atk.status == MajorStatus.FREEZE) {
                val forceThaw = atkGm.forceThaw
                val thaws = when {
                    forceThaw == true || move.type == PokeType.FIRE || spec.thawsUser -> true
                    forceThaw == false -> false
                    state.ruleset.useRevisedFreeze -> {
                        val turnsFrozen = atk.sleepTurnsLeft // reuse counter if set by freeze timer
                        nextInt(1000) < BattleRulesetHelper.championsFreezeThawPermille(turnsFrozen)
                    }
                    else -> nextInt(100) < 20
                }
                if (thaws) {
                    atk = getUnit(actorSlot)!!.copy(status = MajorStatus.NONE, sleepTurnsLeft = 0)
                    setUnit(actorSlot, atk)
                    log(if (forceThaw == true) "[GM] ${atk.name} thawed out!" else "${atk.name} thawed out!", BattleEventTone.STATUS)
                } else {
                    setUnit(actorSlot, getUnit(actorSlot)!!.copy(sleepTurnsLeft = atk.sleepTurnsLeft + 1))
                    log("${atk.name} is frozen solid!", BattleEventTone.STATUS)
                    continue
                }
            } else if (atk.status == MajorStatus.PARALYSIS) {
                val forcePar = atkGm.forceFullParalysis
                val parThreshold = BattleRulesetHelper.fullParalysisThresholdPermille(state.ruleset)
                val fullPar = when (forcePar) {
                    true -> true
                    false -> false
                    null -> nextInt(1000) < parThreshold
                }
                if (fullPar) {
                    log(
                        if (forcePar == true) "[GM] ${atk.name} is fully paralyzed!" else "${atk.name} is fully paralyzed and couldn't move!",
                        BattleEventTone.STATUS
                    )
                    continue
                }
            }

            // Confusion check (2-5 turns; 33% self-hit for 40 BP typeless physical damage)
            atk = getUnit(actorSlot) ?: continue
            if (atk.confusionTurns > 0) {
                val nextConf = atk.confusionTurns - 1
                if (nextConf <= 0) {
                    atk = atk.copy(confusionTurns = 0)
                    setUnit(actorSlot, atk)
                    log("${atk.name} snapped out of confusion!", BattleEventTone.STATUS)
                } else {
                    atk = atk.copy(confusionTurns = nextConf)
                    setUnit(actorSlot, atk)
                    log("${atk.name} is confused!", BattleEventTone.STATUS)
                    if (nextInt(100) < 33) {
                        val lvlFactor = (2 * atk.level) / 5 + 2
                        val atkVal = floor(atk.stats.atk * MainlineMechanics.stageMultiplier(atk.stageAtk)).toInt().coerceAtLeast(1)
                        val defVal = floor(atk.stats.def * MainlineMechanics.stageMultiplier(atk.stageDef)).toInt().coerceAtLeast(1)
                        val selfDmg = (((lvlFactor * 40 * atkVal) / defVal) / 50 + 2).coerceAtLeast(1)
                        val hurt = atk.copy(currentHp = (atk.currentHp - selfDmg).coerceAtLeast(0))
                        setUnit(actorSlot, hurt)
                        hitSlots.add(actorSlot)
                        log("It hurt itself in its confusion (-$selfDmg HP)!", BattleEventTone.STATUS)
                        if (hurt.isFainted) log("${hurt.name} fainted!", BattleEventTone.KO)
                        continue
                    }
                }
            }

            // Assault Vest / Taunt / Disable blocks
            atk = getUnit(actorSlot) ?: continue
            if (atk.activeItem == HeldItem.ASSAULT_VEST && move.category == MoveCategory.STATUS) {
                log("${atk.name} can't use ${move.displayName} while holding Assault Vest!", BattleEventTone.ITEM)
                continue
            }
            if (atk.tauntTurns > 0 && move.category == MoveCategory.STATUS) {
                log("${atk.name} can't use ${move.displayName} after the Taunt!", BattleEventTone.STATUS)
                continue
            }
            if (atk.disableTurns > 0 && atk.disabledMoveIndex == actualMoveIndex) {
                log("${atk.name}'s ${move.displayName} is disabled!", BattleEventTone.STATUS)
                continue
            }
            if (move.currentPp <= 0 && atk.chargingMoveIndex == null) {
                log("${atk.name} has no PP left for ${move.displayName}!", BattleEventTone.NEUTRAL)
                continue
            }

            // Handle charge move turn 1
            if (spec.isChargeMove && atk.chargingMoveIndex == null) {
                val skipsCharge = spec.chargeSkippedInSun && field.weather == Weather.SUN
                if (!skipsCharge) {
                    val updatedMoves = atk.moves.toMutableList()
                    updatedMoves[actualMoveIndex] = move.copy(currentPp = (move.currentPp - 1).coerceAtLeast(0))
                    setUnit(actorSlot, atk.copy(moves = updatedMoves, chargingMoveIndex = actualMoveIndex, lastUsedMoveIndex = actualMoveIndex))
                    log("${atk.name} began charging ${move.displayName}!", sideTone)
                    continue
                }
            }

            // Deduct PP (unless firing turn 2 of a charge move), record lastUsedMove, lock Choice
            val updatedMoves = atk.moves.toMutableList()
            if (atk.chargingMoveIndex == null) {
                updatedMoves[actualMoveIndex] = move.copy(currentPp = (move.currentPp - 1).coerceAtLeast(0))
            }
            val isChoice = atk.activeItem in listOf(HeldItem.CHOICE_BAND, HeldItem.CHOICE_SPECS, HeldItem.CHOICE_SCARF)
            atk = atk.copy(
                moves = updatedMoves,
                chargingMoveIndex = null,
                lastUsedMoveIndex = actualMoveIndex,
                lockedMoveIndex = if (isChoice) actualMoveIndex else atk.lockedMoveIndex
            )
            setUnit(actorSlot, atk)
            if (primaryAttacker == null) primaryAttacker = actorSlot

            log("${atk.name} used ${move.displayName}!", sideTone)

            // Fake Out fails after turn 1 on field
            if (spec.isFakeOutOnly && atk.turnsOnField > 0) {
                log("But it failed! Fake Out only works on the user's first turn on the field.", BattleEventTone.NEUTRAL)
                continue
            }

            // Protect / Detect / Spiky Shield / King's Shield / Baneful Bunker / Wide Guard / Quick Guard
            if (spec.protectKind != ProtectKind.NONE) {
                val anyLivingFoe = BattleSlotId.forSide(oppSideId, format).any { getUnit(it)?.isFainted == false }
                if (!anyLivingFoe || (isLastActor && spec.protectKind !in setOf(ProtectKind.WIDE_GUARD, ProtectKind.QUICK_GUARD))) {
                    log("But it failed! Nothing left to block this turn.", BattleEventTone.NEUTRAL)
                    continue
                }
                when (spec.protectKind) {
                    ProtectKind.WIDE_GUARD -> {
                        setSide(getSide(actorSlot.side).copy(wideGuardActive = true))
                        log("Wide Guard protected ${getSide(actorSlot.side).trainerLabel}'s team from wide attacks!", BattleEventTone.STATUS)
                    }
                    ProtectKind.QUICK_GUARD -> {
                        setSide(getSide(actorSlot.side).copy(quickGuardActive = true))
                        log("Quick Guard protected ${getSide(actorSlot.side).trainerLabel}'s team from priority moves!", BattleEventTone.STATUS)
                    }
                    else -> {
                        val denom = 3.0.pow(atk.consecutiveProtectCount).toInt().coerceAtLeast(1)
                        val success = atk.consecutiveProtectCount == 0 || nextInt(denom) == 0
                        if (success) {
                            usedProtectThisTurn.add(actorSlot)
                            setUnit(
                                actorSlot,
                                atk.copy(
                                    isProtected = true,
                                    protectKind = spec.protectKind,
                                    consecutiveProtectCount = atk.consecutiveProtectCount + 1
                                )
                            )
                            val pct = "%.0f".format(100.0 / denom)
                            val extra = if (atk.consecutiveProtectCount > 0) " ($pct% odds)" else ""
                            log("${atk.name} protected itself$extra!", BattleEventTone.STATUS)
                        } else {
                            setUnit(actorSlot, atk.copy(consecutiveProtectCount = 0))
                            log("But it failed! Consecutive ${move.displayName} dropped to 1/$denom odds.", BattleEventTone.NEUTRAL)
                        }
                    }
                }
                continue
            }

            // Pick target for status moves
            fun resolveSingleTarget(requested: BattleSlotId?): BattleSlotId? {
                val redirect = redirectedTargetForSide[oppSideId]?.takeIf { getUnit(it)?.isFainted == false }
                if (redirect != null && move.targetApiName != "user") return redirect
                return requested?.takeIf { it.side == oppSideId && getUnit(it)?.isFainted == false }
                    ?: BattleSlotId.forSide(oppSideId, format).firstOrNull { getUnit(it)?.isFainted == false }
            }

            // Status / Tactical Moves
            if (move.category == MoveCategory.STATUS || (move.power ?: 0) <= 0) {
                var atkSide = getSide(actorSlot.side)
                var oppSide = getSide(oppSideId)
                val primaryDefSlot = resolveSingleTarget(action.targetSlot)
                var def = primaryDefSlot?.let { getUnit(it) }

                // Check honest UNSUPPORTED status move FIRST — never fake effects!
                if (spec.supportLevel == MoveSupportLevel.UNSUPPORTED) {
                    log("${move.displayName} is not yet simulated (no effect).", BattleEventTone.NEUTRAL)
                    continue
                }

                // Follow Me / Rage Powder
                if (spec.isFollowMe) {
                    redirectedTargetForSide[actorSlot.side] = actorSlot
                    log("${atk.name} became the center of attention!", BattleEventTone.STATUS)
                    continue
                }

                // Helping Hand
                if (spec.isHelpingHand) {
                    val allySlot = BattleSlotId.forSide(actorSlot.side, format).firstOrNull { it != actorSlot && getUnit(it)?.isFainted == false }
                    val ally = allySlot?.let { getUnit(it) }
                    if (allySlot != null && ally != null) {
                        setUnit(allySlot, ally.copy(helpingHandActive = true))
                        log("${atk.name} is ready to help ${ally.name} (1.5× power)!", BattleEventTone.STATUS)
                    } else {
                        log("But it failed! No active ally to boost.", BattleEventTone.NEUTRAL)
                    }
                    continue
                }

                // Substitute
                if (spec.setsSubstitute) {
                    val cost = (atk.maxHp / 4).coerceAtLeast(1)
                    if (atk.substituteHp > 0) {
                        log("${atk.name} already has a substitute!", BattleEventTone.NEUTRAL)
                    } else if (atk.currentHp <= cost) {
                        log("But it failed! ${atk.name} doesn't have enough HP for a Substitute.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(actorSlot, atk.copy(currentHp = atk.currentHp - cost, substituteHp = cost))
                        log("${atk.name} put in a Substitute (-$cost HP, $cost HP decoy)!", BattleEventTone.STATUS)
                    }
                    continue
                }

                // Roost / Healing moves
                if (spec.healFraction > 0.0) {
                    if (atk.currentHp >= atk.maxHp) {
                        log("${atk.name}'s HP is already full!", BattleEventTone.NEUTRAL)
                    } else {
                        val heal = (atk.maxHp * spec.healFraction).toInt().coerceAtLeast(1)
                        val updated = atk.copy(
                            currentHp = (atk.currentHp + heal).coerceAtMost(atk.maxHp),
                            roostedThisTurn = spec.isRoost && PokeType.FLYING in atk.effectiveTypes
                        )
                        setUnit(actorSlot, updated)
                        val roostNote = if (updated.roostedThisTurn) " (grounded this turn)" else ""
                        log("${atk.name} restored $heal HP$roostNote!", BattleEventTone.ITEM)
                    }
                    continue
                }

                // Field & Side Effects
                when (spec.hazardToSet) {
                    "SR" -> {
                        if (oppSide.hazards.stealthRock) log("Pointed stones are already floating around ${oppSide.trainerLabel}!", BattleEventTone.NEUTRAL)
                        else { setSide(oppSide.copy(hazards = oppSide.hazards.copy(stealthRock = true))); log("Pointed stones float around ${oppSide.trainerLabel}!", BattleEventTone.HAZARD) }
                        continue
                    }
                    "SPK" -> {
                        if (oppSide.hazards.spikesLayers >= 3) log("But it failed! Spikes are already at 3 layers.", BattleEventTone.NEUTRAL)
                        else {
                            val layers = oppSide.hazards.spikesLayers + 1
                            setSide(oppSide.copy(hazards = oppSide.hazards.copy(spikesLayers = layers)))
                            log("Spikes scattered on ${oppSide.trainerLabel}'s side ($layers/3)!", BattleEventTone.HAZARD)
                        }
                        continue
                    }
                    "TSPK" -> {
                        if (oppSide.hazards.toxicSpikesLayers >= 2) log("But it failed! Toxic Spikes are already at 2 layers.", BattleEventTone.NEUTRAL)
                        else {
                            val layers = oppSide.hazards.toxicSpikesLayers + 1
                            setSide(oppSide.copy(hazards = oppSide.hazards.copy(toxicSpikesLayers = layers)))
                            log("Toxic Spikes scattered on ${oppSide.trainerLabel}'s side ($layers/2)!", BattleEventTone.HAZARD)
                        }
                        continue
                    }
                    "WEB" -> {
                        if (oppSide.hazards.stickyWeb) log("Sticky Web is already set on ${oppSide.trainerLabel}'s side!", BattleEventTone.NEUTRAL)
                        else { setSide(oppSide.copy(hazards = oppSide.hazards.copy(stickyWeb = true))); log("A sticky web covers ${oppSide.trainerLabel}'s side!", BattleEventTone.HAZARD) }
                        continue
                    }
                }
                if (spec.clearsAllHazardsAndScreens) {
                    setSide(atkSide.copy(hazards = SideHazards()))
                    setSide(oppSide.copy(hazards = SideHazards(), reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0))
                    log("Defog cleared hazards and opponent screens!", BattleEventTone.HAZARD)
                    if (primaryDefSlot != null) applyStageChange(primaryDefSlot, BattleStatKind.EVA, -1)
                    continue
                }
                when (spec.screenToSet) {
                    "REF" -> {
                        if (atkSide.reflectTurns > 0) log("But it failed! Reflect is already active.", BattleEventTone.NEUTRAL)
                        else { setSide(atkSide.copy(reflectTurns = 5)); log("Reflect raised ${atkSide.trainerLabel}'s Defense for 5 turns!", BattleEventTone.STATUS) }
                        continue
                    }
                    "LS" -> {
                        if (atkSide.lightScreenTurns > 0) log("But it failed! Light Screen is already active.", BattleEventTone.NEUTRAL)
                        else { setSide(atkSide.copy(lightScreenTurns = 5)); log("Light Screen raised ${atkSide.trainerLabel}'s Sp. Def for 5 turns!", BattleEventTone.STATUS) }
                        continue
                    }
                    "VEIL" -> {
                        if (field.weather != Weather.SNOW) log("But it failed! Aurora Veil requires Snow.", BattleEventTone.NEUTRAL)
                        else if (atkSide.auroraVeilTurns > 0) log("But it failed! Aurora Veil is already active.", BattleEventTone.NEUTRAL)
                        else { setSide(atkSide.copy(auroraVeilTurns = 5)); log("Aurora Veil shielded ${atkSide.trainerLabel} for 5 turns!", BattleEventTone.STATUS) }
                        continue
                    }
                }
                if (spec.setsTailwind) {
                    if (atkSide.tailwindTurns > 0) log("But it failed! Tailwind is already blowing.", BattleEventTone.NEUTRAL)
                    else { setSide(atkSide.copy(tailwindTurns = 4)); log("Tailwind boosted ${atkSide.trainerLabel}'s speed for 4 turns!", BattleEventTone.STATUS) }
                    continue
                }
                if (spec.togglesTrickRoom) {
                    field = field.copy(trickRoomTurns = if (field.trickRoomTurns > 0) 0 else 5)
                    log(if (field.trickRoomTurns > 0) "Dimensions twisted! Slower Pokémon move first for 5 turns." else "Dimensions returned to normal.", BattleEventTone.STATUS)
                    continue
                }
                spec.weatherToSet?.let { w ->
                    field = field.copy(weather = w)
                    log("The weather changed to ${w.label}!", BattleEventTone.STATUS)
                    continue
                }
                spec.terrainToSet?.let { t ->
                    field = field.copy(terrain = t)
                    log("The battlefield turned into ${t.label} Terrain!", BattleEventTone.STATUS)
                    continue
                }

                // Pure self stat-boost moves (Swords Dance, Nasty Plot, Dragon Dance, Calm Mind, etc.)
                val selfChanges = spec.statChanges.filter { it.targetSelf }
                if (selfChanges.isNotEmpty() && !spec.isSwitchPivot) {
                    selfChanges.forEach { sc -> applyStageChange(actorSlot, sc.stat, sc.stages) }
                    continue
                }

                // Opponent-targeted status moves: check Protect, Good As Gold, Accuracy, Substitute
                if (primaryDefSlot == null || def == null) {
                    log("But there was no target!", BattleEventTone.NEUTRAL)
                    continue
                }
                if (def.isProtected && !spec.bypassesProtect && !atkGm.bypassProtect) {
                    log("${def.name} protected itself!", BattleEventTone.STATUS)
                    continue
                }
                if (BattleEffectsRegistry.hasGoodAsGold(def.ability)) {
                    log("${def.name}'s Good as Gold blocked ${move.displayName}!", BattleEventTone.ABILITY)
                    continue
                }
                // Check accuracy for targeted status moves (with GM override)
                val statusAccOverride = state.gm.effectiveAccuracyFor(actorSlot, action.moveIndex)
                when (statusAccOverride) {
                    ForceOutcome.FORCE_MISS -> {
                        log("[GM] ${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                        continue
                    }
                    ForceOutcome.FORCE_HIT -> {
                        log("[GM] Forced Hit on ${move.displayName}!", BattleEventTone.ABILITY)
                    }
                    ForceOutcome.NORMAL -> {
                        val accBase = move.accuracy
                        if (accBase != null) {
                            val accMult = MainlineMechanics.accuracyStageMultiplier(atk.stageAcc - def.stageEva)
                            val effAcc = (accBase * accMult).toInt().coerceIn(1, 100)
                            if (nextInt(1, 101) > effAcc) {
                                log("${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                                continue
                            }
                        }
                    }
                }

                // Roar / Whirlwind (bypasses Substitute in Gen 6+)
                if (spec.isPhaze) {
                    val oSide = getSide(oppSideId)
                    val oppBench = oSide.healthyBenchForPosition(primaryDefSlot.position, format)
                    if (oppBench.isEmpty()) {
                        log("But it failed! ${oSide.trainerLabelFor(primaryDefSlot.position)} has no healthy bench Pokémon.", BattleEventTone.NEUTRAL)
                    } else {
                        val pickIdx = oppBench[nextInt(oppBench.size)]
                        val (nextSide, info) = switchUnitOnSlot(oSide, primaryDefSlot.position, pickIdx, regenOutgoing = false)
                        if (info == null) continue
                        setSide(nextSide)
                        val dragged = getUnit(primaryDefSlot)
                        log("${dragged?.name} was dragged out by ${move.displayName}!", BattleEventTone.STATUS)
                        applySwitchInEffects(primaryDefSlot)
                    }
                    continue
                }

                // Substitute blocks non-sound targeted status moves
                if (def.substituteHp > 0 && !BattleEffectsRegistry.isSoundMove(move.apiName)) {
                    log("But it failed! ${def.name}'s Substitute blocked ${move.displayName}.", BattleEventTone.NEUTRAL)
                    continue
                }

                var didSomething = false
                if (spec.setsLeechSeed) {
                    if (PokeType.GRASS in def.effectiveTypes) {
                        log("It doesn't affect ${def.name} (Grass type)!", BattleEventTone.RESIST)
                    } else if (def.leechSeeded) {
                        log("${def.name} is already seeded!", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, def.copy(leechSeeded = true))
                        log("${def.name} was seeded!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsTaunt) {
                    if (def.tauntTurns > 0) log("${def.name} is already taunted!", BattleEventTone.NEUTRAL)
                    else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(tauntTurns = 3))
                        log("${def.name} fell for the Taunt (3 turns)!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsEncore) {
                    val lastIdx = def.lastUsedMoveIndex
                    if (def.encoreTurns > 0 || lastIdx == null || lastIdx !in def.moves.indices) {
                        log("But it failed! ${def.name} has no recent move to encore.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(encoreTurns = 3, encoredMoveIndex = lastIdx))
                        log("${def.name} must do an encore of ${def.moves[lastIdx].displayName}!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsDisable) {
                    val lastIdx = def.lastUsedMoveIndex
                    if (def.disableTurns > 0 || lastIdx == null || lastIdx !in def.moves.indices) {
                        log("But it failed! ${def.name} has no recent move to disable.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(disableTurns = 4, disabledMoveIndex = lastIdx))
                        log("${def.name}'s ${def.moves[lastIdx].displayName} was disabled (4 turns)!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.setsYawn) {
                    if (def.status != MajorStatus.NONE || def.yawnPending > 0) {
                        log("But it failed! ${def.name} is already affected.", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, getUnit(primaryDefSlot)!!.copy(yawnPending = 2))
                        log("${def.name} grew drowsy! It will fall asleep next turn.", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.inflictsConfusion) {
                    def = getUnit(primaryDefSlot)!!
                    if (def.confusionTurns > 0) {
                        log("${def.name} is already confused!", BattleEventTone.NEUTRAL)
                    } else {
                        setUnit(primaryDefSlot, def.copy(confusionTurns = nextInt(2, 6)))
                        log("${def.name} became confused!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                if (spec.ailment != MajorStatus.NONE) {
                    def = getUnit(primaryDefSlot)!!
                    val failReason = statusImmunityReason(def, spec.ailment)
                    if (failReason != null) {
                        log("But it failed! $failReason", BattleEventTone.NEUTRAL)
                    } else {
                        val updated = when (spec.ailment) {
                            MajorStatus.SLEEP -> def.copy(status = MajorStatus.SLEEP, sleepTurnsLeft = nextInt(1, 4))
                            MajorStatus.TOXIC -> def.copy(status = MajorStatus.TOXIC, toxicCounter = 1)
                            else -> def.copy(status = spec.ailment)
                        }
                        setUnit(primaryDefSlot, updated)
                        log("${def.name} was afflicted with ${spec.ailment.displayName}!", BattleEventTone.STATUS)
                    }
                    didSomething = true
                }
                val oppChanges = spec.statChanges.filterNot { it.targetSelf }
                if (oppChanges.isNotEmpty()) {
                    oppChanges.forEach { sc -> applyStageChange(primaryDefSlot, sc.stat, sc.stages) }
                    didSomething = true
                }
                // Parting Shot pivot
                if (spec.isSwitchPivot && getSide(actorSlot.side).healthyBenchForPosition(actorSlot.position, format).isNotEmpty()) {
                    forcedSwitches.add(actorSlot)
                    log("${atk.name} retreated after ${move.displayName}!", BattleEventTone.STATUS)
                    didSomething = true
                }

                if (!didSomething) {
                    log("${move.displayName} is not yet simulated (no effect).", BattleEventTone.NEUTRAL)
                }
                continue
            }

            // Damaging Move target selection (single target vs Doubles spread + redirection)
            val targets: List<BattleSlotId> = if (isDoubles && move.isSpreadMove) {
                BattleSlotId.forSide(oppSideId, format).filter { getUnit(it)?.isFainted == false }
            } else {
                listOfNotNull(resolveSingleTarget(action.targetSlot))
            }
            if (targets.isEmpty()) {
                log("But there was no target!", BattleEventTone.NEUTRAL)
                continue
            }

            val hitMultiple = isDoubles && move.isSpreadMove && targets.size > 1
            if (hitMultiple && getSide(oppSideId).wideGuardActive) {
                log("Wide Guard blocked ${move.displayName}!", BattleEventTone.STATUS)
                continue
            }
            if (movePrio > 0 && getSide(oppSideId).quickGuardActive) {
                log("Quick Guard blocked ${move.displayName}!", BattleEventTone.STATUS)
                continue
            }

            var totalDealtByAttack = 0

            for (defSlot in targets) {
                atk = getUnit(actorSlot) ?: break
                var def = getUnit(defSlot) ?: continue
                if (atk.isFainted || def.isFainted) continue

                val isContact = spec.isContactOverride ?: BattleEffectsRegistry.isContactMove(move)
                val bypassesProtect = spec.bypassesProtect || atkGm.bypassProtect || (isContact && BattleEffectsRegistry.hasUnseenFist(atk.ability))

                if (def.isProtected && !bypassesProtect) {
                    log("${def.name} protected itself!", BattleEventTone.STATUS)
                    when (def.protectKind) {
                        ProtectKind.SPIKY_SHIELD -> if (isContact && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                            val chip = (atk.maxHp / 8).coerceAtLeast(1)
                            atk = atk.copy(currentHp = (atk.currentHp - chip).coerceAtLeast(0))
                            setUnit(actorSlot, atk)
                            log("${atk.name} was hurt by Spiky Shield (-$chip HP)!", BattleEventTone.STATUS)
                        }
                        ProtectKind.KINGS_SHIELD -> if (isContact) {
                            applyStageChange(actorSlot, BattleStatKind.ATK, -1, "King's Shield")
                        }
                        ProtectKind.BANEFUL_BUNKER -> if (isContact && statusImmunityReason(atk, MajorStatus.POISON) == null) {
                            setUnit(actorSlot, atk.copy(status = MajorStatus.POISON))
                            log("${atk.name} was poisoned by Baneful Bunker!", BattleEventTone.STATUS)
                        }
                        else -> {}
                    }
                    continue
                }

                // Accuracy check (with GM override; Force Hit does NOT bypass Protect or type immunity unless separately toggled)
                val dmgAccOverride = state.gm.effectiveAccuracyFor(actorSlot, action.moveIndex)
                when (dmgAccOverride) {
                    ForceOutcome.FORCE_MISS -> {
                        log("[GM] ${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                        continue
                    }
                    ForceOutcome.FORCE_HIT -> {
                        log("[GM] Forced Hit on ${move.displayName}!", BattleEventTone.ABILITY)
                    }
                    ForceOutcome.NORMAL -> {
                        val acc = move.accuracy
                        if (acc != null) {
                            val accMult = MainlineMechanics.accuracyStageMultiplier(atk.stageAcc - def.stageEva)
                            val effAcc = (acc * accMult).toInt().coerceIn(1, 100)
                            if (nextInt(1, 101) > effAcc) {
                                log("${atk.name}'s ${move.displayName} missed ${def.name}!", BattleEventTone.NEUTRAL)
                                continue
                            }
                        }
                    }
                }

                // Immunity Ability checks
                val (immuneByAb, abName) = BattleEffectsRegistry.isHazardImmunityAbility(def.ability, move.type)
                if (immuneByAb) {
                    when (BattleEffectsRegistry.normalizeAbility(def.ability)) {
                        "flash-fire" -> setUnit(defSlot, def.copy(flashFireBoosted = true))
                        "water-absorb", "volt-absorb", "dry-skin", "earth-eater" -> {
                            val heal = (def.maxHp / 4).coerceAtLeast(1)
                            setUnit(defSlot, def.copy(currentHp = (def.currentHp + heal).coerceAtMost(def.maxHp)))
                            log("${def.name}'s $abName restored $heal HP!", BattleEventTone.ABILITY)
                            continue
                        }
                        "lightning-rod", "storm-drain" -> {
                            applyStageChange(defSlot, BattleStatKind.SPA, 1, abName)
                            continue
                        }
                        "sap-sipper" -> {
                            applyStageChange(defSlot, BattleStatKind.ATK, 1, abName)
                            continue
                        }
                    }
                    log("${def.name}'s $abName negated ${move.displayName}!", BattleEventTone.ABILITY)
                    continue
                }

                // Multi-hit count (exact 2-5 distribution: 35%, 35%, 15%, 15%)
                val hitCount = when {
                    spec.maxHits <= 1 -> 1
                    spec.minHits == spec.maxHits -> spec.minHits
                    spec.minHits == 2 && spec.maxHits == 5 -> {
                        val r = nextInt(100)
                        when {
                            r < 35 -> 2
                            r < 70 -> 3
                            r < 85 -> 4
                            else -> 5
                        }
                    }
                    else -> nextInt(spec.minHits, spec.maxHits + 1)
                }

                var hitsLanded = 0
                var subBrokenThisMove = false
                var hitSub = false
                var lastTypeEff = 1.0
                var lastCrit = false

                for (h in 1..hitCount) {
                    atk = getUnit(actorSlot) ?: break
                    def = getUnit(defSlot) ?: break
                    if (atk.isFainted || def.isFainted) break

                    val isCrit = when (atkGm.forceCrit) {
                        true -> true
                        false -> false
                        null -> spec.alwaysCrit || (if (spec.highCritRate) nextInt(8) == 0 else nextInt(24) == 0)
                    }
                    lastCrit = isCrit
                    val defSide = getSide(defSlot.side)
                    val atkSide = getSide(actorSlot.side)
                    val atkStage = if (move.category == MoveCategory.PHYSICAL) atk.stageAtk else atk.stageSpa
                    val defStage = if (move.category == MoveCategory.PHYSICAL) def.stageDef else def.stageSpd
                    val screenActive = defSide.auroraVeilTurns > 0 ||
                        (move.category == MoveCategory.PHYSICAL && defSide.reflectTurns > 0) ||
                        (move.category == MoveCategory.SPECIAL && defSide.lightScreenTurns > 0)
                    val (ruinAtk, ruinDef) = ruinMultipliers(atk, def, move.category)
                    val atkStatKind = if (move.category == MoveCategory.PHYSICAL) BattleStatKind.ATK else BattleStatKind.SPA
                    val defStatKind = if (move.category == MoveCategory.PHYSICAL) BattleStatKind.DEF else BattleStatKind.SPD
                    val atkStatsAdj = atk.stats.let { st ->
                        val flat = state.gm.flatDeltaFor(actorSlot, atkStatKind)
                        if (flat == 0) st
                        else if (atkStatKind == BattleStatKind.ATK) st.copy(atk = (st.atk + flat).coerceAtLeast(1))
                        else st.copy(spa = (st.spa + flat).coerceAtLeast(1))
                    }
                    val defStatsAdj = def.stats.let { st ->
                        val flat = state.gm.flatDeltaFor(defSlot, defStatKind)
                        if (flat == 0) st
                        else if (defStatKind == BattleStatKind.DEF) st.copy(def = (st.def + flat).coerceAtLeast(1))
                        else st.copy(spd = (st.spd + flat).coerceAtLeast(1))
                    }
                    val gmAtkMult = state.gm.percentMultiplierFor(actorSlot, atkStatKind)
                    val gmDefMult = state.gm.percentMultiplierFor(defSlot, defStatKind)

                    val dmgResult = MainlineMechanics.calculateDamage(
                        attackerLevel = atk.level,
                        attackerStats = atkStatsAdj,
                        attackerTypes = atk.types,
                        defenderStats = defStatsAdj,
                        defenderTypes = if (def.roostedThisTurn) def.effectiveTypes else def.types,
                        moveType = move.type,
                        moveCategory = move.category,
                        movePower = move.power ?: 0,
                        attackStage = atkStage,
                        defenseStage = defStage,
                        weather = field.weather,
                        terrain = field.terrain,
                        isCritical = isCrit,
                        isBurned = atk.status == MajorStatus.BURN,
                        hasScreen = screenActive,
                        attackerItem = atk.activeItem,
                        defenderItem = def.activeItem,
                        attackerPokemonId = atk.pokemonId,
                        attackerTeraType = if (atk.isTerastallized) atk.teraType else null,
                        defenderTeraType = if (def.isTerastallized) def.teraType else null,
                        attackerAbility = atk.ability,
                        defenderAbility = def.ability,
                        defenderAtFullHp = def.currentHp >= def.maxHp,
                        attackerFlashFire = atk.flashFireBoosted,
                        isSpreadMove = hitMultiple,
                        isDoubles = isDoubles,
                        defenderCanEvolve = def.canEvolve,
                        helpingHandActive = atk.helpingHandActive,
                        supremeOverlordFainted = atkSide.faintedCount,
                        ruinAtkMult = ruinAtk,
                        ruinDefMult = ruinDef,
                        attackerFlatBonusMult = (1.0 + (atkSide.trainerAt(actorSlot.position).statBoostPct / 100.0)) * gmAtkMult,
                        defenderFlatBonusMult = (1.0 + (defSide.trainerAt(defSlot.position).statBoostPct / 100.0)) * gmDefMult
                    )

                    lastTypeEff = dmgResult.typeEffectiveness
                    if (dmgResult.typeEffectiveness == 0.0) {
                        if (!atkGm.bypassImmunity) {
                            log("It doesn't affect ${def.name}...", BattleEventTone.RESIST)
                            break
                        } else {
                            log("[GM] Type immunity bypassed!", BattleEventTone.ABILITY)
                        }
                    }

                    val rollIdx = atkGm.forcedDamageRollIndex ?: nextInt(16)
                    var dealt = dmgResult.rolls[rollIdx.coerceIn(0, 15)]
                    if (dmgResult.typeEffectiveness == 0.0 && atkGm.bypassImmunity && dealt <= 0) {
                        dealt = (def.maxHp / 8).coerceAtLeast(1)
                    }
                    val bypassesSub = BattleEffectsRegistry.isSoundMove(move.apiName)
                    if (def.substituteHp > 0 && !bypassesSub) {
                        hitSub = true
                        val newSub = (def.substituteHp - dealt).coerceAtLeast(0)
                        def = def.copy(substituteHp = newSub)
                        hitsLanded++
                        totalDealtByAttack += dealt
                        if (newSub == 0) {
                            subBrokenThisMove = true
                            log("${def.name}'s Substitute took the hit and broke!", BattleEventTone.STATUS)
                        } else {
                            log("${def.name}'s Substitute absorbed $dealt damage ($newSub HP left).", BattleEventTone.STATUS)
                        }
                        setUnit(defSlot, def)
                        continue
                    }

                    val wasFullHp = def.currentHp >= def.maxHp
                    when {
                        def.activeItem == HeldItem.FOCUS_SASH && wasFullHp && dealt >= def.currentHp -> {
                            dealt = (def.currentHp - 1).coerceAtLeast(0)
                            def = def.copy(currentHp = 1, itemConsumed = true)
                            log("${def.name} hung on using its Focus Sash!", BattleEventTone.ITEM)
                        }
                        BattleEffectsRegistry.isSturdy(def.ability) && wasFullHp && dealt >= def.currentHp -> {
                            dealt = (def.currentHp - 1).coerceAtLeast(0)
                            def = def.copy(currentHp = 1)
                            log("${def.name} endured the hit with Sturdy!", BattleEventTone.ABILITY)
                        }
                        else -> {
                            def = def.copy(currentHp = (def.currentHp - dealt).coerceAtLeast(0))
                        }
                    }
                    hitsLanded++
                    totalDealtByAttack += dealt
                    hitSlots.add(defSlot)

                    val pct = "%.1f".format(dealt * 100.0 / def.maxHp)
                    val effNote = when {
                        dmgResult.typeEffectiveness >= 2.0 -> " Super effective!"
                        dmgResult.typeEffectiveness <= 0.5 -> " Not very effective."
                        else -> ""
                    }
                    val critNote = if (isCrit) " Critical hit!" else ""
                    val hitNote = if (hitCount > 1) " [Hit $h]" else ""
                    log(
                        "${def.name} took $dealt damage ($pct% HP).$hitNote$critNote$effNote",
                        when {
                            dmgResult.typeEffectiveness >= 2.0 || isCrit -> BattleEventTone.SUPER
                            dmgResult.typeEffectiveness <= 0.5 -> BattleEventTone.RESIST
                            else -> BattleEventTone.NEUTRAL
                        }
                    )

                    // Fire move thaws frozen defender
                    if (move.type == PokeType.FIRE && def.status == MajorStatus.FREEZE && !def.isFainted) {
                        def = def.copy(status = MajorStatus.NONE)
                        log("${def.name} thawed out from the heat!", BattleEventTone.STATUS)
                    }

                    // Weakness Policy
                    if (!def.isFainted && def.activeItem == HeldItem.WEAKNESS_POLICY && dmgResult.typeEffectiveness >= 2.0) {
                        def = def.copy(
                            itemConsumed = true,
                            stageAtk = (def.stageAtk + 2).coerceAtMost(6),
                            stageSpa = (def.stageSpa + 2).coerceAtMost(6)
                        )
                        log("${def.name}'s Weakness Policy boosted Atk & SpA (+2)!", BattleEventTone.ITEM)
                    }

                    // Sitrus Berry
                    if (!def.isFainted && def.activeItem == HeldItem.SITRUS_BERRY && def.currentHp <= def.maxHp / 2) {
                        val heal = (def.maxHp / 4).coerceAtLeast(1)
                        def = def.copy(currentHp = (def.currentHp + heal).coerceAtMost(def.maxHp), itemConsumed = true)
                        log("${def.name} ate Sitrus Berry (+$heal HP)!", BattleEventTone.ITEM)
                    }

                    // Rocky Helmet & Flame Body on contact
                    if (isContact && !atk.isFainted) {
                        if (def.activeItem == HeldItem.ROCKY_HELMET && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                            val chip = (atk.maxHp / 6).coerceAtLeast(1)
                            atk = atk.copy(currentHp = (atk.currentHp - chip).coerceAtLeast(0))
                            log("${atk.name} was hurt by Rocky Helmet (-$chip HP)!", BattleEventTone.ITEM)
                        }
                        if (BattleEffectsRegistry.hasFlameBody(def.ability) && statusImmunityReason(atk, MajorStatus.BURN) == null && nextInt(100) < 30) {
                            atk = atk.copy(status = MajorStatus.BURN)
                            log("${atk.name} was burned by ${def.name}'s Flame Body!", BattleEventTone.ABILITY)
                        }
                    }

                    setUnit(defSlot, def)
                    setUnit(actorSlot, atk)
                }

                if (hitsLanded > 1) log("Hit $hitsLanded times!", BattleEventTone.NEUTRAL)

                def = getUnit(defSlot) ?: continue
                atk = getUnit(actorSlot) ?: break

                // Secondary effects (only when direct damage landed, not blocked by active Substitute)
                if (hitsLanded > 0 && !def.isFainted && (!hitSub || subBrokenThisMove)) {
                    // Flinch (Astonish, Fake Out, Iron Head, Air Slash, Rock Slide, etc.)
                    if (spec.flinchChancePct > 0 && !def.hasActedThisTurn) {
                        val flinchHit = when (atkGm.forceSecondary) {
                            true -> true
                            false -> false
                            null -> nextInt(100) < spec.flinchChancePct
                        }
                        if (BattleEffectsRegistry.hasInnerFocus(def.ability)) {
                            log("${def.name}'s Inner Focus prevented flinching!", BattleEventTone.ABILITY)
                        } else if (flinchHit) {
                            def = def.copy(flinched = true)
                            setUnit(defSlot, def)
                            log(if (atkGm.forceSecondary == true) "[GM] ${def.name} flinched!" else "${def.name} flinched!", BattleEventTone.STATUS)
                        }
                    }
                    // Secondary ailment
                    if (spec.ailment != MajorStatus.NONE && spec.ailmentChancePct > 0) {
                        val ailHit = when (atkGm.forceSecondary) {
                            true -> true
                            false -> false
                            null -> nextInt(100) < spec.ailmentChancePct
                        }
                        if (statusImmunityReason(def, spec.ailment) == null && ailHit) {
                            val st = when (spec.ailment) {
                                MajorStatus.SLEEP -> def.copy(status = MajorStatus.SLEEP, sleepTurnsLeft = nextInt(1, 4))
                                MajorStatus.TOXIC -> def.copy(status = MajorStatus.TOXIC, toxicCounter = 1)
                                else -> def.copy(status = spec.ailment)
                            }
                            setUnit(defSlot, st)
                            log("${def.name} was afflicted with ${spec.ailment.displayName}!", BattleEventTone.STATUS)
                        }
                    }
                    // Secondary opponent stat drops
                    spec.statChanges.filterNot { it.targetSelf }.forEach { sc ->
                        if (sc.chancePct >= 100 || nextInt(100) < sc.chancePct) {
                            applyStageChange(defSlot, sc.stat, sc.stages)
                        }
                    }
                }

                // Rapid Spin / Mortal Spin clears hazards
                if (spec.clearsOwnHazards && hitsLanded > 0 && !atk.isFainted) {
                    val atkSide = getSide(actorSlot.side)
                    if (atkSide.hazards.hasAny) {
                        setSide(atkSide.copy(hazards = SideHazards()))
                        log("${atk.name} blew away entry hazards!", BattleEventTone.HAZARD)
                    }
                }

                if (def.isFainted) log("${def.name} fainted!", BattleEventTone.KO)
            }

            // Post-attack self effects: recoil, drain, Life Orb, self stat changes, pivot switch
            atk = getUnit(actorSlot) ?: continue
            if (!atk.isFainted && totalDealtByAttack > 0) {
                if (spec.recoilFraction > 0.0 && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                    val rec = (totalDealtByAttack * spec.recoilFraction).toInt().coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp - rec).coerceAtLeast(0))
                    log("${atk.name} took $rec recoil damage!", BattleEventTone.STATUS)
                }
                if (spec.drainFraction > 0.0 && atk.currentHp < atk.maxHp) {
                    val heal = (totalDealtByAttack * spec.drainFraction).toInt().coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp + heal).coerceAtMost(atk.maxHp))
                    log("${atk.name} drained $heal HP!", BattleEventTone.ITEM)
                }
                if (atk.activeItem == HeldItem.LIFE_ORB && !atk.isFainted && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                    val recoil = (atk.maxHp / 10).coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp - recoil).coerceAtLeast(0))
                    log("${atk.name} lost $recoil HP from Life Orb.", BattleEventTone.ITEM)
                }
                setUnit(actorSlot, atk)
                spec.statChanges.filter { it.targetSelf }.forEach { sc ->
                    if (sc.chancePct >= 100 || nextInt(100) < sc.chancePct) {
                        applyStageChange(actorSlot, sc.stat, sc.stages)
                    }
                }
                atk = getUnit(actorSlot) ?: continue
                if (atk.isFainted) {
                    log("${atk.name} fainted!", BattleEventTone.KO)
                } else if (spec.isSwitchPivot && getSide(actorSlot.side).healthyBenchForPosition(actorSlot.position, format).isNotEmpty()) {
                    forcedSwitches.add(actorSlot)
                    log("${atk.name} pivoted out after ${move.displayName}!", BattleEventTone.STATUS)
                }
            }
        }

        // 5. End-of-turn recovery, Leech Seed, Yawn, volatile timers, Weather chip, Status chip
        for (slot in state.activeSlots()) {
            var u = getUnit(slot) ?: continue
            if (u.isFainted) continue
            val magicGuard = BattleEffectsRegistry.hasMagicGuard(u.ability)

            // Reset consecutive Protect counter if unit didn't succeed with Protect this turn
            if (slot !in usedProtectThisTurn && u.consecutiveProtectCount > 0) {
                u = u.copy(consecutiveProtectCount = 0)
            }

            if (BattleEffectsRegistry.isSpeedBoost(u.ability) && u.stageSpe < 6) {
                u = u.copy(stageSpe = u.stageSpe + 1)
                log("${u.name}'s Speed Boost raised Speed (+1)!", BattleEventTone.ABILITY)
            }

            when (u.activeItem) {
                HeldItem.LEFTOVERS -> if (u.currentHp < u.maxHp) {
                    val heal = (u.maxHp / 16).coerceAtLeast(1)
                    u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
                    log("${u.name} restored $heal HP with Leftovers.", BattleEventTone.ITEM)
                }
                HeldItem.BLACK_SLUDGE -> {
                    if (PokeType.POISON in u.effectiveTypes) {
                        if (u.currentHp < u.maxHp) {
                            val heal = (u.maxHp / 16).coerceAtLeast(1)
                            u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
                            log("${u.name} restored $heal HP with Black Sludge.", BattleEventTone.ITEM)
                        }
                    } else if (!magicGuard) {
                        val chip = (u.maxHp / 8).coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                        log("${u.name} was hurt by Black Sludge (-$chip HP).", BattleEventTone.STATUS)
                    }
                }
                HeldItem.FLAME_ORB -> if (statusImmunityReason(u, MajorStatus.BURN) == null) {
                    u = u.copy(status = MajorStatus.BURN)
                    log("${u.name} was burned by Flame Orb!", BattleEventTone.STATUS)
                }
                else -> {}
            }

            // Poison Heal restores 1/8 HP instead of taking poison chip
            val isPoisoned = u.status == MajorStatus.POISON || u.status == MajorStatus.TOXIC
            if (!u.isFainted && isPoisoned && BattleEffectsRegistry.hasPoisonHeal(u.ability)) {
                if (u.currentHp < u.maxHp) {
                    val heal = (u.maxHp / 8).coerceAtLeast(1)
                    u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
                    log("${u.name}'s Poison Heal restored $heal HP!", BattleEventTone.ABILITY)
                }
            } else if (!u.isFainted && !magicGuard) {
                when (u.status) {
                    MajorStatus.BURN -> {
                        val chip = (u.maxHp / 16).coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                        log("${u.name} was hurt by burn (-$chip HP).", BattleEventTone.STATUS)
                    }
                    MajorStatus.POISON -> {
                        val chip = (u.maxHp / 8).coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                        log("${u.name} was hurt by poison (-$chip HP).", BattleEventTone.STATUS)
                    }
                    MajorStatus.TOXIC -> {
                        val chip = floor(u.maxHp * (u.toxicCounter / 16.0)).toInt().coerceAtLeast(1)
                        u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0), toxicCounter = (u.toxicCounter + 1).coerceAtMost(15))
                        log("${u.name} was badly hurt by poison (-$chip HP).", BattleEventTone.STATUS)
                    }
                    else -> {}
                }
            }

            // Leech Seed drain
            if (!u.isFainted && u.leechSeeded && !magicGuard) {
                val drain = (u.maxHp / 8).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp - drain).coerceAtLeast(0))
                log("${u.name}'s health was sapped by Leech Seed (-$drain HP)!", BattleEventTone.STATUS)
                val oppSlot = BattleSlotId.forSide(otherSideId(slot.side), format).firstOrNull { getUnit(it)?.isFainted == false }
                oppSlot?.let { os ->
                    val receiver = getUnit(os)
                    if (receiver != null && receiver.currentHp < receiver.maxHp) {
                        val healed = (receiver.currentHp + drain).coerceAtMost(receiver.maxHp)
                        setUnit(os, receiver.copy(currentHp = healed))
                    }
                }
            }

            // Sandstorm chip
            if (!u.isFainted && !magicGuard && field.weather == Weather.SAND && u.effectiveTypes.none { it in setOf(PokeType.ROCK, PokeType.GROUND, PokeType.STEEL) }) {
                val chip = (u.maxHp / 16).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                log("${u.name} is buffeted by the sandstorm (-$chip HP).", BattleEventTone.STATUS)
            }

            // Grassy Terrain healing
            if (field.terrain == Terrain.GRASSY && !u.isFainted && u.currentHp < u.maxHp && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                val heal = (u.maxHp / 16).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
            }

            // Yawn countdown
            if (!u.isFainted && u.yawnPending > 0) {
                if (u.yawnPending == 1) {
                    if (u.status == MajorStatus.NONE) {
                        u = u.copy(yawnPending = 0, status = MajorStatus.SLEEP, sleepTurnsLeft = nextInt(1, 4))
                        log("${u.name} fell asleep from Yawn!", BattleEventTone.STATUS)
                    } else {
                        u = u.copy(yawnPending = 0)
                    }
                } else {
                    u = u.copy(yawnPending = u.yawnPending - 1)
                }
            }

            // Decrement volatile turn counters & advance turnsOnField
            val nextTaunt = (u.tauntTurns - 1).coerceAtLeast(0)
            val nextEncore = (u.encoreTurns - 1).coerceAtLeast(0)
            val nextDisable = (u.disableTurns - 1).coerceAtLeast(0)
            u = u.copy(
                tauntTurns = nextTaunt,
                encoreTurns = nextEncore,
                encoredMoveIndex = if (nextEncore == 0) null else u.encoredMoveIndex,
                disableTurns = nextDisable,
                disabledMoveIndex = if (nextDisable == 0) null else u.disabledMoveIndex,
                roostedThisTurn = false,
                turnsOnField = u.turnsOnField + 1
            )

            if (u.isFainted) log("${u.name} fainted!", BattleEventTone.KO)
            setUnit(slot, u)
        }

        // Decrement side & field timers
        sA = sA.copy(
            tailwindTurns = (sA.tailwindTurns - 1).coerceAtLeast(0),
            reflectTurns = (sA.reflectTurns - 1).coerceAtLeast(0),
            lightScreenTurns = (sA.lightScreenTurns - 1).coerceAtLeast(0),
            auroraVeilTurns = (sA.auroraVeilTurns - 1).coerceAtLeast(0)
        )
        sB = sB.copy(
            tailwindTurns = (sB.tailwindTurns - 1).coerceAtLeast(0),
            reflectTurns = (sB.reflectTurns - 1).coerceAtLeast(0),
            lightScreenTurns = (sB.lightScreenTurns - 1).coerceAtLeast(0),
            auroraVeilTurns = (sB.auroraVeilTurns - 1).coerceAtLeast(0)
        )
        field = field.copy(
            trickRoomTurns = (field.trickRoomTurns - 1).coerceAtLeast(0),
            turnNumber = field.turnNumber + 1
        )

        val winner = when {
            sA.allFainted && sB.allFainted -> BattleSideId.SIDE_A
            sB.allFainted -> BattleSideId.SIDE_A
            sA.allFainted -> BattleSideId.SIDE_B
            else -> null
        }
        if (winner != null) {
            val winLabel = if (winner == BattleSideId.SIDE_A) sA.trainerLabel else sB.trainerLabel
            log("$winLabel wins the battle!", BattleEventTone.KO)
        }

        // Determine forced switches per owning trainer (so A1 & A2 never claim each other's bench)
        if (winner == null) {
            fun addForcedForSide(side: BattleSideState) {
                val claimedByTrainer = mutableMapOf<Int, Int>()
                for (slot in BattleSlotId.forSide(side.id, format)) {
                    if (side.unitFor(slot.position)?.isFainted == true && slot !in forcedSwitches) {
                        val tIdx = side.trainerOwnerIndex(slot.position)
                        val benchCount = side.healthyBenchForPosition(slot.position, format).size
                        val alreadyClaimed = claimedByTrainer[tIdx] ?: 0
                        if (alreadyClaimed < benchCount) {
                            forcedSwitches.add(slot)
                            claimedByTrainer[tIdx] = alreadyClaimed + 1
                        }
                    }
                }
            }
            addForcedForSide(sA)
            addForcedForSide(sB)
        }

        val firstLiving = BattleSlotId.forSide(BattleSideId.SIDE_A, format)
            .firstOrNull { sA.unitFor(it.position)?.isFainted == false }
            ?: BattleSlotId.A1

        return state.copy(
            sideA = sA,
            sideB = sB,
            field = field,
            pendingActions = emptyMap(),
            selectingSlot = firstLiving,
            forcedSwitchSlots = forcedSwitches.distinct(),
            winner = winner,
            events = (newEvents.reversed() + state.events).take(200),
            nextEventId = evId,
            rng = rng,
            gm = state.gm.tickTurnEnd(),
            animCue = BattleAnimCue(
                sequence = state.animCue.sequence + 1L,
                attackerSlot = primaryAttacker,
                hitSlots = hitSlots.distinct(),
                teraSlots = teraSlots,
                bannerText = bannerText
            )
        )
    }

    private fun statusImmunityReason(target: BattleUnit, ailment: MajorStatus): String? {
        if (target.status != MajorStatus.NONE) return "${target.name} already has ${target.status.displayName}."
        return when (ailment) {
            MajorStatus.BURN -> if (PokeType.FIRE in target.effectiveTypes) "Fire types can't be burned." else null
            MajorStatus.FREEZE -> if (PokeType.ICE in target.effectiveTypes) "Ice types can't be frozen." else null
            MajorStatus.PARALYSIS -> if (PokeType.ELECTRIC in target.effectiveTypes) "Electric types can't be paralyzed." else null
            MajorStatus.POISON, MajorStatus.TOXIC ->
                if (PokeType.POISON in target.effectiveTypes || PokeType.STEEL in target.effectiveTypes)
                    "Poison/Steel types can't be poisoned." else null
            else -> null
        }
    }

    fun applyForcedSwitch(state: BattleArenaState, slotId: BattleSlotId, newIndex: Int): BattleArenaState {
        var sA = state.sideA
        var sB = state.sideB
        var field = state.field
        val format = state.format
        val side = if (slotId.side == BattleSideId.SIDE_A) sA else sB
        val allowed = side.healthyBenchForPosition(slotId.position, format)
        if (newIndex !in allowed) return state

        var updatedSide: BattleSideState = if (side.trainers.isNotEmpty()) {
            val tIdx = side.trainerOwnerIndex(slotId.position)
            val trainer = side.trainers[tIdx]
            val localPos = side.localSlotOffset(slotId.position)
            val oldIdx = trainer.activeIndexFor(localPos)
            val roster = trainer.roster.toMutableList()
            if (oldIdx != null && oldIdx in roster.indices && oldIdx != newIndex) {
                val outgoing = roster[oldIdx]
                val regenHeal = if (!outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
            }
            val nextTrainer = if (localPos == 0) trainer.copy(roster = roster, activeIndex = newIndex)
            else trainer.copy(roster = roster, activeIndex2 = newIndex)
            side.withUpdatedTrainer(tIdx, nextTrainer)
        } else {
            val oldIdx = side.activeIndexFor(slotId.position)
            val roster = side.roster.toMutableList()
            if (oldIdx != null && oldIdx in roster.indices && oldIdx != newIndex) {
                val outgoing = roster[oldIdx]
                val regenHeal = if (!outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
            }
            if (slotId.position == 0) side.copy(roster = roster, activeIndex = newIndex)
            else side.copy(roster = roster, activeIndex2 = newIndex)
        }

        val evs = mutableListOf<BattleNarrativeEvent>()
        var evId = state.nextEventId
        fun log(text: String, tone: BattleEventTone) {
            evs.add(0, BattleNarrativeEvent(evId++, field.turnNumber, text, tone))
        }

        var finalUnit = updatedSide.unitFor(slotId.position)
        log("${updatedSide.trainerLabelFor(slotId.position)} sent out ${finalUnit?.name}!", if (slotId.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B)

        if (finalUnit != null) {
            val hz = updatedSide.hazards
            val ignores = BattleEffectsRegistry.ignoresHazardDamage(finalUnit)
            if (hz.stealthRock && !ignores) {
                val dmg = MainlineMechanics.stealthRockDamage(finalUnit.maxHp, finalUnit.effectiveTypes, false)
                finalUnit = finalUnit.copy(currentHp = (finalUnit.currentHp - dmg).coerceAtLeast(0))
                log("Stealth Rock hit ${finalUnit.name} (-$dmg HP)!", BattleEventTone.HAZARD)
            }
            if (!finalUnit.isFainted && hz.spikesLayers > 0 && !ignores) {
                val sp = MainlineMechanics.spikesDamage(finalUnit.maxHp, hz.spikesLayers, finalUnit.effectiveTypes, finalUnit.ability, false)
                if (sp > 0) {
                    finalUnit = finalUnit.copy(currentHp = (finalUnit.currentHp - sp).coerceAtLeast(0))
                    log("Spikes hit ${finalUnit.name} (-$sp HP)!", BattleEventTone.HAZARD)
                }
            }
            if (!finalUnit.isFainted && hz.toxicSpikesLayers > 0 && BattleEffectsRegistry.isGrounded(finalUnit.effectiveTypes, finalUnit.ability)) {
                if (PokeType.POISON in finalUnit.effectiveTypes) {
                    updatedSide = updatedSide.copy(hazards = hz.copy(toxicSpikesLayers = 0))
                    log("${finalUnit.name} absorbed the Toxic Spikes!", BattleEventTone.HAZARD)
                } else if (!ignores && finalUnit.status == MajorStatus.NONE && PokeType.STEEL !in finalUnit.effectiveTypes) {
                    val st = if (hz.toxicSpikesLayers >= 2) MajorStatus.TOXIC else MajorStatus.POISON
                    finalUnit = finalUnit.copy(status = st, toxicCounter = 1)
                    log("${finalUnit.name} was poisoned by Toxic Spikes!", BattleEventTone.HAZARD)
                }
            }
            if (!finalUnit.isFainted && hz.stickyWeb && !ignores && BattleEffectsRegistry.isGrounded(finalUnit.effectiveTypes, finalUnit.ability)) {
                val (webbed, _) = finalUnit.withStageDelta(BattleStatKind.SPE, -1)
                finalUnit = webbed
                log("${finalUnit.name} was caught in a Sticky Web (-1 Spe)!", BattleEventTone.HAZARD)
            }
            if (updatedSide.trainers.isNotEmpty()) {
                val tIdx = updatedSide.trainerOwnerIndex(slotId.position)
                val trainer = updatedSide.trainers[tIdx]
                val finalRoster = trainer.roster.toMutableList()
                finalRoster[newIndex] = finalUnit
                updatedSide = updatedSide.withUpdatedTrainer(tIdx, trainer.copy(roster = finalRoster))
            } else {
                val finalRoster = updatedSide.roster.toMutableList()
                finalRoster[newIndex] = finalUnit
                updatedSide = updatedSide.copy(roster = finalRoster)
            }
        }

        if (slotId.side == BattleSideId.SIDE_A) sA = updatedSide else sB = updatedSide

        // Trigger switch-in abilities on forced switch-in
        if (finalUnit != null && !finalUnit.isFainted) {
            val ab = BattleEffectsRegistry.normalizeAbility(finalUnit.ability)
            val oppSideId = if (slotId.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A
            when (ab) {
                "intimidate" -> {
                    var opp = if (oppSideId == BattleSideId.SIDE_A) sA else sB
                    BattleSlotId.forSide(oppSideId, format).forEach { foeSlot ->
                        val foe = opp.unitFor(foeSlot.position) ?: return@forEach
                        if (!foe.isFainted && !BattleEffectsRegistry.hasInnerFocus(foe.ability)) {
                            val (dropped, _) = foe.withStageDelta(BattleStatKind.ATK, -1)
                            if (opp.trainers.isNotEmpty()) {
                                val ftIdx = opp.trainerOwnerIndex(foeSlot.position)
                                val fTrainer = opp.trainers[ftIdx]
                                val fIdx = fTrainer.activeIndexFor(opp.localSlotOffset(foeSlot.position)) ?: return@forEach
                                val fRoster = fTrainer.roster.toMutableList()
                                fRoster[fIdx] = dropped
                                opp = opp.withUpdatedTrainer(ftIdx, fTrainer.copy(roster = fRoster))
                            } else {
                                val fIdx = opp.activeIndexFor(foeSlot.position) ?: return@forEach
                                val fRoster = opp.roster.toMutableList()
                                fRoster[fIdx] = dropped
                                opp = opp.copy(roster = fRoster)
                            }
                            log("${finalUnit.name}'s Intimidate lowered ${foe.name}'s Attack!", BattleEventTone.ABILITY)
                        }
                    }
                    if (oppSideId == BattleSideId.SIDE_A) sA = opp else sB = opp
                }
                "drought" -> { field = field.copy(weather = Weather.SUN); log("${finalUnit.name}'s Drought made the sunlight harsh!", BattleEventTone.ABILITY) }
                "drizzle" -> { field = field.copy(weather = Weather.RAIN); log("${finalUnit.name}'s Drizzle made it rain!", BattleEventTone.ABILITY) }
                "sand-stream" -> { field = field.copy(weather = Weather.SAND); log("${finalUnit.name}'s Sand Stream kicked up a sandstorm!", BattleEventTone.ABILITY) }
                "snow-warning" -> { field = field.copy(weather = Weather.SNOW); log("${finalUnit.name}'s Snow Warning started a snowstorm!", BattleEventTone.ABILITY) }
                "electric-surge" -> { field = field.copy(terrain = Terrain.ELECTRIC); log("${finalUnit.name}'s Electric Surge electrified the field!", BattleEventTone.ABILITY) }
                "grassy-surge" -> { field = field.copy(terrain = Terrain.GRASSY); log("${finalUnit.name}'s Grassy Surge grew lush grass!", BattleEventTone.ABILITY) }
                "psychic-surge" -> { field = field.copy(terrain = Terrain.PSYCHIC); log("${finalUnit.name}'s Psychic Surge made the field eerie!", BattleEventTone.ABILITY) }
                "misty-surge" -> { field = field.copy(terrain = Terrain.MISTY); log("${finalUnit.name}'s Misty Surge shrouded the field!", BattleEventTone.ABILITY) }
            }
        }

        val remaining = state.forcedSwitchSlots.filterNot { it == slotId }
        return state.copy(
            sideA = sA,
            sideB = sB,
            field = field,
            forcedSwitchSlots = remaining,
            events = evs + state.events,
            nextEventId = evId
        )
    }

    fun applyForcedSwitch(state: BattleArenaState, sideId: BattleSideId, newIndex: Int): BattleArenaState {
        val slot = state.forcedSwitchSlots.firstOrNull { it.side == sideId }
            ?: if (sideId == BattleSideId.SIDE_A) BattleSlotId.A1 else BattleSlotId.B1
        return applyForcedSwitch(state, slot, newIndex)
    }
}

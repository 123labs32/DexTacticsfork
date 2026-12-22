package com.example.domain

import kotlin.math.floor
import kotlin.random.Random

enum class BattleSideId { SIDE_A, SIDE_B }

enum class BattleFormat(val label: String, val activeSlots: Int) {
    SINGLES("1v1 Singles", 1),
    DOUBLES("2v2 Doubles", 2)
}

enum class BattleSlotId(val side: BattleSideId, val position: Int, val label: String) {
    A1(BattleSideId.SIDE_A, 0, "A1"),
    A2(BattleSideId.SIDE_A, 1, "A2"),
    B1(BattleSideId.SIDE_B, 0, "B1"),
    B2(BattleSideId.SIDE_B, 1, "B2");

    companion object {
        fun forSide(side: BattleSideId, format: BattleFormat): List<BattleSlotId> = when (side) {
            BattleSideId.SIDE_A -> if (format == BattleFormat.SINGLES) listOf(A1) else listOf(A1, A2)
            BattleSideId.SIDE_B -> if (format == BattleFormat.SINGLES) listOf(B1) else listOf(B1, B2)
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
    val targetApiName: String = "selected-pokemon"
) {
    val isSpreadMove: Boolean
        get() = targetApiName in setOf("all-opponents", "all-other-pokemon", "all-pokemon") ||
            BattleEffectsRegistry.isKnownSpreadMove(apiName)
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
    val lockedMoveIndex: Int? = null,
    val linkedTeamMemberId: Long? = null,
    val isProtected: Boolean = false,
    val flashFireBoosted: Boolean = false
) {
    val stats: StatsBlock = MainlineMechanics.calculateStats(baseStats, ivs, evs, level, nature, pokemonId)

    val maxHp: Int get() = stats.hp.coerceAtLeast(1)
    val isFainted: Boolean get() = currentHp <= 0
    val effectiveTypes: List<PokeType>
        get() = if (isTerastallized && teraType != null) listOf(teraType) else types
    val activeItem: HeldItem get() = if (itemConsumed) HeldItem.NONE else heldItem
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(pokemonId, shiny)
    val artworkUrl: String get() = artworkUrlFor(pokemonId, false)

    val effectiveSpeed: Int
        get() = MainlineMechanics.calculateEffectiveSpeed(
            rawSpeed = stats.spe,
            stage = stageSpe,
            heldItem = activeItem,
            isParalyzed = status == MajorStatus.PARALYSIS,
            hasTailwind = false
        )

    fun resetStagesAndLock(): BattleUnit = copy(
        stageAtk = 0, stageDef = 0, stageSpa = 0, stageSpd = 0, stageSpe = 0,
        lockedMoveIndex = null, toxicCounter = 1, isProtected = false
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
    val hasUsedTera: Boolean = false
) {
    val activeUnit: BattleUnit? get() = roster.getOrNull(activeIndex)
    val activeUnit2: BattleUnit? get() = activeIndex2?.let { roster.getOrNull(it) }

    fun activeIndexFor(pos: Int): Int? = if (pos == 0) activeIndex else activeIndex2
    fun unitFor(pos: Int): BattleUnit? = activeIndexFor(pos)?.let { roster.getOrNull(it) }

    fun healthyBenchIndices(format: BattleFormat): List<Int> {
        val activeSet = buildSet {
            add(activeIndex)
            if (format == BattleFormat.DOUBLES && activeIndex2 != null) add(activeIndex2)
        }
        return roster.indices.filter { it !in activeSet && !roster[it].isFainted }
    }

    val healthyBenchIndices: List<Int>
        get() = healthyBenchIndices(if (activeIndex2 != null) BattleFormat.DOUBLES else BattleFormat.SINGLES)

    val allFainted: Boolean get() = roster.isNotEmpty() && roster.all { it.isFainted }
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
    val canUndo: Boolean = false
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
        val needed = activeSlots().filter { unitAt(it)?.isFainted == false }
        return needed.all { pendingActions.containsKey(it) }
    }
}

/**
 * Pure Kotlin mainline-style 2-sided turn resolution engine supporting:
 * - 1v1 Singles AND 2v2 Doubles (spread 0.75× damage + target picking)
 * - Entry hazards (Stealth Rock, Spikes 1–3, Toxic Spikes 1–2, Sticky Web) & hazard removal
 * - Screens (Reflect, Light Screen, Aurora Veil), Tailwind, Trick Room, Protect
 * - 28+ competitive Ability triggers (Intimidate, Levitate, Multiscale, Sturdy, Drought/Drizzle, Flash Fire, Regenerator, etc.)
 * - Recoil, Drain, Self-drops, Held Items, Terastallization, Statuses
 */
object BattleEngine {

    fun previewDamage(
        attacker: BattleUnit,
        defender: BattleUnit,
        move: BattleMoveSlot,
        field: BattleFieldState,
        defenderSide: BattleSideState,
        terastallizeNow: Boolean = false,
        isDoubles: Boolean = false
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
            defenderTypes = defender.types,
            moveType = move.type,
            moveCategory = move.category,
            movePower = move.power ?: 0,
            attackStage = atkStage,
            defenseStage = defStage,
            weather = field.weather,
            terrain = field.terrain,
            isCritical = false,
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
            isDoubles = isDoubles
        )
    }

    /** Backwards-compatible Singles entry point used in unit tests and quick calls. */
    fun resolveTurn(
        state: BattleArenaState,
        actionA: BattleAction,
        actionB: BattleAction,
        random: Random = Random.Default
    ): BattleArenaState {
        return resolveTurn(
            state = state,
            actions = mapOf(BattleSlotId.A1 to actionA, BattleSlotId.B1 to actionB),
            random = random
        )
    }

    fun resolveTurn(
        state: BattleArenaState,
        actions: Map<BattleSlotId, BattleAction>,
        random: Random = Random.Default
    ): BattleArenaState {
        var sA = state.sideA
        var sB = state.sideB
        var field = state.field
        val format = state.format
        val isDoubles = format == BattleFormat.DOUBLES
        val newEvents = mutableListOf<BattleNarrativeEvent>()
        var evId = state.nextEventId
        val turn = field.turnNumber
        val hitSlots = mutableListOf<BattleSlotId>()
        val teraSlots = mutableListOf<BattleSlotId>()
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
            val idx = side.activeIndexFor(slot.position) ?: return
            if (idx !in side.roster.indices) return
            val list = side.roster.toMutableList()
            list[idx] = unit
            setSide(side.copy(roster = list))
        }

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
                u = u.copy(stageSpe = (u.stageSpe - 1).coerceAtLeast(-6))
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
                    val foes = BattleSlotId.forSide(if (slot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A, format)
                    foes.forEach { foeSlot ->
                        val foe = getUnit(foeSlot) ?: return@forEach
                        if (!foe.isFainted) {
                            setUnit(foeSlot, foe.copy(stageAtk = (foe.stageAtk - 1).coerceAtLeast(-6)))
                            log("${u.name}'s Intimidate lowered ${foe.name}'s Attack!", BattleEventTone.ABILITY)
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

        // Clear transient Protect flags from previous turn
        state.activeSlots().forEach { slot ->
            getUnit(slot)?.let { if (it.isProtected) setUnit(slot, it.copy(isProtected = false)) }
        }

        // 1. Handle Switches first (including Regenerator healing + hazards + switch-in abilities)
        for (slot in state.activeSlots()) {
            val action = actions[slot] ?: continue
            if (action is BattleAction.SwitchTo) {
                var side = getSide(slot.side)
                val oldIdx = side.activeIndexFor(slot.position) ?: continue
                if (action.unitIndex !in side.roster.indices || side.roster[action.unitIndex].isFainted) continue
                val otherActiveIdx = if (isDoubles) side.activeIndexFor(1 - slot.position) else null
                if (action.unitIndex == otherActiveIdx || action.unitIndex == oldIdx) continue

                val roster = side.roster.toMutableList()
                val outgoing = roster[oldIdx]
                val regenHeal = if (!outgoing.isFainted && BattleEffectsRegistry.isRegenerator(outgoing.ability)) {
                    (outgoing.maxHp / 3).coerceAtLeast(1)
                } else 0
                roster[oldIdx] = outgoing.resetStagesAndLock().copy(
                    currentHp = (outgoing.currentHp + regenHeal).coerceAtMost(outgoing.maxHp)
                )
                side = if (slot.position == 0) side.copy(roster = roster, activeIndex = action.unitIndex)
                else side.copy(roster = roster, activeIndex2 = action.unitIndex)
                setSide(side)
                val incomingName = getUnit(slot)?.name ?: "Pokémon"
                val sideTone = if (slot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
                log("${side.trainerLabel} withdrew ${outgoing.name} and sent out $incomingName!", sideTone)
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
                    if (s1 == s2) if (random.nextBoolean()) -1 else 1
                    else if (field.trickRoomTurns > 0) s1.compareTo(s2) else s2.compareTo(s1)
                }
            }
        }

        // 4. Resolve each move sequentially
        for ((actorSlot, action, _) in orderedSlots) {
            var atk = getUnit(actorSlot) ?: continue
            if (atk.isFainted) continue
            val move = atk.moves.getOrNull(action.moveIndex) ?: continue
            val sideTone = if (actorSlot.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
            val oppSideId = if (actorSlot.side == BattleSideId.SIDE_A) BattleSideId.SIDE_B else BattleSideId.SIDE_A

            // Status impediment checks
            if (atk.status == MajorStatus.SLEEP) {
                if (atk.sleepTurnsLeft > 1) {
                    setUnit(actorSlot, atk.copy(sleepTurnsLeft = atk.sleepTurnsLeft - 1))
                    log("${atk.name} is fast asleep!", BattleEventTone.STATUS)
                    continue
                } else {
                    atk = atk.copy(status = MajorStatus.NONE, sleepTurnsLeft = 0)
                    log("${atk.name} woke up!", BattleEventTone.STATUS)
                }
            } else if (atk.status == MajorStatus.FREEZE) {
                if (random.nextInt(100) < 20 || move.type == PokeType.FIRE) {
                    atk = atk.copy(status = MajorStatus.NONE)
                    log("${atk.name} thawed out!", BattleEventTone.STATUS)
                } else {
                    log("${atk.name} is frozen solid!", BattleEventTone.STATUS)
                    continue
                }
            } else if (atk.status == MajorStatus.PARALYSIS && random.nextInt(100) < 25) {
                log("${atk.name} is fully paralyzed and couldn't move!", BattleEventTone.STATUS)
                continue
            }

            // Deduct PP & lock Choice items
            val updatedMoves = atk.moves.toMutableList()
            updatedMoves[action.moveIndex] = move.copy(currentPp = (move.currentPp - 1).coerceAtLeast(0))
            val isChoice = atk.activeItem in listOf(HeldItem.CHOICE_BAND, HeldItem.CHOICE_SPECS, HeldItem.CHOICE_SCARF)
            atk = atk.copy(
                moves = updatedMoves,
                lockedMoveIndex = if (isChoice) action.moveIndex else atk.lockedMoveIndex
            )
            setUnit(actorSlot, atk)
            if (primaryAttacker == null) primaryAttacker = actorSlot

            log("${atk.name} used ${move.displayName}!", sideTone)
            val mKey = move.apiName.lowercase()

            // Protect / Detect
            if (BattleEffectsRegistry.isProtectMove(mKey)) {
                setUnit(actorSlot, atk.copy(isProtected = true))
                log("${atk.name} protected itself!", BattleEventTone.STATUS)
                continue
            }

            // Status Moves & Entry Hazards
            if (move.category == MoveCategory.STATUS || (move.power ?: 0) <= 0) {
                var atkSide = getSide(actorSlot.side)
                var oppSide = getSide(oppSideId)
                val primaryDefSlot = action.targetSlot
                    ?.takeIf { getUnit(it)?.isFainted == false }
                    ?: BattleSlotId.forSide(oppSideId, format).firstOrNull { getUnit(it)?.isFainted == false }
                var def = primaryDefSlot?.let { getUnit(it) }

                when {
                    mKey == "stealth-rock" -> {
                        oppSide = oppSide.copy(hazards = oppSide.hazards.copy(stealthRock = true))
                        setSide(oppSide)
                        log("Pointed stones float around ${oppSide.trainerLabel}!", BattleEventTone.HAZARD)
                    }
                    mKey == "spikes" -> {
                        val layers = (oppSide.hazards.spikesLayers + 1).coerceAtMost(3)
                        oppSide = oppSide.copy(hazards = oppSide.hazards.copy(spikesLayers = layers))
                        setSide(oppSide)
                        log("Spikes scattered on ${oppSide.trainerLabel}'s side ($layers/3)!", BattleEventTone.HAZARD)
                    }
                    mKey == "toxic-spikes" -> {
                        val layers = (oppSide.hazards.toxicSpikesLayers + 1).coerceAtMost(2)
                        oppSide = oppSide.copy(hazards = oppSide.hazards.copy(toxicSpikesLayers = layers))
                        setSide(oppSide)
                        log("Toxic Spikes scattered on ${oppSide.trainerLabel}'s side ($layers/2)!", BattleEventTone.HAZARD)
                    }
                    mKey == "sticky-web" -> {
                        oppSide = oppSide.copy(hazards = oppSide.hazards.copy(stickyWeb = true))
                        setSide(oppSide)
                        log("A sticky web covers ${oppSide.trainerLabel}'s side!", BattleEventTone.HAZARD)
                    }
                    mKey == "defog" -> {
                        setSide(atkSide.copy(hazards = SideHazards()))
                        setSide(oppSide.copy(hazards = SideHazards(), reflectTurns = 0, lightScreenTurns = 0, auroraVeilTurns = 0))
                        log("Defog cleared hazards and screens!", BattleEventTone.HAZARD)
                    }
                    mKey.contains("swords-dance") -> { setUnit(actorSlot, atk.copy(stageAtk = (atk.stageAtk + 2).coerceAtMost(6))); log("${atk.name}'s Attack sharply rose!", BattleEventTone.STATUS) }
                    mKey.contains("nasty-plot") -> { setUnit(actorSlot, atk.copy(stageSpa = (atk.stageSpa + 2).coerceAtMost(6))); log("${atk.name}'s Sp. Atk sharply rose!", BattleEventTone.STATUS) }
                    mKey.contains("dragon-dance") -> { setUnit(actorSlot, atk.copy(stageAtk = (atk.stageAtk + 1).coerceAtMost(6), stageSpe = (atk.stageSpe + 1).coerceAtMost(6))); log("${atk.name}'s Attack & Speed rose!", BattleEventTone.STATUS) }
                    mKey.contains("calm-mind") -> { setUnit(actorSlot, atk.copy(stageSpa = (atk.stageSpa + 1).coerceAtMost(6), stageSpd = (atk.stageSpd + 1).coerceAtMost(6))); log("${atk.name}'s Sp. Atk & Sp. Def rose!", BattleEventTone.STATUS) }
                    mKey.contains("recover") || mKey.contains("roost") || mKey.contains("soft-boiled") || mKey.contains("slack-off") || mKey.contains("moonlight") -> {
                        val heal = (atk.maxHp / 2).coerceAtLeast(1)
                        setUnit(actorSlot, atk.copy(currentHp = (atk.currentHp + heal).coerceAtMost(atk.maxHp)))
                        log("${atk.name} restored $heal HP!", BattleEventTone.ITEM)
                    }
                    mKey.contains("tailwind") -> { setSide(atkSide.copy(tailwindTurns = 4)); log("Tailwind boosted ${atkSide.trainerLabel}'s speed!", BattleEventTone.STATUS) }
                    mKey.contains("trick-room") -> {
                        field = field.copy(trickRoomTurns = if (field.trickRoomTurns > 0) 0 else 5)
                        log(if (field.trickRoomTurns > 0) "Dimensions twisted! Slower Pokémon move first." else "Dimensions returned to normal.", BattleEventTone.STATUS)
                    }
                    mKey == "reflect" -> { setSide(atkSide.copy(reflectTurns = 5)); log("Reflect raised ${atkSide.trainerLabel}'s Defense!", BattleEventTone.STATUS) }
                    mKey == "light-screen" -> { setSide(atkSide.copy(lightScreenTurns = 5)); log("Light Screen raised ${atkSide.trainerLabel}'s Sp. Def!", BattleEventTone.STATUS) }
                    mKey == "aurora-veil" -> { setSide(atkSide.copy(auroraVeilTurns = 5)); log("Aurora Veil shielded ${atkSide.trainerLabel}!", BattleEventTone.STATUS) }
                    mKey.contains("will-o-wisp") && def != null && primaryDefSlot != null && def.status == MajorStatus.NONE && PokeType.FIRE !in def.effectiveTypes -> {
                        if (def.isProtected) log("${def.name} protected itself!", BattleEventTone.STATUS)
                        else { setUnit(primaryDefSlot, def.copy(status = MajorStatus.BURN)); log("${def.name} was burned!", BattleEventTone.STATUS) }
                    }
                    mKey.contains("thunder-wave") && def != null && primaryDefSlot != null && def.status == MajorStatus.NONE && PokeType.ELECTRIC !in def.effectiveTypes && PokeType.GROUND !in def.effectiveTypes -> {
                        if (def.isProtected) log("${def.name} protected itself!", BattleEventTone.STATUS)
                        else { setUnit(primaryDefSlot, def.copy(status = MajorStatus.PARALYSIS)); log("${def.name} was paralyzed!", BattleEventTone.STATUS) }
                    }
                    mKey.contains("toxic") && def != null && primaryDefSlot != null && def.status == MajorStatus.NONE && PokeType.POISON !in def.effectiveTypes && PokeType.STEEL !in def.effectiveTypes -> {
                        if (def.isProtected) log("${def.name} protected itself!", BattleEventTone.STATUS)
                        else { setUnit(primaryDefSlot, def.copy(status = MajorStatus.TOXIC, toxicCounter = 1)); log("${def.name} was badly poisoned!", BattleEventTone.STATUS) }
                    }
                    mKey.contains("spore") || mKey.contains("sleep-powder") || mKey.contains("hypnosis") -> {
                        if (def != null && primaryDefSlot != null && def.status == MajorStatus.NONE && !def.isProtected) {
                            setUnit(primaryDefSlot, def.copy(status = MajorStatus.SLEEP, sleepTurnsLeft = 2))
                            log("${def.name} fell asleep!", BattleEventTone.STATUS)
                        }
                    }
                    else -> log("${move.displayName} took effect tactically.", BattleEventTone.NEUTRAL)
                }
                continue
            }

            // Damaging Move target selection (single target vs Doubles spread)
            val targets: List<BattleSlotId> = if (isDoubles && move.isSpreadMove) {
                BattleSlotId.forSide(oppSideId, format).filter { getUnit(it)?.isFainted == false }
            } else {
                val chosen = action.targetSlot?.takeIf { getUnit(it)?.isFainted == false }
                    ?: BattleSlotId.forSide(oppSideId, format).firstOrNull { getUnit(it)?.isFainted == false }
                listOfNotNull(chosen)
            }
            if (targets.isEmpty()) continue

            var totalDealtByAttack = 0
            val hitMultiple = isDoubles && move.isSpreadMove && targets.size > 1

            for (defSlot in targets) {
                atk = getUnit(actorSlot) ?: break
                var def = getUnit(defSlot) ?: continue
                if (atk.isFainted || def.isFainted) continue

                if (def.isProtected) {
                    log("${def.name} protected itself!", BattleEventTone.STATUS)
                    continue
                }

                // Accuracy check
                val acc = move.accuracy
                if (acc != null && random.nextInt(1, 101) > acc) {
                    log("${atk.name}'s attack missed ${def.name}!", BattleEventTone.NEUTRAL)
                    continue
                }

                // Immunity Ability checks (Flash Fire / Water Absorb / Volt Absorb / Levitate)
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
                            setUnit(defSlot, def.copy(stageSpa = (def.stageSpa + 1).coerceAtMost(6)))
                            log("${def.name}'s $abName boosted Sp. Atk!", BattleEventTone.ABILITY)
                            continue
                        }
                        "sap-sipper" -> {
                            setUnit(defSlot, def.copy(stageAtk = (def.stageAtk + 1).coerceAtMost(6)))
                            log("${def.name}'s $abName boosted Attack!", BattleEventTone.ABILITY)
                            continue
                        }
                    }
                    log("${def.name}'s $abName negated ${move.displayName}!", BattleEventTone.ABILITY)
                    continue
                }

                val isCrit = random.nextInt(24) == 0
                val defSide = getSide(defSlot.side)
                val atkStage = if (move.category == MoveCategory.PHYSICAL) atk.stageAtk else atk.stageSpa
                val defStage = if (move.category == MoveCategory.PHYSICAL) def.stageDef else def.stageSpd
                val screenActive = defSide.auroraVeilTurns > 0 ||
                    (move.category == MoveCategory.PHYSICAL && defSide.reflectTurns > 0) ||
                    (move.category == MoveCategory.SPECIAL && defSide.lightScreenTurns > 0)

                val dmgResult = MainlineMechanics.calculateDamage(
                    attackerLevel = atk.level,
                    attackerStats = atk.stats,
                    attackerTypes = atk.types,
                    defenderStats = def.stats,
                    defenderTypes = def.types,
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
                    isDoubles = isDoubles
                )

                if (dmgResult.typeEffectiveness == 0.0) {
                    log("It doesn't affect ${def.name}...", BattleEventTone.RESIST)
                    continue
                }

                var dealt = dmgResult.rolls[random.nextInt(16)]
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
                totalDealtByAttack += dealt
                hitSlots.add(defSlot)

                val pct = "%.1f".format(dealt * 100.0 / def.maxHp)
                val effNote = when {
                    dmgResult.typeEffectiveness >= 2.0 -> " Super effective!"
                    dmgResult.typeEffectiveness <= 0.5 -> " Not very effective."
                    else -> ""
                }
                val critNote = if (isCrit) " Critical hit!" else ""
                log(
                    "${def.name} took $dealt damage ($pct% HP).$critNote$effNote",
                    when {
                        dmgResult.typeEffectiveness >= 2.0 || isCrit -> BattleEventTone.SUPER
                        dmgResult.typeEffectiveness <= 0.5 -> BattleEventTone.RESIST
                        else -> BattleEventTone.NEUTRAL
                    }
                )

                // Weakness Policy trigger
                if (!def.isFainted && def.activeItem == HeldItem.WEAKNESS_POLICY && dmgResult.typeEffectiveness >= 2.0) {
                    def = def.copy(
                        itemConsumed = true,
                        stageAtk = (def.stageAtk + 2).coerceAtMost(6),
                        stageSpa = (def.stageSpa + 2).coerceAtMost(6)
                    )
                    log("${def.name}'s Weakness Policy boosted Atk & SpA!", BattleEventTone.ITEM)
                }

                // Sitrus Berry trigger
                if (!def.isFainted && def.activeItem == HeldItem.SITRUS_BERRY && def.currentHp <= def.maxHp / 2) {
                    val heal = (def.maxHp / 4).coerceAtLeast(1)
                    def = def.copy(currentHp = (def.currentHp + heal).coerceAtMost(def.maxHp), itemConsumed = true)
                    log("${def.name} ate Sitrus Berry (+$heal HP)!", BattleEventTone.ITEM)
                }

                // Rocky Helmet contact recoil
                if (BattleEffectsRegistry.isContactMove(move) && def.activeItem == HeldItem.ROCKY_HELMET && !atk.isFainted && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                    val chip = (atk.maxHp / 6).coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp - chip).coerceAtLeast(0))
                    log("${atk.name} was hurt by Rocky Helmet (-$chip HP)!", BattleEventTone.ITEM)
                }

                // Rapid Spin / Mortal Spin clears hazards on user's side
                if (mKey == "rapid-spin" || mKey == "mortal-spin") {
                    val atkSide = getSide(actorSlot.side)
                    if (atkSide.hazards.hasAny) {
                        setSide(atkSide.copy(hazards = SideHazards()))
                        log("${atk.name} blew away entry hazards!", BattleEventTone.HAZARD)
                    }
                    if (mKey == "rapid-spin") atk = atk.copy(stageSpe = (atk.stageSpe + 1).coerceAtMost(6))
                }

                if (def.isFainted) log("${def.name} fainted!", BattleEventTone.KO)
                setUnit(defSlot, def)
                setUnit(actorSlot, atk)
            }

            // Recoil, Drain, Life Orb & Self-drops after hitting
            atk = getUnit(actorSlot) ?: continue
            if (!atk.isFainted && totalDealtByAttack > 0) {
                val recoilFrac = BattleEffectsRegistry.recoilFraction(mKey)
                if (recoilFrac > 0.0 && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                    val rec = (totalDealtByAttack * recoilFrac).toInt().coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp - rec).coerceAtLeast(0))
                    log("${atk.name} took $rec recoil damage!", BattleEventTone.STATUS)
                }
                val drainFrac = BattleEffectsRegistry.drainFraction(mKey)
                if (drainFrac > 0.0 && atk.currentHp < atk.maxHp) {
                    val heal = (totalDealtByAttack * drainFrac).toInt().coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp + heal).coerceAtMost(atk.maxHp))
                    log("${atk.name} drained $heal HP!", BattleEventTone.ITEM)
                }
                if (atk.activeItem == HeldItem.LIFE_ORB && !atk.isFainted && !BattleEffectsRegistry.hasMagicGuard(atk.ability)) {
                    val recoil = (atk.maxHp / 10).coerceAtLeast(1)
                    atk = atk.copy(currentHp = (atk.currentHp - recoil).coerceAtLeast(0))
                    log("${atk.name} lost $recoil HP from Life Orb.", BattleEventTone.ITEM)
                }
                val drops = BattleEffectsRegistry.selfStatDrops(mKey)
                for ((kind, delta) in drops) {
                    atk = when (kind) {
                        StatKind.ATK -> atk.copy(stageAtk = (atk.stageAtk + delta).coerceIn(-6, 6))
                        StatKind.DEF -> atk.copy(stageDef = (atk.stageDef + delta).coerceIn(-6, 6))
                        StatKind.SPA -> atk.copy(stageSpa = (atk.stageSpa + delta).coerceIn(-6, 6))
                        StatKind.SPD -> atk.copy(stageSpd = (atk.stageSpd + delta).coerceIn(-6, 6))
                        StatKind.SPE -> atk.copy(stageSpe = (atk.stageSpe + delta).coerceIn(-6, 6))
                        StatKind.HP -> atk
                    }
                }
                if (drops.isNotEmpty()) log("${atk.name}'s stats dropped after ${move.displayName}.", BattleEventTone.STATUS)
                if (atk.isFainted) log("${atk.name} fainted!", BattleEventTone.KO)
                setUnit(actorSlot, atk)
            }
        }

        // 5. End-of-turn recovery, Speed Boost, Weather chip, Status chip
        for (slot in state.activeSlots()) {
            var u = getUnit(slot) ?: continue
            if (u.isFainted) continue
            val magicGuard = BattleEffectsRegistry.hasMagicGuard(u.ability)

            if (BattleEffectsRegistry.isSpeedBoost(u.ability) && u.stageSpe < 6) {
                u = u.copy(stageSpe = u.stageSpe + 1)
                log("${u.name}'s Speed Boost raised Speed!", BattleEventTone.ABILITY)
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
                HeldItem.FLAME_ORB -> if (u.status == MajorStatus.NONE && PokeType.FIRE !in u.effectiveTypes) {
                    u = u.copy(status = MajorStatus.BURN)
                    log("${u.name} was burned by Flame Orb!", BattleEventTone.STATUS)
                }
                else -> {}
            }

            if (!u.isFainted && !magicGuard) {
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
                if (field.weather == Weather.SAND && u.effectiveTypes.none { it in setOf(PokeType.ROCK, PokeType.GROUND, PokeType.STEEL) }) {
                    val chip = (u.maxHp / 16).coerceAtLeast(1)
                    u = u.copy(currentHp = (u.currentHp - chip).coerceAtLeast(0))
                    log("${u.name} is buffeted by the sandstorm (-$chip HP).", BattleEventTone.STATUS)
                }
            }

            if (field.terrain == Terrain.GRASSY && !u.isFainted && u.currentHp < u.maxHp && BattleEffectsRegistry.isGrounded(u.effectiveTypes, u.ability)) {
                val heal = (u.maxHp / 16).coerceAtLeast(1)
                u = u.copy(currentHp = (u.currentHp + heal).coerceAtMost(u.maxHp))
            }

            if (u.isFainted) log("${u.name} fainted!", BattleEventTone.KO)
            setUnit(slot, u)
        }

        // Decrement timers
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

        // Determine forced switches (supports both Singles & Doubles)
        val forced = mutableListOf<BattleSlotId>()
        if (winner == null) {
            val benchA = sA.healthyBenchIndices(format)
            val benchB = sB.healthyBenchIndices(format)
            var remA = benchA.size
            for (slot in BattleSlotId.forSide(BattleSideId.SIDE_A, format)) {
                if (sA.unitFor(slot.position)?.isFainted == true && remA > 0) {
                    forced.add(slot); remA--
                }
            }
            var remB = benchB.size
            for (slot in BattleSlotId.forSide(BattleSideId.SIDE_B, format)) {
                if (sB.unitFor(slot.position)?.isFainted == true && remB > 0) {
                    forced.add(slot); remB--
                }
            }
        }

        val firstLiving = BattleSlotId.forSide(BattleSideId.SIDE_A, format)
            .firstOrNull { (if (it.side == BattleSideId.SIDE_A) sA else sB).unitFor(it.position)?.isFainted == false }
            ?: BattleSlotId.A1

        return state.copy(
            sideA = sA,
            sideB = sB,
            field = field,
            pendingActions = emptyMap(),
            selectingSlot = firstLiving,
            forcedSwitchSlots = forced,
            winner = winner,
            events = (newEvents.reversed() + state.events).take(160),
            nextEventId = evId,
            animCue = BattleAnimCue(
                sequence = state.animCue.sequence + 1L,
                attackerSlot = primaryAttacker,
                hitSlots = hitSlots.distinct(),
                teraSlots = teraSlots,
                bannerText = bannerText
            )
        )
    }

    fun applyForcedSwitch(state: BattleArenaState, slotId: BattleSlotId, newIndex: Int): BattleArenaState {
        val side = state.sideOf(slotId)
        if (newIndex !in side.roster.indices || side.roster[newIndex].isFainted) return state
        val updatedSide = if (slotId.position == 0) side.copy(activeIndex = newIndex)
        else side.copy(activeIndex2 = newIndex)
        val unit = updatedSide.unitFor(slotId.position)
        val evs = mutableListOf(
            BattleNarrativeEvent(
                id = state.nextEventId,
                turn = state.field.turnNumber,
                text = "${side.trainerLabel} sent out ${unit?.name}!",
                tone = if (slotId.side == BattleSideId.SIDE_A) BattleEventTone.SIDE_A else BattleEventTone.SIDE_B
            )
        )
        // Apply entry hazards on forced switch-in too
        var finalUnit = unit
        var evId = state.nextEventId + 1
        if (finalUnit != null) {
            val hz = updatedSide.hazards
            val ignores = BattleEffectsRegistry.ignoresHazardDamage(finalUnit)
            if (hz.stealthRock && !ignores) {
                val dmg = MainlineMechanics.stealthRockDamage(finalUnit.maxHp, finalUnit.effectiveTypes, false)
                finalUnit = finalUnit.copy(currentHp = (finalUnit.currentHp - dmg).coerceAtLeast(0))
                evs.add(0, BattleNarrativeEvent(evId++, state.field.turnNumber, "Stealth Rock hit ${finalUnit.name} (-$dmg HP)!", BattleEventTone.HAZARD))
            }
            if (!finalUnit.isFainted && hz.spikesLayers > 0 && !ignores) {
                val sp = MainlineMechanics.spikesDamage(finalUnit.maxHp, hz.spikesLayers, finalUnit.effectiveTypes, finalUnit.ability, false)
                if (sp > 0) {
                    finalUnit = finalUnit.copy(currentHp = (finalUnit.currentHp - sp).coerceAtLeast(0))
                    evs.add(0, BattleNarrativeEvent(evId++, state.field.turnNumber, "Spikes hit ${finalUnit.name} (-$sp HP)!", BattleEventTone.HAZARD))
                }
            }
        }
        val finalRoster = updatedSide.roster.toMutableList()
        if (finalUnit != null) finalRoster[newIndex] = finalUnit
        val finalSide = updatedSide.copy(roster = finalRoster)
        val remaining = state.forcedSwitchSlots.filterNot { it == slotId }

        return state.copy(
            sideA = if (slotId.side == BattleSideId.SIDE_A) finalSide else state.sideA,
            sideB = if (slotId.side == BattleSideId.SIDE_B) finalSide else state.sideB,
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

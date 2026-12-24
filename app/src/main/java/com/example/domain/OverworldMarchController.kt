package com.example.domain

import kotlin.random.Random

/**
 * Pure Kotlin (zero Android imports) Step-by-Step Overworld A* March Controller.
 *
 * Drives playable TTRPG overworld movement along WorldTravelPlanner A* paths:
 * - Clears Fog of War around the marching party tile
 * - Ticks world clock hours & camp rations
 * - Rolls tile-by-tile wild encounters & roadside events
 * - Flags Nuzlocke first-encounter opportunities per route
 */
enum class MarchStatus {
    IDLE,
    MARCHING,
    PAUSED,
    ENCOUNTER,
    ROADSIDE_EVENT,
    ARRIVED
}

data class MarchEncounterPrompt(
    val speciesName: String,
    val pokemonId: Int,
    val level: Int,
    val biome: TtrpgBiome,
    val routeLabel: String,
    val isFirstNuzlockeEncounter: Boolean
)

data class OverworldMarchState(
    val status: MarchStatus = MarchStatus.IDLE,
    val path: List<Pair<Int, Int>> = emptyList(),
    val stepIndex: Int = 0,
    val currentX: Int = 0,
    val currentY: Int = 0,
    val rations: Int = 8,
    val hoursElapsed: Int = 0,
    val stepsTaken: Int = 0,
    val tilesClearedThisMarch: Int = 0,
    val activeEncounter: MarchEncounterPrompt? = null,
    val activeEvent: RoadsideEvent? = null,
    val lastLog: String = ""
) {
    val progressFraction: Float
        get() = if (path.size <= 1) 1f else (stepIndex.toFloat() / (path.size - 1)).coerceIn(0f, 1f)
    val remainingSteps: Int
        get() = (path.size - 1 - stepIndex).coerceAtLeast(0)
}

object OverworldMarchController {

    fun startMarch(plan: TravelPlan, currentRations: Int = 8): OverworldMarchState {
        if (plan.path.isEmpty()) return OverworldMarchState(status = MarchStatus.IDLE)
        val coords = plan.path.map { it.x to it.y }
        val start = coords.first()
        return OverworldMarchState(
            status = if (coords.size > 1) MarchStatus.MARCHING else MarchStatus.ARRIVED,
            path = coords,
            stepIndex = 0,
            currentX = start.first,
            currentY = start.second,
            rations = currentRations.coerceAtLeast(0),
            hoursElapsed = 0,
            stepsTaken = 0,
            tilesClearedThisMarch = 0,
            lastLog = if (coords.size > 1) "Set out on ${coords.size - 1}-tile march." else "Already at destination."
        )
    }

    /**
     * Advances the party by exactly 1 tile along the planned A* path.
     * Returns updated state + list of newly cleared (x, y) fog tiles inside `revealRadius`.
     */
    fun advanceOneStep(
        state: OverworldMarchState,
        region: TtrpgRegion,
        weather: RegionWeather,
        allPokemon: List<PokemonSummary>,
        nuzlockeVisitedRoutes: Set<String>,
        revealRadius: Int = 2,
        encounterChancePct: Int = 18,
        roadEventChancePct: Int = 12,
        rngSeed: Long = System.nanoTime()
    ): Pair<OverworldMarchState, List<Pair<Int, Int>>> {
        if (state.status != MarchStatus.MARCHING) return state to emptyList()
        val nextIdx = state.stepIndex + 1
        if (nextIdx >= state.path.size) {
            return state.copy(status = MarchStatus.ARRIVED, lastLog = "Arrived at destination!") to emptyList()
        }

        val (nx, ny) = state.path[nextIdx]
        val biome = region.biomeAt(nx, ny)
        val road = region.roadAt(nx, ny)
        val rng = Random(rngSeed xor (nx * 73856093L) xor (ny * 19349663L) xor nextIdx.toLong())

        // Compute Fog of War tiles newly revealed around (nx, ny)
        val revealed = mutableListOf<Pair<Int, Int>>()
        for (dy in -revealRadius..revealRadius) {
            for (dx in -revealRadius..revealRadius) {
                if (dx * dx + dy * dy <= revealRadius * revealRadius + 1) {
                    val tx = nx + dx
                    val ty = ny + dy
                    if (region.inBounds(tx, ty) && !region.isExplored(tx, ty)) {
                        revealed.add(tx to ty)
                    }
                }
            }
        }

        val nextHours = state.hoursElapsed + biome.moveCost.coerceAtLeast(1)
        val rationSpend = if (nextHours / 12 > state.hoursElapsed / 12 && state.rations > 0) 1 else 0
        val nextRations = (state.rations - rationSpend).coerceAtLeast(0)
        val baseNext = state.copy(
            stepIndex = nextIdx,
            currentX = nx,
            currentY = ny,
            rations = nextRations,
            hoursElapsed = nextHours,
            stepsTaken = state.stepsTaken + 1,
            tilesClearedThisMarch = state.tilesClearedThisMarch + revealed.size
        )

        if (nextIdx >= state.path.size - 1) {
            return baseNext.copy(
                status = MarchStatus.ARRIVED,
                lastLog = "Reached destination (${biome.displayName})."
            ) to revealed
        }

        // Safer on paved roads; towns never roll random wild ambushes
        val isSafeTown = biome == TtrpgBiome.URBAN_METRO || biome == TtrpgBiome.HARBOR_PIER
        val effectiveEncChance = if (isSafeTown) 0 else if (road > 0) encounterChancePct / 3 else encounterChancePct
        val routeLabel = "${region.name} · ${biome.displayName}"
        val routeKey = "${region.id}:${biome.name}"

        if (allPokemon.isNotEmpty() && effectiveEncChance > 0 && rng.nextInt(100) < effectiveEncChance) {
            val pick = allPokemon[rng.nextInt(allPokemon.size)]
            val lv = (8 + (region.elevationAt(nx, ny) / 14)).coerceIn(5, 62)
            val isFirstNuz = routeKey !in nuzlockeVisitedRoutes
            val prompt = MarchEncounterPrompt(
                speciesName = pick.displayName,
                pokemonId = pick.id,
                level = lv,
                biome = biome,
                routeLabel = routeLabel,
                isFirstNuzlockeEncounter = isFirstNuz
            )
            return baseNext.copy(
                status = MarchStatus.ENCOUNTER,
                activeEncounter = prompt,
                lastLog = "Wild Lv.$lv ${pick.displayName} appeared!"
            ) to revealed
        }

        if (!isSafeTown && rng.nextInt(100) < roadEventChancePct) {
            val ev = WorldFrontsAndFactionsEngine.rollRoadsideEvent(biome, weather, rngSeed + nextIdx)
            return baseNext.copy(
                status = MarchStatus.ROADSIDE_EVENT,
                activeEvent = ev,
                rations = (baseNext.rations + ev.rationDelta).coerceAtLeast(0),
                lastLog = "${ev.title}: ${ev.outcomeLabel}"
            ) to revealed
        }

        return baseNext.copy(
            lastLog = "Step ${nextIdx}/${state.path.size - 1} · ${biome.displayName}" +
                if (revealed.isNotEmpty()) " (+${revealed.size} fog)" else ""
        ) to revealed
    }

    fun resumeAfterPrompt(state: OverworldMarchState): OverworldMarchState {
        val nextStatus = if (state.stepIndex >= state.path.size - 1) MarchStatus.ARRIVED else MarchStatus.MARCHING
        return state.copy(
            status = nextStatus,
            activeEncounter = null,
            activeEvent = null
        )
    }

    fun makeCamp(state: OverworldMarchState): OverworldMarchState {
        val spent = if (state.rations > 0) 1 else 0
        return state.copy(
            status = MarchStatus.PAUSED,
            rations = (state.rations - spent).coerceAtLeast(0),
            hoursElapsed = state.hoursElapsed + 6,
            lastLog = if (spent > 0) "Made camp (1 ration used, +6h rested)." else "Rested briefly (+6h, low rations)."
        )
    }
}

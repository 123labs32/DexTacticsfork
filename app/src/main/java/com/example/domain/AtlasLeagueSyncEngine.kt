package com.example.domain

/**
 * Pure Kotlin helper for:
 * 1) Deterministic two-way matching between Atlas gym/league pins and Tools League bracket nodes.
 * 2) Wild catch placement decision (active team first when < 6 members, otherwise Living Dex Box).
 */
data class AtlasLeagueMatch(
    val nodeId: String,
    val pinId: String,
    val worldId: String,
    val regionId: String,
    val matchReason: String
)

enum class CatchDestination { ACTIVE_TEAM, PC_BOX }

data class WildCatchOutcome(
    val ball: PokeBallType,
    val speciesId: Int,
    val speciesName: String,
    val level: Int,
    val isShiny: Boolean,
    val oddsPct: Double,
    val shakes: Int,
    val criticalCapture: Boolean,
    val caught: Boolean,
    val destination: CatchDestination? = null,
    val teamName: String? = null,
    val message: String
)

object AtlasLeagueSyncEngine {

    /**
     * Finds the matching Tools League node for an Atlas Gym/League pin without requiring schema changes.
     * Matches by:
     *  1) Exact specialty type + tier (preferring uncleared or matching order),
     *  2) Normalized title match,
     *  3) Same-tier ordinal fallback within the world's gym/league pin list.
     */
    fun findMatchingNodeForPin(
        pin: TtrpgPin,
        worldPins: List<TtrpgPin>,
        nodes: List<GymLeagueNodeModel>
    ): GymLeagueNodeModel? {
        if (nodes.isEmpty()) return null
        if (pin.category != TtrpgPinCategory.GYM && pin.category != TtrpgPinCategory.LEAGUE) return null

        val sortedNodes = nodes.sortedBy { it.orderIndex }
        val pinTitleNorm = normalize(pin.title)

        // 1. Exact/contains title match
        sortedNodes.firstOrNull { normalize(it.title) == pinTitleNorm || normalize(it.leaderName) == pinTitleNorm }
            ?.let { return it }

        // 2. Specialty type + tier match
        val pinTier = if (pin.category == TtrpgPinCategory.LEAGUE) LeagueTier.CHAMPION else LeagueTier.GYM
        if (pin.category == TtrpgPinCategory.LEAGUE) {
            sortedNodes.firstOrNull { it.tier == LeagueTier.CHAMPION }?.let { return it }
        }
        val spec = pin.specialtyType
        if (spec != null) {
            val sameType = sortedNodes.filter { it.tier == pinTier && it.specialtyType == spec }
            if (sameType.isNotEmpty()) return sameType.first()
        }

        // 3. Deterministic ordinal slot fallback across all gyms in this world
        val sameTierPins = worldPins
            .filter { it.category == pin.category }
            .sortedWith(compareBy({ it.recommendedLevel }, { it.id }))
        val pinIdx = sameTierPins.indexOfFirst { it.id == pin.id }
        val sameTierNodes = sortedNodes.filter { it.tier == pinTier }
        if (pinIdx >= 0 && pinIdx < sameTierNodes.size) {
            return sameTierNodes[pinIdx]
        }
        return null
    }

    /**
     * Finds the matching Atlas Gym/League pin for a Tools League node (reverse sync direction).
     */
    fun findMatchingPinForNode(
        node: GymLeagueNodeModel,
        worldPins: List<TtrpgPin>
    ): TtrpgPin? {
        val candidates = worldPins.filter {
            it.category == TtrpgPinCategory.GYM || it.category == TtrpgPinCategory.LEAGUE
        }
        if (candidates.isEmpty()) return null

        val nodeTitleNorm = normalize(node.title)
        val leaderNorm = normalize(node.leaderName)
        candidates.firstOrNull {
            val t = normalize(it.title)
            t == nodeTitleNorm || t == leaderNorm || t.contains(nodeTitleNorm)
        }?.let { return it }

        if (node.tier == LeagueTier.CHAMPION) {
            candidates.firstOrNull { it.category == TtrpgPinCategory.LEAGUE }?.let { return it }
        }
        if (node.tier == LeagueTier.GYM) {
            candidates.firstOrNull { it.category == TtrpgPinCategory.GYM && it.specialtyType == node.specialtyType }
                ?.let { return it }
            val gyms = candidates
                .filter { it.category == TtrpgPinCategory.GYM }
                .sortedWith(compareBy({ it.recommendedLevel }, { it.id }))
            if (node.orderIndex in gyms.indices) return gyms[node.orderIndex]
        }
        return null
    }

    /** Finds a matching CampaignBadgeSlot index for a cleared League node (0..7). */
    fun matchingBadgeIndex(node: GymLeagueNodeModel): Int? =
        if (node.tier == LeagueTier.GYM && node.orderIndex in 0..7) node.orderIndex else null

    /**
     * Builds a clean catch destination decision: active team (< 6 members) first,
     * otherwise Living Dex PC Box overflow so a caught Pokémon is never lost.
     */
    fun chooseCatchDestination(activeTeam: TeamWithMembers?): CatchDestination {
        return if (activeTeam != null && activeTeam.members.size < 6) {
            CatchDestination.ACTIVE_TEAM
        } else {
            CatchDestination.PC_BOX
        }
    }

    const val CLEARED_MARKER = "[CLEARED]"

    fun isPinCleared(note: String): Boolean =
        note.contains(CLEARED_MARKER, ignoreCase = true)

    fun withClearedMarker(note: String, cleared: Boolean): String {
        val stripped = note
            .replace(Regex("""\s*\[CLEARED]\s*""", RegexOption.IGNORE_CASE), " ")
            .trim()
        return if (cleared) {
            if (stripped.isEmpty()) CLEARED_MARKER else "$stripped $CLEARED_MARKER"
        } else {
            stripped
        }
    }

    private fun normalize(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
}

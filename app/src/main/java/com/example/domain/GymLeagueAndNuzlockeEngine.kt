package com.example.domain

/**
 * Pure Kotlin models and generators for Nuzlocke Run Tracking (synced to Atlas regions)
 * and the interactive 8-Gym → Elite Four → Champion League Bracket.
 */
enum class NuzlockeRunStatus(val label: String) {
    ACTIVE("ACTIVE"),
    COMPLETED("CLEARED"),
    FAILED("WIPED");

    companion object {
        fun fromRaw(raw: String): NuzlockeRunStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class NuzlockeEncounterStatus(val label: String, val code: String, val colorHex: Long) {
    CAUGHT("Caught", "OK", 0xFF10B981),
    BOXED("Boxed", "BX", 0xFF38BDF8),
    MISSED("Missed", "MS", 0xFFF59E0B),
    DEAD("Fainted", "KO", 0xFFEF4444);

    fun next(): NuzlockeEncounterStatus = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromRaw(raw: String): NuzlockeEncounterStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.code.equals(raw, ignoreCase = true) } ?: CAUGHT
    }
}

data class NuzlockeRunModel(
    val id: String,
    val name: String,
    val regionId: String = "",
    val regionName: String = "Kanto",
    val duplicateClause: Boolean = true,
    val setMode: Boolean = true,
    val hardcoreLevelCap: Boolean = true,
    val levelCap: Int = 14,
    val status: NuzlockeRunStatus = NuzlockeRunStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class NuzlockeEncounterModel(
    val id: Long = 0,
    val runId: String,
    val routeKey: String,
    val routeLabel: String,
    val pokemonId: Int = 0,
    val speciesName: String = "",
    val nickname: String = "",
    val status: NuzlockeEncounterStatus = NuzlockeEncounterStatus.CAUGHT,
    val caughtLevel: Int = 5,
    val notes: String = "",
    val causeOfDefeat: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

enum class LeagueTier(val label: String, val shortCode: String) {
    GYM("Gym", "GYM"),
    ELITE_FOUR("Elite Four", "E4"),
    CHAMPION("Champion", "CHM");

    companion object {
        fun fromRaw(raw: String): LeagueTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GYM
    }
}

data class GymLeagueNodeModel(
    val id: String,
    val regionKey: String,
    val orderIndex: Int,
    val tier: LeagueTier,
    val title: String,
    val leaderName: String,
    val specialtyType: PokeType,
    val levelCap: Int,
    val slots: List<GmEncounterSlot>,
    val wins: Int = 0,
    val losses: Int = 0,
    val cleared: Boolean = false,
    val clearedAt: Long = 0L
)

object GymLeagueEngine {

    /**
     * Generates a balanced 13-stage regional league bracket (8 Gyms → 4 Elite Four → Champion).
     */
    fun generateDefaultBracket(regionKey: String = "default"): List<GymLeagueNodeModel> {
        val specs = listOf(
            Triple("Boulder Gym", "Brock", PokeType.ROCK) to (14 to listOf(GmEncounterSlot(74, "Geodude", 12, "Lead"), GmEncounterSlot(95, "Onix", 14, "Ace"))),
            Triple("Cascade Gym", "Misty", PokeType.WATER) to (21 to listOf(GmEncounterSlot(120, "Staryu", 18, "Lead"), GmEncounterSlot(121, "Starmie", 21, "Ace"))),
            Triple("Thunder Gym", "Lt. Surge", PokeType.ELECTRIC) to (24 to listOf(GmEncounterSlot(100, "Voltorb", 21, "Lead"), GmEncounterSlot(26, "Raichu", 24, "Ace"))),
            Triple("Rainbow Gym", "Erika", PokeType.GRASS) to (29 to listOf(GmEncounterSlot(71, "Victreebel", 29, "Lead"), GmEncounterSlot(45, "Vileplume", 29, "Ace"))),
            Triple("Soul Gym", "Koga", PokeType.POISON) to (43 to listOf(GmEncounterSlot(110, "Weezing", 39, "Lead"), GmEncounterSlot(94, "Gengar", 43, "Ace"))),
            Triple("Marsh Gym", "Sabrina", PokeType.PSYCHIC) to (43 to listOf(GmEncounterSlot(64, "Kadabra", 38, "Lead"), GmEncounterSlot(65, "Alakazam", 43, "Ace"))),
            Triple("Volcano Gym", "Blaine", PokeType.FIRE) to (47 to listOf(GmEncounterSlot(59, "Arcanine", 47, "Lead"), GmEncounterSlot(78, "Rapidash", 42, "Ace"))),
            Triple("Earth Gym", "Giovanni", PokeType.GROUND) to (50 to listOf(GmEncounterSlot(112, "Rhydon", 48, "Lead"), GmEncounterSlot(34, "Nidoking", 50, "Ace"))),
            Triple("Elite Four I", "Lorelei", PokeType.ICE) to (56 to listOf(GmEncounterSlot(131, "Lapras", 56, "Ace"), GmEncounterSlot(91, "Cloyster", 54, "Lead"))),
            Triple("Elite Four II", "Bruno", PokeType.FIGHTING) to (58 to listOf(GmEncounterSlot(68, "Machamp", 58, "Ace"), GmEncounterSlot(107, "Hitmonchan", 55, "Lead"))),
            Triple("Elite Four III", "Agatha", PokeType.GHOST) to (60 to listOf(GmEncounterSlot(94, "Gengar", 60, "Ace"), GmEncounterSlot(42, "Golbat", 56, "Lead"))),
            Triple("Elite Four IV", "Lance", PokeType.DRAGON) to (62 to listOf(GmEncounterSlot(149, "Dragonite", 62, "Ace"), GmEncounterSlot(130, "Gyarados", 58, "Lead"))),
            Triple("Champion", "Champion", PokeType.NORMAL) to (65 to listOf(GmEncounterSlot(6, "Charizard", 63, "Lead"), GmEncounterSlot(143, "Snorlax", 65, "Ace"), GmEncounterSlot(9, "Blastoise", 63, "Support")))
        )
        return specs.mapIndexed { idx, (meta, pair) ->
            val tier = when {
                idx < 8 -> LeagueTier.GYM
                idx < 12 -> LeagueTier.ELITE_FOUR
                else -> LeagueTier.CHAMPION
            }
            GymLeagueNodeModel(
                id = "${regionKey}_league_${idx + 1}",
                regionKey = regionKey,
                orderIndex = idx,
                tier = tier,
                title = meta.first,
                leaderName = meta.second,
                specialtyType = meta.third,
                levelCap = pair.first,
                slots = pair.second
            )
        }
    }

    /** Returns the active next level cap based on the first uncleared node in the bracket. */
    fun nextLevelCap(nodes: List<GymLeagueNodeModel>): Int =
        nodes.sortedBy { it.orderIndex }
            .firstOrNull { !it.cleared }
            ?.levelCap
            ?: nodes.maxOfOrNull { it.levelCap }
            ?: 100

    /** True if the node is unlocked (all prior nodes cleared, or first gym). */
    fun isNodeUnlocked(nodes: List<GymLeagueNodeModel>, target: GymLeagueNodeModel): Boolean {
        if (target.orderIndex == 0) return true
        return nodes.filter { it.orderIndex < target.orderIndex }.all { it.cleared }
    }
}

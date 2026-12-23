package com.example.domain

/**
 * Pure Kotlin models for the TTRPG Campaign Suite:
 * - Campaign PC Box storage (no Nuzlocke death/lockout rules)
 * - Trainer Profile, Badge Case, & Bag Inventory
 * - Expedition / Hex-Crawl Campaign Log with Markdown export
 */
data class PcBoxEntry(
    val id: Long = 0,
    val pokemonId: Int,
    val speciesName: String,
    val nickname: String = "",
    val level: Int = 15,
    val isShiny: Boolean = false,
    val ballName: String = PokeBallType.POKE.displayName,
    val caughtLocation: String = "",
    val boxName: String = "Box 1",
    val loyalty: Int = 70,
    val notes: String = "",
    val caughtAt: Long = System.currentTimeMillis()
) {
    val displayTitle: String get() = nickname.ifBlank { speciesName }
}

data class CampaignBagItem(
    val id: String,
    val name: String,
    val category: String,
    val quantity: Int
)

enum class LivingDexStatus(val shortLabel: String, val displayLabel: String) {
    UNSEEN("—", "Unseen"),
    SEEN("SEEN", "Seen"),
    CAUGHT("CAUGHT", "Caught"),
    SHINY_CAUGHT("SHINY", "Shiny");

    fun next(): LivingDexStatus = when (this) {
        UNSEEN -> SEEN
        SEEN -> CAUGHT
        CAUGHT -> SHINY_CAUGHT
        SHINY_CAUGHT -> UNSEEN
    }

    val isCaughtOrShiny: Boolean get() = this == CAUGHT || this == SHINY_CAUGHT
    val isSeenOrHigher: Boolean get() = this != UNSEEN

    companion object {
        fun fromRaw(raw: String?): LivingDexStatus =
            entries.firstOrNull { it.name == raw } ?: UNSEEN
    }
}

data class GenProgress(
    val generation: Int,
    val total: Int,
    val seen: Int,
    val caught: Int,
    val shiny: Int
) {
    val pct: Float get() = if (total <= 0) 0f else (caught.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class LivingDexSummary(
    val total: Int = 0,
    val seen: Int = 0,
    val caught: Int = 0,
    val shiny: Int = 0,
    val byGen: List<GenProgress> = emptyList(),
    val statusById: Map<Int, LivingDexStatus> = emptyMap(),
    val inBoxIds: Set<Int> = emptySet()
) {
    val completionPct: Float get() = if (total <= 0) 0f else (caught.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

enum class BadgePolishTier(val level: Int, val label: String) {
    DULL(0, "Dull"),
    CLEAN(1, "Clean"),
    GLEAMING(2, "Gleam"),
    MIRROR(3, "Mirror");

    companion object {
        fun fromLevel(lv: Int): BadgePolishTier =
            entries.firstOrNull { it.level == lv.coerceIn(0, 3) } ?: DULL
    }
}

data class CampaignBadgeSlot(
    val id: String,
    val title: String,
    val type: PokeType,
    val leaderName: String = "",
    val regionName: String = "",
    val earned: Boolean = false,
    val earnedAt: Long = 0L,
    val polishLevel: Int = 0
) {
    val polishTier: BadgePolishTier get() = BadgePolishTier.fromLevel(polishLevel)
}

data class TrainerProfile(
    val name: String = "Ace Trainer",
    val pokeDollars: Int = 5000,
    val earnedBadgeIds: Set<String> = emptySet(),
    val bagItems: Map<String, Int> = defaultBagCounts(),
    val trainerIdCode: Int = 40712,
    val title: String = "Ace Trainer",
    val motto: String = "",
    val battleWins: Int = 0,
    val battleLosses: Int = 0,
    val totalKos: Int = 0,
    val migrationsSeen: Int = 0,
    val startedAt: Long = 0L,
    val badgeChimeEnabled: Boolean = true,
    val cardBackDefault: Boolean = false,
    val badgePolishLevels: Map<String, Int> = emptyMap()
) {
    companion object {
        fun formatTrainerId(code: Int): String = (code and 0xFFFF).coerceIn(0, 99999).toString().padStart(5, '0')

        fun encodePolishMap(map: Map<String, Int>): String =
            map.entries.filter { it.value > 0 }.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value.coerceIn(0, 3)}" }

        fun decodePolishMap(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            return raw.split(";").mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx) to (part.substring(idx + 1).toIntOrNull()?.coerceIn(0, 3) ?: 0)
            }.toMap()
        }

        fun defaultBagCounts(): Map<String, Int> = mapOf(
            "poke_ball" to 10,
            "great_ball" to 5,
            "ultra_ball" to 2,
            "dusk_ball" to 2,
            "potion" to 5,
            "super_potion" to 2,
            "revive" to 1,
            "antidote" to 3
        )

        val catalog: List<Pair<String, Pair<String, String>>> = listOf(
            "poke_ball" to ("Poke Ball" to "Balls"),
            "great_ball" to ("Great Ball" to "Balls"),
            "ultra_ball" to ("Ultra Ball" to "Balls"),
            "quick_ball" to ("Quick Ball" to "Balls"),
            "dusk_ball" to ("Dusk Ball" to "Balls"),
            "timer_ball" to ("Timer Ball" to "Balls"),
            "net_ball" to ("Net Ball" to "Balls"),
            "master_ball" to ("Master Ball" to "Balls"),
            "potion" to ("Potion" to "Healing"),
            "super_potion" to ("Super Potion" to "Healing"),
            "hyper_potion" to ("Hyper Potion" to "Healing"),
            "revive" to ("Revive" to "Healing"),
            "antidote" to ("Antidote" to "Status"),
            "full_heal" to ("Full Heal" to "Status"),
            "escape_rope" to ("Escape Rope" to "Field"),
            "repel" to ("Repel" to "Field")
        )

        val defaultBadges: List<Pair<String, Pair<String, PokeType>>> = listOf(
            "badge_1" to ("Meadow Badge" to PokeType.GRASS),
            "badge_2" to ("Cinder Badge" to PokeType.FIRE),
            "badge_3" to ("Tide Badge" to PokeType.WATER),
            "badge_4" to ("Volt Badge" to PokeType.ELECTRIC),
            "badge_5" to ("Quake Badge" to PokeType.GROUND),
            "badge_6" to ("Frost Badge" to PokeType.ICE),
            "badge_7" to ("Dusk Badge" to PokeType.GHOST),
            "badge_8" to ("Crown Badge" to PokeType.DRAGON)
        )
    }
}

enum class ExpeditionLogCategory(val label: String) {
    DISCOVERY("Discovery"),
    CAPTURE("Capture"),
    BATTLE("Battle"),
    QUEST("Quest"),
    NOTE("Note")
}

data class ExpeditionLogEntry(
    val id: Long = 0,
    val worldId: String = "",
    val regionName: String = "",
    val dayNumber: Int = 1,
    val seasonName: String = "Spring",
    val category: ExpeditionLogCategory = ExpeditionLogCategory.NOTE,
    val title: String,
    val body: String = "",
    val tileX: Int = -1,
    val tileY: Int = -1,
    val createdAt: Long = System.currentTimeMillis()
)

object ExpeditionLogCodec {
    fun toMarkdown(
        trainerName: String,
        entries: List<ExpeditionLogEntry>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("# Expedition Log — $trainerName")
        sb.appendLine()
        if (entries.isEmpty()) {
            sb.appendLine("_No entries recorded yet._")
            return sb.toString()
        }
        entries.sortedBy { it.dayNumber }.forEach { e ->
            val loc = buildString {
                if (e.regionName.isNotBlank()) append(e.regionName)
                if (e.tileX >= 0 && e.tileY >= 0) {
                    if (isNotEmpty()) append(" ")
                    append("(${e.tileX}, ${e.tileY})")
                }
            }
            sb.append("- **Day ${e.dayNumber} · ${e.seasonName} [${e.category.label}]** ${e.title}")
            if (loc.isNotBlank()) sb.append(" — *$loc*")
            sb.appendLine()
            if (e.body.isNotBlank()) {
                sb.appendLine("  > ${e.body.replace("\n", " ")}")
            }
        }
        return sb.toString().trimEnd()
    }

    fun encodeBagMap(bag: Map<String, Int>): String =
        bag.entries.filter { it.value > 0 }.joinToString(";") { "${it.key}=${it.value}" }

    fun decodeBagMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return TrainerProfile.defaultBagCounts()
        return raw.split(";").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null
            else {
                val k = part.substring(0, idx)
                val v = part.substring(idx + 1).toIntOrNull()?.coerceAtLeast(0) ?: 0
                if (v > 0) k to v else null
            }
        }.toMap()
    }
}

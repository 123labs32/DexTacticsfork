package com.example.domain

import kotlin.random.Random

/**
 * Pure Kotlin Regional Quests, NPCs & Bounty Board Engine.
 *
 * Deterministically produces regional commissions linked to towns, gyms, shrines,
 * Sky Routes, and Underground Tunnels. Quest progress persists cleanly via a compact
 * tag inside world.gmNotes (zero Room migration risk).
 */
enum class QuestArchetype(val label: String, val code: String, val colorArgb: Long) {
    BOUNTY("Bounty Hunt", "BNT", 0xFFDC2626),
    DELIVERY("Guild Delivery", "DLV", 0xFF0284C7),
    SURVEY("Layer Survey", "SRV", 0xFF7C3AED),
    AID("Town Aid", "AID", 0xFF16A34A)
}

enum class QuestStatus(val label: String) {
    AVAILABLE("Available"),
    ACTIVE("Active"),
    COMPLETED("Completed")
}

data class RegionalQuest(
    val id: String,
    val regionId: String,
    val archetype: QuestArchetype,
    val title: String,
    val npcName: String,
    val npcRole: String,
    val summary: String,
    val rewardText: String,
    val targetLayer: AtlasMapLayer,
    val targetX: Int,
    val targetY: Int,
    val targetPokemonId: Int? = null,
    val targetPokemonName: String? = null,
    val recommendedLevel: Int = 15,
    val status: QuestStatus = QuestStatus.AVAILABLE
)

object RegionalQuestEngine {
    private const val TAG_START = "[[QUESTS:"
    private const val TAG_END = "]]"

    private val npcFirstNames: Map<RegionNamingCulture, List<String>> = mapOf(
        RegionNamingCulture.PIGMENT_HUE to listOf("Ren", "Sora", "Aoi", "Hana", "Kenji", "Mio", "Taro", "Kazu"),
        RegionNamingCulture.BOTANY_WOOD to listOf("Maren", "Cale", "Tessa", "Brine", "Nora", "Finn", "Corin", "Lina"),
        RegionNamingCulture.WEATHER_SKY to listOf("Grant", "Claire", "Devin", "Maya", "Vance", "Tessa", "Cole", "Nadia"),
        RegionNamingCulture.AROMATIC_FLORA to listOf("Rowan", "Freya", "Callum", "Gemma", "Owen", "Iris", "Arthur", "Hazel"),
        RegionNamingCulture.PASTORAL_IBERIAN to listOf("Mateo", "Lucia", "Ines", "Diego", "Sofia", "Marco", "Clara", "Rafa"),
        RegionNamingCulture.NATURE_COMPOUND to listOf("Alder", "Bryn", "Cedar", "Dawn", "Ember", "Gale", "Lark", "Sylvi")
    )

    private val bountyTitles = listOf(
        "Alpha Stalker on the Ridge",
        "Runaway Ace Bounty",
        "Subterranean Tunnel Menace",
        "Storm-Touched Rogue"
    )
    private val deliveryTitles = listOf(
        "Urgent Medicine Parcel",
        "League Seal Dispatch",
        "Sky Dock Beacon Parts",
        "Harbor Spice Crate"
    )
    private val surveyTitles = listOf(
        "Map the Glowing Grotto",
        "High-Altitude Wind Survey",
        "Ancient Shrine Rubbing",
        "Deep Fossil Vein Check"
    )
    private val aidTitles = listOf(
        "Clear Blocked Route",
        "Escort Ranger Caravan",
        "Calm Restless Flock",
        "Restore Lantern Relay"
    )
    private val rewards = listOf(
        "2,400₽ · 2× Ultra Ball",
        "3,500₽ · Rare Candy",
        "1,800₽ · 3× Hyper Potion",
        "4,200₽ · PP Up + Guild Stamp",
        "2,900₽ · TM Shard + 2× Revive"
    )

    fun generateQuests(
        world: TtrpgWorld,
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        allPokemon: List<PokemonSummary>,
        statusMap: Map<String, QuestStatus> = emptyMap(),
        refreshNonce: Int = 0
    ): List<RegionalQuest> {
        val rng = Random(region.seed xor (refreshNonce.toLong() * 0x517C3L) xor 0xB0747L)
        val names = npcFirstNames[region.namingCulture] ?: npcFirstNames.getValue(RegionNamingCulture.NATURE_COMPOUND)
        val pool = allPokemon.filter { PokemonEcologyEngine.generationOf(it.id) in world.allowedGenerations }.ifEmpty { allPokemon }
        val skyPortals = MultiLayerMapEngine.buildSurfacePortals(region, pins).filter { it.toLayer == AtlasMapLayer.SKY }
        val undPortals = MultiLayerMapEngine.buildSurfacePortals(region, pins).filter { it.toLayer == AtlasMapLayer.UNDERGROUND }
        val towns = pins.filter { it.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT) }
        val dungeons = pins.filter { it.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.SHRINE, TtrpgPinCategory.DANGER) }

        val quests = mutableListOf<RegionalQuest>()
        val count = 6
        for (i in 0 until count) {
            val archetype = QuestArchetype.entries[i % QuestArchetype.entries.size]
            val npc = names[rng.nextInt(names.size)]
            val baseId = "q_${region.id}_${refreshNonce}_$i"
            val lv = (region.minLevel + rng.nextInt((region.maxLevel - region.minLevel).coerceAtLeast(1)) / 2 + i * 2)
                .coerceIn(region.minLevel, region.maxLevel)

            val (layer, tx, ty, placeLabel) = when {
                i == 2 && skyPortals.isNotEmpty() -> {
                    val sp = skyPortals[rng.nextInt(skyPortals.size)]
                    Quad(AtlasMapLayer.SKY, sp.tileX, sp.tileY, sp.label)
                }
                i == 3 && undPortals.isNotEmpty() -> {
                    val up = undPortals[rng.nextInt(undPortals.size)]
                    Quad(AtlasMapLayer.UNDERGROUND, up.tileX, up.tileY, up.label)
                }
                archetype == QuestArchetype.DELIVERY && towns.isNotEmpty() -> {
                    val t = towns[rng.nextInt(towns.size)]
                    Quad(AtlasMapLayer.SURFACE, t.tileX, t.tileY, t.title)
                }
                archetype == QuestArchetype.SURVEY && dungeons.isNotEmpty() -> {
                    val d = dungeons[rng.nextInt(dungeons.size)]
                    Quad(AtlasMapLayer.SURFACE, d.tileX, d.tileY, d.title)
                }
                else -> {
                    val px = (3 + rng.nextInt((region.width - 6).coerceAtLeast(1)))
                    val py = (3 + rng.nextInt((region.height - 6).coerceAtLeast(1)))
                    Quad(AtlasMapLayer.SURFACE, px, py, "${region.biomeAt(px, py).displayName} ($px, $py)")
                }
            }

            val targetMon = if (archetype == QuestArchetype.BOUNTY || archetype == QuestArchetype.AID) {
                pool.takeIf { it.isNotEmpty() }?.let { it[rng.nextInt(it.size)] }
            } else null

            val title = when (archetype) {
                QuestArchetype.BOUNTY -> targetMon?.let { "Track ${it.displayName}" } ?: bountyTitles[rng.nextInt(bountyTitles.size)]
                QuestArchetype.DELIVERY -> deliveryTitles[rng.nextInt(deliveryTitles.size)]
                QuestArchetype.SURVEY -> surveyTitles[rng.nextInt(surveyTitles.size)]
                QuestArchetype.AID -> aidTitles[rng.nextInt(aidTitles.size)]
            }
            val role = when (archetype) {
                QuestArchetype.BOUNTY -> "Guild Marshal"
                QuestArchetype.DELIVERY -> "Courier Clerk"
                QuestArchetype.SURVEY -> "Field Professor"
                QuestArchetype.AID -> "Town Warden"
            }
            val summary = when (archetype) {
                QuestArchetype.BOUNTY -> "Reports place a fierce ${targetMon?.displayName ?: "wild target"} (Lv.$lv) near $placeLabel on the ${layer.label} layer."
                QuestArchetype.DELIVERY -> "Deliver a sealed parcel safely to $placeLabel before dusk."
                QuestArchetype.SURVEY -> "Inspect $placeLabel on the ${layer.label} layer and log field readings for the League archive."
                QuestArchetype.AID -> "Local trainers near $placeLabel need help calming a restless ${targetMon?.displayName ?: "pack"}."
            }

            quests += RegionalQuest(
                id = baseId,
                regionId = region.id,
                archetype = archetype,
                title = title,
                npcName = npc,
                npcRole = role,
                summary = summary,
                rewardText = rewards[rng.nextInt(rewards.size)],
                targetLayer = layer,
                targetX = tx,
                targetY = ty,
                targetPokemonId = targetMon?.id,
                targetPokemonName = targetMon?.displayName,
                recommendedLevel = lv,
                status = statusMap[baseId] ?: QuestStatus.AVAILABLE
            )
        }
        return quests
    }

    /** Encodes quest status map into a compact tag appended to world.gmNotes. */
    fun encodeIntoWorldNotes(existingNotes: String, statuses: Map<String, QuestStatus>): String {
        val clean = stripQuestTag(existingNotes).trimEnd()
        val nonDefault = statuses.filterValues { it != QuestStatus.AVAILABLE }
        if (nonDefault.isEmpty()) return clean
        val payload = nonDefault.entries.joinToString(",") { (id, st) ->
            val code = when (st) {
                QuestStatus.ACTIVE -> "A"
                QuestStatus.COMPLETED -> "C"
                QuestStatus.AVAILABLE -> ""
            }
            "$id:$code"
        }
        return if (clean.isEmpty()) "$TAG_START$payload$TAG_END" else "$clean\n$TAG_START$payload$TAG_END"
    }

    fun decodeFromWorldNotes(notes: String): Map<String, QuestStatus> {
        val start = notes.indexOf(TAG_START)
        if (start < 0) return emptyMap()
        val end = notes.indexOf(TAG_END, start + TAG_START.length)
        if (end < 0) return emptyMap()
        val body = notes.substring(start + TAG_START.length, end).trim()
        if (body.isEmpty()) return emptyMap()
        return buildMap {
            body.split(',').forEach { entry ->
                val sep = entry.lastIndexOf(':')
                if (sep > 0) {
                    val id = entry.substring(0, sep)
                    val st = when (entry.substring(sep + 1)) {
                        "A" -> QuestStatus.ACTIVE
                        "C" -> QuestStatus.COMPLETED
                        else -> QuestStatus.AVAILABLE
                    }
                    if (st != QuestStatus.AVAILABLE) put(id, st)
                }
            }
        }
    }

    fun stripQuestTag(notes: String): String {
        val start = notes.indexOf(TAG_START)
        if (start < 0) return notes
        val end = notes.indexOf(TAG_END, start + TAG_START.length)
        if (end < 0) return notes
        return (notes.substring(0, start) + notes.substring(end + TAG_END.length)).trim()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

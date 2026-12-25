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
    BOUNTY("Catch Task", "CTH", 0xFFDC2626),
    DELIVERY("Parcel Run", "DLV", 0xFF0284C7),
    SURVEY("Map Check", "MAP", 0xFF7C3AED),
    AID("Town Help", "HLP", 0xFF16A34A)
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
        RegionNamingCulture.BOTANY_WOOD to listOf("Maren", "Sam", "Tessa", "Ben", "Nora", "Finn", "Kate", "Lina"),
        RegionNamingCulture.WEATHER_SKY to listOf("Grant", "Claire", "Devin", "Maya", "Leo", "Tessa", "Cole", "Nadia"),
        RegionNamingCulture.AROMATIC_FLORA to listOf("Dan", "Amy", "Callum", "Gemma", "Owen", "Iris", "Arthur", "Hazel"),
        RegionNamingCulture.PASTORAL_IBERIAN to listOf("Mateo", "Lucia", "Ines", "Diego", "Sofia", "Marco", "Clara", "Rafa"),
        RegionNamingCulture.NATURE_COMPOUND to listOf("Ken", "Mina", "Haru", "Riku", "Yuki", "Sato", "Nami", "Koji")
    )

    private val bountyTitles = listOf(
        "Strong Wild Sighting",
        "Loose Team Member",
        "Noisy Cave Pokemon",
        "Storm Route Trouble"
    )
    private val deliveryTitles = listOf(
        "Medicine Box Run",
        "Town Hall Letter",
        "Dock Radio Parts",
        "Market Spice Crate"
    )
    private val surveyTitles = listOf(
        "Check Cave Exit",
        "Wind Gauge Read",
        "Copy Old Stone Sign",
        "Check Fossil Wall"
    )
    private val aidTitles = listOf(
        "Clear Fallen Logs",
        "Guide Supply Cart",
        "Calm Local Flock",
        "Fix Path Lantern"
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
                QuestArchetype.BOUNTY -> "Route Ranger"
                QuestArchetype.DELIVERY -> "Post Clerk"
                QuestArchetype.SURVEY -> "Trail Scout"
                QuestArchetype.AID -> "Town Helper"
            }
            val tileBiome = region.biomeAt(tx, ty)
            val tileElev = region.elevationAt(tx, ty)
            val terrainNote = when {
                region.riverAt(tx, ty) > 0 -> "by the river bend"
                region.roadAt(tx, ty) >= 2 -> "near the crossing bridge"
                tileElev >= 72 -> "up along the rocky ridge"
                tileBiome == TtrpgBiome.FRESHWATER_LAKE -> "along the lakeshore"
                tileBiome == TtrpgBiome.HARBOR_PIER || tileBiome == TtrpgBiome.BEACH_COAST -> "down by the docks"
                tileBiome == TtrpgBiome.MOUNTAIN_PEAK || tileBiome == TtrpgBiome.SNOW_ALPINE -> "on the high pass"
                tileBiome == TtrpgBiome.TEMPERATE_FOREST || tileBiome == TtrpgBiome.JUNGLE -> "under the tree cover"
                else -> "along the open trail"
            }
            val summary = when (archetype) {
                QuestArchetype.BOUNTY -> "Locals spotted a tough ${targetMon?.displayName ?: "wild Pokémon"} (Lv.$lv) $terrainNote near $placeLabel (${layer.label})."
                QuestArchetype.DELIVERY -> "Carry a sealed parcel to $placeLabel $terrainNote before nightfall."
                QuestArchetype.SURVEY -> "Check $placeLabel $terrainNote (${layer.label}) and mark any changes on the regional map."
                QuestArchetype.AID -> "Trainers at $placeLabel need a hand calming a restless ${targetMon?.displayName ?: "group"} $terrainNote."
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

        // Pantheon Trio-Master & Mythical Seal Quests
        val pantheonSummaries = LegendaryPantheonEngine.buildPantheonSummaries(world)
        for (sum in pantheonSummaries) {
            val master = sum.placedMaster ?: continue
            if (master.regionId != region.id) continue
            val qId = "q_seal_${region.id}_${sum.def.id}"
            val sibNames = sum.def.members.joinToString(", ") { it.name }
            val status = when {
                sum.isMasterUnlocked -> QuestStatus.COMPLETED
                else -> statusMap[qId] ?: QuestStatus.AVAILABLE
            }
            quests.add(
                0,
                RegionalQuest(
                    id = qId,
                    regionId = region.id,
                    archetype = QuestArchetype.SURVEY,
                    title = if (sum.isMasterUnlocked) "Awakened: ${master.displayName}" else "Seal: ${master.displayName}",
                    npcName = "Lorekeeper",
                    npcRole = "Pantheon Seal",
                    summary = "Survey the ${sum.def.displayName} ($sibNames — ${sum.discoveredCount}/${sum.totalSubordinates} found) to unseal ${master.displayName}'s shrine.",
                    rewardText = "Unlocks ${master.displayName} Shrine",
                    targetLayer = AtlasMapLayer.SURFACE,
                    targetX = master.tileX,
                    targetY = master.tileY,
                    targetPokemonId = master.speciesId,
                    targetPokemonName = master.displayName,
                    recommendedLevel = (region.maxLevel + 12).coerceIn(60, 92),
                    status = status
                )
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

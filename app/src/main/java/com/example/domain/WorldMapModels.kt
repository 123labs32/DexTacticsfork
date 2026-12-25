package com.example.domain

/**
 * Pure Kotlin models and compact RLE/Base64 binary codec for the open-world
 * Pokémon TTRPG World Atlas Generator.
 */
enum class TtrpgBiome(
    val id: Byte,
    val displayName: String,
    val shortLabel: String,
    val habitat: HabitatGroup,
    val dayColorArgb: Long,
    val darkColorArgb: Long,
    val moveCost: Int,
    val isWater: Boolean = false,
    val description: String
) {
    DEEP_OCEAN(0, "Deep Ocean", "Ocean", HabitatGroup.SEA, 0xFF1D4E89, 0xFF0F294A, 4, true, "Abyssal open sea patrolled by massive aquatic and Dragon species."),
    COASTAL_SEA(1, "Coastal Sea", "Sea", HabitatGroup.SEA, 0xFF2E86AB, 0xFF1B4F72, 2, true, "Sunlit shallows, reefs, and ferry lanes teeming with sea life."),
    BEACH_COAST(2, "Sandy Coast", "Coast", HabitatGroup.WATERS_EDGE, 0xFFEDD69D, 0xFF7D6B44, 1, false, "Warm tidal flats, coves, and shell-strewn beaches."),
    GRASSLAND(3, "Grassland", "Plains", HabitatGroup.GRASSLAND, 0xFF8BC34A, 0xFF3E6330, 1, false, "Rolling open plains ideal for early routes and fast travel."),
    MEADOW_FLOWER(4, "Flower Meadow", "Meadow", HabitatGroup.GRASSLAND, 0xFFA7D66F, 0xFF4B7040, 1, false, "Fragrant wildflower fields attracting Fairy, Grass, and Bug types."),
    TEMPERATE_FOREST(5, "Temperate Forest", "Forest", HabitatGroup.FOREST, 0xFF3F7D43, 0xFF1F4728, 2, false, "Shaded timberlands and mossy clearings with rich biodiversity."),
    JUNGLE(6, "Tropical Jungle", "Jungle", HabitatGroup.FOREST, 0xFF1E6B52, 0xFF103F33, 3, false, "Humid layered canopy hiding Poison, Bug, Grass, and rare species."),
    SWAMP_MARSH(7, "Swamp & Marsh", "Marsh", HabitatGroup.WATERS_EDGE, 0xFF5D7A5B, 0xFF2E4230, 3, false, "Misty bogland of Poison, Water, Ground, and eerie Ghost Pokémon."),
    DESERT_DUNES(8, "Desert Dunes", "Desert", HabitatGroup.ROUGH_TERRAIN, 0xFFE3B76B, 0xFF826230, 2, false, "Sun-scorched sand seas carved by Ground, Rock, and Fire species."),
    BADLANDS_CANYON(9, "Red Badlands", "Canyon", HabitatGroup.ROUGH_TERRAIN, 0xFFC97B53, 0xFF6E3F28, 2, false, "Rust-hued mesas and windswept gorges rich in fossils and Rock types."),
    HIGHLAND_HILLS(10, "Highland Hills", "Hills", HabitatGroup.MOUNTAIN, 0xFF9EA87F, 0xFF4D543D, 2, false, "Breezy terraced hills linking lowlands to jagged peaks."),
    MOUNTAIN_PEAK(11, "Mountain Peak", "Peak", HabitatGroup.MOUNTAIN, 0xFF8C8F94, 0xFF454952, 4, false, "Steep granite ridges inhabited by Flying, Steel, Rock, and Fighting Pokémon."),
    VOLCANIC_CALDERA(12, "Volcanic Caldera", "Volcano", HabitatGroup.ROUGH_TERRAIN, 0xFFA3423C, 0xFF6B2420, 4, false, "Dark rock vents and lava fields rich with Fire Pokemon."),
    TUNDRA(13, "Frozen Tundra", "Tundra", HabitatGroup.MOUNTAIN, 0xFFC9DCE3, 0xFF4A626D, 2, false, "Permafrost plains and icy winds favoring Ice and Steel species."),
    SNOW_ALPINE(14, "Alpine Glacier", "Glacier", HabitatGroup.MOUNTAIN, 0xFFEFF6FA, 0xFF7B93A3, 4, false, "Crystalline high-altitude snowfields guarding elusive Ice types."),
    ANCIENT_RUINS(15, "Ancient Ruins", "Ruins", HabitatGroup.CAVE, 0xFFB8A98E, 0xFF5D5444, 2, false, "Weathered monoliths resonating with Psychic, Ghost, and Dragon lore."),
    URBAN_METRO(16, "Urban District", "City", HabitatGroup.URBAN, 0xFFD3D8E0, 0xFF525E70, 1, false, "Paved avenues, labs, and power grids hosting Electric, Steel, and Normal mons."),
    FRESHWATER_LAKE(17, "Inland Lake", "Lake", HabitatGroup.WATERS_EDGE, 0xFF3DA7D6, 0xFF1D6287, 2, true, "Calm freshwater basin ideal for fishing, surfing, and quiet lakeside towns."),
    VICTORY_PASS(18, "Victory Road", "Pass", HabitatGroup.CAVE, 0xFF837C75, 0xFF4B4640, 3, false, "Chiseled stone switchbacks and tunnels leading directly to the Pokémon League."),
    HARBOR_PIER(19, "Harbor Pier", "Pier", HabitatGroup.WATERS_EDGE, 0xFFA4754D, 0xFF6B4A2E, 1, false, "Timber docks stretching out across sheltered harbor waters.");

    companion object {
        private val byId = entries.associateBy { it.id }
        fun fromId(id: Byte): TtrpgBiome = byId[id] ?: GRASSLAND
    }
}

enum class HabitatGroup(val displayName: String) {
    GRASSLAND("Grassland"),
    FOREST("Forest"),
    WATERS_EDGE("Water's-Edge"),
    SEA("Sea"),
    CAVE("Cave / Ruins"),
    MOUNTAIN("Mountain"),
    ROUGH_TERRAIN("Rough-Terrain"),
    URBAN("Urban"),
    RARE("Rare / Shrine")
}

enum class RegionSizePreset(val label: String, val width: Int, val height: Int) {
    COMPACT("Compact 44×30", 44, 30),
    STANDARD("Standard 64×46", 64, 46),
    LARGE("Large 88×62", 88, 62),
    HUGE("Huge 112×78", 112, 78),
    EPIC("Epic 140×96", 140, 96)
}

enum class RegionSilhouette(val label: String) {
    CONTINENT_PENINSULA("Peninsula"),
    TWIN_ISLANDS("Twin Islands"),
    CRESCENT_BAY("Crescent Bay"),
    HIGHLAND_SPINE("Highland Spine"),
    ATOLL_RING("Atoll Ring"),
    INLAND_SEA("Inland Sea")
}

enum class RegionClimateBias(
    val label: String,
    val tempShift: Float,
    val moistureShift: Float,
    val volcanicChance: Float
) {
    TEMPERATE("Temperate", 0.0f, 0.05f, 0.04f),
    TROPICAL("Tropical", 0.24f, 0.22f, 0.06f),
    ARID("Arid Desert", 0.26f, -0.28f, 0.08f),
    ALPINE("Alpine Frost", -0.32f, 0.04f, 0.01f),
    VOLCANIC("Volcanic", 0.14f, -0.06f, 0.26f),
    ARCHIPELAGO("Islands", 0.12f, 0.18f, 0.10f)
}

enum class TtrpgPinCategory(
    val label: String,
    val code: String,
    val colorArgb: Long,
    val secretByDefault: Boolean = false
) {
    CITY("City", "CTY", 0xFF2563EB),
    TOWN("Town", "TWN", 0xFF0EA5E9),
    GYM("Gym", "GYM", 0xFFE11D48),
    LEAGUE("Pokémon League", "E4", 0xFFF59E0B),
    PORT("Ferry Port", "PRT", 0xFF0284C7),
    DUNGEON("Dungeon", "DNG", 0xFF6D28D9),
    SHRINE("Legendary Shrine", "SHR", 0xFFD97706, secretByDefault = true),
    ROAMING("Roaming Sighting", "RMR", 0xFF10B981, secretByDefault = true),
    CAMP("Camp / Rest", "CMP", 0xFF16A34A),
    QUEST("Quest Hook", "QST", 0xFF7C3AED),
    DANGER("Boss / Hazard", "DGR", 0xFFDC2626),
    GM_NOTE("GM Note", "GM", 0xFF475569, secretByDefault = true)
}

data class TtrpgRouteLabel(
    val number: Int,
    val name: String,
    val isSea: Boolean,
    val tileX: Int,
    val tileY: Int
)

data class TtrpgWorldConfig(
    val worldName: String = "Indigo Atlas",
    val seed: Long = 202601L,
    val regionCount: Int = 3,
    val sizePreset: RegionSizePreset = RegionSizePreset.STANDARD,
    val allowedGenerations: Set<Int> = (1..9).toSet(),
    val shrineDensity: Int = 2,
    val roamingPerRegion: Int = 2,
    val includeUrban: Boolean = true,
    val preferredNamingCulture: RegionNamingCulture? = null // null = Mixed per region
)

data class TtrpgRegionLink(
    val fromRegionId: String,
    val toRegionId: String,
    val linkType: String // "Sea Lane", "Sky Rail", "Great Bridge"
)

enum class TownService(val label: String, val shortLabel: String) {
    POKE_CENTER("Pokémon Center", "Center"),
    POKE_MART("Poké Mart", "Mart"),
    FERRY("Harbor Ferry", "Ferry"),
    MOVE_TUTOR("Move Tutor", "Tutor"),
    DAY_CARE("Day Care", "Day Care"),
    BATTLE_CAFE("Battle Café", "Café")
}

data class LeaderPokemonSlot(
    val pokemonId: Int,
    val displayName: String,
    val level: Int,
    val role: String = "Ace"
)

data class LocationDossier(
    val leaderName: String = "",
    val leaderTitle: String = "",
    val badgeName: String = "",
    val leaderQuote: String = "",
    val leaderTeam: List<LeaderPokemonSlot> = emptyList(),
    val services: List<TownService> = emptyList(),
    val flavorText: String = ""
)

data class TtrpgPin(
    val id: String,
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val category: TtrpgPinCategory,
    val title: String,
    val specialtyType: PokeType? = null,
    val recommendedLevel: Int = 10,
    val linkedPokemonIds: List<Int> = emptyList(),
    val note: String = "",
    val discovered: Boolean = !category.secretByDefault,
    val dossier: LocationDossier? = null
)

data class TtrpgRegion(
    val id: String,
    val worldId: String,
    val orderIndex: Int,
    val name: String,
    val seed: Long,
    val width: Int,
    val height: Int,
    val climate: RegionClimateBias,
    val minLevel: Int,
    val maxLevel: Int,
    val atlasX: Float, // normalized 0.1..0.9 for World Atlas Overview
    val atlasY: Float,
    val biomes: ByteArray,      // length = width * height (TtrpgBiome.id)
    val elevations: ByteArray,  // 0..100
    val rivers: ByteArray,      // 0 = none, 1..3 = river thickness
    val roads: ByteArray,       // 0 = none, 1 = trail/route, 2 = coastal bridge/ferry
    val namingCulture: RegionNamingCulture = RegionNamingCulture.NATURE_COMPOUND,
    val silhouette: RegionSilhouette = RegionSilhouette.CONTINENT_PENINSULA,
    val routeLabels: List<TtrpgRouteLabel> = emptyList(),
    val fogOfWar: ByteArray = ByteArray(width * height) { 0 },
    val partyX: Int = width / 2,
    val partyY: Int = height / 2
) {
    fun index(x: Int, y: Int): Int = y * width + x
    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height
    fun biomeAt(x: Int, y: Int): TtrpgBiome =
        if (inBounds(x, y)) TtrpgBiome.fromId(biomes[index(x, y)]) else TtrpgBiome.DEEP_OCEAN
    fun elevationAt(x: Int, y: Int): Int =
        if (inBounds(x, y)) elevations[index(x, y)].toInt() and 0xFF else 0
    fun riverAt(x: Int, y: Int): Int =
        if (inBounds(x, y)) rivers[index(x, y)].toInt() and 0xFF else 0
    fun roadAt(x: Int, y: Int): Int =
        if (inBounds(x, y)) roads[index(x, y)].toInt() and 0xFF else 0
    fun isExplored(x: Int, y: Int): Boolean {
        if (!inBounds(x, y)) return false
        val idx = index(x, y)
        return idx < fogOfWar.size && fogOfWar[idx].toInt() != 0
    }
    fun exploredPercent(): Int = FogMask.exploredPercent(fogOfWar, width * height)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TtrpgRegion) return false
        return id == other.id && worldId == other.worldId && seed == other.seed &&
            width == other.width && height == other.height && name == other.name &&
            namingCulture == other.namingCulture && silhouette == other.silhouette &&
            routeLabels == other.routeLabels && partyX == other.partyX && partyY == other.partyY &&
            biomes.contentEquals(other.biomes) && elevations.contentEquals(other.elevations) &&
            rivers.contentEquals(other.rivers) && roads.contentEquals(other.roads) &&
            fogOfWar.contentEquals(other.fogOfWar)
    }

    override fun hashCode(): Int {
        var r = id.hashCode()
        r = 31 * r + seed.hashCode()
        r = 31 * r + biomes.contentHashCode()
        r = 31 * r + fogOfWar.contentHashCode()
        r = 31 * r + partyX * 31 + partyY
        return r
    }
}

/** Pure Kotlin helper for creating and painting compact region Fog of War masks. */
object FogMask {
    fun allHidden(size: Int): ByteArray = ByteArray(size) { 0 }
    fun allRevealed(size: Int): ByteArray = ByteArray(size) { 1 }

    fun paintCircle(
        source: ByteArray,
        width: Int,
        height: Int,
        centerX: Int,
        centerY: Int,
        radius: Int,
        reveal: Boolean
    ): ByteArray {
        val next = if (source.size == width * height) source.copyOf() else ByteArray(width * height)
        val value: Byte = if (reveal) 1 else 0
        val rSq = radius * radius + radius * 0.4f
        val minY = (centerY - radius).coerceAtLeast(0)
        val maxY = (centerY + radius).coerceAtMost(height - 1)
        val minX = (centerX - radius).coerceAtLeast(0)
        val maxX = (centerX + radius).coerceAtMost(width - 1)
        for (y in minY..maxY) {
            val dy = y - centerY
            for (x in minX..maxX) {
                val dx = x - centerX
                if (dx * dx + dy * dy <= rSq) {
                    next[y * width + x] = value
                }
            }
        }
        return next
    }

    fun paintPath(
        source: ByteArray,
        width: Int,
        height: Int,
        points: List<Pair<Int, Int>>,
        radius: Int = 2
    ): ByteArray {
        val next = if (source.size == width * height) source.copyOf() else ByteArray(width * height)
        val rSq = radius * radius
        for (i in points.indices) {
            val (px, py) = points[i]
            val minY = (py - radius).coerceAtLeast(0)
            val maxY = (py + radius).coerceAtMost(height - 1)
            val minX = (px - radius).coerceAtLeast(0)
            val maxX = (px + radius).coerceAtMost(width - 1)
            for (y in minY..maxY) {
                val dy = y - py
                val dySq = dy * dy
                val row = y * width
                for (x in minX..maxX) {
                    val dx = x - px
                    if (dx * dx + dySq <= rSq) {
                        next[row + x] = 1
                    }
                }
            }
        }
        return next
    }

    fun exploredPercent(mask: ByteArray, totalSize: Int): Int {
        if (totalSize <= 0 || mask.isEmpty()) return 0
        var count = 0
        val limit = totalSize.coerceAtMost(mask.size)
        for (i in 0 until limit) if (mask[i].toInt() != 0) count++
        if (count == 0) return 0
        if (count >= totalSize) return 100
        return ((count * 100f) / totalSize).toInt().coerceIn(1, 99)
    }
}

data class TtrpgWorld(
    val id: String,
    val name: String,
    val seed: Long,
    val sizePreset: RegionSizePreset,
    val allowedGenerations: Set<Int>,
    val gmNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val regions: List<TtrpgRegion>,
    val links: List<TtrpgRegionLink>,
    val pins: List<TtrpgPin>
)

data class EncounterSlot(
    val pokemonId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val rarityLabel: String, // Common, Uncommon, Rare, Secret
    val weight: Int,
    val minLevel: Int,
    val maxLevel: Int,
    val generation: Int,
    val ecologyReason: String = "",
    val nicheTags: List<String> = emptyList(),
    val trophicRole: String = ""
)

data class RolledEncounter(
    val pokemonId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val level: Int,
    val rarityLabel: String,
    val isShiny: Boolean,
    val generation: Int,
    val biomeName: String
)

/**
 * Pure Kotlin RLE + Base64 codec (no android.util.Base64 dependency so JVM unit tests run natively).
 * Encodes a 5,040-byte biome grid down to ~800 bytes for fast, tiny Room & JSON storage.
 */
object GridLayerCodec {
    private const val B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encode(data: ByteArray): String {
        val out = ArrayList<Byte>()
        var i = 0
        while (i < data.size) {
            val value = data[i]
            var run = 1
            while (i + run < data.size && data[i + run] == value && run < 255) {
                run++
            }
            out.add(run.toByte())
            out.add(value)
            i += run
        }
        return base64Encode(out.toByteArray())
    }

    fun decode(encoded: String, expectedSize: Int): ByteArray {
        val rle = base64Decode(encoded)
        val result = ByteArray(expectedSize)
        var pos = 0
        var i = 0
        while (i + 1 < rle.size && pos < expectedSize) {
            val run = rle[i].toInt() and 0xFF
            val value = rle[i + 1]
            repeat(run) {
                if (pos < expectedSize) result[pos++] = value
            }
            i += 2
        }
        return result
    }

    private fun base64Encode(bytes: ByteArray): String {
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
            sb.append(B64[b0 ushr 2])
            sb.append(B64[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            sb.append(if (i + 1 < bytes.size) B64[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            sb.append(if (i + 2 < bytes.size) B64[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun base64Decode(str: String): ByteArray {
        if (str.isEmpty()) return ByteArray(0)
        val clean = str.filter { it != '\n' && it != '\r' && it != ' ' }
        val table = IntArray(128) { -1 }
        B64.forEachIndexed { idx, ch -> table[ch.code] = idx }
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i + 3 < clean.length) {
            val c0 = table.getOrElse(clean[i].code) { 0 }.coerceAtLeast(0)
            val c1 = table.getOrElse(clean[i + 1].code) { 0 }.coerceAtLeast(0)
            val p2 = clean[i + 2] == '='
            val p3 = clean[i + 3] == '='
            val c2 = if (p2) 0 else table.getOrElse(clean[i + 2].code) { 0 }.coerceAtLeast(0)
            val c3 = if (p3) 0 else table.getOrElse(clean[i + 3].code) { 0 }.coerceAtLeast(0)
            out.add(((c0 shl 2) or (c1 ushr 4)).toByte())
            if (!p2) out.add((((c1 and 0x0F) shl 4) or (c2 ushr 2)).toByte())
            if (!p3) out.add((((c2 and 0x03) shl 6) or c3).toByte())
            i += 4
        }
        return out.toByteArray()
    }
}

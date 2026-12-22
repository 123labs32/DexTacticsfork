package com.example.domain

import kotlin.math.abs

/**
 * World Atlas v4 pure-Kotlin engines:
 * 1. Four-season cycle affecting ambient palette tint, encounter notes, and foraging tables.
 * 2. Species & Zone Finder matching Habitat Zones, Shrines, and Roaming Legendaries.
 * 3. Deterministic Biome Foraging, Berry & Loot tables for TTRPG sessions.
 */
enum class WorldSeason(
    val displayName: String,
    val shortLabel: String,
    val terrainTintArgb: Long,
    val ecologyNote: String,
    val preferredTypes: Set<PokeType>
) {
    SPRING(
        displayName = "Spring",
        shortLabel = "SPR",
        terrainTintArgb = 0x104EA874,
        ecologyNote = "Bug, Grass & Fairy spawns active",
        preferredTypes = setOf(PokeType.GRASS, PokeType.BUG, PokeType.FAIRY)
    ),
    SUMMER(
        displayName = "Summer",
        shortLabel = "SUM",
        terrainTintArgb = 0x12E0A13A,
        ecologyNote = "Fire, Water & Ground active",
        preferredTypes = setOf(PokeType.FIRE, PokeType.WATER, PokeType.GROUND)
    ),
    AUTUMN(
        displayName = "Autumn",
        shortLabel = "AUT",
        terrainTintArgb = 0x16C86832,
        ecologyNote = "Ghost, Dark & Psychic drift in",
        preferredTypes = setOf(PokeType.GHOST, PokeType.DARK, PokeType.PSYCHIC)
    ),
    WINTER(
        displayName = "Winter",
        shortLabel = "WIN",
        terrainTintArgb = 0x1A6FA8C8,
        ecologyNote = "Ice & Steel sightings rise",
        preferredTypes = setOf(PokeType.ICE, PokeType.STEEL)
    );

    fun next(): WorldSeason {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun forDay(day: Int): WorldSeason {
            val idx = ((day - 1).coerceAtLeast(0) / 10) % entries.size
            return entries[idx]
        }
    }
}

data class SpeciesFinderHit(
    val zoneIds: Set<Int> = emptySet(),
    val matchingZones: List<HabitatZone> = emptyList(),
    val matchingShrines: List<TtrpgPin> = emptyList(),
    val matchingRoamers: List<RoamingActor> = emptyList()
) {
    val totalHits: Int get() = matchingZones.size + matchingShrines.size + matchingRoamers.size
    val isEmpty: Boolean get() = totalHits == 0
}

object SpeciesFinderEngine {
    /** Finds every habitat zone, shrine pin, or active roamer in a region matching `pokemonId`. */
    fun findInRegion(
        pokemonId: Int,
        regionPins: List<TtrpgPin>,
        ecologyMap: RegionEcologyMap,
        roamers: List<RoamingActor>
    ): SpeciesFinderHit {
        val zones = ecologyMap.zones.filter { zone -> pokemonId in zone.allSpeciesIds }
        val shrines = regionPins.filter { pin -> pokemonId in pin.linkedPokemonIds }
        val matchingRoamers = roamers.filter { it.speciesId == pokemonId }
        return SpeciesFinderHit(
            zoneIds = zones.mapTo(mutableSetOf()) { it.id },
            matchingZones = zones,
            matchingShrines = shrines,
            matchingRoamers = matchingRoamers
        )
    }
}

enum class ForagingRarity(val label: String) {
    COMMON("Common"),
    UNCOMMON("Uncommon"),
    RARE("Rare")
}

data class ForagingDrop(
    val itemName: String,
    val category: String,
    val rarity: ForagingRarity,
    val effect: String
)

object ForagingLootTable {

    private val commonByHabitat = mapOf(
        HabitatGroup.GRASSLAND to listOf(
            ForagingDrop("Oran Berry", "Berry", ForagingRarity.COMMON, "Restores 10 HP in battle"),
            ForagingDrop("Pecha Berry", "Berry", ForagingRarity.COMMON, "Cures Poison"),
            ForagingDrop("Honey", "Curio", ForagingRarity.COMMON, "Attracts wild Bug/Grass Pokemon")
        ),
        HabitatGroup.FOREST to listOf(
            ForagingDrop("Cheri Berry", "Berry", ForagingRarity.COMMON, "Cures Paralysis"),
            ForagingDrop("Revival Herb", "Herb", ForagingRarity.UNCOMMON, "Bitter revive for fallen ally"),
            ForagingDrop("Tiny Mushroom", "Curio", ForagingRarity.COMMON, "Sells for 250 PokeDollars")
        ),
        HabitatGroup.SEA to listOf(
            ForagingDrop("Sea Salt", "Curio", ForagingRarity.COMMON, "Tonic & camp cooking reagent"),
            ForagingDrop("Wacan Berry", "Berry", ForagingRarity.COMMON, "Halves SE Electric hit"),
            ForagingDrop("Freshwater Pearl", "Curio", ForagingRarity.UNCOMMON, "Sells for 700 PokeDollars")
        ),
        HabitatGroup.WATERS_EDGE to listOf(
            ForagingDrop("Shoal Shell", "Curio", ForagingRarity.COMMON, "Coastal crafting material"),
            ForagingDrop("Rawst Berry", "Berry", ForagingRarity.COMMON, "Cures Burn"),
            ForagingDrop("Balm Mushroom", "Curio", ForagingRarity.RARE, "Sells for 1,800 PokeDollars")
        ),
        HabitatGroup.MOUNTAIN to listOf(
            ForagingDrop("Stardust", "Curio", ForagingRarity.COMMON, "Sells for 600 PokeDollars"),
            ForagingDrop("Hard Stone", "Held Item", ForagingRarity.UNCOMMON, "Boosts Rock moves 20%"),
            ForagingDrop("Never-Melt Ice", "Held Item", ForagingRarity.UNCOMMON, "Boosts Ice moves 20%")
        ),
        HabitatGroup.ROUGH_TERRAIN to listOf(
            ForagingDrop("Soft Sand", "Held Item", ForagingRarity.UNCOMMON, "Boosts Ground moves 20%"),
            ForagingDrop("Charcoal", "Held Item", ForagingRarity.UNCOMMON, "Boosts Fire moves 20%"),
            ForagingDrop("Sitrus Berry", "Berry", ForagingRarity.COMMON, "Restores 25% max HP")
        ),
        HabitatGroup.CAVE to listOf(
            ForagingDrop("Old Coin", "Curio", ForagingRarity.COMMON, "Ancient ruin artifact"),
            ForagingDrop("Spell Tag", "Held Item", ForagingRarity.UNCOMMON, "Boosts Ghost moves 20%"),
            ForagingDrop("Rare Bone", "Curio", ForagingRarity.RARE, "Sells for 2,500 PokeDollars")
        ),
        HabitatGroup.URBAN to listOf(
            ForagingDrop("Poke Ball (×2)", "Ball", ForagingRarity.COMMON, "Spare league supply kit"),
            ForagingDrop("Potion", "Healing", ForagingRarity.COMMON, "Restores 20 HP"),
            ForagingDrop("Nugget", "Curio", ForagingRarity.RARE, "Sells for 5,000 PokeDollars")
        )
    )

    private val seasonalRare = mapOf(
        WorldSeason.SPRING to ForagingDrop("Leaf Stone", "Evolution", ForagingRarity.RARE, "Evolves select Grass Pokemon"),
        WorldSeason.SUMMER to ForagingDrop("Sun Stone", "Evolution", ForagingRarity.RARE, "Evolves Sun-attuned Pokemon"),
        WorldSeason.AUTUMN to ForagingDrop("Dusk Stone", "Evolution", ForagingRarity.RARE, "Evolves Ghost/Dark Pokemon"),
        WorldSeason.WINTER to ForagingDrop("Ice Stone", "Evolution", ForagingRarity.RARE, "Evolves Ice-attuned Pokemon")
    )

    private val fallbackList = listOf(
        ForagingDrop("Oran Berry", "Berry", ForagingRarity.COMMON, "Restores 10 HP"),
        ForagingDrop("Sitrus Berry", "Berry", ForagingRarity.COMMON, "Restores 25% max HP"),
        ForagingDrop("Poke Ball (×2)", "Ball", ForagingRarity.UNCOMMON, "Found in lost field kit")
    )

    fun previewFor(biome: TtrpgBiome, season: WorldSeason): List<ForagingDrop> {
        val base = commonByHabitat[biome.habitat] ?: fallbackList
        val seasonDrop = seasonalRare[season]
        return if (seasonDrop != null) base + seasonDrop else base
    }

    fun roll(biome: TtrpgBiome, season: WorldSeason, seed: Long): ForagingDrop {
        val table = previewFor(biome, season)
        val rollVal = abs((seed * 6364136223846793005L + 1442695040888963407L) ushr 16) % 100
        return when {
            rollVal >= 88 -> table.last()
            rollVal >= 58 && table.size >= 3 -> table[2]
            rollVal >= 28 && table.size >= 2 -> table[1]
            else -> table.first()
        }
    }
}

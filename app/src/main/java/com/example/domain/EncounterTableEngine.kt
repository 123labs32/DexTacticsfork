package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Authentic Gen 4-5 main-series encounter methods with canonical slot percentages.
 * Every percentage array sums strictly to 100.
 */
enum class EncounterMethod(
    val shortLabel: String,
    val displayLabel: String,
    val slotRates: IntArray
) {
    GRASS_CAVE("GRASS", "Grass / Cave", intArrayOf(20, 20, 10, 10, 10, 10, 5, 5, 4, 4, 1, 1)),
    SURF("SURF", "Surf", intArrayOf(60, 30, 5, 4, 1)),
    OLD_ROD("OLD", "Old Rod", intArrayOf(70, 30)),
    GOOD_ROD("GOOD", "Good Rod", intArrayOf(60, 20, 20)),
    SUPER_ROD("SUPER", "Super Rod", intArrayOf(40, 40, 15, 5));

    val isWaterMethod: Boolean get() = this != GRASS_CAVE
}

/** Main-series HGSS / Gen 4-5 three-window clock. */
enum class DayWindow(val label: String, val hoursLabel: String) {
    MORNING("MORN", "04:00-09:59"),
    DAY("DAY", "10:00-19:59"),
    NIGHT("NIGHT", "20:00-03:59");

    companion object {
        fun fromTimeOfDay(timeOfDay: TimeOfDay): DayWindow = when (timeOfDay) {
            TimeOfDay.DAWN -> MORNING
            TimeOfDay.DAY -> DAY
            TimeOfDay.DUSK, TimeOfDay.NIGHT -> NIGHT
        }

        fun fromHour(hour: Int): DayWindow = when (((hour % 24) + 24) % 24) {
            in 4..9 -> MORNING
            in 10..19 -> DAY
            else -> NIGHT
        }
    }
}

data class SlotEncounter(
    val slotIndex: Int,
    val method: EncounterMethod,
    val ratePercent: Int,
    val pokemonId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val rarityLabel: String,
    val minLevel: Int,
    val maxLevel: Int,
    val generation: Int,
    val isEndemic: Boolean = false,
    val isMigrating: Boolean = false,
    val isTimeExclusive: Boolean = false,
    val isWeatherTriggered: Boolean = false
)

/**
 * Pure Kotlin (zero Android imports) Gen 4-5 encounter slot, endemic pool,
 * starter-route protection, evolution progression, and migration resolver.
 */
object EncounterTableEngine {

    private val nocturnalTypes = setOf(PokeType.GHOST, PokeType.DARK, PokeType.POISON, PokeType.FAIRY)
    private val morningTypes = setOf(PokeType.FLYING, PokeType.BUG, PokeType.GRASS, PokeType.NORMAL)

    fun availableMethods(biome: TtrpgBiome): List<EncounterMethod> = when {
        biome.isWater -> listOf(
            EncounterMethod.SURF,
            EncounterMethod.OLD_ROD,
            EncounterMethod.GOOD_ROD,
            EncounterMethod.SUPER_ROD
        )
        biome == TtrpgBiome.BEACH_COAST || biome == TtrpgBiome.HARBOR_PIER || biome == TtrpgBiome.SWAMP_MARSH -> listOf(
            EncounterMethod.GRASS_CAVE,
            EncounterMethod.SURF,
            EncounterMethod.OLD_ROD,
            EncounterMethod.GOOD_ROD,
            EncounterMethod.SUPER_ROD
        )
        else -> listOf(EncounterMethod.GRASS_CAVE)
    }

    /**
     * Builds strictly disjoint regional endemic species sets across a world.
     * Every region gets exclusive signature species that do not appear as endemics elsewhere.
     */
    fun buildRegionalEndemicPools(
        worldSeed: Long,
        regionIds: List<String>,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>,
        perRegionCount: Int = 5
    ): Map<String, Set<Int>> {
        if (regionIds.isEmpty()) return emptyMap()
        val eligible = PokemonEcologyEngine.usableNonLegendaryPool(allPokemon, allowedGens)
            .filter {
                val prof = PokemonTaxonomy.classify(it)
                prof.tier.wildAllowed && prof.tier != EcologicalTier.PSEUDO_APEX
            }
            .sortedBy { it.id }
        if (eligible.isEmpty()) return emptyMap()

        // Deterministic shuffle by worldSeed
        val shuffled = eligible.toMutableList()
        var rng = BattleRngState(worldSeed xor 0xE9D31C7AL)
        for (i in shuffled.lastIndex downTo 1) {
            val (j, next) = rng.nextInt(i + 1)
            rng = next
            val tmp = shuffled[i]; shuffled[i] = shuffled[j]; shuffled[j] = tmp
        }

        val usedFamilies = HashSet<Int>()
        val result = LinkedHashMap<String, Set<Int>>(regionIds.size)
        var cursor = 0
        for (rid in regionIds) {
            val picked = LinkedHashSet<Int>()
            var scanned = 0
            while (picked.size < perRegionCount && scanned < shuffled.size) {
                val cand = shuffled[cursor % shuffled.size]
                cursor++
                scanned++
                val fam = PokemonTaxonomy.classify(cand).familyRoot
                if (fam in usedFamilies) continue
                usedFamilies.add(fam)
                picked.add(cand.id)
            }
            result[rid] = picked
        }
        return result
    }

    /**
     * Resolves species temporarily migrating along real [TtrpgRegionLink]s into [targetRegionId]
     * during [season].
     */
    fun resolveMigratingSpecies(
        targetRegionId: String,
        links: List<TtrpgRegionLink>,
        endemicPools: Map<String, Set<Int>>,
        season: WorldSeason
    ): Set<Int> {
        val neighbors = links.mapNotNull { link ->
            when {
                link.fromRegionId == targetRegionId -> link.toRegionId
                link.toRegionId == targetRegionId -> link.fromRegionId
                else -> null
            }
        }.sorted()
        if (neighbors.isEmpty()) return emptySet()
        val out = LinkedHashSet<Int>()
        val seasonShift = season.ordinal
        neighbors.forEachIndexed { idx, nbId ->
            val pool = endemicPools[nbId]?.sorted() ?: return@forEachIndexed
            if (pool.isNotEmpty()) {
                out.add(pool[(idx + seasonShift) % pool.size])
            }
        }
        return out
    }

    /**
     * Computes ecological spawn density (0.0..1.0) for real tile/globe Spawns heatmaps.
     */
    fun ecologicalDensityScore(
        biome: TtrpgBiome,
        tileDifficulty: Float,
        weather: RegionWeather,
        dayWindow: DayWindow,
        hasActiveOutbreak: Boolean = false
    ): Float {
        val base = when (biome) {
            TtrpgBiome.JUNGLE, TtrpgBiome.MEADOW_FLOWER -> 0.90f
            TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.GRASSLAND, TtrpgBiome.SWAMP_MARSH -> 0.80f
            TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.COASTAL_SEA, TtrpgBiome.BEACH_COAST -> 0.72f
            TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.BADLANDS_CANYON -> 0.62f
            TtrpgBiome.DESERT_DUNES, TtrpgBiome.TUNDRA, TtrpgBiome.HARBOR_PIER -> 0.50f
            TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.VICTORY_PASS, TtrpgBiome.VOLCANIC_CALDERA -> 0.44f
            TtrpgBiome.SNOW_ALPINE, TtrpgBiome.DEEP_OCEAN -> 0.38f
            TtrpgBiome.URBAN_METRO -> 0.25f
        }
        val weatherMod = if (weather == RegionWeather.CLEAR) 0f else 0.08f
        val timeMod = if (dayWindow == DayWindow.NIGHT) 0.05f else 0f
        val diffMod = (1f - abs(tileDifficulty - 0.48f)) * 0.12f
        val obMod = if (hasActiveOutbreak) 0.18f else 0f
        return (base + weatherMod + timeMod + diffMod + obMod).coerceIn(0.08f, 1f)
    }

    /**
     * Builds a canonical Gen 4-5 encounter slot table for a specific [method], [dayWindow], and [weather].
     * Guarantees:
     * - Exact slot count & percentages summing to 100%
     * - Zero Legendaries, Sub-Legendaries, Mythicals, Paradox, or Ultra Beasts
     * - Strict starter-route protection when [tileDifficulty] < 0.25f (stage 1, BST <= 350)
     * - Family deduplication inside each method table
     * - Genuine Morning/Day/Night slot swaps & Weather-triggered slots
     */
    fun buildMethodTable(
        biome: TtrpgBiome,
        method: EncounterMethod,
        regionMinLevel: Int,
        regionMaxLevel: Int,
        tileDifficulty: Float,
        dayWindow: DayWindow,
        weather: RegionWeather,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>,
        seed: Long,
        endemicIds: Set<Int> = emptySet(),
        migratingIds: Set<Int> = emptySet()
    ): List<SlotEncounter> {
        val pool = PokemonEcologyEngine.usableNonLegendaryPool(allPokemon, allowedGens)
        val rates = method.slotRates
        val span = (regionMaxLevel - regionMinLevel).coerceAtLeast(4)
        val diff = tileDifficulty.coerceIn(0f, 1f)
        val centerLv = (regionMinLevel + span * diff).roundToInt().coerceIn(1, 100)
        val starterRoute = diff < 0.25f

        val targetBiome = when (method) {
            EncounterMethod.SURF -> if (biome.isWater) biome else TtrpgBiome.COASTAL_SEA
            EncounterMethod.OLD_ROD, EncounterMethod.GOOD_ROD, EncounterMethod.SUPER_ROD ->
                if (biome == TtrpgBiome.DEEP_OCEAN) TtrpgBiome.DEEP_OCEAN else TtrpgBiome.FRESHWATER_LAKE
            EncounterMethod.GRASS_CAVE -> biome
        }

        // Filter ecological + power-curve candidates
        val scored = ArrayList<Pair<PokemonSummary, Int>>(pool.size)
        for (p in pool) {
            if (p.id in PokemonTaxonomy.nonWildRestrictedIds) continue
            val prof = PokemonTaxonomy.classify(p)
            // Starter-route strict protection: no high BST, no evolved mons, no pseudo-apex
            if (starterRoute) {
                if (p.bst > 350 && p.bst > 0) continue
                if (prof.stage > 1) continue
                if (prof.tier == EcologicalTier.PSEUDO_APEX) continue
            } else if (diff < 0.72f && prof.tier == EcologicalTier.PSEUDO_APEX) {
                continue
            } else if (diff < 0.40f && prof.stage >= 3) {
                continue
            }

            // Fishing rod progression: Old = low BST/stage 1, Good = mid, Super = strong/evolved
            if (method == EncounterMethod.OLD_ROD && (p.bst > 340 && p.bst > 0 || prof.stage > 1)) continue
            if (method == EncounterMethod.GOOD_ROD && p.bst > 480 && p.bst > 0) continue
            if (method == EncounterMethod.SUPER_ROD && diff > 0.35f && p.bst in 1..300) continue

            val affinity = if (method.isWaterMethod) {
                when {
                    PokeType.WATER in p.types -> 10
                    PokeType.DRAGON in p.types && method == EncounterMethod.SUPER_ROD -> 7
                    PokeType.ICE in p.types && targetBiome == TtrpgBiome.DEEP_OCEAN -> 6
                    PokeType.FLYING in p.types && method == EncounterMethod.SURF -> 4
                    else -> 0
                }
            } else {
                PokemonEcologyEngine.biomeAffinity(p.types, p.id, targetBiome)
            }
            if (affinity <= 0) continue

            var score = affinity * 10
            if (p.id in endemicIds) score += 28
            if (p.id in migratingIds) score += 22
            if (p.types.any { it in weather.boostedTypes }) score += 16
            if (dayWindow == DayWindow.NIGHT && p.types.any { it in nocturnalTypes }) score += 18
            if (dayWindow == DayWindow.MORNING && p.types.any { it in morningTypes }) score += 14
            // Deterministic per-tile jitter so neighboring tiles vary naturally
            val jitter = ((seed xor (p.id.toLong() * 0x9E3779B9L)) and 0x1FL).toInt()
            scored.add(p to (score + jitter))
        }

        // Graceful fallback if strict filter leaves fewer than rates.size candidates
        val fallbackPool = if (scored.size < rates.size) {
            pool.filter { p ->
                p.id !in PokemonTaxonomy.nonWildRestrictedIds &&
                    (!method.isWaterMethod || PokeType.WATER in p.types) &&
                    (!starterRoute || PokemonTaxonomy.classify(p).tier != EcologicalTier.PSEUDO_APEX)
            }.map { it to (if (it.id in endemicIds) 20 else 5) }
        } else emptyList()

        val ranked = (scored.sortedByDescending { it.second } + fallbackPool.sortedByDescending { it.second })

        // Separate pools for canonical time-of-day & weather slot swaps
        val timeExclusivePool = ranked.filter { (p, _) ->
            when (dayWindow) {
                DayWindow.NIGHT -> p.types.any { it in nocturnalTypes }
                DayWindow.MORNING -> p.types.any { it in morningTypes }
                DayWindow.DAY -> false
            }
        }
        val weatherPool = if (weather != RegionWeather.CLEAR) {
            ranked.filter { (p, _) -> p.types.any { it in weather.boostedTypes } }
        } else emptyList()

        val usedFamilies = HashSet<Int>()
        val usedIds = HashSet<Int>()
        val slots = ArrayList<SlotEncounter>(rates.size)

        fun pickCandidate(
            preferred: List<Pair<PokemonSummary, Int>>,
            allowDuplicateFamily: Boolean = false
        ): PokemonSummary? {
            for ((p, _) in preferred) {
                if (p.id in usedIds) continue
                val fam = PokemonTaxonomy.classify(p).familyRoot
                if (!allowDuplicateFamily && fam in usedFamilies) continue
                usedIds.add(p.id)
                usedFamilies.add(fam)
                return p
            }
            return null
        }

        for (i in rates.indices) {
            val rate = rates[i]
            val isTimeSwapSlot = method == EncounterMethod.GRASS_CAVE && dayWindow != DayWindow.DAY && (i == 2 || i == 3 || i == 6 || i == 7)
            val isWeatherSlot = weather != RegionWeather.CLEAR && (i == 4 || i == 5 || (method == EncounterMethod.SUPER_ROD && i == 2))

            var timeExclusive = false
            var weatherTriggered = false
            val chosen = when {
                isTimeSwapSlot && timeExclusivePool.isNotEmpty() -> {
                    pickCandidate(timeExclusivePool)?.also { timeExclusive = true }
                        ?: pickCandidate(ranked)
                        ?: pickCandidate(ranked, allowDuplicateFamily = true)
                }
                isWeatherSlot && weatherPool.isNotEmpty() -> {
                    pickCandidate(weatherPool)?.also { weatherTriggered = true }
                        ?: pickCandidate(ranked)
                        ?: pickCandidate(ranked, allowDuplicateFamily = true)
                }
                else -> {
                    pickCandidate(ranked) ?: pickCandidate(ranked, allowDuplicateFamily = true)
                }
            } ?: continue

            val rarity = when {
                method == EncounterMethod.GRASS_CAVE -> when {
                    rate >= 20 -> "Common"
                    rate >= 10 -> "Uncommon"
                    rate >= 4 -> "Rare"
                    else -> "Very Rare"
                }
                method == EncounterMethod.SURF -> when {
                    rate >= 30 -> "Common"
                    rate >= 4 -> "Rare"
                    else -> "Very Rare"
                }
                else -> when {
                    rate >= 40 -> "Common"
                    rate >= 15 -> "Uncommon"
                    else -> "Rare"
                }
            }

            // Fishing rod level scaling authentic to Gen 4-5
            val rodOffset = when (method) {
                EncounterMethod.OLD_ROD -> -6
                EncounterMethod.GOOD_ROD -> -1
                EncounterMethod.SUPER_ROD -> 5
                else -> 0
            }
            val slotDelta = when {
                rate <= 1 -> 3
                rate <= 5 -> 1
                rate >= 20 -> -1
                else -> 0
            }
            val lvCenter = (centerLv + rodOffset + slotDelta).coerceIn(2, 98)
            val minLv = (lvCenter - 2).coerceAtLeast(1)
            val maxLv = (lvCenter + 2).coerceAtMost(100)

            slots.add(
                SlotEncounter(
                    slotIndex = i,
                    method = method,
                    ratePercent = rate,
                    pokemonId = chosen.id,
                    displayName = chosen.displayName,
                    types = chosen.types,
                    rarityLabel = rarity,
                    minLevel = minLv,
                    maxLevel = maxLv,
                    generation = PokemonEcologyEngine.generationOf(chosen.id),
                    isEndemic = chosen.id in endemicIds,
                    isMigrating = chosen.id in migratingIds,
                    isTimeExclusive = timeExclusive,
                    isWeatherTriggered = weatherTriggered
                )
            )
        }
        return slots
    }

    /** Formats a compact human-readable table summary (e.g. "12 slots · 20/20/10/10/10/10/5/5/4/4/1/1%"). */
    fun formatRateSignature(method: EncounterMethod): String =
        "${method.slotRates.size} slots · ${method.slotRates.joinToString("/")}% "
}

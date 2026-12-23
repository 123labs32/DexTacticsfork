package com.example.domain

/**
 * Pure Kotlin Connected Biome Habitat Zone Engine.
 *
 * Groups contiguous same-biome tiles into named ecological territories (splitting giant
 * continents into balanced sectors via bounded BFS) so nearby tiles naturally share
 * coherent Common / Uncommon / Rare wild Pokémon rosters instead of re-rolling every square.
 *
 * Strict rule: Legendary and Mythical species are NEVER included in any HabitatZone roster.
 */
data class HabitatZone(
    val id: Int,
    val name: String,
    val biome: TtrpgBiome,
    val tileCount: Int,
    val centroidX: Float,
    val centroidY: Float,
    val commonRoster: List<PokemonSummary>,
    val uncommonRoster: List<PokemonSummary>,
    val rareRoster: List<PokemonSummary>,
    val neighborIds: Set<Int>
) {
    val allSpeciesIds: Set<Int> by lazy {
        val out = HashSet<Int>(commonRoster.size + uncommonRoster.size + rareRoster.size)
        commonRoster.forEach { out.add(it.id) }
        uncommonRoster.forEach { out.add(it.id) }
        rareRoster.forEach { out.add(it.id) }
        out
    }
}

class RegionEcologyMap(
    val width: Int,
    val height: Int,
    val zoneIndexByTile: IntArray,
    val zones: List<HabitatZone>,
    /** Pre-packed tile-coordinate boundary edges [x0, y0, x1, y1, ...] between distinct zones. */
    val boundarySegments: FloatArray
) {
    fun zoneIdAt(x: Int, y: Int): Int {
        if (x !in 0 until width || y !in 0 until height) return -1
        return zoneIndexByTile[y * width + x]
    }

    fun zoneAt(x: Int, y: Int): HabitatZone? {
        val id = zoneIdAt(x, y)
        return zones.getOrNull(id)
    }

    fun neighborZones(zoneId: Int): List<HabitatZone> {
        val z = zones.getOrNull(zoneId) ?: return emptyList()
        return z.neighborIds.mapNotNull { zones.getOrNull(it) }
    }

    /** Returns true if any cardinal neighbor belongs to a different biome zone. */
    fun isBiomeBorder(x: Int, y: Int): Boolean {
        val self = zoneAt(x, y) ?: return false
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((dx, dy) in dirs) {
            val nb = zoneAt(x + dx, y + dy) ?: continue
            if (nb.id != self.id && nb.biome != self.biome) return true
        }
        return false
    }

    /** Finds a neighboring zone that shares water/land compatibility for gentle species spillover. */
    fun compatibleBorderNeighbor(x: Int, y: Int): HabitatZone? {
        val self = zoneAt(x, y) ?: return null
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((dx, dy) in dirs) {
            val nb = zoneAt(x + dx, y + dy) ?: continue
            if (nb.id != self.id && nb.biome.isWater == self.biome.isWater) return nb
        }
        return null
    }
}

object HabitatZoneEngine {

    private val lock = Any()
    private val cache = LinkedHashMap<String, RegionEcologyMap>(8, 0.75f, true)
    private const val MAX_CACHED_REGIONS = 8

    fun clearCache() {
        synchronized(lock) { cache.clear() }
    }

    fun getOrBuild(
        region: TtrpgRegion,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>
    ): RegionEcologyMap {
        val key = "${region.id}_${region.seed}_${region.width}x${region.height}_${allPokemon.size}_${allowedGens.hashCode()}"
        synchronized(lock) {
            cache[key]?.let { return it }
        }
        val built = build(region, allPokemon, allowedGens)
        synchronized(lock) {
            cache[key] = built
            while (cache.size > MAX_CACHED_REGIONS) {
                val oldest = cache.entries.iterator().next().key
                cache.remove(oldest)
            }
        }
        return built
    }

    /** Builds a deterministic RegionEcologyMap directly (pure Kotlin, JVM-testable). */
    fun build(
        region: TtrpgRegion,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>
    ): RegionEcologyMap {
        val w = region.width.coerceAtLeast(1)
        val h = region.height.coerceAtLeast(1)
        val total = w * h
        val zoneIds = IntArray(total) { -1 }
        val maxZoneTiles = (total / 14).coerceIn(36, 130)

        val queue = IntArray(total)
        val rawBiomes = ArrayList<TtrpgBiome>()
        val rawCounts = ArrayList<Int>()
        val rawSumX = ArrayList<Long>()
        val rawSumY = ArrayList<Long>()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val startIdx = y * w + x
                if (zoneIds[startIdx] != -1) continue
                val biome = region.biomeAt(x, y)
                val zId = rawBiomes.size
                var head = 0
                var tail = 0
                var count = 0
                var sx = 0L
                var sy = 0L
                zoneIds[startIdx] = zId
                queue[tail++] = startIdx

                while (head < tail && count < maxZoneTiles) {
                    val cur = queue[head++]
                    val cx = cur % w
                    val cy = cur / w
                    count++
                    sx += cx
                    sy += cy
                    if (count >= maxZoneTiles) break

                    if (cx > 0) {
                        val n = cur - 1
                        if (zoneIds[n] == -1 && region.biomeAt(cx - 1, cy) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                    if (cx < w - 1) {
                        val n = cur + 1
                        if (zoneIds[n] == -1 && region.biomeAt(cx + 1, cy) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                    if (cy > 0) {
                        val n = cur - w
                        if (zoneIds[n] == -1 && region.biomeAt(cx, cy - 1) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                    if (cy < h - 1) {
                        val n = cur + w
                        if (zoneIds[n] == -1 && region.biomeAt(cx, cy + 1) == biome) {
                            zoneIds[n] = zId; queue[tail++] = n
                        }
                    }
                }
                // Release any queued-but-uncounted tiles if cap stopped BFS early
                while (head < tail) {
                    val leftover = queue[head++]
                    zoneIds[leftover] = -1
                }
                rawBiomes.add(biome)
                rawCounts.add(count)
                rawSumX.add(sx)
                rawSumY.add(sy)
            }
        }

        // Merge tiny 1–2 tile orphan fragments into a compatible adjacent zone to avoid clutter
        for (i in 0 until total) {
            val zId = zoneIds[i]
            if (zId < 0 || rawCounts[zId] > 2) continue
            val selfWater = rawBiomes[zId].isWater
            val cx = i % w
            val cy = i / w
            var bestNeighbor = -1
            var bestSize = -1
            val candidates = intArrayOf(
                if (cx > 0) zoneIds[i - 1] else -1,
                if (cx < w - 1) zoneIds[i + 1] else -1,
                if (cy > 0) zoneIds[i - w] else -1,
                if (cy < h - 1) zoneIds[i + w] else -1
            )
            for (nb in candidates) {
                if (nb >= 0 && nb != zId && rawBiomes[nb].isWater == selfWater && rawCounts[nb] > bestSize) {
                    bestNeighbor = nb
                    bestSize = rawCounts[nb]
                }
            }
            if (bestNeighbor >= 0) {
                zoneIds[i] = bestNeighbor
            }
        }

        // Compact remaining non-empty zone IDs
        val remap = IntArray(rawBiomes.size) { -1 }
        val finalBiomes = ArrayList<TtrpgBiome>()
        val finalCounts = ArrayList<Int>()
        val finalSumX = ArrayList<Long>()
        val finalSumY = ArrayList<Long>()
        for (i in 0 until total) {
            val old = zoneIds[i]
            var mapped = remap[old]
            if (mapped == -1) {
                mapped = finalBiomes.size
                remap[old] = mapped
                finalBiomes.add(rawBiomes[old])
                finalCounts.add(0)
                finalSumX.add(0L)
                finalSumY.add(0L)
            }
            zoneIds[i] = mapped
            finalCounts[mapped]++
            finalSumX[mapped] += (i % w)
            finalSumY[mapped] += (i / w)
        }

        // Compute zone adjacency graph & pre-packed boundary segments for zero-alloc overlay draw
        val neighborSets = Array(finalBiomes.size) { HashSet<Int>() }
        val segList = ArrayList<Float>(total / 2)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val a = zoneIds[y * w + x]
                if (x + 1 < w) {
                    val b = zoneIds[y * w + (x + 1)]
                    if (a != b) {
                        neighborSets[a].add(b)
                        neighborSets[b].add(a)
                        val ex = (x + 1).toFloat()
                        segList.add(ex); segList.add(y.toFloat())
                        segList.add(ex); segList.add((y + 1).toFloat())
                    }
                }
                if (y + 1 < h) {
                    val b = zoneIds[(y + 1) * w + x]
                    if (a != b) {
                        neighborSets[a].add(b)
                        neighborSets[b].add(a)
                        val ey = (y + 1).toFloat()
                        segList.add(x.toFloat()); segList.add(ey)
                        segList.add((x + 1).toFloat()); segList.add(ey)
                    }
                }
            }
        }
        val boundaryArr = FloatArray(segList.size)
        for (i in segList.indices) boundaryArr[i] = segList[i]

        // Non-legendary, non-mythical, non-Paradox, non-UB candidate pool for habitat rosters
        val nonLegPool = PokemonEcologyEngine.usableNonLegendaryPool(allPokemon, allowedGens)
        val usedNames = HashSet<String>()
        val globalUsage = HashMap<Int, Int>()
        val isIsolatedRegion = region.silhouette == RegionSilhouette.ATOLL_RING ||
            region.silhouette == RegionSilhouette.TWIN_ISLANDS ||
            region.climate == RegionClimateBias.ARCHIPELAGO
        val absLatDeg = when (region.climate) {
            RegionClimateBias.ALPINE -> 52f
            RegionClimateBias.TROPICAL -> 10f
            RegionClimateBias.ARID -> 24f
            RegionClimateBias.VOLCANIC -> 20f
            RegionClimateBias.ARCHIPELAGO -> 16f
            RegionClimateBias.TEMPERATE -> 34f
        }
        val refX = region.partyX.coerceIn(0, w - 1)
        val refY = region.partyY.coerceIn(0, h - 1)
        val maxDiag = kotlin.math.hypot(w.toDouble(), h.toDouble()).toFloat().coerceAtLeast(1f)

        val zones = ArrayList<HabitatZone>(finalBiomes.size)
        for (zId in finalBiomes.indices) {
            val biome = finalBiomes[zId]
            val cnt = finalCounts[zId].coerceAtLeast(1)
            val cx = finalSumX[zId].toFloat() / cnt
            val cy = finalSumY[zId].toFloat() / cnt
            val zoneSeed = region.seed xor ((zId.toLong() + 1L) * 0x1E3779B97F4A7C15L) xor biome.ordinal.toLong()
            val name = pickZoneName(biome, zoneSeed, usedNames, zId)
            val distNorm = (kotlin.math.hypot((cx - refX).toDouble(), (cy - refY).toDouble()).toFloat() / (maxDiag * 0.72f)).coerceIn(0f, 1f)
            val elev = region.elevationAt(cx.toInt().coerceIn(0, w - 1), cy.toInt().coerceIn(0, h - 1))
            val biomeDiffBoost = when (biome) {
                TtrpgBiome.VICTORY_PASS -> 0.30f
                TtrpgBiome.DEEP_OCEAN, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.ANCIENT_RUINS -> 0.22f
                TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.JUNGLE, TtrpgBiome.DESERT_DUNES -> 0.12f
                else -> 0f
            }
            val difficulty = (distNorm * 0.72f + (elev / 100f) * 0.16f + biomeDiffBoost).coerceIn(0f, 1f)
            val (common, uncommon, rare) = buildZoneRosters(
                nonLegPool = nonLegPool,
                biome = biome,
                seed = zoneSeed,
                tileDifficulty = difficulty,
                absLatDeg = absLatDeg,
                elevation = elev,
                isIsolatedIsland = isIsolatedRegion,
                globalUsage = globalUsage
            )
            zones.add(
                HabitatZone(
                    id = zId,
                    name = name,
                    biome = biome,
                    tileCount = cnt,
                    centroidX = cx,
                    centroidY = cy,
                    commonRoster = common,
                    uncommonRoster = uncommon,
                    rareRoster = rare,
                    neighborIds = neighborSets[zId]
                )
            )
        }

        return RegionEcologyMap(
            width = w,
            height = h,
            zoneIndexByTile = zoneIds,
            zones = zones,
            boundarySegments = boundaryArr
        )
    }

    private fun buildZoneRosters(
        nonLegPool: List<PokemonSummary>,
        biome: TtrpgBiome,
        seed: Long,
        tileDifficulty: Float,
        absLatDeg: Float,
        elevation: Int,
        isIsolatedIsland: Boolean,
        globalUsage: MutableMap<Int, Int>
    ): Triple<List<PokemonSummary>, List<PokemonSummary>, List<PokemonSummary>> {
        val scored = nonLegPool.mapNotNull { p ->
            val baseAff = PokemonEcologyEngine.biomeAffinity(p.types, p.id, biome)
            if (baseAff <= 0) return@mapNotNull null
            val prof = PokemonTaxonomy.classify(p)
            if (!prof.tier.wildAllowed) return@mapNotNull null
            val env = PokemonTaxonomy.environmentBonus(prof, p.types, absLatDeg, elevation, isIsolatedIsland, WorldSeason.SPRING)
            // Anti-repetition cooldown across zones so neighboring territories don't clone rosters
            val repeats = globalUsage[p.id] ?: 0
            val diversityDiv = 1f + repeats * 0.9f
            val finalWeight = ((baseAff + env) / diversityDiv).toInt().coerceAtLeast(1)
            Triple(p, prof, finalWeight)
        }.ifEmpty {
            nonLegPool.mapNotNull { p ->
                val prof = PokemonTaxonomy.classify(p)
                if (!prof.tier.wildAllowed) null else Triple(p, prof, 1)
            }
        }

        val commonPool = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Common") }
            .ifEmpty { scored.filter { it.second.stage <= 2 } }
            .ifEmpty { scored }
        val uncommonPool = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Uncommon") }
            .ifEmpty { scored.filter { it.second.tier != EcologicalTier.PSEUDO_APEX } }
            .ifEmpty { scored }
        val rarePool = scored.filter { PokemonTaxonomy.isAllowedInSlot(it.second, biome, tileDifficulty, "Rare") }
            .ifEmpty { scored.filter { tileDifficulty >= 0.72f || it.second.tier != EcologicalTier.PSEUDO_APEX } }
            .ifEmpty { scored }

        var rng = BattleRngState(seed)
        val usedIds = HashSet<Int>()
        val usedFamilies = HashSet<Int>()
        val roleCounts = HashMap<EcologicalRole, Int>()

        fun pick(cands: List<Triple<PokemonSummary, SpeciesProfile, Int>>, count: Int): List<PokemonSummary> {
            val avail = cands.filter { it.first.id !in usedIds && it.second.familyRoot !in usedFamilies }.toMutableList()
            val out = ArrayList<PokemonSummary>(count)
            repeat(count) {
                val eligible = avail.filter {
                    it.first.id !in usedIds &&
                        it.second.familyRoot !in usedFamilies &&
                        (roleCounts[it.second.role] ?: 0) < it.second.role.maxPerZone
                }.ifEmpty {
                    avail.filter { it.first.id !in usedIds && it.second.familyRoot !in usedFamilies }
                }
                if (eligible.isEmpty()) return@repeat
                val total = eligible.sumOf { it.third.coerceAtLeast(1) }
                val (r, next) = rng.nextInt(total)
                rng = next
                var acc = 0
                var chosen = eligible.first()
                for (item in eligible) {
                    acc += item.third.coerceAtLeast(1)
                    if (r < acc) { chosen = item; break }
                }
                out.add(chosen.first)
                usedIds.add(chosen.first.id)
                usedFamilies.add(chosen.second.familyRoot)
                roleCounts[chosen.second.role] = (roleCounts[chosen.second.role] ?: 0) + 1
                globalUsage[chosen.first.id] = (globalUsage[chosen.first.id] ?: 0) + 1
                avail.removeAll { it.second.familyRoot == chosen.second.familyRoot }
            }
            return out
        }

        val common = pick(commonPool, 4)
        val uncommon = pick(uncommonPool, 3)
        val rare = pick(rarePool, 2)
        return Triple(common, uncommon, rare)
    }

    private fun pickZoneName(
        biome: TtrpgBiome,
        seed: Long,
        used: MutableSet<String>,
        fallbackIndex: Int
    ): String {
        val prefixes = when (biome) {
            TtrpgBiome.DEEP_OCEAN -> listOf("Abyssal", "Siren", "Leviathan", "Twilight", "Trench", "Cobalt")
            TtrpgBiome.COASTAL_SEA -> listOf("Cerulean", "Sapphire", "Tidebreak", "Coral", "Spray", "Gull")
            TtrpgBiome.BEACH_COAST -> listOf("Sunlit", "Shell", "Driftwood", "Pearl", "Sandbar", "Seabreeze")
            TtrpgBiome.GRASSLAND -> listOf("Verdant", "Clover", "Windy", "Bramble", "Meadow", "Golden")
            TtrpgBiome.MEADOW_FLOWER -> listOf("Petal", "Blossom", "Saffron", "Nectar", "Honey", "Dawn")
            TtrpgBiome.TEMPERATE_FOREST -> listOf("Mossbough", "Oakshade", "Fernwood", "Elder", "Briar", "Silverleaf")
            TtrpgBiome.JUNGLE -> listOf("Emerald", "Canopy", "Monsoon", "Jade", "Vine", "Orchid")
            TtrpgBiome.SWAMP_MARSH -> listOf("Mire", "Bogwillow", "Fen", "Reed", "Gloom", "Silt")
            TtrpgBiome.DESERT_DUNES -> listOf("Amberfall", "Mirage", "Scorpion", "Sirocco", "Ochre", "Sunburn")
            TtrpgBiome.BADLANDS_CANYON -> listOf("Redcrest", "Copper", "Cinder", "Basalt", "Iron", "Ravine")
            TtrpgBiome.HIGHLAND_HILLS -> listOf("Heather", "Gale", "Kestrel", "Breeze", "Thistle", "Upland")
            TtrpgBiome.MOUNTAIN_PEAK -> listOf("Skywall", "Granite", "Crag", "Eagle", "Titan", "Stormcrown")
            TtrpgBiome.VOLCANIC_CALDERA -> listOf("Brimstone", "Ember", "Magma", "Obsidian", "Ash", "Pyre")
            TtrpgBiome.TUNDRA -> listOf("Rime", "Frost", "Perma", "Glacier", "Tundra", "Whiteout")
            TtrpgBiome.SNOW_ALPINE -> listOf("Crystal", "Starfrost", "Avalanche", "Icicle", "Silver", "Winter")
            TtrpgBiome.ANCIENT_RUINS -> listOf("Relic", "Sunken", "Runic", "Echo", "Solstice", "Obelisk")
            TtrpgBiome.URBAN_METRO -> listOf("Central", "Harborview", "Civic", "Arcade", "Foundry", "Midtown")
            TtrpgBiome.FRESHWATER_LAKE -> listOf("Mirror", "Willow", "Loon", "Clearwater", "Ripple", "Silver")
            TtrpgBiome.VICTORY_PASS -> listOf("Champion", "Valor", "Ascent", "Apex", "Crown", "Bastion")
            TtrpgBiome.HARBOR_PIER -> listOf("Anchor", "Beacon", "Slipway", "Salt", "Mariner", "Jetty")
        }
        val suffixes = when (biome) {
            TtrpgBiome.DEEP_OCEAN -> listOf("Deep", "Expanse", "Basin", "Reaches")
            TtrpgBiome.COASTAL_SEA -> listOf("Shoals", "Strait", "Sound", "Channel")
            TtrpgBiome.BEACH_COAST -> listOf("Strand", "Cove", "Sands", "Shore")
            TtrpgBiome.GRASSLAND -> listOf("Plains", "Steppe", "Fields", "Downs")
            TtrpgBiome.MEADOW_FLOWER -> listOf("Meadow", "Glade", "Gardens", "Flats")
            TtrpgBiome.TEMPERATE_FOREST -> listOf("Grove", "Woods", "Thicket", "Timber")
            TtrpgBiome.JUNGLE -> listOf("Wilds", "Rainforest", "Basin", "Tangle")
            TtrpgBiome.SWAMP_MARSH -> listOf("Marsh", "Bayou", "Bog", "Wetlands")
            TtrpgBiome.DESERT_DUNES -> listOf("Dunes", "Wastes", "Erg", "Desert")
            TtrpgBiome.BADLANDS_CANYON -> listOf("Mesa", "Canyon", "Gorge", "Buttes")
            TtrpgBiome.HIGHLAND_HILLS -> listOf("Hills", "Moor", "Ridge", "Highlands")
            TtrpgBiome.MOUNTAIN_PEAK -> listOf("Peaks", "Spires", "Summit", "Range")
            TtrpgBiome.VOLCANIC_CALDERA -> listOf("Caldera", "Vent", "Slopes", "Crater")
            TtrpgBiome.TUNDRA -> listOf("Barrens", "Drift", "Flat", "Reach")
            TtrpgBiome.SNOW_ALPINE -> listOf("Pass", "Heights", "Alpine", "Glacier")
            TtrpgBiome.ANCIENT_RUINS -> listOf("Ruins", "Sanctum", "Vaults", "Remnant")
            TtrpgBiome.URBAN_METRO -> listOf("District", "Quarter", "Ward", "Block")
            TtrpgBiome.FRESHWATER_LAKE -> listOf("Lake", "Pool", "Mere", "Lagoon")
            TtrpgBiome.VICTORY_PASS -> listOf("Trail", "Road", "Gate", "Steps")
            TtrpgBiome.HARBOR_PIER -> listOf("Wharf", "Quay", "Pier", "Docks")
        }
        var rng = BattleRngState(seed)
        repeat(8) {
            val (pi, n1) = rng.nextInt(prefixes.size)
            val (si, n2) = rng.nextInt(suffixes.size)
            rng = n2
            val candidate = "${prefixes[pi]} ${suffixes[si]}"
            if (used.add(candidate)) return candidate
        }
        val fallback = "${prefixes[fallbackIndex % prefixes.size]} ${suffixes[(fallbackIndex / prefixes.size) % suffixes.size]} ${fallbackIndex + 1}"
        used.add(fallback)
        return fallback
    }
}

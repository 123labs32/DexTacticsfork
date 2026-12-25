package com.example.domain

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Ultra-fast, pure-Kotlin procedural World Atlas & authentic Pokémon region generator.
 *
 * Pipeline:
 * 1. Architectural landmass silhouette mask (Peninsula, Twin Islands, Crescent Bay,
 *    Highland Spine, Atoll Ring, Inland Sea) + domain-warped fBm elevation
 * 2. Coastline smoothing pass + organic satellite islets
 * 3. Latitude + elevation lapse-rate temperature & prevailing-wind rainshadow moisture
 * 4. Inland freshwater lakes + downhill hydrological river tracing
 * 5. Whittaker biome classification (including Inland Lake, Victory Road & Harbor Pier)
 * 6. Authentic Pokémon naming culture per region (Kanto/Johto/Hoenn-Sinnoh/Unova/Kalos/Galar-Paldea)
 * 7. Multi-tile Cities, Towns, Timber Harbor Piers, Victory Road pass, Gyms, League, Dungeons,
 *    Hidden Legendary Shrines & Roaming Sightings
 * 8. Kruskal's MST + relaxed loop road network emitting numbered Route & Sea Route anchors
 */
object WorldAtlasGenerator {

    private val octaveCos = floatArrayOf(cos(0f), cos(0.37f), cos(0.74f), cos(1.11f))
    private val octaveSin = floatArrayOf(sin(0f), sin(0.37f), sin(0.74f), sin(1.11f))
    private val cardinalDirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

    fun generateWorld(
        config: TtrpgWorldConfig,
        allPokemon: List<PokemonSummary> = emptyList()
    ): TtrpgWorld {
        val count = config.regionCount.coerceIn(2, 6)
        val worldId = "world_${config.seed.toULong().toString(16)}"
        var rng = BattleRngState(config.seed)

        val cultures = WorldNamingEngine.pickCulturesForWorld(count, config.preferredNamingCulture, rng)
            .let { (list, next) -> rng = next; list }
        val silhouettes = pickSilhouettes(count, rng).let { (list, next) -> rng = next; list }
        val climateOrder = pickClimates(count, rng).let { (list, next) -> rng = next; list }
        val atlasCoords = layoutAtlasRegions(count, rng).let { (coords, next) -> rng = next; coords }

        val usedRegionNames = mutableSetOf<String>()
        val usedLegendaries = mutableSetOf<Int>()
        val usedRoamers = mutableSetOf<Int>()

        val regions = ArrayList<TtrpgRegion>(count)
        val pins = ArrayList<TtrpgPin>(count * 12)

        for (i in 0 until count) {
            val (rSeedRaw, nextSeedRng) = rng.nextInt(Int.MAX_VALUE)
            rng = nextSeedRng
            val rSeed = config.seed xor ((rSeedRaw.toLong() + 1L) * 0x9E3779B97F4A7C15UL.toLong())
            val culture = cultures[i]
            val rName = WorldNamingEngine.regionName(culture, usedRegionNames, rng).let { (n, next) ->
                rng = next
                usedRegionNames += n
                n
            }
            val (minLv, maxLv) = levelBandForRegion(i, count)
            val regionId = "${worldId}_r$i"
            val (ax, ay) = atlasCoords[i]

            val (region, regionPins) = generateRegion(
                regionId = regionId,
                worldId = worldId,
                orderIndex = i,
                name = rName,
                seed = rSeed,
                size = config.sizePreset,
                climate = climateOrder[i],
                culture = culture,
                silhouette = silhouettes[i],
                minLevel = minLv,
                maxLevel = maxLv,
                atlasX = ax,
                atlasY = ay,
                allowedGens = config.allowedGenerations,
                shrineCount = 0,
                roamingCount = 0,
                includeUrban = config.includeUrban,
                allPokemon = allPokemon,
                usedLegendaries = usedLegendaries,
                usedRoamers = usedRoamers
            )
            regions += region
            pins += regionPins
        }

        // Complete Legendary & Mythical Pantheon Sets (zero split trios/duos/quartets!)
        val pantheonPins = LegendaryPantheonEngine.placeWorldPantheonSets(
            regions = regions,
            existingPins = pins,
            allowedGens = config.allowedGenerations.ifEmpty { (1..9).toSet() },
            shrineDensity = config.shrineDensity,
            seed = config.seed,
            allPokemon = allPokemon
        )
        pins += pantheonPins

        val links = buildAtlasLinks(regions)
        val now = System.currentTimeMillis()
        return TtrpgWorld(
            id = worldId,
            name = config.worldName.trim().ifBlank { "${regions.first().name} Atlas" },
            seed = config.seed,
            sizePreset = config.sizePreset,
            allowedGenerations = config.allowedGenerations.ifEmpty { (1..9).toSet() },
            gmNotes = "Seed ${config.seed}. ${regions.size} regions. Toggle GM View for shrines & roamers.",
            createdAt = now,
            updatedAt = now,
            regions = regions,
            links = links,
            pins = pins
        )
    }

    /**
     * Generates a playable TtrpgWorld with a strict 1:1 mapping to every landmass on the planet:
     * EVERY PlanetaryRegion (continent, island, archipelago, or solitary atoll) gets its own
     * tile map, climate, routes, towns, ports, gyms, dungeons, and pins.
     */
    fun generateWorldFromPlanet(
        atlas: PlanetaryAtlas,
        config: TtrpgWorldConfig,
        allPokemon: List<PokemonSummary> = emptyList()
    ): TtrpgWorld {
        if (atlas.regions.isEmpty()) return generateWorld(config, allPokemon)
        val worldId = "world_${config.seed.toULong().toString(16)}"
        var rng = BattleRngState(config.seed)
        val ordered = atlas.regions.sortedBy { it.regionId }
        val count = ordered.size
        val cultures = WorldNamingEngine.pickCulturesForWorld(count, config.preferredNamingCulture, rng)
            .let { (list, next) -> rng = next; list }
        val usedLegendaries = mutableSetOf<Int>()
        val usedRoamers = mutableSetOf<Int>()
        val regions = ArrayList<TtrpgRegion>(count)
        val pins = ArrayList<TtrpgPin>(count * 10)
        val regionIdByNumeric = HashMap<Short, String>(count)

        val maxArea = ordered.maxOfOrNull { it.areaWeight }?.coerceAtLeast(0.01f) ?: 1f
        for (i in ordered.indices) {
            val pr = ordered[i]
            val rSeed = config.seed xor ((pr.regionId.toLong() + 1L) * 0x9E3779B97F4A7C15UL.toLong())
            val climate = when (pr.dominantBiome) {
                TtrpgBiome.SNOW_ALPINE, TtrpgBiome.TUNDRA -> RegionClimateBias.ALPINE
                TtrpgBiome.JUNGLE, TtrpgBiome.SWAMP_MARSH -> RegionClimateBias.TROPICAL
                TtrpgBiome.DESERT_DUNES, TtrpgBiome.BADLANDS_CANYON -> RegionClimateBias.ARID
                TtrpgBiome.VOLCANIC_CALDERA -> RegionClimateBias.VOLCANIC
                TtrpgBiome.BEACH_COAST, TtrpgBiome.COASTAL_SEA, TtrpgBiome.DEEP_OCEAN -> RegionClimateBias.ARCHIPELAGO
                else -> if (pr.tier == PlanetaryRegionTier.ARCHIPELAGO) RegionClimateBias.ARCHIPELAGO else RegionClimateBias.TEMPERATE
            }
            val silhouette = when (pr.tier) {
                PlanetaryRegionTier.ARCHIPELAGO -> RegionSilhouette.ATOLL_RING
                PlanetaryRegionTier.ISLAND -> if (i % 2 == 0) RegionSilhouette.TWIN_ISLANDS else RegionSilhouette.CRESCENT_BAY
                PlanetaryRegionTier.CONTINENT -> when (i % 4) {
                    0 -> RegionSilhouette.CONTINENT_PENINSULA
                    1 -> RegionSilhouette.HIGHLAND_SPINE
                    2 -> RegionSilhouette.INLAND_SEA
                    else -> RegionSilhouette.CRESCENT_BAY
                }
            }
            val sizePreset = when (pr.tier) {
                PlanetaryRegionTier.CONTINENT -> config.sizePreset
                PlanetaryRegionTier.ISLAND -> when (config.sizePreset) {
                    RegionSizePreset.EPIC -> RegionSizePreset.LARGE
                    RegionSizePreset.LARGE, RegionSizePreset.HUGE -> RegionSizePreset.STANDARD
                    else -> RegionSizePreset.COMPACT
                }
                PlanetaryRegionTier.ARCHIPELAGO -> RegionSizePreset.COMPACT
            }
            val areaFrac = (pr.areaWeight / maxArea).coerceIn(0.05f, 1f)
            val baseLow = when (pr.tier) {
                PlanetaryRegionTier.CONTINENT -> 3 + ((i % 4) * 5)
                PlanetaryRegionTier.ISLAND -> 14 + ((i % 5) * 6)
                PlanetaryRegionTier.ARCHIPELAGO -> 22 + ((i % 5) * 7)
            }.coerceIn(3, 56)
            val baseHigh = (baseLow + 22 + (areaFrac * 24f).toInt()).coerceIn(baseLow + 14, 86)
            val ax = (((pr.anchorCoord.lonDeg + 180f) / 360f)).coerceIn(0.05f, 0.95f)
            val ay = (((90f - pr.anchorCoord.latDeg) / 180f)).coerceIn(0.08f, 0.92f)
            val ttrpgId = "${worldId}_r${pr.regionId - 1}"
            regionIdByNumeric[pr.regionId] = ttrpgId
            val shrines = when (pr.tier) {
                PlanetaryRegionTier.CONTINENT -> config.shrineDensity.coerceIn(1, 3)
                else -> 1
            }
            val roamers = when (pr.tier) {
                PlanetaryRegionTier.CONTINENT -> config.roamingPerRegion.coerceIn(0, 3)
                PlanetaryRegionTier.ISLAND -> min(1, config.roamingPerRegion)
                PlanetaryRegionTier.ARCHIPELAGO -> 0
            }
            val (region, regionPins) = generateRegion(
                regionId = ttrpgId,
                worldId = worldId,
                orderIndex = pr.regionId - 1,
                name = pr.name,
                seed = rSeed,
                size = sizePreset,
                climate = climate,
                culture = cultures[i],
                silhouette = silhouette,
                minLevel = baseLow,
                maxLevel = baseHigh,
                atlasX = ax,
                atlasY = ay,
                allowedGens = config.allowedGenerations,
                shrineCount = 0,
                roamingCount = 0,
                includeUrban = config.includeUrban && pr.tier != PlanetaryRegionTier.ARCHIPELAGO,
                allPokemon = allPokemon,
                usedLegendaries = usedLegendaries,
                usedRoamers = usedRoamers
            )
            regions += region
            pins += regionPins
        }

        // Complete Legendary & Mythical Pantheon Sets across planetary regions
        val pantheonPins = LegendaryPantheonEngine.placeWorldPantheonSets(
            regions = regions,
            existingPins = pins,
            allowedGens = config.allowedGenerations.ifEmpty { (1..9).toSet() },
            shrineDensity = config.shrineDensity,
            seed = config.seed,
            allPokemon = allPokemon
        )
        pins += pantheonPins

        val links = atlas.links.mapNotNull { pl ->
            val from = regionIdByNumeric[pl.fromRegionId] ?: return@mapNotNull null
            val to = regionIdByNumeric[pl.toRegionId] ?: return@mapNotNull null
            val label = if (pl.isAirship) "Air Route" else "Sea Lane"
            TtrpgRegionLink(from, to, "$label (${pl.travelDays}d)")
        }.ifEmpty { buildAtlasLinks(regions) }

        val contCount = ordered.count { it.tier == PlanetaryRegionTier.CONTINENT }
        val islCount = ordered.count { it.tier == PlanetaryRegionTier.ISLAND }
        val archCount = ordered.count { it.tier == PlanetaryRegionTier.ARCHIPELAGO }
        val now = System.currentTimeMillis()
        return TtrpgWorld(
            id = worldId,
            name = config.worldName.trim().ifBlank { "${regions.first().name} Atlas" },
            seed = config.seed,
            sizePreset = config.sizePreset,
            allowedGenerations = config.allowedGenerations.ifEmpty { (1..9).toSet() },
            gmNotes = "Seed ${config.seed}. $contCount continents, $islCount islands, $archCount archipelagos.",
            createdAt = now,
            updatedAt = now,
            regions = regions,
            links = links,
            pins = pins
        )
    }

    /** Normalized 0.0 (Starter Town) .. 1.0 (deep wilderness / Victory Road peak) for level scaling. */
    fun terrainDifficulty(
        region: TtrpgRegion,
        x: Int,
        y: Int,
        starterPin: TtrpgPin? = null
    ): Float {
        val sx = starterPin?.tileX ?: (region.width / 4)
        val sy = starterPin?.tileY ?: (region.height * 3 / 4)
        val maxDist = hypot(region.width.toDouble(), region.height.toDouble()).toFloat().coerceAtLeast(1f)
        val distNorm = (hypot((x - sx).toDouble(), (y - sy).toDouble()).toFloat() / (maxDist * 0.8f)).coerceIn(0f, 1f)
        val elevNorm = (region.elevationAt(x, y) / 100f).coerceIn(0f, 1f)
        val biomeBonus = when (region.biomeAt(x, y)) {
            TtrpgBiome.VICTORY_PASS -> 0.28f
            TtrpgBiome.DEEP_OCEAN, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.ANCIENT_RUINS -> 0.20f
            TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.JUNGLE, TtrpgBiome.DESERT_DUNES -> 0.10f
            TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.URBAN_METRO, TtrpgBiome.HARBOR_PIER -> -0.05f
            else -> 0f
        }
        return (distNorm * 0.72f + elevNorm * 0.20f + biomeBonus).coerceIn(0f, 1f)
    }

    private fun generateRegion(
        regionId: String,
        worldId: String,
        orderIndex: Int,
        name: String,
        seed: Long,
        size: RegionSizePreset,
        climate: RegionClimateBias,
        culture: RegionNamingCulture,
        silhouette: RegionSilhouette,
        minLevel: Int,
        maxLevel: Int,
        atlasX: Float,
        atlasY: Float,
        allowedGens: Set<Int>,
        shrineCount: Int,
        roamingCount: Int,
        includeUrban: Boolean,
        allPokemon: List<PokemonSummary>,
        usedLegendaries: MutableSet<Int>,
        usedRoamers: MutableSet<Int>
    ): Pair<TtrpgRegion, List<TtrpgPin>> {
        val w = size.width
        val h = size.height
        val total = w * h
        val elevFloat = FloatArray(total)
        val elevSmooth = FloatArray(total)
        val elevBytes = ByteArray(total)
        val temp = FloatArray(total)
        val moist = FloatArray(total)
        val rivers = ByteArray(total)
        val roads = ByteArray(total)
        val biomes = ByteArray(total)

        val warpSeed = seed xor 0x517CC1B727220A95L
        val tempSeed = seed xor 0x2545F4914F6CDD1DL
        val moistSeed = seed xor 0x6C62272E07BB0142L
        val ruinSeed = seed xor 0x9E3779B97F4A7C15UL.toLong()
        val seaLevel = if (silhouette == RegionSilhouette.ATOLL_RING || climate == RegionClimateBias.ARCHIPELAGO) 0.42f else 0.34f

        // 1. Silhouette-guided, domain-warped fBm elevation
        val invWm = 1f / (w - 1).coerceAtLeast(1)
        val invHm = 1f / (h - 1).coerceAtLeast(1)
        for (y in 0 until h) {
            val ny = y * invHm
            for (x in 0 until w) {
                val nx = x * invWm
                val wx = fbm(nx * 2.5f, ny * 2.5f, warpSeed, 3) * 0.19f
                val wy = fbm(nx * 2.5f + 4.7f, ny * 2.5f + 1.9f, warpSeed, 3) * 0.19f
                val noise = fbm((nx + wx) * 3.3f, (ny + wy) * 3.3f, seed, 4)
                val mask = silhouetteMask(silhouette, nx, ny)
                val e = (noise * 0.56f + mask * 0.58f - 0.10f).coerceIn(0f, 1f)
                elevFloat[y * w + x] = e
            }
        }

        // 1b. Rugged continental mountain spines, coastal fjords & volcanic caldera chains
        RegionTerrainEnhancer.applyRidgedSpinesAndShelves(
            elev = elevFloat,
            w = w,
            h = h,
            seaLevel = seaLevel,
            seed = seed,
            ridgeNoise = ::fbm
        )
        RegionTerrainEnhancer.applyFjordsAndVolcanicChains(
            elev = elevFloat,
            w = w,
            h = h,
            seaLevel = seaLevel,
            climate = climate,
            seed = seed,
            noise = ::fbm
        )

        // 2. Mild coastline smoothing pass (eliminates speckled 1-tile noise while keeping bays sharp)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                var sum = elevFloat[idx] * 2f
                var weight = 2f
                for ((dx, dy) in cardinalDirs) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx in 0 until w && ny in 0 until h) {
                        sum += elevFloat[ny * w + nx]
                        weight += 1f
                    }
                }
                val s = (sum / weight).coerceIn(0f, 1f)
                elevSmooth[idx] = s
                elevBytes[idx] = (s * 100f).toInt().coerceIn(0, 100).toByte()
            }
        }

        // 3. Temperature & true prevailing-wind rain-shadow moisture field
        for (y in 0 until h) {
            val ny = y * invHm
            val latWarmth = 1f - abs(ny - 0.5f) * 1.4f
            for (x in 0 until w) {
                val nx = x * invWm
                val idx = y * w + x
                val e = elevSmooth[idx]
                val lapse = max(0f, (e - seaLevel) * 0.72f)
                val tn = (fbm(nx * 2.7f, ny * 2.7f, tempSeed, 2) - 0.5f) * 0.22f
                temp[idx] = (latWarmth * 0.74f + 0.22f - lapse + climate.tempShift + tn).coerceIn(0f, 1f)
            }
        }
        val rainShadowMoist = RegionTerrainEnhancer.computeRainShadowMoisture(
            elevSmooth = elevSmooth,
            w = w,
            h = h,
            seaLevel = seaLevel,
            climate = climate,
            seed = seed,
            moistNoise = ::fbm
        )
        System.arraycopy(rainShadowMoist, 0, moist, 0, moist.size)

        // 4. Downhill hydrological river tracing with inland lake basin spillover toward sea
        var rng = BattleRngState(seed xor 0x3C6EF372FE94F82AL)
        RegionTerrainEnhancer.traceHydrologyWithBasins(
            elevSmooth = elevSmooth,
            elevBytes = elevBytes,
            biomes = biomes,
            rivers = rivers,
            w = w,
            h = h,
            seaLevel = seaLevel,
            seed = seed
        )

        // Moisture boost along rivers
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (rivers[y * w + x] > 0) {
                    for (dy in -1..1) for (dx in -1..1) {
                        val nx = x + dx
                        val ny = y + dy
                        if (nx in 0 until w && ny in 0 until h) {
                            val ni = ny * w + nx
                            moist[ni] = (moist[ni] + 0.14f).coerceIn(0f, 1f)
                        }
                    }
                }
            }
        }

        // 5. Whittaker biome lookup
        for (y in 0 until h) {
            val ny = y * invHm
            for (x in 0 until w) {
                val nx = x * invWm
                val idx = y * w + x
                val adjSea = isAdjacentToWater(elevSmooth, w, h, x, y, seaLevel)
                val ruinNoise = fbm(nx * 7.2f, ny * 7.2f, ruinSeed, 2)
                if (biomes[idx] != TtrpgBiome.FRESHWATER_LAKE.id) {
                    biomes[idx] = classifyBiome(elevSmooth[idx], seaLevel, temp[idx], moist[idx], adjSea, climate, ruinNoise).id
                }
            }
        }
        // 5b. Smooth foothill & coastal transition bands for crisp natural relief
        RegionTerrainEnhancer.blendFoothillsAndCoasts(biomes, elevSmooth, w, h, seaLevel)

        // 6. Carve 1–2 scenic inland freshwater lakes
        val lakeCenters = ArrayList<Pair<Int, Int>>()
        val interiorCandidates = ArrayList<Pair<Int, Int>>()
        for (y in 4 until h - 4) {
            for (x in 4 until w - 4) {
                val idx = y * w + x
                val b = TtrpgBiome.fromId(biomes[idx])
                if (!b.isWater && b != TtrpgBiome.BEACH_COAST && elevSmooth[idx] in (seaLevel + 0.06f)..0.62f) {
                    interiorCandidates += x to y
                }
            }
        }
        val targetLakes = when (size) {
            RegionSizePreset.COMPACT -> 1
            RegionSizePreset.STANDARD, RegionSizePreset.LARGE -> 2
            RegionSizePreset.HUGE, RegionSizePreset.EPIC -> 3
        }
        repeat(targetLakes) {
            val pool = interiorCandidates.filter { (x, y) ->
                lakeCenters.all { hypot((it.first - x).toDouble(), (it.second - y).toDouble()) >= 10.0 }
            }
            if (pool.isEmpty()) return@repeat
            val (pick, n1) = rng.nextInt(pool.size)
            rng = n1
            val (lx, ly) = pool[pick]
            lakeCenters += lx to ly
            val rx = 2.0f
            val ry = 1.6f
            for (dy in -2..2) for (dx in -2..2) {
                val nx = lx + dx
                val ny = ly + dy
                if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                    val d = (dx * dx) / (rx * rx) + (dy * dy) / (ry * ry)
                    val ni = ny * w + nx
                    if (d <= 1.0f && !TtrpgBiome.fromId(biomes[ni]).isWater) {
                        biomes[ni] = TtrpgBiome.FRESHWATER_LAKE.id
                        elevBytes[ni] = ((seaLevel + 0.02f) * 100f).toInt().toByte()
                    }
                }
            }
        }

        // Collect valid land & coastal tiles
        val landTiles = ArrayList<Pair<Int, Int>>()
        val coastTiles = ArrayList<Pair<Int, Int>>()
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val b = TtrpgBiome.fromId(biomes[y * w + x])
                if (!b.isWater) {
                    landTiles += x to y
                    if (b == TtrpgBiome.BEACH_COAST || isAdjacentToWater(elevSmooth, w, h, x, y, seaLevel)) {
                        coastTiles += x to y
                    }
                }
            }
        }
        if (landTiles.size < 16) {
            val cx = w / 2
            val cy = h / 2
            for (dy in -4..4) for (dx in -4..4) {
                val nx = (cx + dx).coerceIn(1, w - 2)
                val ny = (cy + dy).coerceIn(1, h - 2)
                val idx = ny * w + nx
                biomes[idx] = TtrpgBiome.GRASSLAND.id
                elevBytes[idx] = 48
                landTiles += nx to ny
            }
        }

        // 7. Authentic Pokémon POIs, multi-tile towns/harbors & Victory Road
        val pins = ArrayList<TtrpgPin>()
        val usedNames = mutableSetOf<String>()
        val minPoiDist = (min(w, h) / 6.0).coerceAtLeast(4.5)
        var pinSeq = 0
        fun nextPinId() = "${regionId}_p${pinSeq++}"

        fun pickSpread(
            candidates: List<Pair<Int, Int>>,
            spacing: Double,
            fallback: List<Pair<Int, Int>> = landTiles
        ): Pair<Int, Int>? {
            val pool = candidates.ifEmpty { fallback }
            val filtered = pool.filter { (x, y) ->
                pins.all { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) >= spacing }
            }.ifEmpty {
                pool.filter { (x, y) ->
                    pins.all { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) >= spacing * 0.55 }
                }
            }.ifEmpty { pool }
            if (filtered.isEmpty()) return null
            val (idx, next) = rng.nextInt(filtered.size)
            rng = next
            return filtered[idx]
        }

        // Starter Town (tidy 2x2 patch)
        val starterCand = landTiles.filter { (x, y) ->
            TtrpgBiome.fromId(biomes[y * w + x]) in setOf(TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER)
        }.filter { (x, y) -> x < w * 0.55 && y > h * 0.42 }
        val starterCoord = pickSpread(starterCand, minPoiDist) ?: landTiles.first()
        val starterName = WorldNamingEngine.starterTown(culture, usedNames, rng).let { (s, n) ->
            rng = n; usedNames += s; s
        }
        if (includeUrban) stampSettlement(biomes, w, h, starterCoord.first, starterCoord.second, largeCity = false)
        val starterPin = TtrpgPin(
            id = nextPinId(),
            regionId = regionId,
            tileX = starterCoord.first,
            tileY = starterCoord.second,
            category = TtrpgPinCategory.TOWN,
            title = starterName,
            recommendedLevel = minLevel,
            note = "Hometown & Professor's Lab. Trainers depart onto Route ${routeBaseFor(orderIndex)}.",
            discovered = true
        )
        pins += starterPin

        // Coastal Ferry Ports with real timber Harbor Piers extending over sea!
        val portCount = if (size == RegionSizePreset.EPIC && coastTiles.size >= 28) 3
            else if (coastTiles.size >= 14) 2
            else if (coastTiles.isNotEmpty()) 1
            else 0
        repeat(portCount) {
            val c = pickSpread(coastTiles, minPoiDist * 1.1) ?: return@repeat
            val pName = WorldNamingEngine.port(culture, usedNames, rng).let { (s, n) ->
                rng = n; usedNames += s; s
            }
            stampHarborPier(biomes, w, h, c.first, c.second)
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.PORT,
                title = pName,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel),
                note = "Bustling harbor pier linking regional sea routes and inter-region ferries.",
                discovered = true
            )
        }

        // Major Multi-Tile Cities (1..3)
        val cityCount = when (size) {
            RegionSizePreset.COMPACT -> 1
            RegionSizePreset.STANDARD, RegionSizePreset.LARGE -> 2
            RegionSizePreset.HUGE, RegionSizePreset.EPIC -> 3
        }
        repeat(cityCount) {
            val cCand = landTiles.filter { (x, y) ->
                TtrpgBiome.fromId(biomes[y * w + x]) in setOf(
                    TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.BEACH_COAST
                )
            }
            val c = pickSpread(cCand, minPoiDist * 1.05) ?: return@repeat
            val cName = WorldNamingEngine.city(culture, usedNames, rng).let { (s, n) ->
                rng = n; usedNames += s; s
            }
            if (includeUrban) stampSettlement(biomes, w, h, c.first, c.second, largeCity = true)
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.CITY,
                title = cName,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel),
                note = "Regional hub with Pokémon Center, Poké Mart, Department Store, and Move Tutor.",
                discovered = true
            )
        }

        // Biome-matched Gyms (3..6) with authentic names
        val gymCount = when (size) {
            RegionSizePreset.COMPACT -> 3
            RegionSizePreset.STANDARD -> 4
            RegionSizePreset.LARGE -> 5
            RegionSizePreset.HUGE, RegionSizePreset.EPIC -> 6
        }
        val usedGymTypes = mutableSetOf<PokeType>()
        repeat(gymCount) {
            val c = pickSpread(landTiles, minPoiDist) ?: return@repeat
            val biome = TtrpgBiome.fromId(biomes[c.second * w + c.first])
            val gymType = preferredGymType(biome, usedGymTypes, rng).let { (t, n) ->
                rng = n; usedGymTypes += t; t
            }
            val gTitle = WorldNamingEngine.gymName(culture, gymType, rng).let { (s, n) -> rng = n; s }
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.GYM,
                title = gTitle,
                specialtyType = gymType,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel).coerceAtLeast(minLevel + 4),
                note = "${gymType.displayName}-type Gym Leader near ${biome.displayName}.",
                discovered = true
            )
        }

        // Pokémon League & Victory Road pass
        val leagueCoord = landTiles
            .filter { (x, y) -> pins.all { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) >= minPoiDist * 0.8 } }
            .ifEmpty { landTiles }
            .maxByOrNull { (x, y) -> hypot((x - starterPin.tileX).toDouble(), (y - starterPin.tileY).toDouble()) }
        var leaguePin: TtrpgPin? = null
        if (leagueCoord != null) {
            // Stamp elevated Victory Road stone approach surrounding the League peak
            stampVictoryApproach(biomes, elevBytes, w, h, leagueCoord.first, leagueCoord.second)
            val lp = TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = leagueCoord.first,
                tileY = leagueCoord.second,
                category = TtrpgPinCategory.LEAGUE,
                title = "$name League",
                recommendedLevel = maxLevel.coerceAtLeast(minLevel + 14),
                note = "Elite Four & Champion citadel perched above Victory Road.",
                discovered = true
            )
            leaguePin = lp
            pins += lp
        }

        // Authentic Dungeons (Caves, Mines, Woods, Mt. Peaks) (2..4)
        val dungeonCount = when (size) {
            RegionSizePreset.COMPACT -> 2
            RegionSizePreset.STANDARD, RegionSizePreset.LARGE -> 3
            RegionSizePreset.HUGE, RegionSizePreset.EPIC -> 4
        }
        val dungeonCand = landTiles.filter { (x, y) ->
            TtrpgBiome.fromId(biomes[y * w + x]) in setOf(
                TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.VOLCANIC_CALDERA,
                TtrpgBiome.SWAMP_MARSH, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.JUNGLE
            )
        }
        repeat(dungeonCount) {
            val c = pickSpread(dungeonCand, minPoiDist * 0.9) ?: return@repeat
            val biome = TtrpgBiome.fromId(biomes[c.second * w + c.first])
            val dName = WorldNamingEngine.dungeon(culture, biome, usedNames, rng).let { (s, n) ->
                rng = n; usedNames += s; s
            }
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.DUNGEON,
                title = dName,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel),
                note = "Notable ${biome.displayName.lowercase()} landmark with rare encounters and hidden items.",
                discovered = true
            )
        }

        // Hidden Legendary Shrines (GM secret by default)
        val shrineCand = landTiles.filter { (x, y) ->
            TtrpgBiome.fromId(biomes[y * w + x]) in setOf(
                TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.VOLCANIC_CALDERA,
                TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.JUNGLE, TtrpgBiome.TUNDRA, TtrpgBiome.DESERT_DUNES
            )
        }
        repeat(shrineCount) {
            val c = pickSpread(shrineCand, minPoiDist * 0.85) ?: return@repeat
            val biome = TtrpgBiome.fromId(biomes[c.second * w + c.first])
            val (guardian, nextR) = PokemonEcologyEngine.pickShrineLegendary(
                allPokemon = allPokemon,
                biome = biome,
                allowedGens = allowedGens,
                excludeIds = usedLegendaries,
                rng = rng
            )
            rng = nextR
            usedLegendaries += guardian.id
            val sName = WorldNamingEngine.shrine(culture, usedNames, rng).let { (s, n) ->
                rng = n; usedNames += s; s
            }
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.SHRINE,
                title = sName,
                specialtyType = guardian.types.firstOrNull(),
                recommendedLevel = (maxLevel + 6).coerceIn(50, 85),
                linkedPokemonIds = listOf(guardian.id),
                note = "Hidden legendary site of ${guardian.displayName} (Lv ${(maxLevel + 6).coerceIn(50, 85)}). Secret from Player View.",
                discovered = false
            )
        }

        // Hidden Roaming Sightings (cross-excluded from shrines, never raw #ID names)
        val roamerPool = PokemonEcologyEngine.roamingIconicIds.filter {
            PokemonEcologyEngine.generationOf(it) in allowedGens && it !in usedLegendaries
        }.ifEmpty {
            PokemonEcologyEngine.roamingIconicIds.filter { PokemonEcologyEngine.generationOf(it) in allowedGens }
        }.ifEmpty { PokemonEcologyEngine.roamingIconicIds.toList() }
        repeat(roamingCount) {
            val c = pickSpread(landTiles, minPoiDist * 0.75) ?: return@repeat
            val avail = roamerPool.filter { it !in usedRoamers && it !in usedLegendaries }.ifEmpty { roamerPool }
            val (pickIdx, nextR) = rng.nextInt(avail.size)
            rng = nextR
            val roamerId = avail[pickIdx]
            usedRoamers += roamerId
            val display = PokemonTaxonomy.curatedName(roamerId, allPokemon.firstOrNull { it.id == roamerId }?.displayName)
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.ROAMING,
                title = "$display Sighting",
                recommendedLevel = ((minLevel + maxLevel) / 2 + 8).coerceIn(40, 75),
                linkedPokemonIds = listOf(roamerId),
                note = "Roaming Pokémon sighting ($display). Shifts route after each battle day.",
                discovered = false
            )
        }

        // Optional scenic named lake marker on first inland lake
        lakeCenters.firstOrNull()?.let { (lx, ly) ->
            val lName = WorldNamingEngine.lakeName(culture, usedNames, rng).let { (s, n) ->
                rng = n; usedNames += s; s
            }
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = lx,
                tileY = ly,
                category = TtrpgPinCategory.CAMP,
                title = lName,
                recommendedLevel = scaledLevel(starterPin, lx to ly, w, h, minLevel, maxLevel),
                note = "Clear freshwater lake famous for fishing spots and calm camp sites.",
                discovered = true
            )
        }

        // 8. Route / Road Network with Numbered Route & Sea Route Plaques
        val routeLabels = ArrayList<TtrpgRouteLabel>()
        val roadNodes = pins.filter {
            it.category in setOf(
                TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT,
                TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE, TtrpgPinCategory.DUNGEON
            )
        }
        if (roadNodes.size >= 2) {
            val baseRouteNum = routeBaseFor(orderIndex)
            var nextNum = baseRouteNum
            val baseEdges = computeRouteEdges(roadNodes).toMutableList()
            // Add a strategic circuit loop shortcut / mountain pass connecting two far towns or ports
            if (roadNodes.size >= 4) {
                val settlements = roadNodes.filter {
                    it.category in setOf(TtrpgPinCategory.CITY, TtrpgPinCategory.TOWN, TtrpgPinCategory.PORT, TtrpgPinCategory.GYM)
                }
                if (settlements.size >= 3) {
                    val existingPairs = baseEdges.mapTo(HashSet()) { (a, b) ->
                        if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
                    }
                    var bestLoop: Pair<TtrpgPin, TtrpgPin>? = null
                    var bestDist = Double.MAX_VALUE
                    for (i in settlements.indices) {
                        for (j in i + 1 until settlements.size) {
                            val pa = settlements[i]
                            val pb = settlements[j]
                            val key = if (pa.id < pb.id) "${pa.id}|${pb.id}" else "${pb.id}|${pa.id}"
                            if (key in existingPairs) continue
                            val d = hypot((pa.tileX - pb.tileX).toDouble(), (pa.tileY - pb.tileY).toDouble())
                            if (d in (minOf(w, h) * 0.22)..(minOf(w, h) * 0.65) && d < bestDist) {
                                bestDist = d
                                bestLoop = pa to pb
                            }
                        }
                    }
                    bestLoop?.let { baseEdges.add(it) }
                }
            }
            val edges = baseEdges
            edges.forEach { (a, b) ->
                val isVictoryLink = leaguePin != null && (a.id == leaguePin.id || b.id == leaguePin.id)
                val path = RegionTerrainEnhancer.carveWeightedRoute(
                    roads = roads,
                    biomes = biomes,
                    elevBytes = elevBytes,
                    w = w,
                    h = h,
                    sx = a.tileX,
                    sy = a.tileY,
                    tx = b.tileX,
                    ty = b.tileY,
                    paintVictoryStone = isVictoryLink,
                    rivers = rivers
                ).ifEmpty {
                    carveRoute(
                        roads = roads,
                        biomes = biomes,
                        w = w,
                        h = h,
                        sx = a.tileX,
                        sy = a.tileY,
                        tx = b.tileX,
                        ty = b.tileY,
                        paintVictoryStone = isVictoryLink
                    )
                }
                if (path.size >= 4) {
                    val mid = path[path.size / 2]
                    val waterSteps = path.count { (px, py) -> TtrpgBiome.fromId(biomes[py * w + px]).isWater }
                    val isSea = waterSteps > path.size * 0.45
                    val num = nextNum++
                    val label = when {
                        isVictoryLink -> "Victory Rd"
                        isSea -> "Sea Route $num"
                        else -> "Route $num"
                    }
                    // Keep route plaques uncluttered from overlapping each other
                    if (routeLabels.all { hypot((it.tileX - mid.first).toDouble(), (it.tileY - mid.second).toDouble()) >= 4.5 }) {
                        routeLabels += TtrpgRouteLabel(num, label, isSea, mid.first, mid.second)
                    }
                }
            }
        }

        // 9. Attach deterministic Gym Leader, Champion, and Town Service dossiers
        val enrichedPins = pins.map { pin ->
            val dossier = LocationLoreEngine.buildDossierForPin(
                pin = pin,
                culture = culture,
                regionSeed = seed,
                allPokemon = allPokemon,
                allowedGens = allowedGens
            )
            if (dossier != null) pin.copy(dossier = dossier) else pin
        }

        // 10. Initialize Party Token at Starter Town & auto-reveal opening exploration frontier
        val startX = starterPin.tileX
        val startY = starterPin.tileY
        var initialFog = FogMask.paintCircle(
            source = FogMask.allHidden(total),
            width = w,
            height = h,
            centerX = startX,
            centerY = startY,
            radius = 5,
            reveal = true
        )
        // Also reveal the nearest settlement so the player immediately sees their first destination
        enrichedPins
            .filter { it.category in setOf(TtrpgPinCategory.CITY, TtrpgPinCategory.GYM, TtrpgPinCategory.PORT) }
            .minByOrNull { hypot((it.tileX - startX).toDouble(), (it.tileY - startY).toDouble()) }
            ?.let { firstDest ->
                initialFog = FogMask.paintCircle(initialFog, w, h, firstDest.tileX, firstDest.tileY, radius = 3, reveal = true)
            }

        val region = TtrpgRegion(
            id = regionId,
            worldId = worldId,
            orderIndex = orderIndex,
            name = name,
            seed = seed,
            width = w,
            height = h,
            climate = climate,
            minLevel = minLevel,
            maxLevel = maxLevel,
            atlasX = atlasX,
            atlasY = atlasY,
            biomes = biomes,
            elevations = elevBytes,
            rivers = rivers,
            roads = roads,
            namingCulture = culture,
            silhouette = silhouette,
            routeLabels = routeLabels,
            fogOfWar = initialFog,
            partyX = startX,
            partyY = startY
        )
        return region to enrichedPins
    }

    private fun silhouetteMask(silhouette: RegionSilhouette, nx: Float, ny: Float): Float {
        val dx = (nx - 0.5f) * 2f
        val dy = (ny - 0.5f) * 2f
        val dist = sqrt(dx * dx + dy * dy)
        return when (silhouette) {
            RegionSilhouette.CONTINENT_PENINSULA -> {
                val base = (1f - dist * 0.96f).coerceIn(0f, 1f)
                val bay = 0.28f * kotlin.math.exp(-(((nx - 0.65f) * (nx - 0.65f) + (ny - 0.72f) * (ny - 0.72f)) * 18f))
                (base - bay).coerceIn(0f, 1f)
            }
            RegionSilhouette.TWIN_ISLANDS -> {
                val left = 1f - hypot((nx - 0.31f) * 2.4f, (ny - 0.54f) * 1.9f)
                val right = 1f - hypot((nx - 0.71f) * 2.4f, (ny - 0.44f) * 1.9f)
                max(left, right).coerceIn(0f, 1f)
            }
            RegionSilhouette.CRESCENT_BAY -> {
                val outer = (1f - dist * 0.95f).coerceIn(0f, 1f)
                val cove = (1f - hypot((nx - 0.52f) * 2.9f, (ny - 0.68f) * 2.9f)).coerceIn(0f, 1f)
                (outer - cove * 0.78f).coerceIn(0f, 1f)
            }
            RegionSilhouette.HIGHLAND_SPINE -> {
                val ridge = 1f - abs((nx - 0.5f) * 1.95f + (ny - 0.5f) * 0.75f)
                val taper = (1f - dist * 0.85f).coerceIn(0f, 1f)
                (ridge * 0.65f + taper * 0.45f).coerceIn(0f, 1f)
            }
            RegionSilhouette.ATOLL_RING -> {
                val ring = (1f - abs(dist - 0.54f) * 2.6f).coerceIn(0f, 1f)
                val island = (1f - hypot((nx - 0.5f) * 5.2f, (ny - 0.5f) * 5.2f)).coerceIn(0f, 1f) * 0.45f
                max(ring, island)
            }
            RegionSilhouette.INLAND_SEA -> {
                val land = (1f - dist * 0.82f).coerceIn(0f, 1f)
                val sea = (1f - hypot((nx - 0.5f) * 3.1f, (ny - 0.52f) * 3.3f)).coerceIn(0f, 1f)
                (land - sea * 0.68f).coerceIn(0f, 1f)
            }
        }
    }

    private fun stampSettlement(biomes: ByteArray, w: Int, h: Int, cx: Int, cy: Int, largeCity: Boolean) {
        val offsets = if (largeCity) {
            listOf(0 to 0, 1 to 0, -1 to 0, 0 to 1, 1 to 1, 0 to -1)
        } else {
            listOf(0 to 0, 1 to 0, 0 to 1)
        }
        offsets.forEach { (dx, dy) ->
            val nx = cx + dx
            val ny = cy + dy
            if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                if (!TtrpgBiome.fromId(biomes[ny * w + nx]).isWater) {
                    biomes[ny * w + nx] = TtrpgBiome.URBAN_METRO.id
                }
            }
        }
    }

    private fun stampHarborPier(biomes: ByteArray, w: Int, h: Int, cx: Int, cy: Int) {
        for ((dx, dy) in cardinalDirs) {
            val nx = cx + dx
            val ny = cy + dy
            if (nx in 1 until w - 1 && ny in 1 until h - 1 && TtrpgBiome.fromId(biomes[ny * w + nx]).isWater) {
                biomes[ny * w + nx] = TtrpgBiome.HARBOR_PIER.id
                val nx2 = nx + dx
                val ny2 = ny + dy
                if (nx2 in 1 until w - 1 && ny2 in 1 until h - 1 && TtrpgBiome.fromId(biomes[ny2 * w + nx2]).isWater) {
                    biomes[ny2 * w + nx2] = TtrpgBiome.HARBOR_PIER.id
                }
                break
            }
        }
    }

    private fun stampVictoryApproach(biomes: ByteArray, elevBytes: ByteArray, w: Int, h: Int, cx: Int, cy: Int) {
        for (dy in -1..1) for (dx in -1..1) {
            val nx = cx + dx
            val ny = cy + dy
            if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                val idx = ny * w + nx
                if (!TtrpgBiome.fromId(biomes[idx]).isWater) {
                    biomes[idx] = TtrpgBiome.VICTORY_PASS.id
                    elevBytes[idx] = max(elevBytes[idx].toInt() and 0xFF, 76).toByte()
                }
            }
        }
    }

    private fun computeRouteEdges(nodes: List<TtrpgPin>): List<Pair<TtrpgPin, TtrpgPin>> {
        data class WeightedEdge(val i: Int, val j: Int, val dist: Double)
        val allEdges = ArrayList<WeightedEdge>(nodes.size * nodes.size / 2)
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val d = hypot((nodes[i].tileX - nodes[j].tileX).toDouble(), (nodes[i].tileY - nodes[j].tileY).toDouble())
                allEdges += WeightedEdge(i, j, d)
            }
        }
        allEdges.sortBy { it.dist }

        val parent = IntArray(nodes.size) { it }
        fun find(x: Int): Int {
            var r = x
            while (parent[r] != r) r = parent[r]
            var c = x
            while (parent[c] != r) { val n = parent[c]; parent[c] = r; c = n }
            return r
        }

        val selected = ArrayList<Pair<TtrpgPin, TtrpgPin>>()
        val unused = ArrayList<WeightedEdge>()
        for (e in allEdges) {
            val ra = find(e.i)
            val rb = find(e.j)
            if (ra != rb) {
                parent[ra] = rb
                selected += nodes[e.i] to nodes[e.j]
            } else {
                unused += e
            }
        }
        unused.take((nodes.size / 4).coerceAtLeast(1)).forEach { e ->
            selected += nodes[e.i] to nodes[e.j]
        }
        return selected
    }

    private fun carveRoute(
        roads: ByteArray,
        biomes: ByteArray,
        w: Int,
        h: Int,
        sx: Int,
        sy: Int,
        tx: Int,
        ty: Int,
        paintVictoryStone: Boolean
    ): List<Pair<Int, Int>> {
        var cx = sx
        var cy = sy
        val path = ArrayList<Pair<Int, Int>>()
        val visited = HashSet<Int>()
        var guard = 0
        while ((cx != tx || cy != ty) && guard < (w + h) * 2) {
            guard++
            val idx = cy * w + cx
            visited += idx
            path += cx to cy
            val b = TtrpgBiome.fromId(biomes[idx])
            roads[idx] = if (b.isWater) 2 else 1
            if (paintVictoryStone && !b.isWater && path.size > 2) {
                biomes[idx] = TtrpgBiome.VICTORY_PASS.id
            }

            var bestX = cx
            var bestY = cy
            var bestScore = Double.MAX_VALUE
            for ((dx, dy) in cardinalDirs) {
                val nx = cx + dx
                val ny = cy + dy
                if (nx !in 0 until w || ny !in 0 until h) continue
                val nIdx = ny * w + nx
                if (nIdx in visited) continue
                val dist = hypot((tx - nx).toDouble(), (ty - ny).toDouble())
                val nb = TtrpgBiome.fromId(biomes[nIdx])
                val penalty = when {
                    roads[nIdx] > 0 -> -0.55
                    nb == TtrpgBiome.DEEP_OCEAN -> 4.2
                    nb == TtrpgBiome.COASTAL_SEA || nb == TtrpgBiome.FRESHWATER_LAKE -> 2.2
                    nb == TtrpgBiome.MOUNTAIN_PEAK || nb == TtrpgBiome.VOLCANIC_CALDERA -> 1.7
                    else -> nb.moveCost * 0.14
                }
                val score = dist + penalty
                if (score < bestScore) { bestScore = score; bestX = nx; bestY = ny }
            }
            if (bestX == cx && bestY == cy) break
            cx = bestX
            cy = bestY
        }
        val tIdx = ty * w + tx
        if (tIdx in roads.indices) {
            roads[tIdx] = if (TtrpgBiome.fromId(biomes[tIdx]).isWater) 2 else 1
            path += tx to ty
        }
        return path
    }

    private fun routeBaseFor(regionIndex: Int): Int = when (regionIndex) {
        0 -> 1
        1 -> 29
        2 -> 101
        3 -> 201
        4 -> 301
        else -> 401
    }

    private fun classifyBiome(
        e: Float,
        seaLevel: Float,
        t: Float,
        m: Float,
        adjSea: Boolean,
        climate: RegionClimateBias,
        ruinNoise: Float
    ): TtrpgBiome {
        if (e < seaLevel - 0.10f) return TtrpgBiome.DEEP_OCEAN
        if (e < seaLevel) return TtrpgBiome.COASTAL_SEA
        if (adjSea && e < seaLevel + 0.08f && t > 0.25f) return TtrpgBiome.BEACH_COAST

        if (e > 0.80f) {
            return when {
                t < 0.36f -> TtrpgBiome.SNOW_ALPINE
                climate == RegionClimateBias.VOLCANIC || (t > 0.56f && ruinNoise < 0.28f + climate.volcanicChance) -> TtrpgBiome.VOLCANIC_CALDERA
                else -> TtrpgBiome.MOUNTAIN_PEAK
            }
        }
        if (e > 0.67f) {
            return when {
                t < 0.30f -> TtrpgBiome.TUNDRA
                ruinNoise > 0.72f -> TtrpgBiome.ANCIENT_RUINS
                climate == RegionClimateBias.VOLCANIC && ruinNoise < 0.38f -> TtrpgBiome.VOLCANIC_CALDERA
                t > 0.62f && m < 0.36f -> TtrpgBiome.BADLANDS_CANYON
                else -> TtrpgBiome.HIGHLAND_HILLS
            }
        }
        if (ruinNoise > 0.77f && e in (seaLevel + 0.08f)..0.66f) return TtrpgBiome.ANCIENT_RUINS

        return when {
            t < 0.24f -> if (e > 0.56f) TtrpgBiome.SNOW_ALPINE else TtrpgBiome.TUNDRA
            t < 0.42f -> when {
                m > 0.62f -> TtrpgBiome.TEMPERATE_FOREST
                m > 0.36f -> TtrpgBiome.HIGHLAND_HILLS
                else -> TtrpgBiome.TUNDRA
            }
            t < 0.68f -> when {
                m > 0.74f -> TtrpgBiome.SWAMP_MARSH
                m > 0.56f -> TtrpgBiome.TEMPERATE_FOREST
                m > 0.40f -> TtrpgBiome.MEADOW_FLOWER
                m > 0.26f -> TtrpgBiome.GRASSLAND
                else -> TtrpgBiome.BADLANDS_CANYON
            }
            else -> when {
                m > 0.66f -> TtrpgBiome.JUNGLE
                m > 0.50f -> TtrpgBiome.SWAMP_MARSH
                m > 0.34f -> TtrpgBiome.GRASSLAND
                m > 0.20f -> TtrpgBiome.BADLANDS_CANYON
                else -> TtrpgBiome.DESERT_DUNES
            }
        }
    }

    private fun isAdjacentToWater(elev: FloatArray, w: Int, h: Int, x: Int, y: Int, seaLevel: Float): Boolean {
        for ((dx, dy) in cardinalDirs) {
            val nx = x + dx
            val ny = y + dy
            if (nx in 0 until w && ny in 0 until h && elev[ny * w + nx] < seaLevel) return true
        }
        return false
    }

    private fun preferredGymType(biome: TtrpgBiome, used: Set<PokeType>, rng: BattleRngState): Pair<PokeType, BattleRngState> {
        val candidates = when (biome) {
            TtrpgBiome.DEEP_OCEAN, TtrpgBiome.COASTAL_SEA, TtrpgBiome.BEACH_COAST, TtrpgBiome.FRESHWATER_LAKE, TtrpgBiome.HARBOR_PIER -> listOf(PokeType.WATER, PokeType.FLYING)
            TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER -> listOf(PokeType.GRASS, PokeType.FAIRY, PokeType.NORMAL, PokeType.BUG)
            TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.JUNGLE -> listOf(PokeType.BUG, PokeType.GRASS, PokeType.POISON)
            TtrpgBiome.SWAMP_MARSH -> listOf(PokeType.POISON, PokeType.GHOST, PokeType.WATER)
            TtrpgBiome.DESERT_DUNES, TtrpgBiome.BADLANDS_CANYON -> listOf(PokeType.GROUND, PokeType.ROCK, PokeType.FIRE)
            TtrpgBiome.HIGHLAND_HILLS -> listOf(PokeType.FLYING, PokeType.FIGHTING, PokeType.NORMAL)
            TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.VICTORY_PASS -> listOf(PokeType.ROCK, PokeType.STEEL, PokeType.DRAGON, PokeType.FIGHTING)
            TtrpgBiome.VOLCANIC_CALDERA -> listOf(PokeType.FIRE, PokeType.DARK, PokeType.ROCK)
            TtrpgBiome.TUNDRA, TtrpgBiome.SNOW_ALPINE -> listOf(PokeType.ICE, PokeType.STEEL)
            TtrpgBiome.ANCIENT_RUINS -> listOf(PokeType.PSYCHIC, PokeType.GHOST, PokeType.DRAGON)
            TtrpgBiome.URBAN_METRO -> listOf(PokeType.ELECTRIC, PokeType.STEEL, PokeType.DARK)
        }
        val fresh = candidates.filter { it !in used }
            .ifEmpty { PokeType.entries.filter { it !in used } }
            .ifEmpty { PokeType.entries }
        val (idx, next) = rng.nextInt(fresh.size)
        return fresh[idx] to next
    }

    private fun scaledLevel(starter: TtrpgPin, coord: Pair<Int, Int>, w: Int, h: Int, minLv: Int, maxLv: Int): Int {
        val maxD = hypot(w.toDouble(), h.toDouble()).coerceAtLeast(1.0)
        val d = hypot((coord.first - starter.tileX).toDouble(), (coord.second - starter.tileY).toDouble())
        val t = (d / (maxD * 0.78)).coerceIn(0.0, 1.0)
        return (minLv + (maxLv - minLv) * t).toInt().coerceIn(minLv, maxLv)
    }

    private fun pickSilhouettes(count: Int, rng: BattleRngState): Pair<List<RegionSilhouette>, BattleRngState> {
        var r = rng
        val deck = RegionSilhouette.entries.toMutableList()
        val chosen = ArrayList<RegionSilhouette>(count)
        repeat(count) {
            if (deck.isEmpty()) deck.addAll(RegionSilhouette.entries)
            val (idx, next) = r.nextInt(deck.size)
            r = next
            chosen += deck.removeAt(idx)
        }
        return chosen to r
    }

    private fun pickClimates(count: Int, rng: BattleRngState): Pair<List<RegionClimateBias>, BattleRngState> {
        var r = rng
        val result = mutableListOf(RegionClimateBias.TEMPERATE)
        val others = RegionClimateBias.entries.filter { it != RegionClimateBias.TEMPERATE }.toMutableList()
        while (result.size < count) {
            if (others.isEmpty()) others.addAll(RegionClimateBias.entries)
            val (idx, next) = r.nextInt(others.size)
            r = next
            result += others.removeAt(idx)
        }
        return result to r
    }

    private fun layoutAtlasRegions(count: Int, rng: BattleRngState): Pair<List<Pair<Float, Float>>, BattleRngState> {
        val templates = when (count) {
            2 -> listOf(0.28f to 0.52f, 0.72f to 0.48f)
            3 -> listOf(0.23f to 0.62f, 0.52f to 0.30f, 0.78f to 0.60f)
            4 -> listOf(0.24f to 0.32f, 0.74f to 0.30f, 0.28f to 0.70f, 0.74f to 0.70f)
            5 -> listOf(0.20f to 0.34f, 0.52f to 0.24f, 0.80f to 0.38f, 0.30f to 0.72f, 0.70f to 0.72f)
            else -> listOf(0.20f to 0.30f, 0.50f to 0.24f, 0.80f to 0.32f, 0.22f to 0.70f, 0.52f to 0.74f, 0.80f to 0.68f)
        }
        var r = rng
        return templates.map { (x, y) ->
            val (jx, n1) = r.nextInt(7)
            val (jy, n2) = n1.nextInt(7)
            r = n2
            (x + (jx - 3) * 0.01f).coerceIn(0.14f, 0.86f) to (y + (jy - 3) * 0.01f).coerceIn(0.16f, 0.84f)
        } to r
    }

    private fun levelBandForRegion(index: Int, total: Int): Pair<Int, Int> {
        if (total <= 1) return 3 to 55
        val low = (3 + index * (52 / total)).coerceIn(3, 60)
        val high = (low + 26 + (index * 4)).coerceIn(low + 18, 86)
        return low to high
    }

    private fun buildAtlasLinks(regions: List<TtrpgRegion>): List<TtrpgRegionLink> {
        if (regions.size < 2) return emptyList()
        val linkTypes = listOf("Sea Lane", "Great Bridge", "Sky Rail")
        val links = ArrayList<TtrpgRegionLink>()
        for (i in 0 until regions.size - 1) {
            links += TtrpgRegionLink(regions[i].id, regions[i + 1].id, linkTypes[i % linkTypes.size])
        }
        if (regions.size >= 3) {
            links += TtrpgRegionLink(regions.first().id, regions.last().id, "Sea Lane")
        }
        return links
    }

    private fun hash2(ix: Int, iy: Int, seed: Long): Float {
        var h = (ix.toLong() * 374761393L) xor (iy.toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        h = h xor (h ushr 16)
        return ((h and 0xFFFFFFL).toFloat() / 0x1000000.toFloat())
    }

    private fun smoothNoise(x: Float, y: Float, seed: Long): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val u = fx * fx * (3f - 2f * fx)
        val v = fy * fy * (3f - 2f * fy)
        val a = hash2(ix, iy, seed)
        val b = hash2(ix + 1, iy, seed)
        val c = hash2(ix, iy + 1, seed)
        val d = hash2(ix + 1, iy + 1, seed)
        return (a * (1f - u) + b * u) * (1f - v) + (c * (1f - u) + d * u) * v
    }

    private fun fbm(x: Float, y: Float, seed: Long, octaves: Int): Float {
        var sum = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            val c = octaveCos[i]
            val s = octaveSin[i]
            val rx = (x * c - y * s) * freq
            val ry = (x * s + y * c) * freq
            sum += smoothNoise(rx, ry, seed + i * 7919L) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2.02f
        }
        return if (norm > 0f) (sum / norm).coerceIn(0f, 1f) else 0.5f
    }
}

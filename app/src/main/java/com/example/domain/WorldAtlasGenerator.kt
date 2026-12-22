package com.example.domain

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin procedural World Atlas & illustrated biome map generator for Pokémon TTRPG campaigns.
 *
 * Pipeline:
 * 1. Domain-warped fractal Brownian motion (fBm) elevation + radial coastline mask
 * 2. Latitude + elevation lapse-rate temperature field
 * 3. Prevailing-wind rainshadow moisture field + coastal humidity boost
 * 4. Downhill hydrological river tracing (flow accumulation thickness 1..3)
 * 5. Whittaker 17-biome classification
 * 6. Thoughtful POI placement (Starter Town, Cities, Ports, Biome-matched Gyms, League, Dungeons,
 *    Hidden Legendary Shrines, and Roaming Sightings)
 * 7. Weighted Kruskal MST + relaxed loop road/bridge network
 * 8. Multi-region World Atlas linking with escalating level bands
 */
object WorldAtlasGenerator {

    private val regionPrefixes = listOf(
        "Sol", "Aer", "Ver", "Kael", "Nori", "Thal", "Cael", "Myr", "Oren", "Vael",
        "Drak", "Luma", "Sable", "Ebon", "Corv", "Haly", "Bore", "Pyro", "Tide", "Zeph"
    )
    private val regionSuffixes = listOf(
        "ia", "os", "ea", "is", "en", "ar", "on", "or", "yn", "ara", "isles", "reach"
    )

    private val townNames = listOf(
        "Oakhaven", "Petalbrook", "Sunmeadow", "Reedwatch", "Mossvale", "Cloverbend",
        "Cedar Crossing", "Dewdrop Village", "Larkspur", "Brambleton", "Alderrest", "Willowford"
    )
    private val cityNames = listOf(
        "Aurelia City", "Cobalt Spire", "Veridian Port", "Ironforge Metro", "Solstice Plaza",
        "Halcyon Ward", "Gilded Market", "Zephyr Central", "Meridian Hub", "Starfall City"
    )
    private val portNames = listOf(
        "Saltwind Quay", "Pearl Harbor", "Driftwood Landing", "Tidecrest Port", "Beacon Cove", "Mariner's Reach"
    )
    private val dungeonNames = listOf(
        "Obsidian Hollow", "Sunken Reliquary", "Whispering Cavern", "Frostveil Catacomb",
        "Echoing Vault", "Thornspire Ruin", "Ashen Caldera Depths", "Amber Gorge"
    )
    private val shrineNames = listOf(
        "Altar of Storms", "Sanctum of Dawn", "Eclipse Monolith", "Cradle of Tides",
        "Gilded Pillar", "Aether Shrine", "Shattered Dais", "Starlight Cairn"
    )
    private val gymTitles = mapOf(
        PokeType.GRASS to "Verdant Conservatory",
        PokeType.FIRE to "Cinder Foundry Gym",
        PokeType.WATER to "Tidebreak Marina",
        PokeType.ELECTRIC to "Voltcoil Arena",
        PokeType.ICE to "Glacier Spire Gym",
        PokeType.GROUND to "Duneward Dojo",
        PokeType.ROCK to "Basalt Bastion",
        PokeType.BUG to "Canopy Hive Gym",
        PokeType.POISON to "Nightshade Lab",
        PokeType.GHOST to "Lantern Crypt Gym",
        PokeType.PSYCHIC to "Astral Observatory",
        PokeType.DARK to "Umbra Pavilion",
        PokeType.STEEL to "Aegis Citadel",
        PokeType.FAIRY to "Bloomcourt Salon",
        PokeType.DRAGON to "Wyrmrest Sanctum",
        PokeType.FIGHTING to "Ironfist Hall",
        PokeType.FLYING to "Cloudreach Aerie",
        PokeType.NORMAL to "Grand Courtyard"
    )

    fun generateWorld(
        config: TtrpgWorldConfig,
        allPokemon: List<PokemonSummary> = emptyList()
    ): TtrpgWorld {
        val count = config.regionCount.coerceIn(2, 6)
        val worldId = "world_${config.seed.toULong().toString(16)}"
        var rng = BattleRngState(config.seed)

        val climateOrder = pickClimates(count, rng).let { (list, next) ->
            rng = next
            list
        }
        val usedNames = mutableSetOf<String>()
        val usedLegendaries = mutableSetOf<Int>()
        val usedRoamers = mutableSetOf<Int>()

        val atlasCoords = layoutAtlasRegions(count, rng).let { (coords, next) ->
            rng = next
            coords
        }

        val regions = mutableListOf<TtrpgRegion>()
        val pins = mutableListOf<TtrpgPin>()

        for (i in 0 until count) {
            val (rSeedRaw, nextSeedRng) = rng.nextInt(Int.MAX_VALUE)
            rng = nextSeedRng
            val rSeed = config.seed xor ((rSeedRaw.toLong() + 1L) * 0x9E3779B97F4A7C15UL.toLong())
            val rName = uniqueRegionName(usedNames, rng).let { (name, n) ->
                rng = n
                usedNames += name
                name
            }
            val (minLv, maxLv) = levelBandForRegion(i, count)
            val regionId = "${worldId}_r$i"
            val climate = climateOrder[i]
            val (ax, ay) = atlasCoords[i]

            val (region, regionPins) = generateRegion(
                regionId = regionId,
                worldId = worldId,
                orderIndex = i,
                name = rName,
                seed = rSeed,
                size = config.sizePreset,
                climate = climate,
                minLevel = minLv,
                maxLevel = maxLv,
                atlasX = ax,
                atlasY = ay,
                allowedGens = config.allowedGenerations,
                shrineCount = config.shrineDensity.coerceIn(1, 4),
                roamingCount = config.roamingPerRegion.coerceIn(0, 4),
                includeUrban = config.includeUrban,
                allPokemon = allPokemon,
                usedLegendaries = usedLegendaries,
                usedRoamers = usedRoamers
            )
            regions += region
            pins += regionPins
        }

        val links = buildAtlasLinks(regions)
        val now = System.currentTimeMillis()
        return TtrpgWorld(
            id = worldId,
            name = config.worldName.trim().ifBlank { "Aetherion Atlas" },
            seed = config.seed,
            sizePreset = config.sizePreset,
            allowedGenerations = config.allowedGenerations.ifEmpty { (1..9).toSet() },
            gmNotes = "Generated with seed ${config.seed}. Toggle GM View to inspect hidden shrines & roaming paths.",
            createdAt = now,
            updatedAt = now,
            regions = regions,
            links = links,
            pins = pins
        )
    }

    /** Normalized 0.0 (Starter Town) .. 1.0 (deep wilderness / high peak) for level scaling. */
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
            TtrpgBiome.DEEP_OCEAN, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.ANCIENT_RUINS -> 0.2f
            TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.JUNGLE, TtrpgBiome.DESERT_DUNES -> 0.1f
            TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.URBAN_METRO -> -0.05f
            else -> 0f
        }
        return (distNorm * 0.72f + elevNorm * 0.22f + biomeBonus).coerceIn(0f, 1f)
    }

    private fun generateRegion(
        regionId: String,
        worldId: String,
        orderIndex: Int,
        name: String,
        seed: Long,
        size: RegionSizePreset,
        climate: RegionClimateBias,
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

        val isArchipelago = climate == RegionClimateBias.ARCHIPELAGO
        val seaLevel = if (isArchipelago) 0.44f else 0.31f

        // 1. Domain-warped fBm elevation + radial island mask
        for (y in 0 until h) {
            val ny = y.toFloat() / (h - 1).coerceAtLeast(1)
            for (x in 0 until w) {
                val nx = x.toFloat() / (w - 1).coerceAtLeast(1)
                val wx = fbm(nx * 2.4f, ny * 2.4f, warpSeed, 3) * 0.22f
                val wy = fbm(nx * 2.4f + 5.2f, ny * 2.4f + 1.3f, warpSeed, 3) * 0.22f
                var e = fbm((nx + wx) * 3.1f, (ny + wy) * 3.1f, seed, 4)

                // Edge radial falloff for organic coastlines
                val dx = (nx - 0.5f) * 2f
                val dy = (ny - 0.5f) * 2f
                val dist = sqrt(dx * dx + dy * dy)
                val edgeFalloff = if (isArchipelago) {
                    (dist * 0.62f).coerceIn(0f, 0.85f)
                } else {
                    ((dist - 0.32f) / 0.88f).coerceIn(0f, 1f).let { it * it * 0.72f }
                }
                e = (e - edgeFalloff + if (isArchipelago) 0.08f else 0.14f).coerceIn(0f, 1f)
                val idx = y * w + x
                elevFloat[idx] = e
                elevBytes[idx] = (e * 100f).toInt().coerceIn(0, 100).toByte()
            }
        }

        // 2. Temperature (latitude + elevation lapse rate + climate bias)
        for (y in 0 until h) {
            val ny = y.toFloat() / (h - 1).coerceAtLeast(1)
            val latWarmth = 1f - abs(ny - 0.5f) * 1.45f // warmer near equator, cooler near poles
            for (x in 0 until w) {
                val nx = x.toFloat() / (w - 1).coerceAtLeast(1)
                val idx = y * w + x
                val e = elevFloat[idx]
                val lapse = max(0f, (e - seaLevel) * 0.72f)
                val n = (fbm(nx * 2.8f, ny * 2.8f, tempSeed, 2) - 0.5f) * 0.24f
                temp[idx] = (latWarmth * 0.75f + 0.22f - lapse + climate.tempShift + n).coerceIn(0f, 1f)
            }
        }

        // 3. Moisture with prevailing westerly wind rainshadow
        for (y in 0 until h) {
            val ny = y.toFloat() / (h - 1).coerceAtLeast(1)
            var windHumidity = 0.78f + climate.moistureShift * 0.3f
            for (x in 0 until w) {
                val nx = x.toFloat() / (w - 1).coerceAtLeast(1)
                val idx = y * w + x
                val e = elevFloat[idx]
                if (e <= seaLevel) {
                    windHumidity = min(1.0f, windHumidity + 0.14f)
                } else if (e > 0.68f) {
                    windHumidity = max(0.18f, windHumidity - 0.16f) // rainshadow behind high peaks
                } else {
                    windHumidity = max(0.28f, windHumidity - 0.014f)
                }
                val n = (fbm(nx * 3.4f, ny * 3.4f, moistSeed, 3) - 0.5f) * 0.28f
                moist[idx] = (windHumidity * 0.65f + 0.2f + climate.moistureShift * 0.55f + n).coerceIn(0f, 1f)
            }
        }

        // 4. Downhill hydrological river tracing
        var rng = BattleRngState(seed xor 0x3C6EF372FE94F82AL)
        val highCandidates = mutableListOf<Pair<Int, Int>>()
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                if (elevFloat[y * w + x] >= 0.66f) highCandidates += x to y
            }
        }
        val targetRivers = (w / 14).coerceIn(3, 6)
        repeat(targetRivers) {
            if (highCandidates.isEmpty()) return@repeat
            val (pick, n1) = rng.nextInt(highCandidates.size)
            rng = n1
            var (cx, cy) = highCandidates[pick]
            highCandidates.removeAll { hypot((it.first - cx).toDouble(), (it.second - cy).toDouble()) < 7.0 }
            val visited = HashSet<Int>()
            var steps = 0
            while (steps < w + h) {
                steps++
                val idx = cy * w + cx
                if (idx in visited || elevFloat[idx] <= seaLevel) break
                visited += idx
                rivers[idx] = ((rivers[idx].toInt() and 0xFF) + 1).coerceAtMost(3).toByte()
                // Choose lowest cardinal neighbor; prefer moving toward water
                var bestX = cx
                var bestY = cy
                var bestE = elevFloat[idx] + 0.01f
                for ((dx, dy) in cardinalDirs) {
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                        val ne = elevFloat[ny * w + nx]
                        if (ne < bestE && (ny * w + nx) !in visited) {
                            bestE = ne
                            bestX = nx
                            bestY = ny
                        }
                    }
                }
                if (bestX == cx && bestY == cy) break
                cx = bestX
                cy = bestY
            }
        }

        // Boost moisture along rivers and coasts
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (rivers[idx] > 0) {
                    for (dy in -1..1) for (dx in -1..1) {
                        val nx = x + dx
                        val ny = y + dy
                        if (nx in 0 until w && ny in 0 until h) {
                            moist[ny * w + nx] = (moist[ny * w + nx] + 0.14f).coerceIn(0f, 1f)
                        }
                    }
                }
            }
        }

        // 5. Whittaker 17-biome lookup
        for (y in 0 until h) {
            val ny = y.toFloat() / (h - 1).coerceAtLeast(1)
            for (x in 0 until w) {
                val nx = x.toFloat() / (w - 1).coerceAtLeast(1)
                val idx = y * w + x
                val e = elevFloat[idx]
                val t = temp[idx]
                val m = moist[idx]
                val adjSea = isAdjacentToWater(elevFloat, w, h, x, y, seaLevel)
                val ruinNoise = fbm(nx * 7.5f, ny * 7.5f, ruinSeed, 2)
                val biome = classifyBiome(e, seaLevel, t, m, adjSea, climate, ruinNoise)
                biomes[idx] = biome.id
            }
        }

        // 6. Thoughtful POI Placement
        val pins = mutableListOf<TtrpgPin>()
        val landTiles = mutableListOf<Pair<Int, Int>>()
        val coastTiles = mutableListOf<Pair<Int, Int>>()
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val b = TtrpgBiome.fromId(biomes[y * w + x])
                if (!b.isWater) {
                    landTiles += x to y
                    if (b == TtrpgBiome.BEACH_COAST || isAdjacentToWater(elevFloat, w, h, x, y, seaLevel)) {
                        coastTiles += x to y
                    }
                }
            }
        }
        // Guarantee fallback even on rare extreme island seeds
        if (landTiles.size < 12) {
            val cx = w / 2
            val cy = h / 2
            for (dy in -3..3) for (dx in -3..3) {
                val idx = (cy + dy) * w + (cx + dx)
                biomes[idx] = TtrpgBiome.GRASSLAND.id
                elevBytes[idx] = 45
                landTiles += (cx + dx) to (cy + dy)
            }
        }

        fun pickSpread(
            candidates: List<Pair<Int, Int>>,
            minSpacing: Double,
            fallback: List<Pair<Int, Int>> = landTiles
        ): Pair<Int, Int>? {
            val pool = candidates.ifEmpty { fallback }
            val filtered = pool.filter { (x, y) ->
                pins.all { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) >= minSpacing }
            }.ifEmpty {
                pool.filter { (x, y) ->
                    pins.all { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) >= minSpacing * 0.55 }
                }
            }.ifEmpty { pool }
            if (filtered.isEmpty()) return null
            val (idx, next) = rng.nextInt(filtered.size)
            rng = next
            return filtered[idx]
        }

        val minPoiDist = (min(w, h) / 6.2).coerceAtLeast(4.5)
        var pinSeq = 0
        fun nextPinId() = "${regionId}_p${pinSeq++}"

        // Starter Town: prefer gentle grassland/meadow in bottom-left or mid-lower region
        val starterCand = landTiles.filter { (x, y) ->
            val b = TtrpgBiome.fromId(biomes[y * w + x])
            b == TtrpgBiome.GRASSLAND || b == TtrpgBiome.MEADOW_FLOWER
        }.filter { (x, y) -> x < w * 0.55 && y > h * 0.42 }
        val starterCoord = pickSpread(starterCand, minPoiDist) ?: landTiles.first()
        val starterName = pickFrom(townNames, rng).let { (s, n) -> rng = n; s }
        val starterPin = TtrpgPin(
            id = nextPinId(),
            regionId = regionId,
            tileX = starterCoord.first,
            tileY = starterCoord.second,
            category = TtrpgPinCategory.TOWN,
            title = starterName,
            recommendedLevel = minLevel,
            note = "Starting settlement & Pokémon Center. Low-level wild routes radiate outward.",
            discovered = true
        )
        pins += starterPin

        // Coastal Ferry Ports (1..2)
        val portCount = if (coastTiles.size >= 12) 2 else if (coastTiles.isNotEmpty()) 1 else 0
        val usedPortNames = mutableSetOf<String>()
        repeat(portCount) {
            val c = pickSpread(coastTiles, minPoiDist * 1.1) ?: return@repeat
            val pName = portNames.filter { it !in usedPortNames }.ifEmpty { portNames }
                .let { list -> pickFrom(list, rng).let { (s, n) -> rng = n; usedPortNames += s; s } }
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.PORT,
                title = pName,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel),
                note = "Coastal ferry hub connecting sea lanes across the World Atlas.",
                discovered = true
            )
        }

        // Major Cities (1..2) + optional urban tile stamps
        val cityCount = if (size == RegionSizePreset.COMPACT) 1 else 2
        val usedCityNames = mutableSetOf<String>()
        repeat(cityCount) {
            val cCand = landTiles.filter { (x, y) ->
                TtrpgBiome.fromId(biomes[y * w + x]) in setOf(
                    TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER, TtrpgBiome.HIGHLAND_HILLS, TtrpgBiome.BEACH_COAST
                )
            }
            val c = pickSpread(cCand, minPoiDist * 1.05) ?: return@repeat
            val cName = cityNames.filter { it !in usedCityNames }.ifEmpty { cityNames }
                .let { list -> pickFrom(list, rng).let { (s, n) -> rng = n; usedCityNames += s; s } }
            if (includeUrban) stampUrbanPatch(biomes, w, h, c.first, c.second)
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.CITY,
                title = cName,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel),
                note = "Bustling trade hub with Poké Mart, move tutor, and rumor board.",
                discovered = true
            )
        }

        // Biome-matched Gyms (3..4)
        val gymCount = if (size == RegionSizePreset.COMPACT) 3 else 4
        val usedGymTypes = mutableSetOf<PokeType>()
        repeat(gymCount) {
            val c = pickSpread(landTiles, minPoiDist) ?: return@repeat
            val biome = TtrpgBiome.fromId(biomes[c.second * w + c.first])
            val gymType = preferredGymType(biome, usedGymTypes, rng).let { (t, n) ->
                rng = n
                usedGymTypes += t
                t
            }
            val title = gymTitles[gymType] ?: "${gymType.displayName} Gym"
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.GYM,
                title = title,
                specialtyType = gymType,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel).coerceAtLeast(minLevel + 4),
                note = "${gymType.displayName}-type Gym Leader awaiting challengers near ${biome.displayName}.",
                discovered = true
            )
        }

        // Pokémon League (furthest high-value tile from starter)
        val leagueCoord = landTiles
            .filter { (x, y) -> pins.all { hypot((it.tileX - x).toDouble(), (it.tileY - y).toDouble()) >= minPoiDist * 0.8 } }
            .ifEmpty { landTiles }
            .maxByOrNull { (x, y) -> hypot((x - starterPin.tileX).toDouble(), (y - starterPin.tileY).toDouble()) }
        if (leagueCoord != null) {
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = leagueCoord.first,
                tileY = leagueCoord.second,
                category = TtrpgPinCategory.LEAGUE,
                title = "$name League",
                recommendedLevel = maxLevel.coerceAtLeast(minLevel + 14),
                note = "Regional Elite Four & Champion citadel. Final test of the region.",
                discovered = true
            )
        }

        // Dungeons (2..3)
        val dungeonCount = if (size == RegionSizePreset.COMPACT) 2 else 3
        val dungeonCand = landTiles.filter { (x, y) ->
            TtrpgBiome.fromId(biomes[y * w + x]) in setOf(
                TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.VOLCANIC_CALDERA,
                TtrpgBiome.SWAMP_MARSH, TtrpgBiome.SNOW_ALPINE, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.JUNGLE
            )
        }
        val usedDungeonNames = mutableSetOf<String>()
        repeat(dungeonCount) {
            val c = pickSpread(dungeonCand, minPoiDist * 0.9) ?: return@repeat
            val biome = TtrpgBiome.fromId(biomes[c.second * w + c.first])
            val dName = dungeonNames.filter { it !in usedDungeonNames }.ifEmpty { dungeonNames }
                .let { list -> pickFrom(list, rng).let { (s, n) -> rng = n; usedDungeonNames += s; s } }
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.DUNGEON,
                title = dName,
                recommendedLevel = scaledLevel(starterPin, c, w, h, minLevel, maxLevel),
                note = "Uncharted ${biome.displayName.lowercase()} dungeon rumored to hold rare TMs and fossils.",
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
        val usedShrineNames = mutableSetOf<String>()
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
            val sName = shrineNames.filter { it !in usedShrineNames }.ifEmpty { shrineNames }
                .let { list -> pickFrom(list, rng).let { (s, n) -> rng = n; usedShrineNames += s; s } }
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
                note = "Secret shrine tied to ${guardian.displayName} (Lv ${(maxLevel + 6).coerceIn(50, 85)}). Hidden from Player View.",
                discovered = false
            )
        }

        // Hidden Roaming Sightings (GM secret by default)
        val roamerPool = PokemonEcologyEngine.roamingIconicIds.filter {
            PokemonEcologyEngine.generationOf(it) in allowedGens
        }.ifEmpty { PokemonEcologyEngine.roamingIconicIds.toList() }
        repeat(roamingCount) {
            val c = pickSpread(landTiles, minPoiDist * 0.75) ?: return@repeat
            val avail = roamerPool.filter { it !in usedRoamers }.ifEmpty { roamerPool }
            val (pickIdx, nextR) = rng.nextInt(avail.size)
            rng = nextR
            val roamerId = avail[pickIdx]
            usedRoamers += roamerId
            val display = allPokemon.firstOrNull { it.id == roamerId }?.displayName ?: "Roaming #$roamerId"
            pins += TtrpgPin(
                id = nextPinId(),
                regionId = regionId,
                tileX = c.first,
                tileY = c.second,
                category = TtrpgPinCategory.ROAMING,
                title = "Sighting: $display",
                recommendedLevel = ((minLevel + maxLevel) / 2 + 8).coerceIn(40, 75),
                linkedPokemonIds = listOf(roamerId),
                note = "Hidden roaming Pokémon sighting ($display). Moves after battles or rest days.",
                discovered = false
            )
        }

        // 7. Route / Road Network: Kruskal's MST + ~25% relaxed loop edges
        val roadNodes = pins.filter {
            it.category in setOf(
                TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT,
                TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE, TtrpgPinCategory.DUNGEON
            )
        }
        if (roadNodes.size >= 2) {
            val edges = computeRouteEdges(roadNodes)
            edges.forEach { (a, b) ->
                carveRoute(roads, biomes, w, h, a.tileX, a.tileY, b.tileX, b.tileY)
            }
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
            roads = roads
        )
        return region to pins
    }

    private fun computeRouteEdges(nodes: List<TtrpgPin>): List<Pair<TtrpgPin, TtrpgPin>> {
        data class WeightedEdge(val i: Int, val j: Int, val dist: Double)
        val allEdges = mutableListOf<WeightedEdge>()
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val d = hypot(
                    (nodes[i].tileX - nodes[j].tileX).toDouble(),
                    (nodes[i].tileY - nodes[j].tileY).toDouble()
                )
                allEdges += WeightedEdge(i, j, d)
            }
        }
        allEdges.sortBy { it.dist }

        val parent = IntArray(nodes.size) { it }
        fun find(x: Int): Int {
            var r = x
            while (parent[r] != r) r = parent[r]
            var c = x
            while (parent[c] != r) {
                val n = parent[c]
                parent[c] = r
                c = n
            }
            return r
        }

        val selected = mutableListOf<Pair<TtrpgPin, TtrpgPin>>()
        val unused = mutableListOf<WeightedEdge>()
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
        // Add up to ~25% extra short loop edges for non-linear open-world exploration
        val extraCount = (nodes.size / 4).coerceAtLeast(1)
        unused.take(extraCount).forEach { e ->
            selected += nodes[e.i] to nodes[e.j]
        }
        return selected
    }

    /** Greedy smoothed tile path between two POIs; avoids peaks/ocean when possible and marks bridges over water. */
    private fun carveRoute(
        roads: ByteArray,
        biomes: ByteArray,
        w: Int,
        h: Int,
        sx: Int,
        sy: Int,
        tx: Int,
        ty: Int
    ) {
        var cx = sx
        var cy = sy
        val visited = HashSet<Int>()
        var guard = 0
        while ((cx != tx || cy != ty) && guard < (w + h) * 2) {
            guard++
            val idx = cy * w + cx
            visited += idx
            val b = TtrpgBiome.fromId(biomes[idx])
            roads[idx] = if (b.isWater) 2 else 1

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
                    roads[nIdx] > 0 -> -0.55 // happily reuse existing routes
                    nb == TtrpgBiome.DEEP_OCEAN -> 4.2
                    nb == TtrpgBiome.COASTAL_SEA -> 2.1
                    nb == TtrpgBiome.MOUNTAIN_PEAK || nb == TtrpgBiome.VOLCANIC_CALDERA -> 1.8
                    else -> nb.moveCost * 0.15
                }
                val score = dist + penalty
                if (score < bestScore) {
                    bestScore = score
                    bestX = nx
                    bestY = ny
                }
            }
            if (bestX == cx && bestY == cy) break
            cx = bestX
            cy = bestY
        }
        val tIdx = ty * w + tx
        if (tIdx in roads.indices) {
            roads[tIdx] = if (TtrpgBiome.fromId(biomes[tIdx]).isWater) 2 else 1
        }
    }

    private fun stampUrbanPatch(biomes: ByteArray, w: Int, h: Int, cx: Int, cy: Int) {
        for (dy in -1..1) {
            for (dx in -1..1) {
                if (abs(dx) + abs(dy) <= 1 || (dx == 1 && dy == 0)) {
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx in 1 until w - 1 && ny in 1 until h - 1) {
                        val b = TtrpgBiome.fromId(biomes[ny * w + nx])
                        if (!b.isWater) biomes[ny * w + nx] = TtrpgBiome.URBAN_METRO.id
                    }
                }
            }
        }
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

        // High altitude peaks & volcanoes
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

        // Occasional mystical ancient ruins pockets
        if (ruinNoise > 0.77f && e in (seaLevel + 0.08f)..0.66f) return TtrpgBiome.ANCIENT_RUINS

        // Lowland / midland Whittaker matrix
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
            TtrpgBiome.DEEP_OCEAN, TtrpgBiome.COASTAL_SEA, TtrpgBiome.BEACH_COAST -> listOf(PokeType.WATER, PokeType.FLYING)
            TtrpgBiome.GRASSLAND, TtrpgBiome.MEADOW_FLOWER -> listOf(PokeType.GRASS, PokeType.FAIRY, PokeType.NORMAL, PokeType.BUG)
            TtrpgBiome.TEMPERATE_FOREST, TtrpgBiome.JUNGLE -> listOf(PokeType.BUG, PokeType.GRASS, PokeType.POISON)
            TtrpgBiome.SWAMP_MARSH -> listOf(PokeType.POISON, PokeType.GHOST, PokeType.WATER)
            TtrpgBiome.DESERT_DUNES, TtrpgBiome.BADLANDS_CANYON -> listOf(PokeType.GROUND, PokeType.ROCK, PokeType.FIRE)
            TtrpgBiome.HIGHLAND_HILLS -> listOf(PokeType.FLYING, PokeType.FIGHTING, PokeType.NORMAL)
            TtrpgBiome.MOUNTAIN_PEAK -> listOf(PokeType.ROCK, PokeType.STEEL, PokeType.DRAGON, PokeType.FIGHTING)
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

    private fun scaledLevel(
        starter: TtrpgPin,
        coord: Pair<Int, Int>,
        w: Int,
        h: Int,
        minLv: Int,
        maxLv: Int
    ): Int {
        val maxD = hypot(w.toDouble(), h.toDouble()).coerceAtLeast(1.0)
        val d = hypot((coord.first - starter.tileX).toDouble(), (coord.second - starter.tileY).toDouble())
        val t = (d / (maxD * 0.78)).coerceIn(0.0, 1.0)
        return (minLv + (maxLv - minLv) * t).toInt().coerceIn(minLv, maxLv)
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
        val jittered = templates.map { (x, y) ->
            val (jx, n1) = r.nextInt(7)
            val (jy, n2) = n1.nextInt(7)
            r = n2
            (x + (jx - 3) * 0.01f).coerceIn(0.14f, 0.86f) to (y + (jy - 3) * 0.01f).coerceIn(0.16f, 0.84f)
        }
        return jittered to r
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
        val links = mutableListOf<TtrpgRegionLink>()
        for (i in 0 until regions.size - 1) {
            links += TtrpgRegionLink(
                fromRegionId = regions[i].id,
                toRegionId = regions[i + 1].id,
                linkType = linkTypes[i % linkTypes.size]
            )
        }
        if (regions.size >= 3) {
            links += TtrpgRegionLink(
                fromRegionId = regions.first().id,
                toRegionId = regions.last().id,
                linkType = "Sea Lane"
            )
        }
        return links
    }

    private fun uniqueRegionName(used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> {
        var r = rng
        repeat(20) {
            val (pIdx, n1) = r.nextInt(regionPrefixes.size)
            val (sIdx, n2) = n1.nextInt(regionSuffixes.size)
            r = n2
            val candidate = regionPrefixes[pIdx] + regionSuffixes[sIdx]
            if (candidate !in used) return candidate to r
        }
        return "Region ${used.size + 1}" to r
    }

    private fun <T> pickFrom(list: List<T>, rng: BattleRngState): Pair<T, BattleRngState> {
        val (idx, next) = rng.nextInt(list.size)
        return list[idx] to next
    }

    private val cardinalDirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

    // Smooth deterministic 2D value noise + fBm
    private fun hash2(ix: Int, iy: Int, seed: Long): Float {
        var h = (ix.toLong() * 374761393L) xor (iy.toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        h = h xor (h ushr 16)
        return ((h and 0xFFFFFFL).toFloat() / 0x1000000.toFloat())
    }

    private fun smoothNoise(x: Float, y: Float, seed: Long): Float {
        val ix = kotlin.math.floor(x).toInt()
        val iy = kotlin.math.floor(y).toInt()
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
            // Slight octave rotation prevents grid artifacts
            val rx = x * freq * cos(0.37f * i) - y * freq * sin(0.37f * i)
            val ry = x * freq * sin(0.37f * i) + y * freq * cos(0.37f * i)
            sum += smoothNoise(rx, ry, seed + i * 7919L) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2.02f
        }
        return if (norm > 0f) (sum / norm).coerceIn(0f, 1f) else 0.5f
    }
}

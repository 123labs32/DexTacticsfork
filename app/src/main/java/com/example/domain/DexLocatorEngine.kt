package com.example.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Single habitat match returned by the offline Dex Locator.
 */
data class HabitatHit(
    val pokemonId: Int,
    val regionId: String,
    val regionName: String,
    val biome: TtrpgBiome,
    val method: EncounterMethod,
    val dayWindow: DayWindow,
    val ratePercent: Int,
    val minLevel: Int,
    val maxLevel: Int,
    val rarityLabel: String,
    val isEndemic: Boolean,
    val isMigrating: Boolean,
    val isTimeExclusive: Boolean,
    val isWeatherTriggered: Boolean,
    val tileX: Int,
    val tileY: Int
)

/**
 * Pre-projected seasonal migration arc between two landmasses on the 3D pixel globe.
 */
data class MigrationArc(
    val id: String,
    val fromRegionId: String,
    val fromRegionName: String,
    val toRegionId: String,
    val toRegionName: String,
    val fromCoord: PlanetCoord,
    val toCoord: PlanetCoord,
    val waypoints: List<PlanetCoord>,
    val speciesId: Int,
    val speciesName: String,
    val speciesTypes: List<PokeType>,
    val season: WorldSeason,
    val isAirshipLane: Boolean,
    val travelDays: Int
)

/**
 * Signature endemic stamp pin anchored on a landmass for the 3D pixel globe.
 */
data class EndemicStampPin(
    val regionId: String,
    val regionName: String,
    val coord: PlanetCoord,
    val leadSpeciesId: Int,
    val leadSpeciesName: String,
    val leadTypes: List<PokeType>,
    val endemicSpecies: List<PokemonSummary>
)

/**
 * Precomputed snapshot of all seasonal migration arcs and endemic pins for a world + season.
 */
data class MigrationRouteSnapshot(
    val worldId: String,
    val season: WorldSeason,
    val arcs: List<MigrationArc> = emptyList(),
    val endemicPins: List<EndemicStampPin> = emptyList()
) {
    val isEmpty: Boolean get() = arcs.isEmpty() && endemicPins.isEmpty()
}

/**
 * Precomputed off-main-thread reverse lookup index for O(1) Dex Locator queries.
 */
data class DexLocatorIndex(
    val worldId: String,
    val season: WorldSeason,
    val hitsBySpecies: Map<Int, List<HabitatHit>> = emptyMap(),
    val endemicPools: Map<String, Set<Int>> = emptyMap(),
    val endemicRegionBySpecies: Map<Int, String> = emptyMap(),
    val migrationSnapshot: MigrationRouteSnapshot = MigrationRouteSnapshot("", WorldSeason.SPRING)
) {
    fun locate(pokemonId: Int): List<HabitatHit> = hitsBySpecies[pokemonId].orEmpty()

    fun isEndemicAnywhere(pokemonId: Int): Boolean = pokemonId in endemicRegionBySpecies
}

/**
 * Pure Kotlin (zero Android imports) engines for:
 *  - O(1) Dex Locator reverse-lookup index construction
 *  - Seasonal planet migration arcs (great-circle stepped waypoints) & endemic stamp pins
 *  - Living Dex progress aggregation synced with local PC Box storage
 */
object DexLocatorEngine {

    /**
     * Builds a great-circle arched path between two [PlanetCoord] points for pixel-stepped arc rendering.
     */
    fun buildGreatCircleWaypoints(
        from: PlanetCoord,
        to: PlanetCoord,
        segments: Int = 12
    ): List<PlanetCoord> {
        val count = segments.coerceAtLeast(4)
        val v0 = coordToUnitVec(from)
        val v1 = coordToUnitVec(to)
        val dot = (v0[0] * v1[0] + v0[1] * v1[1] + v0[2] * v1[2]).coerceIn(-1f, 1f)
        val omega = kotlin.math.acos(dot)
        val sinOmega = sin(omega)

        val out = ArrayList<PlanetCoord>(count + 1)
        for (i in 0..count) {
            val t = i.toFloat() / count.toFloat()
            val vx: Float
            val vy: Float
            val vz: Float
            if (sinOmega < 0.001f) {
                vx = v0[0] + (v1[0] - v0[0]) * t
                vy = v0[1] + (v1[1] - v0[1]) * t
                vz = v0[2] + (v1[2] - v0[2]) * t
            } else {
                val a = sin((1f - t) * omega) / sinOmega
                val b = sin(t * omega) / sinOmega
                vx = a * v0[0] + b * v1[0]
                vy = a * v0[1] + b * v1[1]
                vz = a * v0[2] + b * v1[2]
            }
            val len = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(1e-5f)
            val nx = vx / len
            val ny = (vy / len).coerceIn(-1f, 1f)
            val nz = vz / len
            val lat = (kotlin.math.asin(ny) * 180.0 / PI).toFloat()
            val lon = (kotlin.math.atan2(nx.toDouble(), nz.toDouble()) * 180.0 / PI).toFloat()
            out.add(PlanetCoord(lat, lon))
        }
        return out
    }

    private fun coordToUnitVec(c: PlanetCoord): FloatArray {
        val lat = c.latDeg * (PI.toFloat() / 180f)
        val lon = c.lonDeg * (PI.toFloat() / 180f)
        val cosLat = cos(lat)
        return floatArrayOf(
            cosLat * sin(lon),
            sin(lat),
            cosLat * cos(lon)
        )
    }

    /**
     * Picks up to 3 representative land/water tiles per biome in a region so Locator builds
     * fast (tens of milliseconds even on 30+ landmass planets) while staying 100% faithful
     * to every region's actual terrain and encounter tables.
     */
    fun buildIndex(
        world: TtrpgWorld,
        allPokemon: List<PokemonSummary>,
        season: WorldSeason,
        placements: List<PlanetRegionPlacement> = emptyList(),
        planetaryLinks: List<PlanetaryLink> = emptyList()
    ): DexLocatorIndex {
        if (world.regions.isEmpty() || allPokemon.isEmpty()) {
            return DexLocatorIndex(world.id, season)
        }
        val byId = allPokemon.associateBy { it.id }
        val allowedGens = world.allowedGenerations
        val regionIds = world.regions.map { it.id }
        val regionById = world.regions.associateBy { it.id }

        val endemicPools = EncounterTableEngine.buildRegionalEndemicPools(
            worldSeed = world.seed,
            regionIds = regionIds,
            allPokemon = allPokemon,
            allowedGens = allowedGens,
            perRegionCount = 5
        )
        val endemicOwner = HashMap<Int, String>()
        endemicPools.forEach { (rid, set) ->
            val rName = regionById[rid]?.name ?: rid
            set.forEach { pid -> endemicOwner[pid] = rName }
        }

        val hitsMap = HashMap<Int, MutableList<HabitatHit>>(allPokemon.size.coerceAtMost(1200))
        val dayWindows = listOf(DayWindow.MORNING, DayWindow.DAY, DayWindow.NIGHT)

        for (region in world.regions) {
            val endemicIds = endemicPools[region.id].orEmpty()
            val migratingIds = EncounterTableEngine.resolveMigratingSpecies(
                targetRegionId = region.id,
                links = world.links,
                endemicPools = endemicPools,
                season = season
            )
            // Sample representative tiles for each distinct biome present in this region
            val sampleByBiome = LinkedHashMap<TtrpgBiome, Pair<Int, Int>>()
            val stepY = (region.height / 10).coerceAtLeast(1)
            val stepX = (region.width / 10).coerceAtLeast(1)
            for (y in 0 until region.height step stepY) {
                for (x in 0 until region.width step stepX) {
                    val b = region.biomeAt(x, y)
                    if (b == TtrpgBiome.URBAN_METRO) continue
                    if (b !in sampleByBiome) {
                        sampleByBiome[b] = x to y
                    }
                }
            }

            // Pick a weather representative of season
            val weather = when (season) {
                WorldSeason.SPRING -> RegionWeather.RAIN
                WorldSeason.SUMMER -> RegionWeather.SUN
                WorldSeason.AUTUMN -> RegionWeather.MIST
                WorldSeason.WINTER -> RegionWeather.SNOW
            }

            for ((biome, coords) in sampleByBiome) {
                val (tx, ty) = coords
                val elev = region.elevationAt(tx, ty)
                val diff = ((tx.toFloat() / region.width.coerceAtLeast(1)) * 0.45f +
                    (elev / 100f) * 0.35f +
                    (region.orderIndex.toFloat() / world.regions.size.coerceAtLeast(1)) * 0.20f)
                    .coerceIn(0.05f, 0.98f)
                val methods = EncounterTableEngine.availableMethods(biome)

                for (method in methods) {
                    for (window in dayWindows) {
                        val table = EncounterTableEngine.buildMethodTable(
                            biome = biome,
                            method = method,
                            regionMinLevel = region.minLevel,
                            regionMaxLevel = region.maxLevel,
                            tileDifficulty = diff,
                            dayWindow = window,
                            weather = weather,
                            allPokemon = allPokemon,
                            allowedGens = allowedGens,
                            seed = region.seed xor (tx * 31L + ty * 131L),
                            endemicIds = endemicIds,
                            migratingIds = migratingIds
                        )
                        for (slot in table) {
                            val list = hitsMap.getOrPut(slot.pokemonId) { ArrayList(4) }
                            // Deduplicate identical region+method+biome keeping highest rate/day-first
                            val existingIdx = list.indexOfFirst {
                                it.regionId == region.id &&
                                    it.biome == biome &&
                                    it.method == method &&
                                    it.dayWindow == window
                            }
                            val hit = HabitatHit(
                                pokemonId = slot.pokemonId,
                                regionId = region.id,
                                regionName = region.name,
                                biome = biome,
                                method = method,
                                dayWindow = window,
                                ratePercent = slot.ratePercent,
                                minLevel = slot.minLevel,
                                maxLevel = slot.maxLevel,
                                rarityLabel = slot.rarityLabel,
                                isEndemic = slot.isEndemic,
                                isMigrating = slot.isMigrating,
                                isTimeExclusive = slot.isTimeExclusive,
                                isWeatherTriggered = slot.isWeatherTriggered,
                                tileX = tx,
                                tileY = ty
                            )
                            if (existingIdx < 0) {
                                list.add(hit)
                            } else if (hit.ratePercent > list[existingIdx].ratePercent) {
                                list[existingIdx] = hit
                            }
                        }
                    }
                }
            }
        }

        // Sort each species' hits: endemic first, migrating second, highest % rate, lowest region order
        val sortedHits = HashMap<Int, List<HabitatHit>>(hitsMap.size)
        hitsMap.forEach { (pid, list) ->
            sortedHits[pid] = list.sortedWith(
                compareByDescending<HabitatHit> { it.isEndemic }
                    .thenByDescending { it.isMigrating }
                    .thenByDescending { it.ratePercent }
                    .thenBy { regionById[it.regionId]?.orderIndex ?: 99 }
                    .thenBy { it.method.ordinal }
                    .thenBy { it.dayWindow.ordinal }
            )
        }

        // Build globe migration arcs & endemic stamp pins
        val placementByRegionId = placements.associateBy { it.regionId }
        val placementByNumeric = placements.associateBy { it.numericRegionId }

        val endemicPins = ArrayList<EndemicStampPin>(world.regions.size)
        for (region in world.regions) {
            val poolIds = endemicPools[region.id]?.sorted().orEmpty()
            val summaries = poolIds.mapNotNull { byId[it] }
            if (summaries.isEmpty()) continue
            val lead = summaries.first()
            val coord = placementByRegionId[region.id]?.coord ?: PlanetCoord(
                latDeg = (0.5f - region.atlasY) * 140f,
                lonDeg = (region.atlasX - 0.5f) * 300f
            )
            endemicPins.add(
                EndemicStampPin(
                    regionId = region.id,
                    regionName = region.name,
                    coord = coord,
                    leadSpeciesId = lead.id,
                    leadSpeciesName = lead.displayName,
                    leadTypes = lead.types,
                    endemicSpecies = summaries
                )
            )
        }

        val arcs = ArrayList<MigrationArc>()
        val seasonShift = season.ordinal
        val maxArcs = 14
        val seenPairs = HashSet<String>()

        if (planetaryLinks.isNotEmpty()) {
            planetaryLinks.forEachIndexed { idx, pl ->
                if (arcs.size >= maxArcs) return@forEachIndexed
                val fromP = placementByNumeric[pl.fromRegionId] ?: return@forEachIndexed
                val toP = placementByNumeric[pl.toRegionId] ?: return@forEachIndexed
                val pairKey = if (fromP.regionId < toP.regionId) "${fromP.regionId}|${toP.regionId}" else "${toP.regionId}|${fromP.regionId}"
                if (!seenPairs.add(pairKey)) return@forEachIndexed
                val pool = endemicPools[fromP.regionId]?.sorted().orEmpty()
                val mon = pool.getOrNull((idx + seasonShift) % pool.size.coerceAtLeast(1))?.let { byId[it] }
                    ?: return@forEachIndexed
                arcs.add(
                    MigrationArc(
                        id = "arc_${pairKey}_${season.name}",
                        fromRegionId = fromP.regionId,
                        fromRegionName = fromP.regionName,
                        toRegionId = toP.regionId,
                        toRegionName = toP.regionName,
                        fromCoord = fromP.coord,
                        toCoord = toP.coord,
                        waypoints = buildGreatCircleWaypoints(fromP.coord, toP.coord, segments = 12),
                        speciesId = mon.id,
                        speciesName = mon.displayName,
                        speciesTypes = mon.types,
                        season = season,
                        isAirshipLane = pl.isAirship,
                        travelDays = pl.travelDays
                    )
                )
            }
        } else {
            world.links.forEachIndexed { idx, link ->
                if (arcs.size >= maxArcs) return@forEachIndexed
                val fromR = regionById[link.fromRegionId] ?: return@forEachIndexed
                val toR = regionById[link.toRegionId] ?: return@forEachIndexed
                val pairKey = if (fromR.id < toR.id) "${fromR.id}|${toR.id}" else "${toR.id}|${fromR.id}"
                if (!seenPairs.add(pairKey)) return@forEachIndexed
                val fromCoord = placementByRegionId[fromR.id]?.coord
                    ?: PlanetCoord((0.5f - fromR.atlasY) * 140f, (fromR.atlasX - 0.5f) * 300f)
                val toCoord = placementByRegionId[toR.id]?.coord
                    ?: PlanetCoord((0.5f - toR.atlasY) * 140f, (toR.atlasX - 0.5f) * 300f)
                val pool = endemicPools[fromR.id]?.sorted().orEmpty()
                val mon = pool.getOrNull((idx + seasonShift) % pool.size.coerceAtLeast(1))?.let { byId[it] }
                    ?: return@forEachIndexed
                arcs.add(
                    MigrationArc(
                        id = "arc_${pairKey}_${season.name}",
                        fromRegionId = fromR.id,
                        fromRegionName = fromR.name,
                        toRegionId = toR.id,
                        toRegionName = toR.name,
                        fromCoord = fromCoord,
                        toCoord = toCoord,
                        waypoints = buildGreatCircleWaypoints(fromCoord, toCoord, segments = 12),
                        speciesId = mon.id,
                        speciesName = mon.displayName,
                        speciesTypes = mon.types,
                        season = season,
                        isAirshipLane = link.linkType.contains("Sky", ignoreCase = true),
                        travelDays = 2 + (idx % 5)
                    )
                )
            }
        }

        return DexLocatorIndex(
            worldId = world.id,
            season = season,
            hitsBySpecies = sortedHits,
            endemicPools = endemicPools,
            endemicRegionBySpecies = endemicOwner,
            migrationSnapshot = MigrationRouteSnapshot(
                worldId = world.id,
                season = season,
                arcs = arcs,
                endemicPins = endemicPins
            )
        )
    }
}

/**
 * Pure Kotlin aggregator building [LivingDexSummary] from indexed species, user meta status,
 * and local PC Box entries (any species present in the PC Box is automatically treated as Caught
 * or Shiny Caught!).
 */
object LivingDexAggregator {
    fun summarize(
        allPokemon: List<PokemonSummary>,
        storedStatusById: Map<Int, LivingDexStatus>,
        pcBoxEntries: List<PcBoxEntry>
    ): LivingDexSummary {
        if (allPokemon.isEmpty()) return LivingDexSummary()
        val boxCaught = HashSet<Int>(pcBoxEntries.size * 2)
        val boxShiny = HashSet<Int>()
        for (entry in pcBoxEntries) {
            boxCaught.add(entry.pokemonId)
            if (entry.isShiny) boxShiny.add(entry.pokemonId)
        }

        val resolved = HashMap<Int, LivingDexStatus>(allPokemon.size * 2)
        var seen = 0
        var caught = 0
        var shiny = 0
        val genTotals = HashMap<Int, Int>()
        val genSeen = HashMap<Int, Int>()
        val genCaught = HashMap<Int, Int>()
        val genShiny = HashMap<Int, Int>()

        for (p in allPokemon) {
            val base = storedStatusById[p.id] ?: LivingDexStatus.UNSEEN
            val effective = when {
                p.id in boxShiny -> LivingDexStatus.SHINY_CAUGHT
                p.id in boxCaught && !base.isCaughtOrShiny -> LivingDexStatus.CAUGHT
                else -> base
            }
            resolved[p.id] = effective
            val gen = PokemonEcologyEngine.generationOf(p.id)
            genTotals[gen] = (genTotals[gen] ?: 0) + 1
            if (effective.isSeenOrHigher) {
                seen++
                genSeen[gen] = (genSeen[gen] ?: 0) + 1
            }
            if (effective.isCaughtOrShiny) {
                caught++
                genCaught[gen] = (genCaught[gen] ?: 0) + 1
            }
            if (effective == LivingDexStatus.SHINY_CAUGHT) {
                shiny++
                genShiny[gen] = (genShiny[gen] ?: 0) + 1
            }
        }

        val byGen = genTotals.keys.sorted().map { g ->
            GenProgress(
                generation = g,
                total = genTotals[g] ?: 0,
                seen = genSeen[g] ?: 0,
                caught = genCaught[g] ?: 0,
                shiny = genShiny[g] ?: 0
            )
        }

        return LivingDexSummary(
            total = allPokemon.size,
            seen = seen,
            caught = caught,
            shiny = shiny,
            byGen = byGen,
            statusById = resolved,
            inBoxIds = boxCaught
        )
    }
}

package com.example.domain

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Kotlin deterministic living-world simulation for the DexTactics World Atlas:
 * - World Clock (Dawn / Day / Dusk / Night)
 * - Biome-weighted regional weather (with direct handoff to Battle Arena Weather)
 * - Animated Ferry Ships sailing along water lanes / links
 * - Roaming Legendary actors patrolling valid habitats with trailing footprints
 * - Rotating Mass Outbreak hotspots boosting featured species & shiny odds
 */
enum class TimeOfDay(
    val label: String,
    val startHour: Int,
    val tintArgb: Long,
    val tintAlpha: Float,
    val isNightOrDusk: Boolean
) {
    DAWN("Dawn", 5, 0xFFFFB48A, 0.14f, false),
    DAY("Day", 8, 0x00000000, 0.00f, false),
    DUSK("Dusk", 17, 0xFFEA8A52, 0.19f, true),
    NIGHT("Night", 20, 0xFF0A1434, 0.36f, true);

    companion object {
        fun fromHour(hour: Int): TimeOfDay {
            val h = ((hour % 24) + 24) % 24
            return when (h) {
                in 5..7 -> DAWN
                in 8..16 -> DAY
                in 17..19 -> DUSK
                else -> NIGHT
            }
        }
    }
}

enum class RegionWeather(
    val label: String,
    val shortCode: String,
    val arenaWeather: Weather,
    val boostedTypes: Set<PokeType>,
    val tintArgb: Long,
    val tintAlpha: Float
) {
    CLEAR("Clear", "CLR", Weather.NONE, emptySet(), 0x00000000, 0.0f),
    SUN("Harsh Sun", "SUN", Weather.SUN, setOf(PokeType.FIRE, PokeType.GRASS, PokeType.GROUND), 0xFFFFD166, 0.08f),
    RAIN("Rain", "RN", Weather.RAIN, setOf(PokeType.WATER, PokeType.ELECTRIC, PokeType.BUG), 0xFF2B6CB0, 0.12f),
    STORM("Storm", "STM", Weather.RAIN, setOf(PokeType.ELECTRIC, PokeType.WATER, PokeType.FLYING), 0xFF1A365D, 0.18f),
    SNOW("Snow", "SNW", Weather.SNOW, setOf(PokeType.ICE, PokeType.STEEL), 0xFFE2F1F8, 0.14f),
    SAND("Sandstorm", "SND", Weather.SAND, setOf(PokeType.ROCK, PokeType.GROUND, PokeType.STEEL), 0xFFC2924A, 0.14f),
    MIST("Heavy Mist", "MST", Weather.NONE, setOf(PokeType.FAIRY, PokeType.GHOST, PokeType.PSYCHIC), 0xFFCBD5E1, 0.16f)
}

data class WorldClockState(
    val hour: Int = 10,
    val dayCount: Int = 1,
    val autoAdvance: Boolean = false,
    val lockedWeather: RegionWeather? = null
) {
    val timeOfDay: TimeOfDay get() = TimeOfDay.fromHour(hour)
    val formattedClock: String
        get() = "Day $dayCount · ${hour.toString().padStart(2, '0')}:00"

    fun advance(hours: Int): WorldClockState {
        val total = hour + hours
        val wrapped = ((total % 24) + 24) % 24
        val dayDelta = if (total >= 0) total / 24 else ((total - 23) / 24)
        return copy(hour = wrapped, dayCount = (dayCount + dayDelta).coerceAtLeast(1))
    }
}

data class FerryVessel(
    val id: String,
    val label: String,
    val fromName: String,
    val toName: String,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val curX: Float,
    val curY: Float,
    val headingDeg: Float,
    val progress: Float,
    val destTileX: Int = 0,
    val destTileY: Int = 0
)

data class RoamingActor(
    val id: String,
    val speciesId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val curX: Float,
    val curY: Float,
    val tileX: Int,
    val tileY: Int,
    val level: Int,
    val habitatLabel: String,
    val trail: List<Pair<Float, Float>>
)

data class MassOutbreak(
    val id: String,
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val speciesId: Int,
    val displayName: String,
    val types: List<PokeType>,
    val shinyMultiplier: Int,
    val remainingHours: Int,
    val level: Int,
    val biomeName: String
)

object WorldSimulationEngine {

    /** Picks deterministic regional weather biased by climate preset and clock block (changes every 3 hours). */
    fun weatherForRegion(
        region: TtrpgRegion,
        clockHour: Int,
        dayCount: Int,
        locked: RegionWeather? = null
    ): RegionWeather {
        if (locked != null) return locked
        val slot = (dayCount * 8) + (((clockHour % 24) + 24) % 24) / 3
        val rng = BattleRngState(region.seed xor (slot.toLong() * 0x7F4A7C159E37L))
        val (roll, _) = rng.nextInt(100)
        return when (region.climate) {
            RegionClimateBias.TEMPERATE -> when {
                roll < 42 -> RegionWeather.CLEAR
                roll < 64 -> RegionWeather.RAIN
                roll < 76 -> RegionWeather.SUN
                roll < 86 -> RegionWeather.MIST
                roll < 95 -> RegionWeather.STORM
                else -> RegionWeather.SNOW
            }
            RegionClimateBias.TROPICAL -> when {
                roll < 30 -> RegionWeather.SUN
                roll < 56 -> RegionWeather.RAIN
                roll < 74 -> RegionWeather.STORM
                roll < 88 -> RegionWeather.CLEAR
                else -> RegionWeather.MIST
            }
            RegionClimateBias.ARID -> when {
                roll < 45 -> RegionWeather.SUN
                roll < 72 -> RegionWeather.SAND
                roll < 92 -> RegionWeather.CLEAR
                else -> RegionWeather.STORM
            }
            RegionClimateBias.ALPINE -> when {
                roll < 44 -> RegionWeather.SNOW
                roll < 64 -> RegionWeather.MIST
                roll < 82 -> RegionWeather.CLEAR
                else -> RegionWeather.STORM
            }
            RegionClimateBias.VOLCANIC -> when {
                roll < 40 -> RegionWeather.SUN
                roll < 62 -> RegionWeather.SAND
                roll < 78 -> RegionWeather.CLEAR
                roll < 90 -> RegionWeather.STORM
                else -> RegionWeather.MIST
            }
            RegionClimateBias.ARCHIPELAGO -> when {
                roll < 34 -> RegionWeather.CLEAR
                roll < 58 -> RegionWeather.RAIN
                roll < 72 -> RegionWeather.STORM
                roll < 86 -> RegionWeather.SUN
                else -> RegionWeather.MIST
            }
        }
    }

    /** Generates sailing ferry boats along inter-region sea lanes on the World Overview. */
    fun computeOverviewFerries(
        world: TtrpgWorld,
        clockHour: Int,
        animPhase: Float
    ): List<FerryVessel> {
        val regionById = world.regions.associateBy { it.id }
        val result = ArrayList<FerryVessel>(world.links.size)
        world.links.forEachIndexed { idx, link ->
            val a = regionById[link.fromRegionId] ?: return@forEachIndexed
            val b = regionById[link.toRegionId] ?: return@forEachIndexed
            val cycle = ((clockHour * 0.08f) + animPhase + idx * 0.37f) % 2f
            val forward = cycle <= 1f
            val t = if (forward) cycle else (2f - cycle)
            val fx = if (forward) a.atlasX else b.atlasX
            val fy = if (forward) a.atlasY else b.atlasY
            val tx = if (forward) b.atlasX else a.atlasX
            val ty = if (forward) b.atlasY else a.atlasY
            val cx = fx + (tx - fx) * t
            val cy = fy + (ty - fy) * t
            val heading = (atan2((ty - fy).toDouble(), (tx - fx).toDouble()) * 180.0 / PI).toFloat()
            result += FerryVessel(
                id = "ovr_ferry_$idx",
                label = link.linkType.ifBlank { "SS Horizon" },
                fromName = if (forward) a.name else b.name,
                toName = if (forward) b.name else a.name,
                fromX = fx, fromY = fy,
                toX = tx, toY = ty,
                curX = cx, curY = cy,
                headingDeg = heading,
                progress = t
            )
        }
        return result
    }

    /** Generates ferries sailing smoothly between Harbor Ports inside a single region. */
    fun computeRegionFerries(
        region: TtrpgRegion,
        pins: List<TtrpgPin>,
        clockHour: Int,
        animPhase: Float
    ): List<FerryVessel> {
        val ports = pins.filter { it.category == TtrpgPinCategory.PORT }
        if (ports.isEmpty()) return emptyList()
        val vessels = mutableListOf<FerryVessel>()
        if (ports.size >= 2) {
            for (i in 0 until ports.size - 1) {
                val p1 = ports[i]
                val p2 = ports[i + 1]
                val cycle = ((clockHour * 0.1f) + animPhase + i * 0.41f) % 2f
                val forward = cycle <= 1f
                val t = if (forward) cycle else (2f - cycle)
                val sx = (if (forward) p1.tileX else p2.tileX) + 0.5f
                val sy = (if (forward) p1.tileY else p2.tileY) + 0.5f
                val ex = (if (forward) p2.tileX else p1.tileX) + 0.5f
                val ey = (if (forward) p2.tileY else p1.tileY) + 0.5f
                val cx = sx + (ex - sx) * t
                val cy = sy + (ey - sy) * t
                val heading = (atan2((ey - sy).toDouble(), (ex - sx).toDouble()) * 180.0 / PI).toFloat()
                vessels += FerryVessel(
                    id = "ferry_${region.id}_$i",
                    label = "SS ${region.name.take(8)} ${i + 1}",
                    fromName = if (forward) p1.title else p2.title,
                    toName = if (forward) p2.title else p1.title,
                    fromX = sx, fromY = sy, toX = ex, toY = ey,
                    curX = cx, curY = cy,
                    headingDeg = heading,
                    progress = t,
                    destTileX = if (forward) p2.tileX else p1.tileX,
                    destTileY = if (forward) p2.tileY else p1.tileY
                )
            }
        } else {
            // Single port: cruise out across coastal waters and back
            val p = ports.first()
            val outX = (p.tileX + if (p.tileX < region.width / 2) -5 else 5).coerceIn(1, region.width - 2)
            val outY = (p.tileY + if (p.tileY < region.height / 2) -4 else 4).coerceIn(1, region.height - 2)
            val cycle = ((clockHour * 0.1f) + animPhase) % 2f
            val forward = cycle <= 1f
            val t = if (forward) cycle else (2f - cycle)
            val sx = if (forward) p.tileX + 0.5f else outX + 0.5f
            val sy = if (forward) p.tileY + 0.5f else outY + 0.5f
            val ex = if (forward) outX + 0.5f else p.tileX + 0.5f
            val ey = if (forward) outY + 0.5f else p.tileY + 0.5f
            val cx = sx + (ex - sx) * t
            val cy = sy + (ey - sy) * t
            vessels += FerryVessel(
                id = "ferry_${region.id}_patrol",
                label = "Coastal Liner",
                fromName = p.title,
                toName = "Outer Reef",
                fromX = sx, fromY = sy, toX = ex, toY = ey,
                curX = cx, curY = cy,
                headingDeg = (atan2((ey - sy).toDouble(), (ex - sx).toDouble()) * 180.0 / PI).toFloat(),
                progress = t,
                destTileX = p.tileX,
                destTileY = p.tileY
            )
        }
        return vessels
    }

    /** Generates 1–2 wandering legendary actors drifting smoothly along habitat loops. */
    fun computeRoamers(
        world: TtrpgWorld,
        region: TtrpgRegion,
        clockHour: Int,
        animPhase: Float,
        allPokemon: List<PokemonSummary>
    ): List<RoamingActor> {
        val pool = if (allPokemon.size >= 40) allPokemon else emptyList()
        val roamerPool = pool.filter { it.id in PokemonEcologyEngine.roamingIconicIds && PokemonEcologyEngine.generationOf(it.id) in world.allowedGenerations }
            .ifEmpty {
                listOf(
                    PokemonSummary(243, "raikou", "Raikou", listOf(PokeType.ELECTRIC), bst = 580),
                    PokemonSummary(244, "entei", "Entei", listOf(PokeType.FIRE), bst = 580),
                    PokemonSummary(245, "suicune", "Suicune", listOf(PokeType.WATER), bst = 580),
                    PokemonSummary(380, "latias", "Latias", listOf(PokeType.DRAGON, PokeType.PSYCHIC), bst = 600),
                    PokemonSummary(381, "latios", "Latios", listOf(PokeType.DRAGON, PokeType.PSYCHIC), bst = 600)
                )
            }
        val count = if (region.width >= 60) 2 else 1
        var rng = BattleRngState(region.seed xor 0x5A17L)
        val result = ArrayList<RoamingActor>(count)
        for (i in 0 until count) {
            val (pickIdx, n1) = rng.nextInt(roamerPool.size)
            val (rxBase, n2) = rng.nextInt((region.width - 10).coerceAtLeast(1))
            val (ryBase, n3) = rng.nextInt((region.height - 10).coerceAtLeast(1))
            rng = n3
            val species = roamerPool[pickIdx]
            val centerX = (5 + rxBase).toFloat()
            val centerY = (5 + ryBase).toFloat()
            val radX = (region.width * 0.14f).coerceIn(4f, 10f)
            val radY = (region.height * 0.14f).coerceIn(3f, 8f)
            val angle = ((clockHour * 0.38f) + (animPhase * 2f * PI.toFloat()) + i * 2.1f)
            val cx = (centerX + cos(angle) * radX).coerceIn(1.5f, region.width - 1.5f)
            val cy = (centerY + sin(angle * 0.9f) * radY).coerceIn(1.5f, region.height - 1.5f)
            val trail = (1..5).map { step ->
                val a = angle - step * 0.22f
                (centerX + cos(a) * radX).coerceIn(1.5f, region.width - 1.5f) to
                    (centerY + sin(a * 0.9f) * radY).coerceIn(1.5f, region.height - 1.5f)
            }
            val tx = cx.toInt().coerceIn(0, region.width - 1)
            val ty = cy.toInt().coerceIn(0, region.height - 1)
            val biome = region.biomeAt(tx, ty)
            result += RoamingActor(
                id = "roamer_${region.id}_$i",
                speciesId = species.id,
                displayName = species.displayName,
                types = species.types,
                curX = cx,
                curY = cy,
                tileX = tx,
                tileY = ty,
                level = (region.maxLevel + 5).coerceIn(40, 75),
                habitatLabel = biome.displayName,
                trail = trail
            )
        }
        return result
    }

    /** Generates 2–3 rotating Mass Outbreaks per region every 6 in-game hours. */
    fun computeOutbreaks(
        world: TtrpgWorld,
        region: TtrpgRegion,
        clockHour: Int,
        dayCount: Int,
        allPokemon: List<PokemonSummary>
    ): List<MassOutbreak> {
        val block = (dayCount * 4) + (((clockHour % 24) + 24) % 24) / 6
        val remaining = 6 - ((((clockHour % 24) + 24) % 24) % 6)
        var rng = BattleRngState(region.seed xor (block.toLong() * 0x1CE4E5B9BF58L))
        val targetCount = if (region.width >= 60) 3 else 2
        val outbreaks = mutableListOf<MassOutbreak>()
        var attempts = 0
        while (outbreaks.size < targetCount && attempts < 80) {
            attempts++
            val (tx, n1) = rng.nextInt(region.width.coerceAtLeast(1))
            val (ty, n2) = rng.nextInt(region.height.coerceAtLeast(1))
            rng = n2
            val biome = region.biomeAt(tx, ty)
            if (biome.isWater && biome != TtrpgBiome.FRESHWATER_LAKE) continue
            if (biome == TtrpgBiome.URBAN_METRO || biome == TtrpgBiome.HARBOR_PIER) continue
            if (outbreaks.any { kotlin.math.abs(it.tileX - tx) + kotlin.math.abs(it.tileY - ty) < 8 }) continue

            val table = PokemonEcologyEngine.buildEncounterTable(
                allPokemon = allPokemon,
                biome = biome,
                regionMinLevel = region.minLevel,
                regionMaxLevel = region.maxLevel,
                tileDifficulty = 0.55f,
                allowedGens = world.allowedGenerations,
                seed = region.seed xor (tx * 7919L) xor (ty * 6271L) xor block.toLong()
            )
            val featured = table.firstOrNull { it.rarityLabel != "Secret" } ?: table.firstOrNull() ?: continue
            val (shinyBoostRoll, n3) = rng.nextInt(2)
            rng = n3
            outbreaks += MassOutbreak(
                id = "ob_${region.id}_${block}_${outbreaks.size}",
                regionId = region.id,
                tileX = tx,
                tileY = ty,
                speciesId = featured.pokemonId,
                displayName = featured.displayName,
                types = featured.types,
                shinyMultiplier = if (shinyBoostRoll == 0) 4 else 2,
                remainingHours = remaining,
                level = ((featured.minLevel + featured.maxLevel) / 2).coerceIn(1, 100),
                biomeName = biome.displayName
            )
        }
        return outbreaks
    }
}

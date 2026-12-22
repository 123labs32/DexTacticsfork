package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin Planetary World Atlas Engine & Pre-Baked Orthographic Sphere LUT.
 *
 * Performance & craft highlights:
 * - Bakes a seamless 256×128 equirectangular pixel texture once per world using 3D spherical
 *   noise (ZERO vertical seam at ±180° longitude!) blended with real generated region biomes.
 * - Precomputes unit-sphere normals (nx, ny, nz) in flat primitive FloatArrays so per-frame
 *   spinning executes ZERO sqrt() calls and ZERO object allocations.
 * - Supports authentic ±23.4° axial tilt by season, Bayer 4-step day/night terminator, glowing
 *   night-side cities/shrines, independent drifting cloud band, ocean currents, and great-circle
 *   ferry & sky-flight arcs occluded cleanly behind the horizon.
 */
enum class PlanetCameraPreset(val label: String, val pitchDeg: Float) {
    EQUATOR("Equator", 8f),
    NORTH_POLE("N Pole", 74f),
    SOUTH_POLE("S Pole", -74f)
}

data class PlanetCoord(val latDeg: Float, val lonDeg: Float)

data class PlanetRegionPlacement(
    val regionId: String,
    val regionName: String,
    val coord: PlanetCoord,
    val spanLonDeg: Float,
    val spanLatDeg: Float
)

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val zDepth: Float,
    val visible: Boolean
)

/** Flat primitive planetary buffers (~192 KB total per world). */
class PlanetTexture(
    val worldId: String,
    val width: Int,
    val height: Int,
    val terrainArgb: IntArray,
    val nightLights: ByteArray,
    val clouds: ByteArray,
    val placements: List<PlanetRegionPlacement>
) {
    val approxBytes: Int get() = terrainArgb.size * 4 + nightLights.size + clouds.size
}

/** Pre-baked orthographic sphere normal LUT — eliminates sqrt & bounds checks inside spin loops! */
class PlanetSphereLut(val diameter: Int) {
    val radius: Float = diameter * 0.5f
    val pixelIndices: IntArray
    val nx: FloatArray
    val ny: FloatArray
    val nz: FloatArray
    val count: Int

    init {
        val max = diameter * diameter
        val tmpIdx = IntArray(max)
        val tmpX = FloatArray(max)
        val tmpY = FloatArray(max)
        val tmpZ = FloatArray(max)
        val invR = 1f / radius.coerceAtLeast(1f)
        var n = 0
        for (py in 0 until diameter) {
            val y = (py + 0.5f - radius) * invR
            val y2 = y * y
            for (px in 0 until diameter) {
                val x = (px + 0.5f - radius) * invR
                val r2 = x * x + y2
                if (r2 <= 1f) {
                    tmpIdx[n] = py * diameter + px
                    tmpX[n] = x
                    tmpY[n] = y
                    tmpZ[n] = sqrt((1f - r2).coerceAtLeast(0f))
                    n++
                }
            }
        }
        count = n
        pixelIndices = tmpIdx.copyOf(n)
        nx = tmpX.copyOf(n)
        ny = tmpY.copyOf(n)
        nz = tmpZ.copyOf(n)
    }

    val approxBytes: Int get() = pixelIndices.size * 16
}

object PlanetAtlasEngine {
    const val TEX_W = 256
    const val TEX_H = 128

    private val lutCacheLock = Any()
    private val lutCache = HashMap<Int, PlanetSphereLut>(4)
    private val texCache = HashMap<String, PlanetTexture>(3)

    /** Returns or builds the reusable Sphere Normal LUT for the requested pixel diameter. */
    fun getOrBuildLut(diameter: Int): PlanetSphereLut {
        val clamped = diameter.coerceIn(64, 192)
        synchronized(lutCacheLock) {
            lutCache[clamped]?.let { return it }
            val built = PlanetSphereLut(clamped)
            lutCache[clamped] = built
            return built
        }
    }

    fun getOrBuildTexture(world: TtrpgWorld, darkTheme: Boolean = false): PlanetTexture {
        val key = "${world.id}_${world.seed}_${world.regions.size}_${world.pins.size}_$darkTheme"
        synchronized(lutCacheLock) {
            texCache[key]?.let { return it }
        }
        val built = bakePlanetTexture(world, darkTheme)
        synchronized(lutCacheLock) {
            if (texCache.size >= 3) texCache.clear()
            texCache[key] = built
        }
        return built
    }

    fun trimCaches() {
        synchronized(lutCacheLock) {
            texCache.clear()
            // Keep LUTs small (< 400 KB) but drop non-default sizes on extreme trim
            if (lutCache.size > 2) lutCache.clear()
        }
    }

    /** Assigns balanced, climate-accurate planetary (lat, lon) coordinates to every region. */
    fun placeRegionsOnPlanet(world: TtrpgWorld): List<PlanetRegionPlacement> {
        val count = world.regions.size.coerceAtLeast(1)
        val out = ArrayList<PlanetRegionPlacement>(count)
        for (i in world.regions.indices) {
            val r = world.regions[i]
            val spreadLon = ((i * 360f) / count) - 180f + (180f / count)
            val jitter = ((DsPixelPalettes.hash256(i, 17, world.seed) - 128) / 128f) * 14f
            val baseLat = when (r.climate) {
                RegionClimateBias.ALPINE -> if (i % 2 == 0) 48f else -46f
                RegionClimateBias.TROPICAL -> if (i % 2 == 0) 8f else -10f
                RegionClimateBias.ARID -> if (i % 2 == 0) 24f else -24f
                RegionClimateBias.VOLCANIC -> if (i % 2 == 0) 20f else -28f
                RegionClimateBias.ARCHIPELAGO -> if (i % 2 == 0) -14f else 16f
                RegionClimateBias.TEMPERATE -> if (i % 2 == 0) 34f else -32f
            }
            val lat = (baseLat + jitter * 0.45f).coerceIn(-58f, 58f)
            val lon = wrapLon(spreadLon + jitter)
            out += PlanetRegionPlacement(
                regionId = r.id,
                regionName = r.name,
                coord = PlanetCoord(lat, lon),
                spanLonDeg = (r.width * 0.92f).coerceIn(38f, 68f),
                spanLatDeg = (r.height * 0.92f).coerceIn(28f, 50f)
            )
        }
        return out
    }

    fun wrapLon(lonDeg: Float): Float {
        var x = lonDeg
        while (x > 180f) x -= 360f
        while (x < -180f) x += 360f
        return x
    }

    /** Axial tilt in degrees shifting the solar declination by season. */
    fun axialTiltForSeason(season: WorldSeason): Float = when (season) {
        WorldSeason.SPRING -> 0f
        WorldSeason.SUMMER -> 23.4f
        WorldSeason.AUTUMN -> 0f
        WorldSeason.WINTER -> -23.4f
    }

    /** Smooth 3D value noise sampled on the unit sphere so ±180° has ZERO vertical seam. */
    private fun sphericalNoise(sx: Float, sy: Float, sz: Float, freq: Float, seed: Long): Float {
        val ix = (sx * freq + 16f).toInt()
        val iy = (sy * freq + 16f).toInt()
        val iz = (sz * freq + 16f).toInt()
        val fx = (sx * freq + 16f) - ix
        val fy = (sy * freq + 16f) - iy
        val fz = (sz * freq + 16f) - iz
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)
        val uz = fz * fz * (3f - 2f * fz)
        fun h(x: Int, y: Int, z: Int): Float =
            DsPixelPalettes.hash256(x * 13 + z * 29, y * 17 - z * 7, seed) / 255f
        val c000 = h(ix, iy, iz); val c100 = h(ix + 1, iy, iz)
        val c010 = h(ix, iy + 1, iz); val c110 = h(ix + 1, iy + 1, iz)
        val c001 = h(ix, iy, iz + 1); val c101 = h(ix + 1, iy, iz + 1)
        val c011 = h(ix, iy + 1, iz + 1); val c111 = h(ix + 1, iy + 1, iz + 1)
        val x00 = c000 + (c100 - c000) * ux
        val x10 = c010 + (c110 - c010) * ux
        val x01 = c001 + (c101 - c001) * ux
        val x11 = c011 + (c111 - c011) * ux
        val y0 = x00 + (x10 - x00) * uy
        val y1 = x01 + (x11 - x01) * uy
        return y0 + (y1 - y0) * uz
    }

    /** Bakes the seamless 256×128 equirectangular planetary texture, clouds, & night-light mask. */
    fun bakePlanetTexture(world: TtrpgWorld, darkTheme: Boolean = false): PlanetTexture {
        val w = TEX_W
        val h = TEX_H
        val terrain = IntArray(w * h)
        val lights = ByteArray(w * h)
        val clouds = ByteArray(w * h)
        val seed = world.seed

        val seaAbyss = DsPixelPalettes.rgb(12, 46, 94)
        val seaDeep = DsPixelPalettes.rgb(22, 82, 142)
        val seaMid = DsPixelPalettes.rgb(38, 134, 192)
        val seaShallow = DsPixelPalettes.rgb(78, 196, 228)
        val iceCap = DsPixelPalettes.rgb(232, 244, 252)
        val iceShadow = DsPixelPalettes.rgb(176, 208, 228)
        val tundraCol = DsPixelPalettes.rgb(154, 184, 188)
        val borealCol = DsPixelPalettes.rgb(48, 108, 72)
        val tempCol = DsPixelPalettes.rgb(92, 168, 74)
        val desertCol = DsPixelPalettes.rgb(218, 178, 102)
        val jungleCol = DsPixelPalettes.rgb(34, 118, 72)

        for (py in 0 until h) {
            val latRad = ((0.5f - (py + 0.5f) / h) * PI).toFloat()
            val cosLat = cos(latRad)
            val sinLat = sin(latRad)
            val absLatDeg = abs(latRad * 180f / PI.toFloat())
            val rowOff = py * w

            for (px in 0 until w) {
                val lonRad = (((px + 0.5f) / w - 0.5f) * 2f * PI).toFloat()
                val sx = cosLat * sin(lonRad)
                val sy = sinLat
                val sz = cosLat * cos(lonRad)

                val n1 = sphericalNoise(sx, sy, sz, 2.4f, seed)
                val n2 = sphericalNoise(sx, sy, sz, 5.2f, seed xor 0x517AL)
                val elev = n1 * 0.68f + n2 * 0.32f

                // Background planetary ocean with latitude climate belts & minor archipelago islands
                val col = when {
                    absLatDeg > 71f + (n2 - 0.5f) * 10f -> if ((px + py) and 3 == 0) iceShadow else iceCap
                    elev > 0.64f -> when {
                        absLatDeg > 56f -> tundraCol
                        absLatDeg > 40f -> borealCol
                        absLatDeg in 18f..32f && n2 > 0.42f -> desertCol
                        absLatDeg < 16f -> jungleCol
                        else -> tempCol
                    }
                    elev > 0.59f -> seaShallow
                    elev > 0.50f -> seaMid
                    elev > 0.36f -> seaDeep
                    else -> seaAbyss
                }
                terrain[rowOff + px] = if (darkTheme) DsPixelPalettes.shade(col, 0.86f, 0.88f, 0.96f) else col

                // Equatorial + mid-latitude cloud cover bands
                val band = sin(latRad * 3.0f).toFloat().let { abs(it) }
                val cNoise = sphericalNoise(sx * 1.3f, sy, sz * 1.3f, 4.4f, seed xor 0xC10DL)
                val cDensity = (cNoise - 0.54f + band * 0.14f) * 420f
                clouds[rowOff + px] = cDensity.toInt().coerceIn(0, 255).toByte()
            }
        }

        // Stamp every REAL generated region onto its planetary coordinates!
        val placements = placeRegionsOnPlanet(world)
        val regionById = world.regions.associateBy { it.id }
        val pinsByRegion = world.pins.groupBy { it.regionId }

        for (p in placements) {
            val r = regionById[p.regionId] ?: continue
            val halfLon = p.spanLonDeg * 0.5f
            val halfLat = p.spanLatDeg * 0.5f
            val yMin = (((90f - (p.coord.latDeg + halfLat)) / 180f) * h).toInt().coerceIn(0, h - 1)
            val yMax = (((90f - (p.coord.latDeg - halfLat)) / 180f) * h).toInt().coerceIn(0, h - 1)
            val stepsX = ((p.spanLonDeg / 360f) * w).toInt().coerceAtLeast(8)

            for (py in yMin..yMax) {
                val vNorm = ((py - yMin).toFloat() / (yMax - yMin).coerceAtLeast(1)).coerceIn(0f, 1f)
                val ry = (vNorm * (r.height - 1)).toInt().coerceIn(0, r.height - 1)
                val rowOff = py * w
                for (ix in 0..stepsX) {
                    val uNorm = ix.toFloat() / stepsX.coerceAtLeast(1)
                    val rx = (uNorm * (r.width - 1)).toInt().coerceIn(0, r.width - 1)
                    val biome = r.biomeAt(rx, ry)
                    val lonDeg = wrapLon(p.coord.lonDeg - halfLon + uNorm * p.spanLonDeg)
                    val px = (((lonDeg + 180f) / 360f) * w).toInt().let { ((it % w) + w) % w }
                    if (biome.isWater) {
                        // Subtle turquoise coastal shelf around real continents
                        if (biome == TtrpgBiome.COASTAL_SEA || biome == TtrpgBiome.FRESHWATER_LAKE) {
                            terrain[rowOff + px] = if (darkTheme) DsPixelPalettes.shade(seaShallow, 0.8f) else seaShallow
                        }
                    } else {
                        val c = biome.dayColorArgb.toInt()
                        val elevBoost = 0.90f + (r.elevationAt(rx, ry) / 100f) * 0.24f
                        val finalCol = DsPixelPalettes.shade(c, if (darkTheme) elevBoost * 0.86f else elevBoost)
                        terrain[rowOff + px] = finalCol
                        if (biome == TtrpgBiome.URBAN_METRO) {
                            lights[rowOff + px] = 220.toByte()
                        }
                    }
                }
            }

            // Stamp glowing amber city/league/shrine lights on the night hemisphere!
            val rPins = pinsByRegion[r.id].orEmpty()
            for (pin in rPins) {
                val uNorm = pin.tileX.toFloat() / (r.width - 1).coerceAtLeast(1)
                val vNorm = pin.tileY.toFloat() / (r.height - 1).coerceAtLeast(1)
                val lonDeg = wrapLon(p.coord.lonDeg - halfLon + uNorm * p.spanLonDeg)
                val latDeg = (p.coord.latDeg + halfLat - vNorm * p.spanLatDeg).coerceIn(-89f, 89f)
                val px = (((lonDeg + 180f) / 360f) * w).toInt().let { ((it % w) + w) % w }
                val py = (((90f - latDeg) / 180f) * h).toInt().coerceIn(0, h - 1)
                val intensity = when (pin.category) {
                    TtrpgPinCategory.LEAGUE, TtrpgPinCategory.CITY -> 255
                    TtrpgPinCategory.GYM, TtrpgPinCategory.TOWN, TtrpgPinCategory.PORT -> 210
                    TtrpgPinCategory.SHRINE -> 190
                    else -> 120
                }
                lights[py * w + px] = maxOf(lights[py * w + px].toInt() and 0xFF, intensity).toByte()
            }
        }

        return PlanetTexture(world.id, w, h, terrain, lights, clouds, placements)
    }

    /**
     * Zero-allocation per-frame pixel-art sphere renderer writing straight into `out`.
     * Uses pre-baked SphereNormal LUT, axial-tilt solar vector, Bayer terminator dithering,
     * independent cloud drift, glowing night cities, ocean currents, and atmospheric rim halo.
     */
    fun renderGlobeFrame(
        out: IntArray,
        lut: PlanetSphereLut,
        texture: PlanetTexture,
        yawRad: Float,
        pitchRad: Float,
        sunLonRad: Float,
        season: WorldSeason,
        cloudShift: Float,
        currentShift: Float,
        showClouds: Boolean,
        showDayNight: Boolean,
        showCurrents: Boolean
    ) {
        out.fill(0) // transparent outside the sphere disk
        val texW = texture.width
        val texH = texture.height
        val terrain = texture.terrainArgb
        val lights = texture.nightLights
        val clouds = texture.clouds

        val cosYaw = cos(yawRad)
        val sinYaw = sin(yawRad)
        val cosPitch = cos(pitchRad)
        val sinPitch = sin(pitchRad)

        // Solar light vector in WORLD sphere coordinates with ±23.4° axial tilt!
        val tiltRad = (axialTiltForSeason(season) * PI / 180.0).toFloat()
        val cosTilt = cos(tiltRad)
        val sinTilt = sin(tiltRad)
        val sunX = cosTilt * sin(sunLonRad)
        val sunY = sinTilt
        val sunZ = cosTilt * cos(sunLonRad)

        val invTwoPi = (1.0 / (2.0 * PI)).toFloat()
        val invPi = (1.0 / PI).toFloat()
        val cloudPxShift = (cloudShift * texW).toInt()
        val currentPxShift = (currentShift * texW).toInt()

        val nightCityColor = DsPixelPalettes.rgb(255, 214, 102)
        val rimDay = DsPixelPalettes.rgb(122, 224, 255)
        val rimNight = DsPixelPalettes.rgb(42, 78, 138)
        val cloudWhite = DsPixelPalettes.rgb(242, 248, 255)
        val currentCol = DsPixelPalettes.rgb(126, 226, 246)
        val diameter = lut.diameter

        val idxArr = lut.pixelIndices
        val nxArr = lut.nx
        val nyArr = lut.ny
        val nzArr = lut.nz
        val total = lut.count

        for (i in 0 until total) {
            val dst = idxArr[i]
            val px = dst % diameter
            val py = dst / diameter
            val vx = nxArr[i]
            // Screen Y points down, world Y points North (+up)
            val vy = -nyArr[i]
            val vz = nzArr[i]

            // Rotate view normal by camera pitch (around X), then yaw (around Y)
            val ry = vy * cosPitch - vz * sinPitch
            val rz1 = vy * sinPitch + vz * cosPitch
            val wx = vx * cosYaw + rz1 * sinYaw
            val wz = -vx * sinYaw + rz1 * cosYaw
            val wy = ry.coerceIn(-1f, 1f)

            // Spherical -> equirectangular texture coordinates
            var u = 0.5f + atan2(wx, wz) * invTwoPi
            if (u < 0f) u += 1f
            if (u >= 1f) u -= 1f
            val v = 0.5f - asin(wy) * invPi
            val tx = ((u * texW).toInt()).coerceIn(0, texW - 1)
            val ty = ((v * texH).toInt()).coerceIn(0, texH - 1)
            val tIdx = ty * texW + tx

            var col = terrain[tIdx]

            // Subtle swirling ocean current streaks along equatorial & mid-latitude seas
            if (showCurrents && (ty in 54..72 || ty in 28..36 || ty in 92..100)) {
                val r = DsPixelPalettes.r(col)
                val b = DsPixelPalettes.b(col)
                if (b > r + 40 && (((tx + currentPxShift) and 15) in 0..4) && ((ty and 3) == 0)) {
                    col = DsPixelPalettes.blend(col, currentCol, 0.30f)
                }
            }

            // Independent drifting pixel cloud cover band
            if (showClouds) {
                val cTx = ((tx + cloudPxShift) % texW + texW) % texW
                val cVal = clouds[ty * texW + cTx].toInt() and 0xFF
                if (cVal > 110) {
                    col = DsPixelPalettes.blend(col, cloudWhite, if (cVal > 180) 0.72f else 0.38f)
                }
            }

            // Bayer 4-step retro Day/Night terminator shading + glowing amber city lights!
            if (showDayNight) {
                val ndl = wx * sunX + wy * sunY + wz * sunZ
                val bayer = (DsPixelPalettes.bayer2x2(px, py) - 1.5f) * 0.045f
                val lit = ndl + bayer
                col = when {
                    lit < -0.10f -> {
                        val nightCol = DsPixelPalettes.blend(DsPixelPalettes.shade(col, 0.32f, 0.38f, 0.62f), DsPixelPalettes.rgb(12, 20, 48), 0.36f)
                        val lightAmt = lights[tIdx].toInt() and 0xFF
                        if (lightAmt > 100) DsPixelPalettes.blend(nightCol, nightCityColor, lightAmt / 255f) else nightCol
                    }
                    lit < 0.08f -> {
                        val duskCol = DsPixelPalettes.blend(DsPixelPalettes.shade(col, 0.66f, 0.56f, 0.66f), DsPixelPalettes.rgb(218, 118, 86), 0.24f)
                        val lightAmt = lights[tIdx].toInt() and 0xFF
                        if (lightAmt > 160) DsPixelPalettes.blend(duskCol, nightCityColor, 0.55f) else duskCol
                    }
                    lit < 0.42f -> DsPixelPalettes.shade(col, 0.90f, 0.92f, 0.96f)
                    else -> DsPixelPalettes.shade(col, 1.08f, 1.06f, 1.02f)
                }
            }

            // Crisp atmospheric horizon limb glow (sunlit cyan rim vs cool night indigo rim)
            if (vz < 0.22f) {
                val rimAmt = ((0.22f - vz) / 0.22f) * 0.62f
                val rimTint = if (!showDayNight || (wx * sunX + wy * sunY + wz * sunZ) > -0.05f) rimDay else rimNight
                col = DsPixelPalettes.blend(col, rimTint, rimAmt)
            }

            out[dst] = col or (0xFF shl 24)
        }
    }

    /** Projects a planetary (lat, lon) onto screen space with front-hemisphere visibility flag. */
    fun projectPoint(
        latDeg: Float,
        lonDeg: Float,
        yawRad: Float,
        pitchRad: Float,
        radiusPx: Float,
        centerX: Float,
        centerY: Float,
        altitudeScale: Float = 1f
    ): ProjectedPoint {
        val latR = (latDeg * PI / 180.0).toFloat()
        val lonR = (lonDeg * PI / 180.0).toFloat()
        val cosLat = cos(latR)
        val wx = cosLat * sin(lonR) * altitudeScale
        val wy = sin(latR) * altitudeScale
        val wz = cosLat * cos(lonR) * altitudeScale

        // Inverse yaw (around Y) then inverse pitch (around X)
        val cosY = cos(-yawRad)
        val sinY = sin(-yawRad)
        val vx = wx * cosY + wz * sinY
        val vz1 = -wx * sinY + wz * cosY

        val cosP = cos(-pitchRad)
        val sinP = sin(-pitchRad)
        val vy = wy * cosP - vz1 * sinP
        val vz = wy * sinP + vz1 * cosP

        return ProjectedPoint(
            x = centerX + vx * radiusPx,
            y = centerY - vy * radiusPx,
            zDepth = vz,
            visible = vz >= -0.02f
        )
    }

    /** Samples an elevated great-circle arc between two planetary coordinates (handles ±180° cleanly). */
    fun sampleGreatCircleArc(
        from: PlanetCoord,
        to: PlanetCoord,
        steps: Int = 20,
        maxAltitude: Float = 0.14f,
        outCoords: MutableList<Triple<Float, Float, Float>> = ArrayList(steps + 1)
    ): List<Triple<Float, Float, Float>> {
        outCoords.clear()
        val lat1 = (from.latDeg * PI / 180.0).toFloat()
        val lon1 = (from.lonDeg * PI / 180.0).toFloat()
        val lat2 = (to.latDeg * PI / 180.0).toFloat()
        val lon2 = (to.lonDeg * PI / 180.0).toFloat()

        val x1 = cos(lat1) * sin(lon1); val y1 = sin(lat1); val z1 = cos(lat1) * cos(lon1)
        val x2 = cos(lat2) * sin(lon2); val y2 = sin(lat2); val z2 = cos(lat2) * cos(lon2)
        val dot = (x1 * x2 + y1 * y2 + z1 * z2).coerceIn(-1f, 1f)
        val omega = acos(dot)
        val sinOmega = sin(omega)

        for (i in 0..steps) {
            val t = i.toFloat() / steps.coerceAtLeast(1)
            val vx: Float; val vy: Float; val vz: Float
            if (sinOmega < 0.001f) {
                vx = x1 + (x2 - x1) * t; vy = y1 + (y2 - y1) * t; vz = z1 + (z2 - z1) * t
            } else {
                val a = sin((1f - t) * omega) / sinOmega
                val b = sin(t * omega) / sinOmega
                vx = a * x1 + b * x2; vy = a * y1 + b * y2; vz = a * z1 + b * z2
            }
            val len = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.0001f)
            val lat = (asin((vy / len).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
            val lon = (atan2(vx / len, vz / len) * 180.0 / PI).toFloat()
            val alt = 1f + sin(t * PI.toFloat()) * maxAltitude
            outCoords.add(Triple(lat, lon, alt))
        }
        return outCoords
    }
}

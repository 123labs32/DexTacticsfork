package com.example.domain

/**
 * Throttled, allocation-free living world simulation snapshot cache.
 * Eliminates per-frame Random/ArrayList/object allocations inside 60–120 FPS globe & map draw loops.
 */
class AtlasLivingSnapshotCache {
    private var lastFrontSeed: Long = Long.MIN_VALUE
    private var lastFrontDay: Int = Int.MIN_VALUE
    private var lastFrontHour: Int = Int.MIN_VALUE
    private var cachedFronts: List<WeatherFront> = emptyList()

    private var lastShipPlacementHash: Int = Int.MIN_VALUE
    private var lastShipBucket: Int = Int.MIN_VALUE
    private var cachedShips: List<WorldFrontsAndFactionsEngine.TradeShipMarker> = emptyList()

    /** Returns cached active weather fronts, recomputing only when seed/day/hour changes. */
    fun getActiveFronts(worldSeed: Long, worldDay: Int, hourOfDay: Int): List<WeatherFront> {
        if (worldSeed == lastFrontSeed && worldDay == lastFrontDay && hourOfDay == lastFrontHour) {
            return cachedFronts
        }
        lastFrontSeed = worldSeed
        lastFrontDay = worldDay
        lastFrontHour = hourOfDay
        cachedFronts = WorldFrontsAndFactionsEngine.computeActiveFronts(worldSeed, worldDay, hourOfDay)
        return cachedFronts
    }

    /**
     * Returns cached trade ship positions quantized to ~15 FPS visual buckets (0.066s)
     * so 60/90/120 Hz redraws allocate zero lists and zero marker objects between simulation ticks.
     */
    fun getTradeShips(
        placements: List<PlanetRegionPlacement>,
        timeSec: Float
    ): List<WorldFrontsAndFactionsEngine.TradeShipMarker> {
        if (placements.size < 2) {
            if (cachedShips.isNotEmpty()) cachedShips = emptyList()
            return cachedShips
        }
        val bucket = (timeSec * 15f).toInt()
        val pHash = placementsHash(placements)
        if (pHash == lastShipPlacementHash && bucket == lastShipBucket) {
            return cachedShips
        }
        lastShipPlacementHash = pHash
        lastShipBucket = bucket
        cachedShips = WorldFrontsAndFactionsEngine.computeTradeShips(placements, bucket / 15f)
        return cachedShips
    }

    fun clear() {
        lastFrontSeed = Long.MIN_VALUE
        lastFrontDay = Int.MIN_VALUE
        lastFrontHour = Int.MIN_VALUE
        cachedFronts = emptyList()
        lastShipPlacementHash = Int.MIN_VALUE
        lastShipBucket = Int.MIN_VALUE
        cachedShips = emptyList()
    }

    private fun placementsHash(placements: List<PlanetRegionPlacement>): Int {
        var h = placements.size
        for (i in placements.indices) {
            val p = placements[i]
            h = h * 31 + p.regionId.hashCode()
            h = h * 31 + p.coord.latDeg.toRawBits()
            h = h * 31 + p.coord.lonDeg.toRawBits()
        }
        return h
    }
}

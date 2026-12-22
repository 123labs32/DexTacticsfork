package com.example.domain

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Multi-point Ruler measurement calculator for the World Atlas.
 * Computes exact Bresenham tile crossings between waypoints, tabletop km,
 * cumulative movement cost, estimated travel days, and terrain breakdown.
 */
data class RulerPoint(val x: Int, val y: Int)

data class RulerSummary(
    val waypoints: List<RulerPoint>,
    val totalTiles: Int,
    val distanceKm: Float,
    val totalMoveCost: Float,
    val estimatedDays: Float,
    val waterTiles: Int,
    val roughTiles: Int,
    val roadTiles: Int
)

object RulerMetrics {
    const val KM_PER_TILE = 1.5f

    fun measure(region: TtrpgRegion, waypoints: List<RulerPoint>): RulerSummary {
        if (waypoints.size < 2) {
            return RulerSummary(waypoints, 0, 0f, 0f, 0f, 0, 0, 0)
        }
        var totalTiles = 0
        var moveCost = 0f
        var water = 0
        var rough = 0
        var roads = 0

        for (i in 0 until waypoints.size - 1) {
            val a = waypoints[i]
            val b = waypoints[i + 1]
            val line = bresenham(a.x, a.y, b.x, b.y)
            // Skip starting tile of each segment so shared waypoints aren't double-counted
            for (k in 1 until line.size) {
                val (tx, ty) = line[k]
                if (!region.inBounds(tx, ty)) continue
                totalTiles++
                moveCost += WorldTravelPlanner.moveCostForTile(region, tx, ty)
                val bType = region.biomeAt(tx, ty)
                when {
                    region.roadAt(tx, ty) > 0 -> roads++
                    bType.isWater -> water++
                    bType == TtrpgBiome.MOUNTAIN_PEAK || bType == TtrpgBiome.VOLCANIC_CALDERA ||
                        bType == TtrpgBiome.SNOW_ALPINE || bType == TtrpgBiome.VICTORY_PASS ||
                        bType == TtrpgBiome.SWAMP_MARSH || bType == TtrpgBiome.JUNGLE -> rough++
                }
            }
        }
        val days = ceil((moveCost / 4.0f) * 2f) / 2f
        return RulerSummary(
            waypoints = waypoints,
            totalTiles = totalTiles,
            distanceKm = totalTiles * KM_PER_TILE,
            totalMoveCost = moveCost,
            estimatedDays = days,
            waterTiles = water,
            roughTiles = rough,
            roadTiles = roads
        )
    }

    private fun bresenham(x0: Int, y0: Int, x1: Int, y1: Int): List<Pair<Int, Int>> {
        val result = ArrayList<Pair<Int, Int>>(max(abs(x1 - x0), abs(y1 - y0)) + 2)
        var x = x0
        var y = y0
        val dx = abs(x1 - x0)
        val dy = abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy
        while (true) {
            result += x to y
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 > -dy) { err -= dy; x += sx }
            if (e2 < dx) { err += dx; y += sy }
        }
        return result
    }
}

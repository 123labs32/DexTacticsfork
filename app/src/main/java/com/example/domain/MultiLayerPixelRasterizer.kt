package com.example.domain

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure Kotlin (zero Android imports) Native DS Pixel Sky & Underground Chunk Rasterizer
 * with radial Bayer-dithered Lantern Dynamic Lighting for Underground caverns.
 */
object MultiLayerPixelRasterizer {
    private const val TILE = DsPixelSpriteAtlas.TILE

    private fun bayer4(x: Int, y: Int): Int {
        val bx = x and 3
        val by = y and 3
        return when (by) {
            0 -> when (bx) { 0 -> 0; 1 -> 8; 2 -> 2; else -> 10 }
            1 -> when (bx) { 0 -> 12; 1 -> 4; 2 -> 14; else -> 6 }
            2 -> when (bx) { 0 -> 3; 1 -> 11; 2 -> 1; else -> 9 }
            else -> when (bx) { 0 -> 15; 1 -> 7; 2 -> 13; else -> 5 }
        }
    }

    /** Enhanced DS pixel-art Sky chunk with double-layered cloud decks, drop shadows & jetstreams. */
    fun rasterizeEnhancedSkyChunk(
        out: IntArray,
        dl: DerivedLayerMap,
        seed: Long,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        darkTheme: Boolean,
        animFrame: Int
    ) {
        val outW = (ex - sx) * TILE
        val skyZenith = if (darkTheme) DsPixelPalettes.rgb(16, 28, 56) else DsPixelPalettes.rgb(72, 152, 224)
        val skyMid = if (darkTheme) DsPixelPalettes.rgb(24, 42, 76) else DsPixelPalettes.rgb(104, 184, 244)
        val skyHorizon = if (darkTheme) DsPixelPalettes.rgb(34, 54, 92) else DsPixelPalettes.rgb(154, 212, 250)
        val cloudHi = if (darkTheme) DsPixelPalettes.rgb(142, 166, 200) else DsPixelPalettes.rgb(248, 252, 255)
        val cloudMid = if (darkTheme) DsPixelPalettes.rgb(102, 124, 158) else DsPixelPalettes.rgb(220, 236, 252)
        val cloudSh = if (darkTheme) DsPixelPalettes.rgb(66, 84, 114) else DsPixelPalettes.rgb(174, 200, 228)
        val islandRim = if (darkTheme) DsPixelPalettes.rgb(76, 134, 86) else DsPixelPalettes.rgb(138, 210, 92)
        val islandTop = if (darkTheme) DsPixelPalettes.rgb(52, 98, 66) else DsPixelPalettes.rgb(98, 172, 74)
        val islandRock = if (darkTheme) DsPixelPalettes.rgb(68, 58, 72) else DsPixelPalettes.rgb(134, 108, 86)
        val islandShadow = DsPixelPalettes.rgb(42, 62, 96)
        val roostGold = DsPixelPalettes.rgb(248, 204, 72)
        val jetCol = if (darkTheme) DsPixelPalettes.rgb(122, 224, 248) else DsPixelPalettes.rgb(232, 250, 255)
        val windShift = (animFrame and 3) * 2

        for (ty in sy until ey) {
            val oy = (ty - sy) * TILE
            val vFrac = ty.toFloat() / dl.height.coerceAtLeast(1)
            val baseSky = when {
                vFrac < 0.35f -> skyZenith
                vFrac < 0.72f -> skyMid
                else -> skyHorizon
            }
            for (tx in sx until ex) {
                val ox = (tx - sx) * TILE
                val tk = dl.tileAt(tx, ty)
                val h = DsPixelPalettes.hash256(tx, ty, seed xor 0x51A7L)
                for (py in 0 until TILE) {
                    val rowOff = (oy + py) * outW + ox
                    for (px in 0 until TILE) {
                        var col = if (bayer4(px, py) > 12 && ((px + py + h) and 3) == 0) skyHorizon else baseSky
                        when (tk) {
                            LayerTileKind.CLOUD_BANK -> {
                                val dx = px - 7
                                val dy = py - 8
                                val d2 = dx * dx + dy * dy
                                val puff2 = (px - 11) * (px - 11) + (py - 9) * (py - 9)
                                val puff3 = (px - 4) * (px - 4) + (py - 9) * (py - 9)
                                if (d2 <= 36 || puff2 <= 18 || puff3 <= 18) {
                                    col = when {
                                        py <= 6 -> cloudHi
                                        py <= 10 -> cloudMid
                                        else -> cloudSh
                                    }
                                }
                            }
                            LayerTileKind.WIND_CURRENT -> {
                                val waveY = (py == 4 || py == 9 || py == 13)
                                if (waveY && ((px + windShift + (py * 2)) and 7) < 4) {
                                    col = jetCol
                                }
                            }
                            LayerTileKind.FLOATING_ISLAND -> {
                                if (py in 13..15 && px in 4..12) {
                                    col = islandShadow
                                } else if (py in 2..8 && px in 2..13) {
                                    col = if (py == 2 || px == 2) islandRim else islandTop
                                } else if (py in 9..12 && px in (3 + (py - 9))..(12 - (py - 9))) {
                                    col = islandRock
                                }
                            }
                            LayerTileKind.SKY_ROOST -> {
                                if (py in 1..13 && px in 1..14) {
                                    col = if (py in 1..8) islandTop else islandRock
                                }
                                val dx = px - 7
                                val dy = py - 6
                                if (dx * dx + dy * dy in 5..14) col = roostGold
                                if (dx * dx + dy * dy <= 2) col = cloudHi
                            }
                            LayerTileKind.STORM_SQUALL -> {
                                val dx = px - 7
                                val dy = py - 7
                                if (dx * dx + dy * dy <= 48) {
                                    col = if (py < 7) DsPixelPalettes.rgb(74, 86, 114) else DsPixelPalettes.rgb(42, 50, 74)
                                }
                                if (animFrame and 1 == 0 && py in 6..12 && px == 7 + ((py and 1) * 2)) {
                                    col = roostGold
                                }
                            }
                            else -> Unit
                        }
                        out[rowOff + px] = col
                    }
                }
            }
        }
    }

    /**
     * Enhanced DS pixel-art Underground chunk with glowing crystal veins, magma fissures,
     * minecart tracks, stalagmite tips, and optional Bayer-dithered radial Lantern lighting.
     */
    fun rasterizeEnhancedUndergroundChunk(
        out: IntArray,
        dl: DerivedLayerMap,
        seed: Long,
        sx: Int,
        sy: Int,
        ex: Int,
        ey: Int,
        darkTheme: Boolean,
        animFrame: Int,
        lanternTileX: Int = -1,
        lanternTileY: Int = -1,
        lanternRadiusTiles: Float = 7.5f
    ) {
        val outW = (ex - sx) * TILE
        val rockBase = if (darkTheme) DsPixelPalettes.rgb(28, 26, 36) else DsPixelPalettes.rgb(66, 60, 56)
        val rockHi = if (darkTheme) DsPixelPalettes.rgb(48, 44, 60) else DsPixelPalettes.rgb(96, 88, 82)
        val rockEdge = if (darkTheme) DsPixelPalettes.rgb(18, 16, 24) else DsPixelPalettes.rgb(42, 38, 36)
        val floorCol = if (darkTheme) DsPixelPalettes.rgb(54, 48, 46) else DsPixelPalettes.rgb(118, 102, 86)
        val floorAlt = if (darkTheme) DsPixelPalettes.rgb(66, 58, 56) else DsPixelPalettes.rgb(134, 118, 100)
        val railCol = DsPixelPalettes.rgb(218, 226, 236)
        val crystalCol = DsPixelPalettes.rgb(86, 224, 246)
        val crystalHi = DsPixelPalettes.rgb(222, 252, 255)
        val magmaCol = DsPixelPalettes.rgb(244, 104, 28)
        val magmaCore = DsPixelPalettes.rgb(255, 222, 102)
        val fossilCol = DsPixelPalettes.rgb(238, 220, 178)
        val lakeCol = DsPixelPalettes.rgb(34, 128, 196)
        val useLantern = lanternTileX >= 0 && lanternTileY >= 0 && lanternRadiusTiles > 1f
        val pulse = if (animFrame and 1 == 0) 0 else 1

        for (ty in sy until ey) {
            val oy = (ty - sy) * TILE
            for (tx in sx until ex) {
                val ox = (tx - sx) * TILE
                val tk = dl.tileAt(tx, ty)
                val h = DsPixelPalettes.hash256(tx, ty, seed xor 0x3C47L)
                val distToLantern = if (useLantern) {
                    val dx = (tx - lanternTileX).toFloat()
                    val dy = (ty - lanternTileY).toFloat()
                    sqrt(dx * dx + dy * dy)
                } else 0f
                val lanternEmissive = (tk == LayerTileKind.CRYSTAL_VEIN || tk == LayerTileKind.MAGMA_VENT)

                for (py in 0 until TILE) {
                    val rowOff = (oy + py) * outW + ox
                    for (px in 0 until TILE) {
                        var col = if (tk == LayerTileKind.SOLID_ROCK) {
                            when {
                                py == 0 || py == 15 -> rockEdge
                                (px + py + (h and 3)) % 7 == 0 -> rockHi
                                else -> rockBase
                            }
                        } else {
                            if (((px * 3 + py + h) and 7) == 0) floorAlt else floorCol
                        }

                        when (tk) {
                            LayerTileKind.TUNNEL_RAIL -> {
                                if (py == 5 || py == 10) col = railCol
                                else if (py in 4..11 && (px % 4 == 0)) col = DsPixelPalettes.trunkLight
                            }
                            LayerTileKind.CRYSTAL_VEIN -> {
                                val dist = abs(px - 7) + abs(py - 7)
                                if (dist <= 4 + pulse) {
                                    col = if (px <= 7 && py <= 7) crystalHi else crystalCol
                                }
                            }
                            LayerTileKind.FOSSIL_BED -> {
                                val dx = px - 7
                                val dy = py - 7
                                val d2 = dx * dx + dy * dy
                                if (d2 in 5..14 || d2 <= 2) col = fossilCol
                            }
                            LayerTileKind.MAGMA_VENT -> {
                                val dx = px - 7
                                val dy = py - 7
                                val d2 = dx * dx + dy * dy
                                if (d2 <= 10 + pulse * 3) col = magmaCore
                                else if (d2 <= 26) col = magmaCol
                                else if ((px + py) % 9 == 0) col = magmaCol
                            }
                            LayerTileKind.SUB_LAKE -> {
                                col = if ((py == 3 || py == 11) && ((px + pulse) in 3..9)) crystalHi else lakeCol
                            }
                            LayerTileKind.SOLID_ROCK -> {
                                // Occasional crisp stalagmite pixel spire on cave rock
                                if (h > 215 && py in 5..11 && abs(px - 7) <= (py - 5) / 2) {
                                    col = rockHi
                                }
                            }
                            else -> Unit
                        }

                        // Apply stepped Bayer-dithered radial Lantern darkness outside light radius
                        if (useLantern && !lanternEmissive && distToLantern > lanternRadiusTiles * 0.55f) {
                            val t = ((distToLantern - lanternRadiusTiles * 0.55f) / (lanternRadiusTiles * 0.85f)).coerceIn(0f, 1f)
                            val bThresh = bayer4(px, py) / 16f
                            if (t > 0.82f && bThresh < t) {
                                col = DsPixelPalettes.shade(col, 0.28f)
                            } else if (t > 0.35f && bThresh < t) {
                                col = DsPixelPalettes.shade(col, 0.56f)
                            }
                        }
                        out[rowOff + px] = col
                    }
                }
            }
        }
    }
}

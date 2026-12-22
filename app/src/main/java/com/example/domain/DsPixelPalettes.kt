package com.example.domain

/**
 * Curated Gen 4/5 Nintendo DS (HeartGold/SoulSilver + Black/White) 4-shade color ramps.
 * Every ramp follows: outline (tinted dark, never harsh #000000), shadow, base, highlight, accent.
 * Pure Kotlin (ARGB Ints) so unit tests and direct IntArray pixel blitting run with zero Android deps.
 */
data class DsRamp(
    val outline: Int,
    val shadow: Int,
    val base: Int,
    val highlight: Int,
    val accent: Int
)

object DsPixelPalettes {

    fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    fun r(c: Int): Int = (c ushr 16) and 0xFF
    fun g(c: Int): Int = (c ushr 8) and 0xFF
    fun b(c: Int): Int = c and 0xFF
    fun a(c: Int): Int = (c ushr 24) and 0xFF

    fun blend(dst: Int, src: Int, alpha: Float): Int {
        val t = alpha.coerceIn(0f, 1f)
        val inv = 1f - t
        return rgb(
            (r(dst) * inv + r(src) * t).toInt(),
            (g(dst) * inv + g(src) * t).toInt(),
            (b(dst) * inv + b(src) * t).toInt()
        )
    }

    /** Multiplies RGB channels while clamping cleanly; keeps 100% opaque alpha. */
    fun shade(c: Int, mulR: Float, mulG: Float = mulR, mulB: Float = mulR): Int = rgb(
        (r(c) * mulR).toInt().coerceIn(0, 255),
        (g(c) * mulG).toInt().coerceIn(0, 255),
        (b(c) * mulB).toInt().coerceIn(0, 255)
    )

    /** Applies DS-style atmospheric lighting (Day / Dawn / Dusk / Night / Dark chassis). */
    fun applyLighting(c: Int, timeOfDay: TimeOfDay, darkTheme: Boolean): Int {
        val baseAdjusted = if (darkTheme) shade(c, 0.72f, 0.75f, 0.84f) else c
        return when (timeOfDay) {
            TimeOfDay.DAWN -> blend(baseAdjusted, rgb(246, 178, 122), 0.16f)
            TimeOfDay.DAY -> baseAdjusted
            TimeOfDay.DUSK -> blend(baseAdjusted, rgb(230, 126, 94), 0.22f)
            TimeOfDay.NIGHT -> blend(shade(baseAdjusted, 0.56f, 0.62f, 0.82f), rgb(24, 38, 86), 0.28f)
        }
    }

    // Core DS material ramps (HGSS earthy warmth + BW punchy readability)
    val foam = rgb(236, 250, 255)
    val foamSoft = rgb(164, 228, 246)
    val cliffTopRim = rgb(242, 232, 200)
    val cliffRockLight = rgb(156, 134, 112)
    val cliffRockMid = rgb(118, 98, 80)
    val cliffRockDark = rgb(78, 62, 54)
    val cliffShadow = rgb(44, 36, 38)
    val trunkLight = rgb(146, 98, 60)
    val trunkDark = rgb(88, 56, 36)
    val groundShadow = argb(96, 24, 32, 42)
    val windowDay = rgb(120, 184, 222)
    val windowNightGlow = rgb(255, 224, 118)
    val roadOutline = rgb(104, 78, 52)
    val roadEdge = rgb(196, 162, 108)
    val roadCenter = rgb(236, 212, 158)
    val riverDeep = rgb(42, 134, 204)
    val riverMid = rgb(72, 176, 232)
    val riverSparkle = rgb(214, 246, 255)
    val bridgeRail = rgb(108, 70, 40)
    val bridgePlank = rgb(186, 138, 84)
    val bridgeLight = rgb(222, 180, 124)

    // 4-band Ocean depth colors (day base, lighting applied dynamically)
    fun waterBands(season: WorldSeason, darkTheme: Boolean, timeOfDay: TimeOfDay): IntArray {
        val raw = when (season) {
            WorldSeason.WINTER -> intArrayOf(
                rgb(96, 198, 222), // shallow icy turquoise
                rgb(54, 146, 192), // mid
                rgb(28, 92, 144),  // deep
                rgb(16, 52, 94)    // abyss
            )
            WorldSeason.AUTUMN -> intArrayOf(
                rgb(78, 186, 212),
                rgb(42, 134, 178),
                rgb(24, 84, 134),
                rgb(14, 48, 90)
            )
            else -> intArrayOf(
                rgb(86, 206, 234), // classic bright HGSS/BW coastal shallow cyan
                rgb(44, 152, 208), // cerulean mid sea
                rgb(24, 96, 158),  // rich cobalt deep
                rgb(14, 56, 104)   // abyssal navy
            )
        }
        return IntArray(4) { applyLighting(raw[it], timeOfDay, darkTheme) }
    }

    /** Returns the curated Gen 4/5 4-shade ramp for any biome, shifted authentically by season. */
    fun biomeRamp(
        biome: TtrpgBiome,
        season: WorldSeason,
        darkTheme: Boolean,
        timeOfDay: TimeOfDay
    ): DsRamp {
        val r0 = when (biome) {
            TtrpgBiome.DEEP_OCEAN -> DsRamp(rgb(10, 38, 76), rgb(14, 56, 104), rgb(24, 96, 158), rgb(44, 148, 204), rgb(138, 218, 248))
            TtrpgBiome.COASTAL_SEA -> DsRamp(rgb(18, 72, 118), rgb(34, 132, 188), rgb(64, 184, 224), rgb(124, 222, 246), rgb(232, 250, 255))
            TtrpgBiome.FRESHWATER_LAKE -> DsRamp(rgb(20, 88, 132), rgb(38, 146, 198), rgb(74, 196, 232), rgb(148, 232, 248), rgb(238, 252, 255))
            TtrpgBiome.BEACH_COAST -> DsRamp(rgb(154, 116, 68), rgb(206, 174, 112), rgb(236, 212, 146), rgb(250, 236, 188), rgb(244, 184, 144))
            TtrpgBiome.GRASSLAND -> when (season) {
                WorldSeason.SPRING -> DsRamp(rgb(42, 92, 48), rgb(84, 152, 62), rgb(126, 196, 82), rgb(166, 222, 108), rgb(248, 186, 204))
                WorldSeason.SUMMER -> DsRamp(rgb(36, 86, 44), rgb(74, 144, 58), rgb(112, 184, 72), rgb(156, 216, 98), rgb(248, 224, 96))
                WorldSeason.AUTUMN -> DsRamp(rgb(76, 82, 42), rgb(134, 132, 58), rgb(176, 166, 78), rgb(212, 198, 112), rgb(224, 126, 64))
                WorldSeason.WINTER -> DsRamp(rgb(72, 98, 102), rgb(128, 158, 152), rgb(176, 200, 194), rgb(224, 238, 242), rgb(148, 184, 198))
            }
            TtrpgBiome.MEADOW_FLOWER -> when (season) {
                WorldSeason.SPRING -> DsRamp(rgb(48, 104, 52), rgb(96, 168, 70), rgb(144, 210, 96), rgb(186, 232, 128), rgb(248, 142, 186))
                WorldSeason.SUMMER -> DsRamp(rgb(44, 98, 48), rgb(90, 162, 66), rgb(134, 202, 86), rgb(174, 228, 118), rgb(252, 222, 88))
                WorldSeason.AUTUMN -> DsRamp(rgb(84, 78, 42), rgb(146, 134, 60), rgb(188, 174, 86), rgb(222, 208, 124), rgb(232, 112, 84))
                WorldSeason.WINTER -> DsRamp(rgb(82, 106, 112), rgb(146, 174, 176), rgb(196, 218, 220), rgb(238, 246, 250), rgb(186, 208, 236))
            }
            TtrpgBiome.TEMPERATE_FOREST -> when (season) {
                WorldSeason.SPRING -> DsRamp(rgb(24, 62, 36), rgb(44, 104, 52), rgb(72, 146, 68), rgb(116, 184, 86), rgb(248, 178, 198))
                WorldSeason.SUMMER -> DsRamp(rgb(20, 56, 34), rgb(38, 96, 48), rgb(62, 134, 62), rgb(104, 174, 78), rgb(164, 214, 98))
                WorldSeason.AUTUMN -> DsRamp(rgb(64, 38, 28), rgb(128, 68, 36), rgb(184, 104, 42), rgb(228, 162, 64), rgb(206, 68, 56))
                WorldSeason.WINTER -> DsRamp(rgb(44, 68, 76), rgb(76, 112, 114), rgb(118, 152, 154), rgb(228, 240, 246), rgb(244, 250, 255))
            }
            TtrpgBiome.JUNGLE -> DsRamp(rgb(14, 50, 38), rgb(24, 82, 58), rgb(42, 122, 82), rgb(78, 166, 104), rgb(236, 198, 74))
            TtrpgBiome.SWAMP_MARSH -> DsRamp(rgb(36, 52, 38), rgb(64, 88, 60), rgb(94, 120, 82), rgb(128, 150, 106), rgb(134, 104, 172))
            TtrpgBiome.DESERT_DUNES -> DsRamp(rgb(138, 92, 48), rgb(188, 138, 74), rgb(224, 178, 102), rgb(244, 212, 142), rgb(88, 152, 76))
            TtrpgBiome.BADLANDS_CANYON -> DsRamp(rgb(96, 44, 32), rgb(146, 76, 48), rgb(192, 112, 72), rgb(224, 154, 104), rgb(236, 198, 138))
            TtrpgBiome.HIGHLAND_HILLS -> when (season) {
                WorldSeason.AUTUMN -> DsRamp(rgb(72, 68, 44), rgb(124, 118, 72), rgb(164, 152, 98), rgb(198, 186, 128), rgb(144, 122, 96))
                WorldSeason.WINTER -> DsRamp(rgb(74, 88, 96), rgb(122, 140, 146), rgb(170, 188, 192), rgb(226, 236, 240), rgb(136, 148, 158))
                else -> DsRamp(rgb(56, 74, 48), rgb(104, 124, 78), rgb(144, 162, 106), rgb(182, 198, 136), rgb(138, 132, 122))
            }
            TtrpgBiome.MOUNTAIN_PEAK -> DsRamp(rgb(58, 62, 72), rgb(102, 108, 120), rgb(140, 146, 158), rgb(188, 194, 204), rgb(238, 246, 252))
            TtrpgBiome.VOLCANIC_CALDERA -> DsRamp(rgb(52, 24, 24), rgb(96, 44, 38), rgb(142, 66, 52), rgb(182, 96, 70), rgb(255, 168, 54))
            TtrpgBiome.TUNDRA -> DsRamp(rgb(74, 104, 118), rgb(128, 162, 174), rgb(182, 208, 216), rgb(224, 238, 246), rgb(108, 182, 208))
            TtrpgBiome.SNOW_ALPINE -> DsRamp(rgb(104, 132, 156), rgb(164, 192, 212), rgb(214, 232, 244), rgb(246, 252, 255), rgb(116, 202, 236))
            TtrpgBiome.ANCIENT_RUINS -> DsRamp(rgb(78, 68, 52), rgb(126, 112, 86), rgb(172, 156, 122), rgb(212, 198, 164), rgb(118, 186, 142))
            TtrpgBiome.URBAN_METRO -> DsRamp(rgb(68, 76, 92), rgb(122, 132, 148), rgb(178, 186, 198), rgb(218, 224, 234), rgb(206, 74, 68))
            TtrpgBiome.VICTORY_PASS -> DsRamp(rgb(64, 56, 50), rgb(108, 98, 86), rgb(150, 138, 122), rgb(196, 184, 164), rgb(238, 194, 78))
            TtrpgBiome.HARBOR_PIER -> DsRamp(rgb(74, 48, 30), rgb(122, 82, 48), rgb(168, 118, 74), rgb(208, 162, 110), rgb(232, 220, 196))
        }
        return DsRamp(
            outline = applyLighting(r0.outline, timeOfDay, darkTheme),
            shadow = applyLighting(r0.shadow, timeOfDay, darkTheme),
            base = applyLighting(r0.base, timeOfDay, darkTheme),
            highlight = applyLighting(r0.highlight, timeOfDay, darkTheme),
            accent = if (biome == TtrpgBiome.VOLCANIC_CALDERA && timeOfDay == TimeOfDay.NIGHT) {
                r0.accent // magma glows vividly at night!
            } else {
                applyLighting(r0.accent, timeOfDay, darkTheme)
            }
        )
    }

    /** Crisp 2×2 Bayer dither threshold test for authentic DS water-depth & transition seams. */
    fun bayer2x2(x: Int, y: Int): Int = when (((y and 1) shl 1) or (x and 1)) {
        0 -> 0
        1 -> 2
        2 -> 3
        else -> 1
    }

    /** Fast deterministic integer hash returning 0..255 with zero allocations. */
    fun hash256(x: Int, y: Int, seed: Long): Int {
        var h = (x.toLong() * 374761393L) xor (y.toLong() * 668265263L) xor seed
        h = (h xor (h ushr 13)) * 1274126177L
        return ((h xor (h ushr 16)) and 0xFFL).toInt()
    }
}

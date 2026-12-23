package com.example.domain

/**
 * Crisp DS Gen 4-5 elliptical battle turf platform themes.
 */
enum class BattleTurfKind(
    val topHex: Long,
    val midHex: Long,
    val rimHex: Long,
    val shadowHex: Long,
    val outlineHex: Long
) {
    GRASS(0xFF8CD058, 0xFF5CA83A, 0xFF3E7828, 0xFF2B541B, 0xFF1A2814),
    WATER(0xFF68B8F0, 0xFF3C8ED4, 0xFF2864A4, 0xFF1B4470, 0xFF10243C),
    SAND(0xFFEBD08A, 0xFFCFA85E, 0xFF9E7A3E, 0xFF705428, 0xFF342612),
    ROCK(0xFFB4AC9C, 0xFF888072, 0xFF60584E, 0xFF423C34, 0xFF221E1A),
    ELECTRIC(0xFFF6E064, 0xFFD4B038, 0xFF9C7E24, 0xFF685214, 0xFF2E260C),
    PSYCHIC(0xFFE88EC0, 0xFFC45C9A, 0xFF90386E, 0xFF5E2248, 0xFF2E1224),
    MISTY(0xFFEAD2EC, 0xFFC4A0CC, 0xFF94709C, 0xFF644A6E, 0xFF2C2032),
    SNOW(0xFFF2F6FC, 0xFFC8D8E8, 0xFF96ADC4, 0xFF647A92, 0xFF283444)
}

enum class MoveFxPattern {
    SLASH,
    BEAM,
    ORB,
    WAVE,
    BOLT,
    FROST,
    FLAME,
    SPORE,
    SHADOW,
    IMPACT
}

enum class BattleAnimSpeed(val label: String, val multiplier: Float) {
    NORMAL("1×", 1.0f),
    FAST("2×", 0.55f),
    MAX("MAX", 0.18f)
}

data class BattleFxSpec(
    val pattern: MoveFxPattern,
    val primaryHex: Long,
    val accentHex: Long,
    val hitStopMs: Long,
    val fxDurationMs: Long,
    val shakeAmplitudeDp: Float,
    val blinkCount: Int,
    val hpDrainDurationMs: Long
)

/**
 * Pure Kotlin (zero Android imports) Battle FX, hit-stop, micro-shake, and Gen 5-style
 * HP-scaled drain speed resolver.
 */
object BattleFxEngine {

    fun resolveTurf(terrain: Terrain, weather: Weather): BattleTurfKind = when (terrain) {
        Terrain.GRASSY -> BattleTurfKind.GRASS
        Terrain.ELECTRIC -> BattleTurfKind.ELECTRIC
        Terrain.PSYCHIC -> BattleTurfKind.PSYCHIC
        Terrain.MISTY -> BattleTurfKind.MISTY
        Terrain.NONE -> when (weather) {
            Weather.RAIN -> BattleTurfKind.WATER
            Weather.SAND -> BattleTurfKind.SAND
            Weather.SNOW -> BattleTurfKind.SNOW
            Weather.SUN -> BattleTurfKind.GRASS
            Weather.NONE -> BattleTurfKind.GRASS
        }
    }

    fun patternFor(type: PokeType): MoveFxPattern = when (type) {
        PokeType.FIRE -> MoveFxPattern.FLAME
        PokeType.WATER -> MoveFxPattern.WAVE
        PokeType.ELECTRIC -> MoveFxPattern.BOLT
        PokeType.ICE -> MoveFxPattern.FROST
        PokeType.GRASS, PokeType.BUG, PokeType.POISON -> MoveFxPattern.SPORE
        PokeType.GHOST, PokeType.DARK -> MoveFxPattern.SHADOW
        PokeType.PSYCHIC, PokeType.FAIRY, PokeType.DRAGON -> MoveFxPattern.BEAM
        PokeType.STEEL, PokeType.FLYING -> MoveFxPattern.SLASH
        PokeType.NORMAL, PokeType.FIGHTING, PokeType.ROCK, PokeType.GROUND -> MoveFxPattern.IMPACT
    }

    fun accentHexFor(type: PokeType): Long = when (type) {
        PokeType.FIRE -> 0xFFFFE680
        PokeType.WATER -> 0xFFB8F0FF
        PokeType.ELECTRIC -> 0xFFFFFFFF
        PokeType.ICE -> 0xFFE4FAFF
        PokeType.GRASS -> 0xFFD6FF9C
        PokeType.GHOST, PokeType.DARK -> 0xFFC08CFF
        PokeType.PSYCHIC, PokeType.FAIRY -> 0xFFFFDCF2
        PokeType.DRAGON -> 0xFFA4C2FF
        PokeType.FIGHTING -> 0xFFFFB28A
        PokeType.STEEL -> 0xFFECF4FC
        else -> 0xFFFFF4C8
    }

    /**
     * Resolves crisp Gen 5-paced hit-stop (2–4 frames at 60fps), micro-shake, damage blink,
     * and HP-fraction-scaled drain duration. Automatically flattens under [reducedMotion] or MAX speed.
     */
    fun resolveFx(
        type: PokeType,
        effectiveness: Double,
        isCrit: Boolean,
        damageFraction: Float,
        speed: BattleAnimSpeed = BattleAnimSpeed.NORMAL,
        reducedMotion: Boolean = false
    ): BattleFxSpec {
        val clampedDmg = damageFraction.coerceIn(0f, 1f)
        val isSuper = effectiveness > 1.05
        val isHeavy = isCrit || isSuper || clampedDmg >= 0.45f

        val baseHitStop = when {
            reducedMotion -> 0L
            isCrit && isSuper -> 68L // ~4 frames at 60fps
            isHeavy -> 50L           // ~3 frames
            clampedDmg > 0.01f -> 34L // ~2 frames
            else -> 0L
        }
        val baseFxMs = when {
            reducedMotion -> 140L
            isHeavy -> 340L
            else -> 240L
        }
        val baseShake = when {
            reducedMotion -> 0f
            isCrit && isSuper -> 6f
            isCrit -> 4.5f
            isSuper -> 3.5f
            clampedDmg >= 0.25f -> 2f
            else -> 0f
        }
        val baseBlinks = when {
            reducedMotion -> 0
            isHeavy -> 3
            clampedDmg > 0.01f -> 2
            else -> 0
        }

        // Gen 5-style HP drain: scales cleanly by fraction lost, NEVER sluggish 1-HP/frame Gen 4!
        val rawDrainMs = (160f + clampedDmg * 380f).toLong().coerceIn(160L, 540L)

        val m = if (reducedMotion) 1f else speed.multiplier
        return BattleFxSpec(
            pattern = patternFor(type),
            primaryHex = type.colorHex,
            accentHex = accentHexFor(type),
            hitStopMs = (baseHitStop * m).toLong(),
            fxDurationMs = (baseFxMs * m).toLong().coerceAtLeast(80L),
            shakeAmplitudeDp = baseShake * (if (speed == BattleAnimSpeed.MAX) 0.4f else 1f),
            blinkCount = if (speed == BattleAnimSpeed.MAX && baseBlinks > 1) 1 else baseBlinks,
            hpDrainDurationMs = (rawDrainMs * m).toLong().coerceAtLeast(70L)
        )
    }
}

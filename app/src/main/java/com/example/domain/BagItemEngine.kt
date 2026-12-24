package com.example.domain

/**
 * Categories shown as crisp tabs in the DS Bag Inventory Drawer.
 */
enum class BagCategory(val label: String) {
    BALLS("BALLS"),
    MEDICINE("MEDICINE"),
    FIELD("FIELD")
}

/**
 * Pure icon key mapped to Material vectors inside the Compose Bag drawer.
 */
enum class BagIconKind {
    BALL_STANDARD,
    BALL_GREAT,
    BALL_ULTRA,
    POTION,
    REVIVE,
    ROPE,
    RATIONS
}

/**
 * Immutable catalog definition for every Poké Mart item stored in SessionWalletStore.
 */
data class BagItemDef(
    val key: String,
    val displayName: String,
    val category: BagCategory,
    val icon: BagIconKind,
    val shortEffect: String,
    val healAmount: Int = 0,
    val revivesFainted: Boolean = false,
    val reviveHpFraction: Float = 0.5f,
    val ballType: PokeBallType? = null
)

/**
 * Pure result of applying a medicine item to a unit's HP.
 */
data class MedicineApplyResult(
    val applied: Boolean,
    val newHp: Int,
    val healedAmount: Int,
    val reason: String
)

/**
 * Pure result of throwing a Poké Ball in Battle using CaptureRateEngine.
 */
data class BattleBallThrowOutcome(
    val ball: PokeBallType,
    val odds: CaptureOddsResult,
    val throwResult: CaptureThrowResult,
    val message: String
)

object BagItemCatalog {
    val ALL: List<BagItemDef> = listOf(
        BagItemDef(
            key = "poke_ball",
            displayName = "Poke Ball",
            category = BagCategory.BALLS,
            icon = BagIconKind.BALL_STANDARD,
            shortEffect = "1× standard catch rate",
            ballType = PokeBallType.POKE
        ),
        BagItemDef(
            key = "great_ball",
            displayName = "Great Ball",
            category = BagCategory.BALLS,
            icon = BagIconKind.BALL_GREAT,
            shortEffect = "1.5× catch rate",
            ballType = PokeBallType.GREAT
        ),
        BagItemDef(
            key = "ultra_ball",
            displayName = "Ultra Ball",
            category = BagCategory.BALLS,
            icon = BagIconKind.BALL_ULTRA,
            shortEffect = "2× catch rate",
            ballType = PokeBallType.ULTRA
        ),
        BagItemDef(
            key = "potion",
            displayName = "Potion",
            category = BagCategory.MEDICINE,
            icon = BagIconKind.POTION,
            shortEffect = "Restores 20 HP",
            healAmount = 20
        ),
        BagItemDef(
            key = "super_potion",
            displayName = "Super Potion",
            category = BagCategory.MEDICINE,
            icon = BagIconKind.POTION,
            shortEffect = "Restores 60 HP",
            healAmount = 60
        ),
        BagItemDef(
            key = "revive",
            displayName = "Revive",
            category = BagCategory.MEDICINE,
            icon = BagIconKind.REVIVE,
            shortEffect = "Revives fainted ally (50% HP)",
            revivesFainted = true,
            reviveHpFraction = 0.5f
        ),
        BagItemDef(
            key = "escape_rope",
            displayName = "Escape Rope",
            category = BagCategory.FIELD,
            icon = BagIconKind.ROPE,
            shortEffect = "Fast exit from dungeons"
        ),
        BagItemDef(
            key = "travel_rations",
            displayName = "Travel Rations",
            category = BagCategory.FIELD,
            icon = BagIconKind.RATIONS,
            shortEffect = "+2 overworld march rations"
        )
    )

    private val byKey: Map<String, BagItemDef> = ALL.associateBy { it.key }

    fun find(keyOrName: String): BagItemDef? = byKey[SessionWalletSnapshot.itemKey(keyOrName)]

    fun forCategory(category: BagCategory): List<BagItemDef> = ALL.filter { it.category == category }
}

/**
 * Pure Kotlin Bag usage engine shared by Battle Arena, Dungeon Explorer, and Session Strip.
 */
object BagUseEngine {

    fun applyMedicine(
        item: BagItemDef,
        currentHp: Int,
        maxHp: Int,
        unitName: String
    ): MedicineApplyResult {
        if (item.category != BagCategory.MEDICINE) {
            return MedicineApplyResult(false, currentHp, 0, "${item.displayName} cannot be used to heal.")
        }
        val safeMax = maxHp.coerceAtLeast(1)
        val safeCur = currentHp.coerceIn(0, safeMax)
        return if (item.revivesFainted) {
            if (safeCur > 0) {
                MedicineApplyResult(false, safeCur, 0, "$unitName is not fainted.")
            } else {
                val restored = (safeMax * item.reviveHpFraction).toInt().coerceIn(1, safeMax)
                MedicineApplyResult(true, restored, restored, "$unitName revived with $restored HP!")
            }
        } else {
            when {
                safeCur <= 0 -> MedicineApplyResult(false, 0, 0, "$unitName is fainted — use a Revive.")
                safeCur >= safeMax -> MedicineApplyResult(false, safeCur, 0, "$unitName is already at full HP.")
                else -> {
                    val next = (safeCur + item.healAmount.coerceAtLeast(1)).coerceAtMost(safeMax)
                    val delta = next - safeCur
                    MedicineApplyResult(true, next, delta, "$unitName recovered $delta HP!")
                }
            }
        }
    }

    /** Computes exact live capture odds for throwing [ball] at [target] using CaptureRateEngine. */
    fun computeLiveBallOdds(
        ball: PokeBallType,
        target: BattleUnit,
        turnNumber: Int,
        playerLevel: Int = 50,
        alreadyCaught: Boolean = false,
        isNightOrCave: Boolean = false
    ): CaptureOddsResult {
        val hpPct = if (target.maxHp > 0) {
            ((target.currentHp * 100) / target.maxHp).coerceIn(1, 100)
        } else 1
        val input = CaptureInput(
            pokemonId = target.pokemonId,
            speciesName = target.name,
            baseCatchRate = CaptureRateEngine.estimateCatchRate(
                target.pokemonId,
                target.baseStats.hp + target.baseStats.atk + target.baseStats.def +
                    target.baseStats.spa + target.baseStats.spd + target.baseStats.spe
            ),
            types = target.types,
            baseSpeed = target.baseStats.spe,
            hpPercent = hpPct,
            status = target.status,
            ball = ball,
            turnNumber = turnNumber.coerceAtLeast(1),
            isNightOrCave = isNightOrCave,
            alreadyCaught = alreadyCaught,
            targetLevel = target.level,
            playerLevel = playerLevel.coerceAtLeast(1)
        )
        return CaptureRateEngine.calculate(input)
    }

    /** Runs a genuine Gen 6-9 shake throw check against the live opposing BattleUnit. */
    fun throwBall(
        ball: PokeBallType,
        target: BattleUnit,
        turnNumber: Int,
        playerLevel: Int = 50,
        alreadyCaught: Boolean = false,
        isNightOrCave: Boolean = false,
        seed: Long = System.nanoTime()
    ): BattleBallThrowOutcome {
        val hpPct = if (target.maxHp > 0) {
            ((target.currentHp * 100) / target.maxHp).coerceIn(1, 100)
        } else 1
        val input = CaptureInput(
            pokemonId = target.pokemonId,
            speciesName = target.name,
            baseCatchRate = CaptureRateEngine.estimateCatchRate(
                target.pokemonId,
                target.baseStats.hp + target.baseStats.atk + target.baseStats.def +
                    target.baseStats.spa + target.baseStats.spd + target.baseStats.spe
            ),
            types = target.types,
            baseSpeed = target.baseStats.spe,
            hpPercent = hpPct,
            status = target.status,
            ball = ball,
            turnNumber = turnNumber.coerceAtLeast(1),
            isNightOrCave = isNightOrCave,
            alreadyCaught = alreadyCaught,
            targetLevel = target.level,
            playerLevel = playerLevel.coerceAtLeast(1)
        )
        val odds = CaptureRateEngine.calculate(input)
        val result = CaptureRateEngine.simulateThrow(input, seed)
        val msg = when {
            result.caught && result.criticalCapture -> "Critical capture! ${target.name} caught in ${ball.displayName}!"
            result.caught -> "Gotcha! ${target.name} was caught!"
            result.shakes == 0 -> "${target.name} broke free immediately!"
            else -> "${ball.displayName} shook ${result.shakes}× — ${target.name} broke free!"
        }
        return BattleBallThrowOutcome(
            ball = ball,
            odds = odds,
            throwResult = result,
            message = msg
        )
    }
}

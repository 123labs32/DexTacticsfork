package com.example.domain

/**
 * Pure Kotlin competitive Multi-Calc, Reverse EV/SP Bulk Optimizer, and Champions SP converter.
 * Supports classic 0..252 EV mode AND Champions 0..32 Stat-Point (SP) mode (1 SP ≈ 8 EVs for exact 0..252 scaling).
 */
enum class InvestmentMode(val label: String, val maxPerStat: Int, val maxTotal: Int, val step: Int) {
    CLASSIC_EV("EV 0-252", 252, 510, 4),
    CHAMPIONS_SP("SP 0-32", 32, 66, 1)
}

data class MultiCalcCell(
    val memberId: Long,
    val memberName: String,
    val pokemonId: Int,
    val threatName: String,
    val threatId: Int,
    val threatTier: String,
    val moveUsedLabel: String,
    val minPct: Double,
    val maxPct: Double,
    val ohkoPct: Int,
    val twoHitKoPct: Int,
    val severity: KoSeverity,
    val verdict: String,
    val outspeedsThreat: Boolean
)

enum class KoSeverity(val code: String) {
    OHKO("OHKO"),
    TWO_HKO("2HKO"),
    THREE_HKO("3HKO"),
    BULKY("4HKO+"),
    IMMUNE("IMM")
}

data class BulkOptimizationResult(
    val targetHitsToSurvive: Int,
    val mode: InvestmentMode,
    val optimalHpInvestment: Int,
    val optimalDefInvestment: Int,
    val totalInvestmentUsed: Int,
    val achievedSurvivalPct: Double,
    val worstRollDamagePct: Double,
    val achieved: Boolean,
    val summary: String
)

object MultiCalcAndOptimizer {

    /** Converts a Champions SP value (0..32) to equivalent EVs (0..252). */
    fun spToEv(sp: Int): Int {
        val c = sp.coerceIn(0, 32)
        return when {
            c == 0 -> 0
            c >= 32 -> 252
            else -> ((c * 252) / 32) - (((c * 252) / 32) % 4)
        }.coerceIn(0, 252)
    }

    /** Converts classic EVs (0..252) to nearest Champions SP value (0..32). */
    fun evToSp(ev: Int): Int = ((ev.coerceIn(0, 252) + 3) * 32 / 255).coerceIn(0, 32)

    /**
     * Runs a whole-squad Multi-Calc evaluating how each member takes hits from either
     * a single threat OR the top N threats from [MetaGauntlet].
     */
    fun evaluateSquadVsThreats(
        members: List<TeamMemberModel>,
        threats: List<MetaThreat>,
        isPhysicalDefault: Boolean = true,
        entryHazardChipFraction: Double = 0.0
    ): List<MultiCalcCell> {
        if (members.isEmpty() || threats.isEmpty()) return emptyList()
        val results = ArrayList<MultiCalcCell>(members.size * threats.size)
        for (m in members) {
            val mStats = m.calculatedStats
            val mHp = mStats.hp.coerceAtLeast(1)
            for (t in threats) {
                val atkType = t.types.firstOrNull() ?: PokeType.NORMAL
                val usePhys = if (t.statsAt50.atk != t.statsAt50.spa) t.statsAt50.atk > t.statsAt50.spa else isPhysicalDefault
                val cat = if (usePhys) MoveCategory.PHYSICAL else MoveCategory.SPECIAL
                val dmg = MainlineMechanics.calculateDamage(
                    attackerLevel = 50,
                    attackerStats = t.statsAt50,
                    attackerTypes = t.types,
                    defenderStats = mStats,
                    defenderTypes = m.types,
                    moveType = atkType,
                    moveCategory = cat,
                    movePower = 90,
                    attackerItem = t.heldItem,
                    defenderItem = m.heldItemEnum,
                    attackerPokemonId = t.pokemonId,
                    attackerAbility = t.ability,
                    defenderAbility = m.ability,
                    defenderAtFullHp = true
                )
                val hazDmg = (mHp * entryHazardChipFraction.coerceIn(0.0, 0.5)).toInt()
                val ko = CalcExtensions.computeExtendedKo(
                    rolls = dmg.rolls,
                    defenderMaxHp = mHp,
                    entryHazardDamage = hazDmg,
                    endOfTurnRecovery = CalcExtensions.leftoversRecovery(mHp, m.heldItemEnum)
                )
                val sev = when {
                    dmg.typeEffectiveness == 0.0 || dmg.maxDamage == 0 -> KoSeverity.IMMUNE
                    ko.ohkoChancePct > 0 -> KoSeverity.OHKO
                    ko.twoHitKoChancePct > 0 -> KoSeverity.TWO_HKO
                    ko.threeHitKoChancePct > 0 -> KoSeverity.THREE_HKO
                    else -> KoSeverity.BULKY
                }
                results.add(
                    MultiCalcCell(
                        memberId = m.id,
                        memberName = m.displayLabel,
                        pokemonId = m.pokemonId,
                        threatName = t.name,
                        threatId = t.pokemonId,
                        threatTier = t.tierTag,
                        moveUsedLabel = "${atkType.displayName} 90 ${if (usePhys) "PHY" else "SPC"}",
                        minPct = dmg.minPercent,
                        maxPct = dmg.maxPercent,
                        ohkoPct = ko.ohkoChancePct,
                        twoHitKoPct = ko.twoHitKoChancePct,
                        severity = sev,
                        verdict = if (sev == KoSeverity.IMMUNE) "IMMUNE" else ko.summaryLabel,
                        outspeedsThreat = mStats.spe > t.statsAt50.spe
                    )
                )
            }
        }
        return results
    }

    /**
     * Reverse Bulk Optimizer: finds the minimum total HP + Def (or SpD) investment
     * needed for a defender to survive [hitsToSurvive] consecutive max-roll hits
     * (including entry hazards and Leftovers recovery).
     */
    fun optimizeDefensiveBulk(
        defenderBase: StatsBlock,
        defenderTypes: List<PokeType>,
        defenderNature: Nature,
        defenderLevel: Int,
        defenderItem: HeldItem,
        defenderAbility: String,
        attackerLevel: Int,
        attackerStats: StatsBlock,
        attackerTypes: List<PokeType>,
        attackerItem: HeldItem,
        attackerAbility: String,
        moveType: PokeType,
        moveCategory: MoveCategory,
        movePower: Int,
        hitsToSurvive: Int = 2,
        mode: InvestmentMode = InvestmentMode.CLASSIC_EV,
        entryHazardDamagePct: Double = 0.0,
        defenderPokemonId: Int = 0
    ): BulkOptimizationResult {
        val targetHits = hitsToSurvive.coerceIn(1, 4)
        val stepValues = (0..mode.maxPerStat step mode.step).toList()
        var bestHp = mode.maxPerStat
        var bestDef = mode.maxPerStat
        var bestTotal = Int.MAX_VALUE
        var bestMaxPct = 999.0
        var found = false

        for (hpInv in stepValues) {
            for (defInv in stepValues) {
                val totalInv = hpInv + defInv
                if (totalInv > mode.maxTotal) continue
                if (found && totalInv > bestTotal) break // strictly minimize total investment
                val hpEv = if (mode == InvestmentMode.CHAMPIONS_SP) spToEv(hpInv) else hpInv
                val defEv = if (mode == InvestmentMode.CHAMPIONS_SP) spToEv(defInv) else defInv
                val evs = if (moveCategory == MoveCategory.PHYSICAL) {
                    StatsBlock(hp = hpEv, def = defEv)
                } else {
                    StatsBlock(hp = hpEv, spd = defEv)
                }
                val defStats = MainlineMechanics.calculateStats(
                    base = defenderBase,
                    ivs = StatsBlock.MAX_IVS,
                    evs = evs,
                    level = defenderLevel,
                    nature = defenderNature,
                    pokemonId = defenderPokemonId
                )
                val dmg = MainlineMechanics.calculateDamage(
                    attackerLevel = attackerLevel,
                    attackerStats = attackerStats,
                    attackerTypes = attackerTypes,
                    defenderStats = defStats,
                    defenderTypes = defenderTypes,
                    moveType = moveType,
                    moveCategory = moveCategory,
                    movePower = movePower,
                    attackerItem = attackerItem,
                    defenderItem = defenderItem,
                    attackerAbility = attackerAbility,
                    defenderAbility = defenderAbility,
                    defenderAtFullHp = true
                )
                val maxHp = defStats.hp.coerceAtLeast(1)
                val hazard = (maxHp * entryHazardDamagePct.coerceIn(0.0, 0.5)).toInt()
                val rec = CalcExtensions.leftoversRecovery(maxHp, defenderItem)
                val totalDmgTaken = dmg.maxDamage * targetHits + hazard - rec * (targetHits - 1)
                val survives = totalDmgTaken < maxHp
                if (survives) {
                    if (totalInv < bestTotal || (totalInv == bestTotal && dmg.maxPercent < bestMaxPct)) {
                        bestTotal = totalInv
                        bestHp = hpInv
                        bestDef = defInv
                        bestMaxPct = dmg.maxPercent
                        found = true
                    }
                } else if (!found && dmg.maxPercent < bestMaxPct) {
                    bestMaxPct = dmg.maxPercent
                    bestHp = hpInv
                    bestDef = defInv
                    bestTotal = totalInv
                }
            }
        }

        val statTag = if (moveCategory == MoveCategory.PHYSICAL) "Def" else "SpD"
        val unitTag = if (mode == InvestmentMode.CHAMPIONS_SP) "SP" else "EV"
        val summary = if (found) {
            "Survives ${targetHits}HKO: $bestHp HP / $bestDef $statTag ($bestTotal $unitTag total)"
        } else {
            "Max bulk still falls to ${targetHits}HKO (best ${"%.1f".format(bestMaxPct)}% max/hit)"
        }
        return BulkOptimizationResult(
            targetHitsToSurvive = targetHits,
            mode = mode,
            optimalHpInvestment = bestHp,
            optimalDefInvestment = bestDef,
            totalInvestmentUsed = bestTotal,
            achievedSurvivalPct = if (found) 100.0 else (100.0 - bestMaxPct).coerceAtLeast(0.0),
            worstRollDamagePct = bestMaxPct,
            achieved = found,
            summary = summary
        )
    }
}

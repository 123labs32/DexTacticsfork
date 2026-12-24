package com.example.domain

/**
 * 18xN defensive multiplier cell matrix and offensive coverage summary for Team Builder Pro.
 */
data class TeamCoverageMatrix(
    val rows: List<CoverageMatrixRow>,
    val worstWeakTypes: List<PokeType>,
    val unresistedTypes: List<PokeType>,
    val zeroOffensiveTypes: List<PokeType>,
    val synergyScore: Int,
    val synergyGrade: SynergyGrade,
    val scoreNotes: List<String>
)

data class CoverageMatrixRow(
    val defendingType: PokeType,
    val memberMultipliers: List<Double>, // aligned 1:1 with team.members
    val offensiveSeCount: Int,
    val netBalance: Int // (resist + immune) - weak
)

enum class SynergyGrade(val letter: String, val colorHex: Long) {
    S("S", 0xFF10B981),
    A("A", 0xFF38BDF8),
    B("B", 0xFF84CC16),
    C("C", 0xFFF59E0B),
    D("D", 0xFFEF4444)
}

data class AutoFixCandidate(
    val pokemon: PokemonSummary,
    val fixesTypes: List<PokeType>,
    val reason: String
)

data class ShowdownLineIssue(
    val lineNumber: Int,
    val message: String,
    val isError: Boolean
)

data class ShowdownParseReport(
    val sets: List<ShowdownParsedSet>,
    val issues: List<ShowdownLineIssue>
) {
    val hasErrors: Boolean get() = issues.any { it.isError }
}

object TeamCoverageExtensions {

    fun buildMatrix(
        team: TeamWithMembers,
        report: TeamAnalysisReport
    ): TeamCoverageMatrix {
        val members = team.members
        val rows = PokeType.entries.map { atkType ->
            val mults = members.map { m ->
                val defTypes = if (m.types.isEmpty()) listOf(PokeType.NORMAL) else m.types
                MainlineMechanics.effectiveness(atkType, defTypes)
            }
            val weak = mults.count { it > 1.0 }
            val resistOrImm = mults.count { it < 1.0 }
            CoverageMatrixRow(
                defendingType = atkType,
                memberMultipliers = mults,
                offensiveSeCount = report.offensiveSuperEffectiveCounts[atkType] ?: 0,
                netBalance = resistOrImm - weak
            )
        }

        val unresisted = rows.filter { row ->
            val weak = row.memberMultipliers.count { it > 1.0 }
            val safe = row.memberMultipliers.count { it < 1.0 }
            weak >= 2 && safe == 0
        }.map { it.defendingType }

        val worstWeak = rows
            .filter { row -> row.memberMultipliers.count { it > 1.0 } >= 2 }
            .sortedWith(compareBy<CoverageMatrixRow> { it.netBalance }.thenByDescending { row -> row.memberMultipliers.count { it > 1.0 } })
            .take(4)
            .map { it.defendingType }

        val zeroOff = rows.filter { it.offensiveSeCount == 0 }.map { it.defendingType }

        // Deterministic 0..100 score
        var score = 100
        val notes = mutableListOf<String>()
        if (members.isEmpty()) {
            return TeamCoverageMatrix(rows, emptyList(), emptyList(), emptyList(), 0, SynergyGrade.D, listOf("Empty squad"))
        }
        val unresistedPenalty = unresisted.size * 14
        if (unresistedPenalty > 0) {
            score -= unresistedPenalty
            notes.add("-${unresistedPenalty} ${unresisted.size} unresisted weak")
        }
        val zeroOffPenalty = (zeroOff.size * 4).coerceAtMost(24)
        if (zeroOffPenalty > 0) {
            score -= zeroOffPenalty
            notes.add("-${zeroOffPenalty} ${zeroOff.size} coverage gap")
        }
        if (report.hazardRemovers.isEmpty()) {
            score -= 8
            notes.add("-8 no hazard clear")
        }
        if (report.hazardSetters.isEmpty()) {
            score -= 6
            notes.add("-6 no hazard set")
        }
        val legPenalty = (report.legalityWarnings.size * 6).coerceAtMost(18)
        if (legPenalty > 0) {
            score -= legPenalty
            notes.add("-${legPenalty} ${report.legalityWarnings.size} legality warn")
        }
        val topSpd = report.speedOrder.firstOrNull()?.speedStat ?: 0
        if (topSpd < 100) {
            score -= 8
            notes.add("-8 slow top speed")
        }
        score = score.coerceIn(0, 100)
        val grade = when {
            score >= 88 -> SynergyGrade.S
            score >= 74 -> SynergyGrade.A
            score >= 60 -> SynergyGrade.B
            score >= 44 -> SynergyGrade.C
            else -> SynergyGrade.D
        }
        if (notes.isEmpty()) notes.add("BALANCED CORE")
        return TeamCoverageMatrix(rows, worstWeak, unresisted, zeroOff, score, grade, notes)
    }

    /** Picks real offline-cached Dex species that resist or are immune to the team's worst unresisted weaknesses. */
    fun findAutoFixCandidates(
        team: TeamWithMembers,
        matrix: TeamCoverageMatrix,
        dexPool: List<PokemonSummary>,
        limit: Int = 4
    ): List<AutoFixCandidate> {
        val targets = (matrix.unresistedTypes + matrix.worstWeakTypes).distinct().take(3)
        if (targets.isEmpty() || dexPool.isEmpty()) return emptyList()
        val existingIds = team.members.map { it.pokemonId }.toSet()

        return dexPool
            .asSequence()
            .filter { it.id !in existingIds && it.types.isNotEmpty() }
            .mapNotNull { mon ->
                val resisted = targets.filter { t -> MainlineMechanics.effectiveness(t, mon.types) < 1.0 }
                val immune = targets.filter { t -> MainlineMechanics.effectiveness(t, mon.types) == 0.0 }
                if (resisted.isEmpty()) null
                else {
                    val rank = resisted.size * 10 + immune.size * 6 + (mon.bst / 60)
                    val reason = if (immune.isNotEmpty()) {
                        "Immune ${immune.joinToString("/") { it.shortName }}"
                    } else {
                        "Resists ${resisted.joinToString("/") { it.shortName }}"
                    }
                    rank to AutoFixCandidate(mon, resisted, reason)
                }
            }
            .sortedByDescending { it.first }
            .take(limit)
            .map { it.second }
            .toList()
    }

    /** Validates Showdown paste blocks with line-level diagnostics before committing an import. */
    fun validateAndParseShowdown(paste: String): ShowdownParseReport {
        val normalized = paste.replace("\r\n", "\n")
        if (normalized.isBlank()) {
            return ShowdownParseReport(
                emptyList(),
                listOf(ShowdownLineIssue(1, "Paste is empty", isError = true))
            )
        }
        val issues = mutableListOf<ShowdownLineIssue>()
        val allLines = normalized.lines()
        var blockStartLine = 1
        var currentBlock = mutableListOf<String>()
        val sets = mutableListOf<ShowdownParsedSet>()

        fun flushBlock() {
            if (currentBlock.isEmpty()) return
            val raw = currentBlock.joinToString("\n").trim()
            val parsed = ShowdownCodec.parseTeam(raw)
            if (parsed.isEmpty()) {
                issues.add(ShowdownLineIssue(blockStartLine, "Could not parse species header", isError = true))
            } else {
                val s = parsed.first()
                if (s.speciesName.isBlank()) {
                    issues.add(ShowdownLineIssue(blockStartLine, "Missing species name", isError = true))
                }
                if (s.evs.total > 510) {
                    issues.add(ShowdownLineIssue(blockStartLine, "${s.speciesName}: EV total ${s.evs.total} > 510", isError = false))
                }
                val dupMoves = s.moveNames.filter { it.isNotBlank() }.groupBy { it.lowercase() }.filter { it.value.size > 1 }
                if (dupMoves.isNotEmpty()) {
                    issues.add(ShowdownLineIssue(blockStartLine, "${s.speciesName}: duplicate move", isError = false))
                }
                if (s.moveNames.size > 4) {
                    issues.add(ShowdownLineIssue(blockStartLine, "${s.speciesName}: >4 moves (trimmed)", isError = false))
                }
                sets.add(s)
            }
            currentBlock = mutableListOf()
        }

        allLines.forEachIndexed { idx, line ->
            if (line.isBlank()) {
                flushBlock()
                blockStartLine = idx + 2
            } else {
                if (currentBlock.isEmpty()) blockStartLine = idx + 1
                currentBlock.add(line)
            }
        }
        flushBlock()

        return ShowdownParseReport(sets, issues)
    }
}

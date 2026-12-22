package com.example.domain

/**
 * Pure Kotlin local analytics calculator over saved teams & battle replays.
 */
data class LocalUsageStat(
    val label: String,
    val count: Int,
    val secondary: String = ""
)

data class LocalStatsSummary(
    val totalTeams: Int,
    val totalReplays: Int,
    val totalWinsRecorded: Int,
    val totalLossesRecorded: Int,
    val avgTurnsPerReplay: Double,
    val topPokemon: List<LocalUsageStat>,
    val topMoves: List<LocalUsageStat>,
    val teamWinRates: List<LocalUsageStat>
)

object LocalStatsCalculator {

    fun compute(
        teams: List<TeamWithMembers>,
        replays: List<BattleReplayModel>
    ): LocalStatsSummary {
        val pokemonCounts = mutableMapOf<String, Int>()
        val moveCounts = mutableMapOf<String, Int>()
        var totalWins = 0
        var totalLosses = 0

        teams.forEach { team ->
            totalWins += team.wins
            totalLosses += team.losses
            team.members.forEach { m ->
                pokemonCounts[m.displayLabel] = (pokemonCounts[m.displayLabel] ?: 0) + 1
                m.moveApiNames.forEach { mv ->
                    val label = mv.toDisplayTitle()
                    if (label.isNotBlank()) {
                        moveCounts[label] = (moveCounts[label] ?: 0) + 1
                    }
                }
            }
        }

        val topPokemon = pokemonCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(8)
            .map { LocalUsageStat(it.key, it.value, "${it.value} team${if (it.value == 1) "" else "s"}") }

        val topMoves = moveCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(8)
            .map { LocalUsageStat(it.key, it.value, "${it.value} slot${if (it.value == 1) "" else "s"}") }

        val winRates = teams.map { t ->
            val played = t.wins + t.losses
            val pct = if (played == 0) 0 else ((t.wins * 100.0) / played).toInt()
            LocalUsageStat(t.name, pct, "${t.wins}W-${t.losses}L ($pct%)")
        }.sortedByDescending { it.count }

        val avgTurns = if (replays.isEmpty()) 0.0 else replays.map { it.turnCount }.average()

        return LocalStatsSummary(
            totalTeams = teams.size,
            totalReplays = replays.size,
            totalWinsRecorded = totalWins,
            totalLossesRecorded = totalLosses,
            avgTurnsPerReplay = avgTurns,
            topPokemon = topPokemon,
            topMoves = topMoves,
            teamWinRates = winRates
        )
    }
}

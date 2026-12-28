package com.crickpulse.app.domain.usecase

import com.crickpulse.app.domain.model.*

enum class RankingType { TEAMS, BATTING, BOWLING, ALL_ROUNDERS, RUNS, WICKETS, SIXES, AVERAGE, FIGURES }

class RankingsUseCase {
    fun teams(data: CricketData, format: Format): List<Team> =
        data.teams.filter { it.isNational }.sortedByDescending { it.ratings[format] ?: 0 }

    fun players(data: CricketData, type: RankingType, limit: Int = 10): List<Player> {
        val all = data.players
        return when (type) {
            RankingType.TEAMS -> emptyList()
            RankingType.BATTING -> all.sortedByDescending { it.stats.battingRating }
            RankingType.BOWLING -> all.filter { it.stats.wickets > 0 }.sortedByDescending { it.stats.bowlingRating }
            RankingType.ALL_ROUNDERS -> all.filter { it.role == Role.ALL_ROUNDER }
                .sortedByDescending { it.stats.battingRating + it.stats.bowlingRating }
            RankingType.RUNS -> all.sortedByDescending { it.stats.runs }
            RankingType.WICKETS -> all.sortedByDescending { it.stats.wickets }
            RankingType.SIXES -> all.sortedByDescending { it.stats.sixes }
            RankingType.AVERAGE -> all.sortedByDescending { it.stats.average }
            RankingType.FIGURES -> all.filter { it.stats.bestWickets > 0 }.sortedWith(
                compareByDescending<Player> { it.stats.bestWickets }.thenBy { it.stats.bestRuns })
        }.take(limit)
    }
}

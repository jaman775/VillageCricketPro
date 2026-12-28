package com.crickpulse.app.domain.usecase

import com.crickpulse.app.domain.model.*

data class SearchResults(
    val teams: List<Team> = emptyList(),
    val players: List<Player> = emptyList(),
    val matches: List<CricketMatch> = emptyList(),
    val series: List<Series> = emptyList(),
    val news: List<NewsArticle> = emptyList()
) {
    val isEmpty get() = teams.isEmpty() && players.isEmpty() && matches.isEmpty() && series.isEmpty() && news.isEmpty()
}

class SearchUseCase {
    operator fun invoke(data: CricketData, rawQuery: String): SearchResults {
        val q = rawQuery.trim()
        if (q.isEmpty()) return SearchResults()
        fun teamHit(id: String) = data.team(id).let { it.name.matches(q) || it.code.equals(q, true) }
        return SearchResults(
            teams = data.teams.filter { teamHit(it.id) },
            players = data.players.filter { it.name.matches(q) },
            matches = data.matches.filter { m ->
                teamHit(m.teamAId) || teamHit(m.teamBId) || m.venue.matches(q) ||
                    data.series.any { it.id == m.seriesId && it.name.matches(q) }
            },
            series = data.series.filter { it.name.matches(q) },
            news = data.news.filter { it.title.matches(q) }
        )
    }
}

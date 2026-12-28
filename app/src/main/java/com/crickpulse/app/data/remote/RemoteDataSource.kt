package com.crickpulse.app.data.remote

import com.crickpulse.app.data.repository.CricketDataSource
import com.crickpulse.app.domain.model.CricketData

/** Starting point for live data. Scorecard, squad, player, series and news mapping still needs adding. */
class RemoteDataSource(private val api: CricketApiService) : CricketDataSource {
    override suspend fun load(): CricketData {
        val feed = api.fetchFeed()
        return CricketData(
            teams = feed.teams.map { it.toDomain() },
            players = emptyList(),
            matches = feed.matches.mapIndexed { i, m -> m.toDomain(i + 1) },
            series = emptyList(),
            news = emptyList(),
            isDemo = false
        )
    }
}

package com.crickpulse.app.utils

import com.crickpulse.app.domain.model.*

sealed interface MatchEvent {
    val match: CricketMatch
    data class Started(override val match: CricketMatch) : MatchEvent
    data class Wicket(override val match: CricketMatch) : MatchEvent
    data class Finished(override val match: CricketMatch) : MatchEvent
}

fun detectEvents(old: CricketData, new: CricketData): List<MatchEvent> = new.matches.flatMap { m ->
    val before = old.match(m.id) ?: return@flatMap emptyList()
    buildList {
        if (before.status == MatchStatus.UPCOMING && m.status == MatchStatus.LIVE) add(MatchEvent.Started(m))
        if (m.allInnings.sumOf { it.wickets } > before.allInnings.sumOf { it.wickets }) add(MatchEvent.Wicket(m))
        if (before.status == MatchStatus.LIVE && m.status == MatchStatus.COMPLETED) add(MatchEvent.Finished(m))
    }
}

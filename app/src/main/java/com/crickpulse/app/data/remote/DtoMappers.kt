package com.crickpulse.app.data.remote

import com.crickpulse.app.data.model.MatchDto
import com.crickpulse.app.data.model.TeamDto
import com.crickpulse.app.domain.model.*

fun TeamDto.toDomain() = Team(id, LText(name), code, "🏏", isNational = true)

/** Unknown values fail loudly so bad data is never shown as a real score. */
fun MatchDto.toDomain(number: Int) = CricketMatch(
    id = id,
    number = number,
    seriesId = seriesId,
    format = Format.valueOf(format.uppercase()),
    category = MatchCategory.INTERNATIONAL,
    status = MatchStatus.valueOf(status.uppercase()),
    teamAId = teamAId,
    teamBId = teamBId,
    squadA = emptyList(),
    squadB = emptyList(),
    venue = LText(venue),
    startMillis = startEpochMillis,
    toss = null,
    innings = emptyList(),
    result = null
)

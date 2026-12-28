package com.crickpulse.app.data.model

/** Provider-neutral transfer objects. Adapt these to the chosen API's real JSON. */
data class TeamDto(val id: String, val name: String, val code: String)

data class MatchDto(
    val id: String,
    val seriesId: String,
    val format: String,
    val status: String,
    val teamAId: String,
    val teamBId: String,
    val venue: String,
    val startEpochMillis: Long
)

data class FeedDto(val teams: List<TeamDto>, val matches: List<MatchDto>)

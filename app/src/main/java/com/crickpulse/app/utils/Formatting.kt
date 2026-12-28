package com.crickpulse.app.utils

import android.content.Context
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun oversText(balls: Int) = "${balls / 6}.${balls % 6}"
fun decimal(value: Double, places: Int = 2): String = String.format(Locale.US, "%.${places}f", value)

fun dateText(millis: Long, isBangla: Boolean, withTime: Boolean = true): String =
    DateTimeFormatter.ofPattern(
        if (withTime) "d MMM yyyy, h:mm a" else "d MMM yyyy",
        if (isBangla) Locale("bn") else Locale.ENGLISH
    ).format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun resultText(context: Context, data: CricketData, m: CricketMatch, isBangla: Boolean): String {
    fun name(id: String) = data.team(id).name.get(isBangla)
    return when (val r = m.result) {
        is MatchResult.ByRuns -> context.getString(R.string.won_runs, name(r.winnerId), r.runs.toString())
        is MatchResult.ByWickets -> context.getString(R.string.won_wickets, name(r.winnerId), r.wickets.toString())
        is MatchResult.ByInnings -> context.getString(R.string.won_innings, name(r.winnerId), r.runs.toString())
        MatchResult.Tie -> context.getString(R.string.match_tied)
        MatchResult.Draw -> context.getString(R.string.match_drawn)
        MatchResult.NoResult -> context.getString(R.string.match_nr)
        is MatchResult.BySuperOver -> context.getString(R.string.won_super_over, name(r.winnerId))
        null -> ""
    }
}

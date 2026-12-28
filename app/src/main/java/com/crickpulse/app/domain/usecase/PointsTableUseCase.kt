package com.crickpulse.app.domain.usecase

import com.crickpulse.app.domain.model.PointsRow
import com.crickpulse.app.domain.model.Series

/** Win = 2 points; tie or no result = 1. NRR excludes no-result matches. */
class PointsTableUseCase {
    private class Acc {
        var p = 0; var w = 0; var l = 0; var t = 0; var nr = 0
        var rf = 0; var bf = 0; var ra = 0; var bb = 0
    }

    operator fun invoke(series: Series): List<PointsRow> {
        val table = series.teamIds.associateWith { Acc() }
        series.results.forEach { r ->
            val a = table[r.teamA] ?: return@forEach
            val b = table[r.teamB] ?: return@forEach
            a.p++; b.p++
            if (r.noResult) { a.nr++; b.nr++; return@forEach }
            when {
                r.winnerId == r.teamA -> { a.w++; b.l++ }
                r.winnerId == r.teamB -> { b.w++; a.l++ }
                r.runsA > r.runsB -> { a.w++; b.l++ }
                r.runsB > r.runsA -> { b.w++; a.l++ }
                else -> { a.t++; b.t++ }
            }
            a.rf += r.runsA; a.bf += r.ballsA; a.ra += r.runsB; a.bb += r.ballsB
            b.rf += r.runsB; b.bf += r.ballsB; b.ra += r.runsA; b.bb += r.ballsA
        }
        return table.map { (id, x) ->
            val scored = if (x.bf == 0) 0.0 else x.rf * 6.0 / x.bf
            val conceded = if (x.bb == 0) 0.0 else x.ra * 6.0 / x.bb
            PointsRow(id, x.p, x.w, x.l, x.t, x.nr, x.w * 2 + x.t + x.nr, scored - conceded)
        }.sortedWith(compareByDescending<PointsRow> { it.points }.thenByDescending { it.netRunRate })
    }
}

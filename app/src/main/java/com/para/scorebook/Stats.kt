package com.para.scorebook

class Career {
    var matches = 0
    var innings = 0
    var notOuts = 0
    var runs = 0
    var balls = 0
    var best = -1
    var bestNotOut = false
    var fours = 0
    var sixes = 0
    var thirties = 0
    var fifties = 0
    var hundreds = 0
    var ducks = 0
    var bowled = 0
    var maidens = 0
    var conceded = 0
    var wickets = 0
    var bestWickets = -1
    var bestRuns = 0
    var fourWickets = 0
    var fiveWickets = 0
    var dots = 0
    var wides = 0
    var noBalls = 0
    var catches = 0
    var stumpings = 0
    var runOuts = 0
}

/** Career figures for one player of one team, computed from every stored match. */
fun career(matches: List<Match>, team: String, name: String): Career {
    val c = Career()
    for (m in matches) {
        val side = m.teams.indexOf(team)
        if (side < 0) continue
        var played = false
        m.innings.indices.forEach { n ->
            val s = m.state(n)
            if (m.innings[n].batting == side) {
                val b = s.batters[name] ?: return@forEach
                played = true
                c.innings++
                if (b.out == null) c.notOuts++
                c.runs += b.runs
                c.balls += b.balls
                c.fours += b.fours
                c.sixes += b.sixes
                if (b.runs > c.best || (b.runs == c.best && b.out == null)) {
                    c.best = b.runs
                    c.bestNotOut = b.out == null
                }
                when {
                    b.runs >= 100 -> c.hundreds++
                    b.runs >= 50 -> c.fifties++
                    b.runs >= 30 -> c.thirties++
                    b.runs == 0 && b.out != null -> c.ducks++
                }
            } else {
                c.catches += s.catches.count { it == name }
                c.stumpings += s.stumpings.count { it == name }
                c.runOuts += s.runOuts.count { it == name }
                if (name in s.catches || name in s.stumpings || name in s.runOuts) played = true
                val w = s.bowlers[name] ?: return@forEach
                played = true
                c.bowled += w.balls
                c.maidens += w.maidens
                c.conceded += w.runs
                c.wickets += w.wickets
                c.dots += w.dots
                c.wides += w.wides
                c.noBalls += w.noBalls
                if (w.wickets > c.bestWickets || (w.wickets == c.bestWickets && w.runs < c.bestRuns)) {
                    c.bestWickets = w.wickets
                    c.bestRuns = w.runs
                }
                if (w.wickets >= 5) c.fiveWickets++ else if (w.wickets == 4) c.fourWickets++
            }
        }
        if (played) c.matches++
    }
    return c
}

package com.crickpulse.app.data.demo

import com.crickpulse.app.data.repository.CricketDataSource
import com.crickpulse.app.data.repository.ProgressStore
import com.crickpulse.app.data.repository.SimulatedFeed
import com.crickpulse.app.domain.model.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

class DemoDataSource(
    private val progressStore: ProgressStore = ProgressStore.None,
    private val now: () -> Long = System::currentTimeMillis
) : CricketDataSource, SimulatedFeed {

    private enum class Scenario { NORMAL, SUPER_OVER, NO_RESULT, FOLLOW_ON, DRAW, RETIRED_HURT }

    private data class Spec(
        val number: Int, val seriesId: String, val format: Format, val category: MatchCategory,
        val teamA: String, val teamB: String, val venue: LText, val start: Long, val status: MatchStatus,
        /** Finished innings, then the share of the next one already bowled. */
        val progress: Pair<Int, Double> = 0 to 0.0,
        val scenario: Scenario = Scenario.NORMAL
    )

    private class Planned(
        val bat: String, val bowl: String, val generated: GeneratedInnings,
        val followOn: Boolean = false, val isSuperOver: Boolean = false
    )

    private class Script(val spec: Spec, val match: CricketMatch, val innings: List<Planned>, var cursor: Int) {
        val total = innings.sumOf { it.generated.balls.size }
    }

    private var scripts: MutableList<Script> = mutableListOf()
    private val cache = HashMap<String, Pair<Int, CricketMatch>>()
    private val createdAt = now()

    override suspend fun load(): CricketData {
        if (scripts.isEmpty()) {
            val saved = progressStore.load()
            scripts = specs().map(::create).toMutableList()
            startDueMatches()
            scripts.forEach { s ->
                val cursor = saved[s.match.id]
                if (s.match.status == MatchStatus.LIVE && cursor != null) s.cursor = cursor.coerceIn(0, s.total)
            }
        }
        return snapshot()
    }

    override fun advance(): CricketData {
        startDueMatches()
        scripts.forEach { if (it.match.status == MatchStatus.LIVE && it.cursor < it.total) it.cursor++ }
        progressStore.save(scripts.filter { it.match.status == MatchStatus.LIVE }.associate { it.match.id to it.cursor })
        return snapshot()
    }

    override fun reset() {
        progressStore.save(emptyMap())
        scripts.clear()
        cache.clear()
    }

    /** An upcoming fixture goes live once its start time passes. */
    private fun startDueMatches() {
        val time = now()
        for (i in scripts.indices) {
            val spec = scripts[i].spec
            if (spec.status == MatchStatus.UPCOMING && scripts[i].match.status == MatchStatus.UPCOMING && spec.start <= time) {
                val started = create(spec.copy(status = MatchStatus.LIVE))
                scripts[i] = Script(spec, started.match, started.innings, 0)
                cache.remove(started.match.id)
            }
        }
    }

    private fun snapshot(): CricketData {
        val matches = scripts.map(::cached)
        return CricketData(
            DemoPeople.teams, DemoPeople.players, matches,
            DemoContent.series.map { it.copy(results = results(it.id, matches)) },
            DemoContent.news(createdAt), isDemo = true
        )
    }

    /** Points tables come from the same finished matches the person can open. */
    private fun results(seriesId: String, matches: List<CricketMatch>): List<TeamResult> = matches
        .filter { it.seriesId == seriesId && it.format != Format.TEST && it.status == MatchStatus.COMPLETED }
        .map { m ->
            fun balls(teamId: String): Int = m.innings.filter { it.battingTeamId == teamId }
                .sumOf { if (it.wickets == 10) m.format.overs * 6 else it.balls }
            TeamResult(
                m.teamAId, m.runsFor(m.teamAId), balls(m.teamAId),
                m.teamBId, m.runsFor(m.teamBId), balls(m.teamBId),
                noResult = m.result == MatchResult.NoResult, winnerId = m.result?.winner
            )
        }

    /** Only matches that moved are rescored. */
    private fun cached(s: Script): CricketMatch {
        cache[s.match.id]?.let { (cursor, match) -> if (cursor == s.cursor) return match }
        return build(s).also { cache[s.match.id] = s.cursor to it }
    }

    private fun build(s: Script): CricketMatch {
        var left = s.cursor
        var startBall = 0
        val main = ArrayList<Innings>()
        val superOvers = ArrayList<Innings>()
        for (p in s.innings) {
            if (left <= 0) break
            val order = if (p.bat == s.match.teamAId) s.match.squadA else s.match.squadB
            val shown = p.generated.balls.take(left)
            val finished = shown.size == p.generated.balls.size
            val innings = MatchEngine.score(
                p.bat, p.bowl, order, shown, p.generated.declared && finished, p.followOn, startBall
            )
            (if (p.isSuperOver) superOvers else main).add(innings)
            startBall += innings.balls
            left -= p.generated.balls.size
        }
        val status = when {
            s.match.status == MatchStatus.UPCOMING -> MatchStatus.UPCOMING
            s.cursor >= s.total -> MatchStatus.COMPLETED
            else -> MatchStatus.LIVE
        }
        val m = s.match.copy(status = status, innings = main, superOvers = superOvers)
        return if (status == MatchStatus.COMPLETED) m.copy(result = result(m, s.spec.scenario)) else m
    }

    private fun result(m: CricketMatch, scenario: Scenario): MatchResult {
        if (scenario == Scenario.NO_RESULT) return MatchResult.NoResult
        if (m.superOvers.size >= 2) {
            val (first, second) = m.superOvers.takeLast(2)
            return when {
                first.runs > second.runs -> MatchResult.BySuperOver(first.battingTeamId)
                second.runs > first.runs -> MatchResult.BySuperOver(second.battingTeamId)
                else -> MatchResult.Tie
            }
        }
        val last = m.innings.last()
        val batting = last.battingTeamId
        val other = if (batting == m.teamAId) m.teamBId else m.teamAId
        val mine = m.runsFor(batting)
        val theirs = m.runsFor(other)
        val inningsDefeat = m.format == Format.TEST && m.innings.size == 3 && last.wickets == 10 &&
            m.innings.count { it.battingTeamId == batting } == 2 && mine < theirs
        return when {
            inningsDefeat -> MatchResult.ByInnings(other, theirs - mine)
            m.target?.let { last.runs >= it } == true -> MatchResult.ByWickets(batting, 10 - last.wickets)
            m.format == Format.TEST && (m.innings.size < 4 || last.wickets < 10) -> MatchResult.Draw
            mine == theirs -> MatchResult.Tie
            else -> MatchResult.ByRuns(other, theirs - mine)
        }
    }

    private fun create(spec: Spec): Script {
        val random = Random(spec.number * 7919)
        val squadA = DemoPeople.squad(spec.teamA)
        val squadB = DemoPeople.squad(spec.teamB)
        fun squad(id: String) = if (id == spec.teamA) squadA else squadB
        val aFirst = random.nextBoolean()
        val first = if (aFirst) spec.teamA else spec.teamB
        val second = if (aFirst) spec.teamB else spec.teamA
        val tossWinner = if (random.nextBoolean()) spec.teamA else spec.teamB
        val innings = when {
            spec.status == MatchStatus.UPCOMING -> emptyList()
            spec.format == Format.TEST -> testInnings(spec, random, first, second, ::squad)
            else -> limitedInnings(spec, random, first, second, ::squad)
        }
        val cursor = when (spec.status) {
            MatchStatus.UPCOMING -> 0
            MatchStatus.COMPLETED -> innings.sumOf { it.generated.balls.size }
            MatchStatus.LIVE -> {
                val done = spec.progress.first.coerceAtMost(innings.size - 1)
                innings.take(done).sumOf { it.generated.balls.size } +
                    (innings[done].generated.balls.size * spec.progress.second).toInt()
            }
        }
        val match = CricketMatch(
            "m${spec.number}", spec.number, spec.seriesId, spec.format, spec.category, spec.status,
            spec.teamA, spec.teamB, squadA, squadB, spec.venue, spec.start,
            if (spec.status == MatchStatus.UPCOMING) null else Toss(tossWinner, tossWinner == first),
            emptyList(), null
        )
        return Script(spec, match, innings, cursor)
    }

    private fun limitedInnings(
        spec: Spec, random: Random, first: String, second: String, squad: (String) -> List<String>
    ): List<Planned> {
        val opening = MatchEngine.simulate(random, spec.format, squad(first), squad(second))
        val score = opening.balls.sumOf { it.totalRuns }
        var chase = MatchEngine.simulate(random, spec.format, squad(second), squad(first), target = score + 1)
        if (spec.scenario == Scenario.SUPER_OVER) {
            var tries = 0
            while (chase.balls.sumOf { it.totalRuns } != score && tries++ < 5_000) {
                chase = MatchEngine.simulate(random, spec.format, squad(second), squad(first), target = score + 1)
            }
        }
        if (spec.scenario == Scenario.NO_RESULT) {
            // Rain ends the chase before the minimum overs for a result.
            chase = GeneratedInnings(chase.balls.take(60))
        }
        val innings = mutableListOf(Planned(first, second, opening), Planned(second, first, chase))
        val tied = chase.balls.sumOf { it.totalRuns } == score
        if (tied && spec.format == Format.T20 && spec.scenario != Scenario.NO_RESULT) {
            // The side that chased bats first. A tied super over is replayed.
            for (attempt in 0 until 10) {
                fun over(bat: String, bowl: String, target: Int?) = MatchEngine.simulate(
                    random, spec.format, squad(bat), squad(bowl), oversLimit = 1, maxWickets = 2,
                    target = target, wicketChance = 100
                )
                val a = over(second, first, null)
                val aRuns = a.balls.sumOf { it.totalRuns }
                val b = over(first, second, aRuns + 1)
                innings.add(Planned(second, first, a, isSuperOver = true))
                innings.add(Planned(first, second, b, isSuperOver = true))
                if (b.balls.sumOf { it.totalRuns } != aRuns) break
            }
        }
        return innings
    }

    private fun testInnings(
        spec: Spec, random: Random, first: String, second: String, squad: (String) -> List<String>
    ): List<Planned> {
        val innings = ArrayList<Planned>()
        val totals = HashMap<String, Int>()
        var budget = 2700 // five days of 90 overs
        fun play(bat: String, bowl: String, chance: Int, declareAt: Int?, target: Int?, followOn: Boolean = false) {
            val generated = MatchEngine.simulate(
                random, Format.TEST, squad(bat), squad(bowl), oversLimit = 450, target = target,
                wicketChance = chance, declareAt = declareAt, ballBudget = budget,
                retireAtBall = if (spec.scenario == Scenario.RETIRED_HURT && innings.isEmpty()) 40 else null
            )
            budget -= generated.balls.count { it.isLegal }
            totals[bat] = (totals[bat] ?: 0) + generated.balls.sumOf { it.totalRuns }
            innings.add(Planned(bat, bowl, generated, followOn))
        }
        val followOnDemo = spec.scenario == Scenario.FOLLOW_ON
        val base = if (spec.scenario == Scenario.DRAW) 4 else 17
        play(first, second, if (followOnDemo) 7 else base, 420, null)
        play(second, first, if (followOnDemo) 45 else base, 420, null)
        val followOn = (totals[first] ?: 0) - (totals[second] ?: 0) >= 200
        val third = if (followOn) second else first
        val fourth = if (followOn) first else second
        if (budget > 0) {
            val otherTotal = totals[fourth] ?: 0
            play(third, fourth, base, if (followOn) null else (if (spec.scenario == Scenario.DRAW) 520 else 320) + otherTotal - (totals[third] ?: 0), null, followOn)
        }
        val target = (totals[third] ?: 0) - (totals[fourth] ?: 0) + 1
        // No fourth innings after an innings defeat.
        if (budget > 0 && target > 0) play(fourth, third, base, null, target)
        return innings
    }

    private fun at(dayOffset: Long, hour: Int): Long = LocalDate.now()
        .plusDays(dayOffset).atTime(LocalTime.of(hour, 0))
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun specs(): List<Spec> {
        val dhaka = LText("Riverside Ground, Dhaka", "রিভারসাইড গ্রাউন্ড, ঢাকা")
        val melbourne = LText("Harbour Oval, Melbourne", "হারবার ওভাল, মেলবোর্ন")
        val lahore = LText("Garden Stadium, Lahore", "গার্ডেন স্টেডিয়াম, লাহোর")
        val london = LText("Old Green, London", "ওল্ড গ্রিন, লন্ডন")
        val sylhet = LText("Hill View Ground, Sylhet", "হিল ভিউ গ্রাউন্ড, সিলেট")
        val i = MatchCategory.INTERNATIONAL
        val l = MatchCategory.LEAGUE
        val d = MatchCategory.DOMESTIC
        val live = MatchStatus.LIVE
        val done = MatchStatus.COMPLETED
        val next = MatchStatus.UPCOMING
        val t20 = Format.T20
        val odi = Format.ODI
        val test = Format.TEST
        fun ago(hours: Int) = createdAt - hours * 3_600_000L
        fun later(hours: Int) = createdAt + hours * 3_600_000L
        return listOf(
            Spec(1, "asia", t20, i, "BAN", "IND", dhaka, ago(3), live, 1 to 0.55),
            Spec(2, "tour", odi, i, "AUS", "ENG", melbourne, ago(2), live, 0 to 0.6),
            Spec(3, "tour", test, i, "PAK", "NZ", lahore, at(-2, 10), live, 2 to 0.4),
            Spec(4, "league", t20, l, "PAD", "MEG", sylhet, ago(1), live, 0 to 0.45),
            Spec(5, "world", t20, i, "SA", "SL", london, at(-1, 18), done),
            Spec(6, "world", odi, i, "IND", "PAK", melbourne, at(-2, 13), done),
            Spec(7, "tour", test, i, "ENG", "NZ", london, at(-9, 11), done, scenario = Scenario.RETIRED_HURT),
            Spec(8, "asia", t20, i, "AFG", "BAN", sylhet, at(-3, 18), done),
            Spec(9, "dom", odi, d, "NOR", "STH", dhaka, at(-4, 10), done),
            Spec(10, "asia", t20, i, "IND", "AFG", dhaka, later(2), next),
            Spec(11, "league", t20, l, "SUR", "KAR", sylhet, at(1, 14), next),
            Spec(12, "world", odi, i, "BAN", "SL", dhaka, at(1, 18), next),
            Spec(13, "world", t20, i, "AUS", "SA", melbourne, at(3, 15), next),
            Spec(14, "dom", test, d, "STH", "NOR", dhaka, at(5, 10), next),
            Spec(15, "tour", odi, i, "PAK", "ENG", lahore, at(7, 15), next),
            Spec(16, "league", t20, l, "MEG", "SUR", sylhet, at(-2, 15), done, scenario = Scenario.SUPER_OVER),
            Spec(17, "world", odi, i, "SA", "AUS", london, at(-5, 11), done, scenario = Scenario.NO_RESULT),
            Spec(18, "world", test, i, "IND", "SL", dhaka, at(-16, 10), done, scenario = Scenario.FOLLOW_ON),
            Spec(19, "league", t20, l, "PAD", "SUR", dhaka, at(-3, 14), done),
            Spec(20, "league", t20, l, "MEG", "KAR", sylhet, at(-4, 14), done),
            Spec(21, "league", t20, l, "PAD", "KAR", dhaka, at(-5, 14), done),
            Spec(22, "asia", t20, i, "BAN", "IND", sylhet, at(-6, 18), done),
            Spec(23, "tour", test, i, "NZ", "PAK", lahore, at(-23, 10), done, scenario = Scenario.DRAW)
        )
    }
}

package com.crickpulse.app

import com.crickpulse.app.data.demo.DemoDataSource
import com.crickpulse.app.data.repository.ProgressStore
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.domain.usecase.PointsTableUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DemoScenarioTest {
    private val data = runBlocking { DemoDataSource().load() }
    private fun match(n: Int) = data.match("m$n")!!

    @Test fun superOverDecidesATiedT20() {
        val m = match(16)
        assertEquals(m.runsFor(m.teamAId), m.runsFor(m.teamBId))
        assertTrue(m.superOvers.size >= 2)
        assertTrue(m.superOvers.all { it.balls <= 6 && it.wickets <= 2 })
        assertTrue(m.result is MatchResult.BySuperOver || m.result == MatchResult.Tie)
    }

    @Test fun rainedOffMatchHasNoResult() = assertEquals(MatchResult.NoResult, match(17).result)

    @Test fun followOnIsEnforced() {
        val innings = match(18).innings
        assertTrue(innings[2].followOn)
        assertEquals(innings[1].battingTeamId, innings[2].battingTeamId)
    }

    @Test fun drawDeclarationAndRetirement() {
        assertEquals(MatchResult.Draw, match(23).result)
        assertTrue(match(23).innings.any { it.declared })
        assertTrue(match(7).innings.first().deliveries.any { it.retiredHurtId != null })
    }

    @Test fun testsNeverExceedFiveDays() {
        data.matches.filter { it.format == Format.TEST }.forEach { m ->
            assertTrue(m.innings.sumOf { it.balls } <= 2700)
            m.dayAndSession?.let { (day, session) -> assertTrue(day in 1..5 && session in 1..3) }
        }
    }

    @Test fun pointsTablesMatchTheFinishedMatches() {
        data.series.forEach { s ->
            val finished = data.matches.count {
                it.seriesId == s.id && it.format != Format.TEST && it.status == MatchStatus.COMPLETED
            }
            val table = PointsTableUseCase()(s)
            assertEquals(finished * 2, table.sumOf { it.played })
            assertEquals(finished * 2, table.sumOf { it.points })
        }
    }

    @Test fun progressSurvivesRestartAndReset() = runBlocking {
        val store = object : ProgressStore {
            var saved = emptyMap<String, Int>()
            override fun load() = saved
            override fun save(cursors: Map<String, Int>) { saved = cursors }
        }
        fun ballsIn(d: CricketData) = d.match("m2")!!.innings.sumOf { it.deliveries.size }
        val clock = System.currentTimeMillis()
        val first = DemoDataSource(store) { clock }
        val start = ballsIn(first.load())
        repeat(5) { first.advance() }
        val second = DemoDataSource(store) { clock }
        assertEquals(start + 5, ballsIn(second.load()))
        second.reset()
        assertEquals(start, ballsIn(second.load()))
    }

    @Test fun upcomingMatchStartsWhenItsTimeArrives() = runBlocking {
        var clock = System.currentTimeMillis()
        val source = DemoDataSource { clock }
        assertEquals(MatchStatus.UPCOMING, source.load().match("m10")!!.status)
        clock += 3 * 3_600_000L
        assertEquals(MatchStatus.LIVE, source.advance().match("m10")!!.status)
    }
}

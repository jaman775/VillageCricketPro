package com.crickpulse.app

import com.crickpulse.app.data.demo.DemoDataSource
import com.crickpulse.app.data.model.MatchDto
import com.crickpulse.app.data.remote.toDomain
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.domain.usecase.PointsTableUseCase
import com.crickpulse.app.domain.usecase.SearchUseCase
import com.crickpulse.app.utils.oversText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CricketTests {
    private val source = DemoDataSource()
    private val data = runBlocking { source.load() }

    private fun checkScorecards(d: CricketData) {
        d.matches.flatMap { it.innings }.forEach { i ->
            assertEquals(i.runs, i.batting.sumOf { it.runs } + i.extras.total)
            assertEquals(i.runs, i.bowling.sumOf { it.runs } + i.extras.byes + i.extras.legByes)
            assertEquals(i.runs, i.partnerships.sumOf { it.runs })
            assertEquals(i.balls, i.bowling.sumOf { it.balls })
            assertEquals(i.wickets, i.fallOfWickets.size)
            assertEquals(i.wickets, i.batting.count { it.dismissal != null })
            assertTrue(i.wickets <= 10)
        }
    }

    @Test fun scorecardsAddUp() = checkScorecards(data)

    @Test fun simulationStaysConsistentUntilEveryMatchEnds() {
        var latest = data
        var guard = 0
        while (latest.matches.any { it.status == MatchStatus.LIVE }) {
            latest = source.advance()
            if (guard % 100 == 0) checkScorecards(latest)
            check(++guard < 5_000)
        }
        checkScorecards(latest)
        latest.matches.filter { it.status == MatchStatus.COMPLETED }.forEach { assertNotNull(it.result) }
    }

    @Test fun matchReferencesResolve() {
        data.matches.forEach { m ->
            assertEquals(11, m.squadA.mapNotNull(data::playerOrNull).size)
            assertEquals(11, m.squadB.mapNotNull(data::playerOrNull).size)
            assertTrue(data.series.any { it.id == m.seriesId })
        }
    }

    @Test fun pointsTableOrdersAndCalculates() {
        val series = Series("s", LText("S"), SeriesType.LEAGUE, listOf("A", "B"), LText("d"),
            listOf(TeamResult("A", 180, 120, "B", 150, 120)))
        val table = PointsTableUseCase()(series)
        assertEquals("A", table[0].teamId)
        assertEquals(2, table[0].points)
        assertEquals(1.5, table[0].netRunRate, 0.001)
        assertEquals(-1.5, table[1].netRunRate, 0.001)
    }

    @Test fun searchWorksInBothLanguages() {
        assertTrue(SearchUseCase()(data, "bangla").teams.any { it.id == "BAN" })
        assertTrue(SearchUseCase()(data, "বাংলাদেশ").teams.any { it.id == "BAN" })
        assertTrue(SearchUseCase()(data, "  ").isEmpty)
    }

    @Test fun oversFormatting() = assertEquals("3.4", oversText(22))

    @Test(expected = IllegalArgumentException::class)
    fun mapperRejectsUnknownFormat() {
        MatchDto("1", "s", "hundred", "live", "a", "b", "v", 0).toDomain(1)
    }
}

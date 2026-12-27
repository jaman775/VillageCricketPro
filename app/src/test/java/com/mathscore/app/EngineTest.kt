package com.mathscore.app

import org.junit.Assert.assertEquals
import org.junit.Test

class EngineTest {
    @Test
    fun strikeAndExtras() {
        val s = Innings(listOf(Delivery(RUN, 1, "x"), Delivery(WIDE, 0, "x"), Delivery(NOBALL, 4, "x"),
            Delivery(LEGBYE, 2, "x"), Delivery(WICKET, 0, "x", "বোল্ড")), listOf("a", "b", "c"))
        assertEquals(9, s.total)
        assertEquals(3, s.balls)
        assertEquals(4, s.extras)
        assertEquals(7, s.bowls.getValue("x").runs)
        assertEquals(2, s.striker)
        assertEquals(listOf(0, 1, 1, 1, 1), s.events.map { it.batter })
    }

    @Test
    fun resultAndSaving() {
        val m = Match("1", null, listOf("A", "B"), listOf(listOf("a", "b"), listOf("c", "d")), 1)
        m.log[0].add(Delivery(WICKET, 0, "c", "বোল্ড"))
        m.no = 1
        m.log[1].add(Delivery(RUN, 4, "a"))
        assertEquals(1, m.winner)
        assertEquals(2, pointsTable(listOf(m)).first().points)
        assertEquals(1, Summary(playerHistory(listOf(m), "B", "c")).wickets)
        assertEquals(m.status, Match.from(m.row()).status)
    }

    @Test
    fun rulesRetireAndPenalty() {
        val s = Innings(listOf(Delivery(WIDE, 0, "x", pen = 2, reball = false), Delivery(NOBALL, 3, "x", sub = BYE),
            Delivery(PENALTY, 5), Delivery(SWAP), Delivery(RETIRE, how = HURT, next = 2), Delivery(RUN, 1, "x", "রান আউট")), listOf("a", "b", "c"))
        assertEquals(12, s.total)
        assertEquals(2, s.balls)
        assertEquals(3, s.byes)
        assertEquals(4, s.bowls.getValue("x").runs)
        assertEquals(1, s.wickets)
        assertEquals(12, s.extras + s.bats.values.sumOf { it.runs })
    }
}

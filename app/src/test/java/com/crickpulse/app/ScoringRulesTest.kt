package com.crickpulse.app

import com.crickpulse.app.data.demo.MatchEngine
import com.crickpulse.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ScoringRulesTest {
    private val order = List(11) { "bat$it" }
    private val bowlers = List(11) { "bowl$it" }

    private fun ball(
        n: Int = 1, batter: String = "bat0", partner: String = "bat1", runs: Int = 0,
        extra: ExtraType? = null, extraRuns: Int = 0, kind: DismissalKind? = null,
        out: String? = null, retired: String? = null
    ) = Ball(0, n, batter, partner, "bowl10", runs, extra, extraRuns,
        kind?.let { Dismissal(it, "bowl10", "bowl1") }, out, retired)

    private fun score(vararg balls: Ball) = MatchEngine.score("A", "B", order, balls.toList())
    private fun Innings.line(id: String) = batting.first { it.playerId == id }

    @Test fun noBallIsFacedButIsNotPartOfTheOver() {
        val i = score(ball(runs = 4, extra = ExtraType.NO_BALL, extraRuns = 1))
        assertEquals(1, i.line("bat0").balls)
        assertEquals(4, i.line("bat0").runs)
        assertEquals(400.0, i.line("bat0").strikeRate, 0.001)
        assertEquals(0, i.balls)
        assertEquals(5, i.runs)
        assertEquals(1, i.extras.noBalls)
        assertEquals(5, i.bowling.single().runs)
    }

    @Test fun wideIsNotFacedAndOneRunOnItRotatesStrike() {
        val i = score(ball(extra = ExtraType.WIDE, extraRuns = 2))
        assertEquals(0, i.line("bat0").balls)
        assertEquals(0, i.balls)
        assertEquals("bat1", i.strikerId)
    }

    @Test fun byesRotateOnOddRunsOnlyAndAreNotChargedToTheBowler() {
        val two = score(ball(extra = ExtraType.BYE, extraRuns = 2))
        assertEquals("bat0", two.strikerId)
        assertEquals(0, two.bowling.single().runs)
        val one = score(ball(extra = ExtraType.LEG_BYE, extraRuns = 1))
        assertEquals("bat1", one.strikerId)
        assertEquals(1, one.extras.legByes)
    }

    @Test fun sixDotBallsMakeAMaidenAndSwapEnds() {
        val i = score(*Array(6) { ball(n = it + 1) })
        assertEquals("bat1", i.strikerId)
        assertEquals(1, i.bowling.single().maidens)
        assertEquals(6, i.balls)
        assertEquals(0.0, i.bowling.single().economy, 0.001)
    }

    @Test fun runOutOfNonStrikerIsNotTheBowlersWicket() {
        val i = score(ball(runs = 1, kind = DismissalKind.RUN_OUT, out = "bat1"))
        assertEquals(1, i.wickets)
        assertEquals(0, i.bowling.single().wickets)
        assertEquals("bat2", i.strikerId)
        assertEquals("bat0", i.nonStrikerId)
        assertEquals(FallOfWicket(1, 1, "bat1", 1), i.fallOfWickets.single())
    }

    @Test fun retiredHurtIsNotAWicket() {
        val i = score(ball(retired = "bat0"))
        assertEquals(0, i.wickets)
        assertTrue(i.line("bat0").retiredHurt)
        assertEquals("bat2", i.strikerId)
        assertEquals(1, i.partnerships.size)
    }

    @Test fun freeHitAllowsOnlyARunOut() {
        repeat(200) { seed ->
            val balls = MatchEngine.simulate(Random(seed), Format.T20, order, bowlers, wicketChance = 300).balls
            balls.zipWithNext().forEach { (a, b) ->
                if (a.extra == ExtraType.NO_BALL) b.dismissal?.let { assertEquals(DismissalKind.RUN_OUT, it.kind) }
            }
        }
    }

    @Test fun limitsAreRespected() {
        repeat(100) { seed ->
            val balls = MatchEngine.simulate(Random(seed), Format.T20, order, bowlers).balls
            val i = MatchEngine.score("A", "B", order, balls)
            assertTrue(i.balls <= 120)
            assertTrue(i.wickets <= 10)
            assertTrue(i.bowling.all { it.balls <= 24 })
        }
    }
}

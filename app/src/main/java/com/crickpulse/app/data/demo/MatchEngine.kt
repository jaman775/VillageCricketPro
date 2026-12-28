package com.crickpulse.app.data.demo

import com.crickpulse.app.domain.model.*
import kotlin.random.Random

/** Who is at each end. Shared by the generator and the scorer so they can never disagree. */
class Crease(private val order: List<String>) {
    var striker: String? = order.getOrNull(0)
        private set
    var other: String? = order.getOrNull(1)
        private set
    private val arrived = LinkedHashSet<String>(order.take(2))
    private val retired = ArrayList<String>()
    private var legalInOver = 0

    val hasFreshBatter get() = order.any { it !in arrived }

    private fun swap() {
        val t = striker
        striker = other
        other = t
    }

    /** Applies one delivery and returns the batter who walks in, if any. */
    fun apply(ball: Ball): String? {
        striker = ball.batterId
        other = ball.nonStrikerId
        arrived.add(ball.batterId)
        arrived.add(ball.nonStrikerId)
        retired.remove(ball.batterId)
        retired.remove(ball.nonStrikerId)
        if (ball.ranRuns % 2 == 1) swap()
        var incoming: String? = null
        val leaving = ball.outPlayerId ?: ball.retiredHurtId
        if (leaving != null) {
            // A retired batter may resume once nobody new is left.
            incoming = order.firstOrNull { it !in arrived } ?: retired.removeFirstOrNull()
            incoming?.let { arrived.add(it) }
            ball.retiredHurtId?.let { retired.add(it) }
            if (striker == leaving) striker = incoming else other = incoming
        }
        if (ball.isLegal && ++legalInOver == 6) {
            legalInOver = 0
            swap()
        }
        return incoming
    }
}

data class GeneratedInnings(val balls: List<Ball>, val declared: Boolean = false)

/** Deterministic ball generator plus the scorer that turns balls into a scorecard. */
object MatchEngine {

    fun simulate(
        random: Random,
        format: Format,
        batting: List<String>,
        bowling: List<String>,
        oversLimit: Int = format.overs,
        target: Int? = null,
        wicketChance: Int = when (format) { Format.T20 -> 48; Format.ODI -> 28; Format.TEST -> 17 },
        maxWickets: Int = 10,
        declareAt: Int? = null,
        ballBudget: Int = Int.MAX_VALUE,
        retireAtBall: Int? = null
    ): GeneratedInnings {
        val bowlers = bowling.takeLast(if (format == Format.T20) 6 else 5)
        val quota = when (format) { Format.T20 -> 4; Format.ODI -> 10; Format.TEST -> Int.MAX_VALUE }
        val used = HashMap<String, Int>()
        val balls = ArrayList<Ball>()
        val crease = Crease(batting)
        var wickets = 0
        var total = 0
        var legalTotal = 0
        var freeHit = false
        var retired = false
        var previous: String? = null

        for (over in 0 until oversLimit) {
            val free = bowlers.filter { it != previous && (used[it] ?: 0) < quota }
            val minUsed = free.minOfOrNull { used[it] ?: 0 } ?: break
            val bowler = free.filter { (used[it] ?: 0) == minUsed }.random(random)
            used[bowler] = (used[bowler] ?: 0) + 1
            previous = bowler
            var legal = 0
            while (legal < 6) {
                if (legalTotal >= ballBudget) return GeneratedInnings(balls)
                val striker = crease.striker ?: return GeneratedInnings(balls)
                val nonStriker = crease.other ?: return GeneratedInnings(balls)
                var runs = 0
                var extra: ExtraType? = null
                var extraRuns = 0
                var dismissal: Dismissal? = null
                var out: String? = null
                val roll = random.nextInt(1000)
                when {
                    roll < wicketChance -> {
                        // Only a run out can dismiss a batter on a free hit.
                        val kind = if (freeHit) DismissalKind.RUN_OUT else listOf(
                            DismissalKind.CAUGHT, DismissalKind.CAUGHT, DismissalKind.CAUGHT,
                            DismissalKind.BOWLED, DismissalKind.BOWLED, DismissalKind.LBW,
                            DismissalKind.RUN_OUT, DismissalKind.STUMPED
                        ).random(random)
                        val fielder = if (kind == DismissalKind.STUMPED) bowling[4]
                        else bowling.filter { it != bowler }.random(random)
                        dismissal = Dismissal(kind, bowler, fielder)
                        out = striker
                        if (kind == DismissalKind.RUN_OUT) {
                            runs = random.nextInt(2)
                            if (random.nextBoolean()) out = nonStriker
                        }
                    }
                    roll < wicketChance + 30 -> {
                        extra = ExtraType.WIDE
                        extraRuns = if (random.nextInt(10) == 0) 2 else 1
                    }
                    roll < wicketChance + 37 -> {
                        extra = ExtraType.NO_BALL
                        extraRuns = 1
                        runs = weightedRuns(random, format)
                    }
                    roll < wicketChance + 49 -> {
                        extra = if (random.nextInt(3) == 0) ExtraType.BYE else ExtraType.LEG_BYE
                        extraRuns = listOf(1, 1, 1, 2, 4).random(random)
                    }
                    else -> runs = weightedRuns(random, format)
                }
                var ball = Ball(over, legal + 1, striker, nonStriker, bowler, runs, extra, extraRuns, dismissal, out)
                if (!retired && retireAtBall != null && balls.size >= retireAtBall &&
                    dismissal == null && crease.hasFreshBatter
                ) {
                    ball = ball.copy(retiredHurtId = striker)
                    retired = true
                }
                balls.add(ball)
                total += ball.totalRuns
                if (ball.isLegal) { legal++; legalTotal++ }
                freeHit = format != Format.TEST &&
                    (ball.extra == ExtraType.NO_BALL || (freeHit && !ball.isLegal))
                crease.apply(ball)
                if (dismissal != null && ++wickets >= maxWickets) return GeneratedInnings(balls)
                if (target != null && total >= target) return GeneratedInnings(balls)
            }
            if (declareAt != null && total >= declareAt) return GeneratedInnings(balls, declared = true)
        }
        return GeneratedInnings(balls)
    }

    private fun weightedRuns(random: Random, format: Format): Int {
        // cumulative weights for 0, 1, 2, 3, 4, 6
        val weights = when (format) {
            Format.T20 -> intArrayOf(33, 70, 78, 79, 92, 100)
            Format.ODI -> intArrayOf(48, 82, 89, 90, 98, 100)
            Format.TEST -> intArrayOf(70, 88, 93, 94, 99, 100)
        }
        val r = random.nextInt(100)
        return intArrayOf(0, 1, 2, 3, 4, 6)[weights.indexOfFirst { r < it }]
    }

    fun score(
        battingTeam: String, bowlingTeam: String, order: List<String>, balls: List<Ball>,
        declared: Boolean = false, followOn: Boolean = false, startBall: Int = 0
    ): Innings {
        val batting = LinkedHashMap<String, BattingLine>()
        val bowling = LinkedHashMap<String, BowlingLine>()
        val crease = Crease(order)
        var extras = Extras()
        var runs = 0
        var wickets = 0
        var legal = 0
        val fall = ArrayList<FallOfWicket>()
        val stands = ArrayList<Partnership>()
        var standRuns = 0
        var standBalls = 0
        var overRuns = 0
        var overLegal = 0
        fun arrive(id: String) {
            val line = batting[id]
            if (line == null) batting[id] = BattingLine(id)
            else if (line.retiredHurt) batting[id] = line.copy(retiredHurt = false)
        }

        order.take(2).forEach(::arrive)

        for (b in balls) {
            arrive(b.batterId)
            arrive(b.nonStrikerId)
            val bat = batting.getValue(b.batterId)
            batting[b.batterId] = bat.copy(
                runs = bat.runs + b.runs,
                balls = bat.balls + if (b.isFaced) 1 else 0,
                fours = bat.fours + if (b.runs == 4) 1 else 0,
                sixes = bat.sixes + if (b.runs == 6) 1 else 0
            )
            extras = when (b.extra) {
                ExtraType.WIDE -> extras.copy(wides = extras.wides + b.extraRuns)
                ExtraType.NO_BALL -> extras.copy(noBalls = extras.noBalls + b.extraRuns)
                ExtraType.BYE -> extras.copy(byes = extras.byes + b.extraRuns)
                ExtraType.LEG_BYE -> extras.copy(legByes = extras.legByes + b.extraRuns)
                null -> extras
            }
            runs += b.totalRuns
            standRuns += b.totalRuns
            overRuns += b.bowlerRuns
            if (b.isLegal) { legal++; overLegal++; standBalls++ }
            val credited = b.dismissal != null && b.dismissal.kind != DismissalKind.RUN_OUT
            val bowl = bowling[b.bowlerId] ?: BowlingLine(b.bowlerId)
            bowling[b.bowlerId] = bowl.copy(
                balls = bowl.balls + if (b.isLegal) 1 else 0,
                runs = bowl.runs + b.bowlerRuns,
                wickets = bowl.wickets + if (credited) 1 else 0,
                maidens = bowl.maidens + if (overLegal == 6 && overRuns == 0) 1 else 0
            )
            if (overLegal == 6) { overLegal = 0; overRuns = 0 }

            val out = b.outPlayerId
            if (out != null) {
                wickets++
                batting[out] = batting.getValue(out).copy(dismissal = b.dismissal)
                fall.add(FallOfWicket(wickets, runs, out, legal))
            }
            b.retiredHurtId?.let { batting[it] = batting.getValue(it).copy(retiredHurt = true) }
            if (out != null || b.retiredHurtId != null) {
                stands.add(Partnership(b.batterId, b.nonStrikerId, standRuns, standBalls))
                standRuns = 0
                standBalls = 0
            }
            val incoming = crease.apply(b)
            if (wickets < 10) incoming?.let(::arrive)
        }
        val striker = crease.striker
        val other = crease.other
        if (wickets < 10 && striker != null && other != null && (standBalls > 0 || standRuns > 0)) {
            stands.add(Partnership(striker, other, standRuns, standBalls))
        }
        return Innings(
            battingTeam, bowlingTeam, runs, wickets, legal, batting.values.toList(),
            bowling.values.toList(), extras, fall, stands, balls, striker, other,
            declared, followOn, startBall
        )
    }
}

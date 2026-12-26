package com.para.scorebook

/** Scoring rules. Pure Kotlin: the whole innings is rebuilt from its event list, so undo is just dropping events. */

data class Settings(
    var overs: Int = 16,
    var maxPerBowler: Int = 99,
    var players: Int = 11,
    var wideRun: Int = 1,
    var noBallRun: Int = 1,
    var reBall: Boolean = true,
)

enum class Out(val label: String) {
    BOWLED("বোল্ড"), CAUGHT("ক্যাচ"), CAUGHT_BOWLED("কট অ্যান্ড বোল্ড"), LBW("এলবিডব্লিউ"),
    RUN_OUT("রান আউট"), STUMPED("স্ট্যাম্পিং"), HIT_WICKET("হিট উইকেট");

    val toBowler get() = this != RUN_OUT
}

data class Wicket(
    val type: Out,
    val strikerOut: Boolean = true,
    val fielder: String = "",
    val next: String = "",
    val crossed: Boolean = false,
)

sealed class Event {
    data class Ball(
        val runs: Int,
        val wide: Boolean = false,
        val noBall: Boolean = false,
        val bye: Boolean = false,
        val legBye: Boolean = false,
        val wicket: Wicket? = null,
    ) : Event()

    data class Bowler(val name: String) : Event()
    data class Retire(val strikerOut: Boolean, val out: Boolean, val next: String) : Event()
    object Swap : Event()
    data class Penalty(val runs: Int) : Event()
    object End : Event()
}

class Innings(
    val batting: Int,
    var striker: String,
    var nonStriker: String,
    var bowler: String,
    val events: MutableList<Event> = mutableListOf(),
)

class Bat(val name: String) {
    var runs = 0
    var balls = 0
    var fours = 0
    var sixes = 0
    var out: String? = null
    var retired = false
    val strikeRate get() = if (balls == 0) 0.0 else runs * 100.0 / balls
}

class Bowl(val name: String) {
    var balls = 0
    var maidens = 0
    var runs = 0
    var wickets = 0
    var wides = 0
    var noBalls = 0
    var dots = 0
    val economy get() = if (balls == 0) 0.0 else runs * 6.0 / balls
}

class Over(var bowler: String) {
    val labels = mutableListOf<String>()
    var runs = 0
    var conceded = 0
    var wickets = 0
    var legal = 0
}

class Partnership(val a: String, val b: String) {
    var runs = 0
    var balls = 0
    var extras = 0
}

data class Fall(val wicket: Int, val score: Int, val balls: Int, val name: String)

class State {
    var runs = 0
    var wickets = 0
    var balls = 0
    var striker: String? = null
    var nonStriker: String? = null
    var bowler: String? = null
    var lastBowler: String? = null
    var byes = 0
    var legByes = 0
    var wides = 0
    var noBalls = 0
    var penalty = 0
    var ended = false
    var complete = false
    val batters = LinkedHashMap<String, Bat>()
    val bowlers = LinkedHashMap<String, Bowl>()
    val overs = mutableListOf<Over>()
    val partnerships = mutableListOf<Partnership>()
    val falls = mutableListOf<Fall>()
    val catches = mutableListOf<String>()
    val stumpings = mutableListOf<String>()
    val runOuts = mutableListOf<String>()

    val extras get() = byes + legByes + wides + noBalls + penalty
    val runRate get() = if (balls == 0) 0.0 else runs * 6.0 / balls
    val oversText get() = oversText(balls)

    fun bat(name: String) = batters.getOrPut(name) { Bat(name) }
    fun bowl(name: String) = bowlers.getOrPut(name) { Bowl(name) }
}

fun oversText(balls: Int) = "${balls / 6}.${balls % 6}"

/** True when this delivery finishes the innings by itself (last ball or target reached), so no new batter is needed. */
fun endsInnings(s: State, set: Settings, target: Int?, e: Event.Ball): Boolean {
    val legal = !(set.reBall && (e.wide || e.noBall))
    val total = e.runs + (if (e.wide) set.wideRun else 0) + (if (e.noBall) set.noBallRun else 0)
    return (legal && s.balls + 1 >= set.overs * 6) || (target != null && s.runs + total >= target)
}

fun compute(inn: Innings, set: Settings, target: Int? = null): State {
    val s = State()
    s.striker = inn.striker
    s.nonStriker = inn.nonStriker
    s.bowler = inn.bowler
    s.bat(inn.striker)
    s.bat(inn.nonStriker)
    s.bowl(inn.bowler)
    s.partnerships.add(Partnership(inn.striker, inn.nonStriker))
    var over: Over? = null

    fun swap() {
        val t = s.striker
        s.striker = s.nonStriker
        s.nonStriker = t
    }

    fun replace(outName: String, next: String) {
        if (s.striker == outName) s.striker = next.ifEmpty { null } else s.nonStriker = next.ifEmpty { null }
        if (next.isEmpty()) {
            s.ended = true
        } else {
            s.bat(next).retired = false
            val partner = if (s.striker == next) s.nonStriker else s.striker
            s.partnerships.add(Partnership(partner ?: "", next))
        }
    }

    for (e in inn.events) {
        when (e) {
            is Event.Bowler -> {
                s.bowler = e.name
                s.bowl(e.name)
            }
            is Event.Swap -> swap()
            is Event.Penalty -> {
                s.penalty += e.runs
                s.runs += e.runs
            }
            is Event.End -> s.ended = true
            is Event.Retire -> {
                val name = (if (e.strikerOut) s.striker else s.nonStriker) ?: continue
                val b = s.bat(name)
                if (e.out) {
                    b.out = "রিটায়ার্ড আউট"
                    s.wickets++
                    s.falls.add(Fall(s.wickets, s.runs, s.balls, name))
                } else {
                    b.retired = true
                }
                replace(name, e.next)
            }
            is Event.Ball -> {
                val strikerName = s.striker ?: continue
                val nonStrikerName = s.nonStriker ?: continue
                val bowlerName = s.bowler ?: continue
                val bat = s.bat(strikerName)
                val bowl = s.bowl(bowlerName)
                val o = over ?: Over(bowlerName).also { over = it; s.overs.add(it) }
                o.bowler = bowlerName

                val legal = !(set.reBall && (e.wide || e.noBall))
                val offBat = if (e.wide || e.bye || e.legBye) 0 else e.runs
                var total = offBat
                var conceded = offBat
                if (e.wide) {
                    val w = set.wideRun + e.runs
                    s.wides += w
                    total += w
                    conceded += w
                    bowl.wides++
                } else {
                    if (e.noBall) {
                        s.noBalls += set.noBallRun
                        total += set.noBallRun
                        conceded += set.noBallRun
                        bowl.noBalls++
                    }
                    if (e.bye) {
                        s.byes += e.runs
                        total += e.runs
                    }
                    if (e.legBye) {
                        s.legByes += e.runs
                        total += e.runs
                    }
                    bat.balls++
                    bat.runs += offBat
                    if (offBat == 4) bat.fours++
                    if (offBat == 6) bat.sixes++
                }
                s.runs += total
                bowl.runs += conceded
                o.runs += total
                o.conceded += conceded
                if (legal) {
                    s.balls++
                    bowl.balls++
                    o.legal++
                    if (conceded == 0) bowl.dots++
                }
                val p = s.partnerships.last()
                p.runs += total
                p.extras += total - offBat
                if (!e.wide) p.balls++

                val suffix = when {
                    e.wide -> "Wd"
                    e.noBall && e.bye -> "NbB"
                    e.noBall && e.legBye -> "NbLb"
                    e.noBall -> "Nb"
                    e.bye -> "B"
                    e.legBye -> "Lb"
                    else -> ""
                }
                var label = if (suffix.isEmpty()) "${e.runs}" else if (e.runs == 0) suffix else "${e.runs}$suffix"

                if (e.runs % 2 == 1) swap()

                val w = e.wicket
                if (w != null) {
                    val outName = if (w.strikerOut) strikerName else nonStrikerName
                    s.bat(outName).out = when (w.type) {
                        Out.BOWLED -> "b $bowlerName"
                        Out.CAUGHT -> "c ${w.fielder} b $bowlerName"
                        Out.CAUGHT_BOWLED -> "c & b $bowlerName"
                        Out.LBW -> "lbw b $bowlerName"
                        Out.RUN_OUT -> "রান আউট (${w.fielder})"
                        Out.STUMPED -> "st ${w.fielder} b $bowlerName"
                        Out.HIT_WICKET -> "হিট উইকেট b $bowlerName"
                    }
                    when (w.type) {
                        Out.CAUGHT -> s.catches.add(w.fielder)
                        Out.CAUGHT_BOWLED -> s.catches.add(bowlerName)
                        Out.STUMPED -> s.stumpings.add(w.fielder)
                        Out.RUN_OUT -> s.runOuts.add(w.fielder)
                        else -> {}
                    }
                    s.wickets++
                    if (w.type.toBowler) {
                        bowl.wickets++
                        o.wickets++
                    }
                    s.falls.add(Fall(s.wickets, s.runs, s.balls, outName))
                    label = if (label == "0") "W" else "$label+W"
                    replace(outName, w.next)
                    if (w.crossed) swap()
                }
                o.labels.add(label)

                if (o.legal == 6) {
                    if (o.conceded == 0) bowl.maidens++
                    swap()
                    s.lastBowler = bowlerName
                    s.bowler = null
                    over = null
                }
            }
        }
    }
    s.complete = s.ended || s.wickets >= set.players - 1 || s.balls >= set.overs * 6 ||
        (target != null && s.runs >= target)
    return s
}

class Match(
    val id: String,
    val date: Long,
    val teams: List<String>,
    val settings: Settings,
    val tossWinner: Int,
    val optedBat: Boolean,
    val innings: MutableList<Innings> = mutableListOf(),
    var archived: Boolean = false,
) {
    val battingFirst get() = if (optedBat) tossWinner else 1 - tossWinner

    fun state(i: Int): State = compute(innings[i], settings, if (i == 1) state(0).runs + 1 else null)

    val finished get() = innings.size == 2 && state(1).complete

    /** Index of the winning team, or null while running or when tied. */
    fun winner(): Int? {
        if (!finished) return null
        val a = state(0).runs
        val b = state(1).runs
        return if (a == b) null else if (b > a) innings[1].batting else innings[0].batting
    }

    fun resultText(): String {
        val toss = "${teams[tossWinner]} টস জিতে ${if (optedBat) "ব্যাটিং" else "বোলিং"} নিয়েছে"
        if (innings.size < 2) return toss
        val a = state(0)
        val b = state(1)
        val chaser = teams[innings[1].batting]
        return when {
            b.runs > a.runs -> "$chaser ${settings.players - 1 - b.wickets} উইকেটে জিতেছে"
            !b.complete -> "$chaser-এর দরকার ${a.runs + 1 - b.runs} রান"
            b.runs == a.runs -> "ম্যাচ টাই"
            else -> "${teams[innings[0].batting]} ${a.runs - b.runs} রানে জিতেছে"
        }
    }

    fun scorecardText(): String = buildString {
        appendLine("${teams[0]} বনাম ${teams[1]}")
        appendLine(resultText())
        innings.indices.forEach { i ->
            val s = state(i)
            appendLine()
            appendLine("${teams[innings[i].batting]}: ${s.runs}/${s.wickets} (${s.oversText} ওভার)")
            s.batters.values.forEach {
                appendLine("  ${it.name} ${it.runs}(${it.balls}) ${it.out ?: if (it.retired) "রিটায়ার্ড" else "অপরাজিত"}")
            }
            appendLine("  অতিরিক্ত ${s.extras}")
            appendLine("  বোলিং:")
            s.bowlers.values.forEach {
                appendLine("  ${it.name} ${oversText(it.balls)}-${it.maidens}-${it.runs}-${it.wickets}")
            }
        }
    }
}

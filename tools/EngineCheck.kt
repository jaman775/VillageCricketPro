import com.para.scorebook.*

fun check(name: String, ok: Boolean) { println((if (ok) "PASS " else "FAIL ") + name); if (!ok) kotlin.system.exitProcess(1) }

fun main() {
    val set = Settings(overs = 2, players = 3)
    val i = Innings(0, "A", "B", "X")
    fun add(vararg e: Event) = i.events.addAll(e)
    add(Event.Ball(1), Event.Ball(4), Event.Ball(0, wide = true), Event.Ball(2, noBall = true), Event.Ball(1, legBye = true))
    var s = compute(i, set)
    check("total", s.runs == 10)
    check("balls", s.balls == 3)
    check("bowler runs exclude leg byes", s.bowlers["X"]!!.runs == 9)
    check("striker after odd runs", s.striker == "A")
    check("batter B", s.batters["B"]!!.runs == 6 && s.batters["B"]!!.balls == 3)
    add(Event.Ball(0, wicket = Wicket(Out.CAUGHT, fielder = "F", next = "C")), Event.Ball(0), Event.Ball(0))
    s = compute(i, set)
    check("wicket", s.wickets == 1 && s.batters["A"]!!.out == "c F b X" && s.bowlers["X"]!!.wickets == 1)
    check("over ends", s.bowler == null && s.lastBowler == "X" && s.striker == "B" && s.nonStriker == "C")
    check("partnership", s.partnerships.first().runs == 10 && s.partnerships.size == 2)
    add(Event.Bowler("Y"))
    repeat(6) { add(Event.Ball(0)) }
    s = compute(i, set)
    check("maiden and overs done", s.bowlers["Y"]!!.maidens == 1 && s.complete && s.oversText == "2.0")

    val j = Innings(0, "A", "B", "X", mutableListOf(Event.Ball(1, wicket = Wicket(Out.RUN_OUT, strikerOut = false, fielder = "F", next = "C"))))
    var t = compute(j, set)
    check("run out non-striker after a single", t.striker == "C" && t.nonStriker == "A" && t.bowlers["X"]!!.wickets == 0)
    j.events.add(Event.Ball(0, wicket = Wicket(Out.BOWLED)))
    t = compute(j, set)
    check("all out", t.wickets == 2 && t.complete)

    val m = Match("1", 0, listOf("P", "Q"), Settings(overs = 1, players = 3), 0, true)
    m.innings.add(Innings(0, "A", "B", "X", MutableList(6) { Event.Ball(1) }))
    m.innings.add(Innings(1, "C", "D", "Y", mutableListOf(Event.Ball(6), Event.Ball(1))))
    check("chase won", m.finished && m.resultText() == "Q 2 উইকেটে জিতেছে")
    m.innings[1].events.clear(); repeat(6) { m.innings[1].events.add(Event.Ball(1)) }
    check("tie", m.resultText() == "ম্যাচ টাই")
    m.innings[1].events[0] = Event.Ball(0)
    check("won by runs", m.resultText() == "P 1 রানে জিতেছে")

    val k = Innings(0, "A", "B", "X", mutableListOf(Event.Retire(true, false, "C"), Event.Retire(true, false, "A")))
    val u = compute(k, set)
    val last = Innings(0, "A", "B", "X", MutableList(5) { Event.Ball(0) })
    val one = Settings(overs = 1)
    val out = Event.Ball(0, wicket = Wicket(Out.BOWLED))
    check("wicket on last ball needs no new batter", endsInnings(compute(last, one), one, null, out))
    last.events.add(out)
    val v = compute(last, one)
    check("innings closes without phantom batter", v.complete && v.wickets == 1 && v.batters.size == 2 && v.partnerships.size == 1)
    check("retired batter returns", u.striker == "A" && !u.batters["A"]!!.retired && u.batters["C"]!!.retired && u.wickets == 0)
}

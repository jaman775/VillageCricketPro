package com.mathscore.app

import org.json.JSONArray
import org.json.JSONObject

const val RUN = 0
const val WIDE = 1
const val NOBALL = 2
const val BYE = 3
const val LEGBYE = 4
const val WICKET = 5
const val NS_RUNOUT = "রান আউট (নন-স্ট্রাইকার)"

fun bn(v: Any): String = v.toString().map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("")
fun ratio(top: Int, bottom: Int, times: Int = 1): String =
    if (bottom == 0) "-" else bn(String.format(java.util.Locale.US, "%.1f", top.toDouble() * times / bottom))
fun oversText(balls: Int) = bn("${balls / 6}.${balls % 6}")

const val SWAP = 6
const val RETIRE = 7
const val PENALTY = 8
const val HURT = "রিটায়ার্ড হার্ট"
const val RETIRED_OUT = "রিটায়ার্ড আউট"

/**
 * how ফাঁকা না হলে ওই বলে উইকেট (RETIRE হলে অবসরের ধরন)।
 * sub = নো বলে বাই/লেগ বাই, pen = ওয়াইড/নো বলের জরিমানা, reball = বলটি আবার করতে হবে কি না,
 * next = অবসরে নতুন ব্যাটারের নম্বর, ns = অবসর নিচ্ছে নন-স্ট্রাইকার
 */
data class Delivery(
    val type: Int, val runs: Int = 0, val bowler: String = "", val how: String = "", val angle: Double? = null,
    val sub: Int = 0, val pen: Int = 1, val reball: Boolean = true, val next: Int = -1, val ns: Boolean = false,
) {
    val isBall get() = type <= WICKET
    private val extraBall get() = type == WIDE || type == NOBALL
    val legal get() = isBall && !(extraBall && reball)
    val total get() = if (type == SWAP || type == RETIRE) 0 else runs + if (extraBall) pen else 0
    val batRuns get() = when {
        type == RUN || type == WICKET -> runs
        type == NOBALL && sub == 0 -> runs
        else -> 0
    }
    val byes get() = if (type == BYE || (type == NOBALL && sub == BYE)) runs else 0
    val legByes get() = if (type == LEGBYE || (type == NOBALL && sub == LEGBYE)) runs else 0
    val bowlerRuns get() = when (type) { WIDE -> total; NOBALL -> pen + batRuns; else -> batRuns }
    val isWicket get() = isBall && how.isNotEmpty()
    val credited get() = isWicket && !how.startsWith("রান আউট")
    val label: String get() {
        val more = if (runs > 0) "+${bn(runs)}" else ""
        val base = when (type) {
            WIDE -> "Wd$more"
            NOBALL -> "Nb$more" + if (sub == BYE) "B" else if (sub == LEGBYE) "Lb" else ""
            BYE -> "B${bn(runs)}"
            LEGBYE -> "Lb${bn(runs)}"
            else -> bn(runs)
        }
        return if (!isWicket) base else if (base == bn(0)) "W" else "W+$base"
    }
    val result: String get() {
        val text = when (type) {
            WIDE -> "ওয়াইড, ${bn(total)} রান"
            NOBALL -> "নো বল, ${bn(total)} রান"
            BYE -> "বাই ${bn(runs)} রান"
            LEGBYE -> "লেগ বাই ${bn(runs)} রান"
            else -> when (runs) { 0 -> "কোনো রান নেই"; 4 -> "চার"; 6 -> "ছক্কা"; else -> "${bn(runs)} রান" }
        }
        return if (isWicket) "আউট, $how" + (if (total > 0) " ($text)" else "") else text
    }

    fun json(): JSONObject = JSONObject().put("t", type).put("r", runs).put("b", bowler).put("h", how)
        .put("s", sub).put("p", pen).put("re", reball).put("n", next).put("ns", ns)
        .also { if (angle != null) it.put("a", angle) }

    companion object {
        fun from(j: JSONObject) = Delivery(j.getInt("t"), j.getInt("r"), j.getString("b"), j.optString("h"),
            if (j.has("a")) j.getDouble("a") else null, j.optInt("s", 0), j.optInt("p", 1), j.optBoolean("re", true),
            j.optInt("n", -1), j.optBoolean("ns", false))
    }
}

class Bat { var runs = 0; var balls = 0; var fours = 0; var sixes = 0; var out: String? = null; val hurt get() = out == HURT }
class Bowl { var balls = 0; var runs = 0; var wickets = 0 }
class BallEvent(val over: Int, val ball: Int, val batter: Int, val score: Int, val wickets: Int, val outBatter: Int?, val d: Delivery) {
    val number get() = bn("$over.$ball")
}

class Innings(log: List<Delivery>, val players: List<String>) {
    var total = 0
    var wickets = 0
    var balls = 0
    var extras = 0
    var wides = 0
    var noBalls = 0
    var byes = 0
    var legByes = 0
    var penalty = 0
    var striker = 0
    var other = 1
    var noBatterLeft = false
    private var legal = 0
    val bats = LinkedHashMap<Int, Bat>()
    val bowls = LinkedHashMap<String, Bowl>()
    val events = mutableListOf<BallEvent>()
    val thisOver = mutableListOf<Delivery>()
    private val parts = mutableListOf<Pair<Int, Int>>()
    private var partRuns = 0
    private var partBalls = 0

    init {
        bats[0] = Bat()
        bats[1] = Bat()
        for (d in log) {
            when (d.type) {
                SWAP -> swap()
                PENALTY -> { total += d.runs; extras += d.runs; penalty += d.runs; partRuns += d.runs }
                RETIRE -> retire(d)
                else -> ball(d)
            }
        }
    }

    private fun ball(d: Delivery) {
        if (legal == 6) { thisOver.clear(); legal = 0 }
        val over = balls / 6
        val batter = striker
        val ballNo = legal + 1
        var outBatter: Int? = null
        thisOver.add(d)
        total += d.total
        partRuns += d.total
        val bat = bats.getValue(striker)
        val bowl = bowls.getOrPut(d.bowler) { Bowl() }
        bat.runs += d.batRuns
        if (d.batRuns == 4) bat.fours++
        if (d.batRuns == 6) bat.sixes++
        extras += d.total - d.batRuns
        if (d.type == WIDE) wides += d.total
        if (d.type == NOBALL) noBalls += d.pen
        byes += d.byes
        legByes += d.legByes
        bowl.runs += d.bowlerRuns
        if (d.type != WIDE) bat.balls++
        if (d.legal) { balls++; legal++; bowl.balls++; partBalls++ }
        if (d.isWicket) {
            wickets++
            val gone = if (d.how == NS_RUNOUT) other else striker
            bats.getValue(gone).out = d.how
            outBatter = gone
            if (d.credited) bowl.wickets++
            closePartnership()
            replace(gone, available().firstOrNull())
        }
        if (d.runs % 2 == 1) swap()
        events.add(BallEvent(over, ballNo, batter, total, wickets, outBatter, d))
        if (d.legal && balls % 6 == 0) swap()
    }

    private fun retire(d: Delivery) {
        val gone = if (d.ns) other else striker
        bats.getValue(gone).out = d.how
        if (d.how == RETIRED_OUT) wickets++
        closePartnership()
        replace(gone, d.next.takeIf { it in available() })
    }

    /** আগে যারা নামেনি, তারপর আহত হয়ে ফেরা ব্যাটার */
    fun available(): List<Int> = players.indices.filter { it !in bats } + bats.filter { it.value.hurt && it.key != striker && it.key != other }.keys

    private fun replace(gone: Int, incoming: Int?) {
        if (incoming == null) { noBatterLeft = true; return }
        bats.getOrPut(incoming) { Bat() }.out = null
        if (gone == other) other = incoming else striker = incoming
    }

    private fun closePartnership() {
        parts.add(partRuns to partBalls)
        partRuns = 0
        partBalls = 0
    }

    private fun swap() { val t = striker; striker = other; other = t }
    val newOver get() = balls % 6 == 0 && (thisOver.isEmpty() || thisOver.count { it.legal } == 6)

    fun maidens(bowler: String) = events.groupBy { it.over }.values.count { o ->
        o.count { it.d.legal } == 6 && o.all { it.d.bowler == bowler && it.d.bowlerRuns == 0 }
    }

    /** প্রতিটি জুটির (রান, বৈধ বল) */
    fun partnerships(): List<Pair<Int, Int>> = if (partRuns > 0 || partBalls > 0) parts + (partRuns to partBalls) else parts.toList()
}

fun JSONArray.strings() = List(length()) { getString(it) }
fun JSONArray.objects() = List(length()) { getJSONObject(it) }

data class Rules(
    val players: Int = 11,
    val noBall: Boolean = true, val noBallReball: Boolean = true, val noBallRun: Int = 1,
    val wide: Boolean = true, val wideReball: Boolean = true, val wideRun: Int = 1,
) {
    fun json(): JSONObject = JSONObject().put("players", players).put("nb", noBall).put("nbre", noBallReball).put("nbr", noBallRun)
        .put("wd", wide).put("wdre", wideReball).put("wdr", wideRun)

    companion object {
        fun from(j: JSONObject?) = if (j == null) Rules() else Rules(j.optInt("players", 11), j.optBoolean("nb", true), j.optBoolean("nbre", true),
            j.optInt("nbr", 1), j.optBoolean("wd", true), j.optBoolean("wdre", true), j.optInt("wdr", 1))
    }
}

class Match(val id: String, val tournament: String?, val teams: List<String>, val squads: List<List<String>>, val overs: Int) {
    var no = 0
    var rules = Rules()
    var tossWinner = 0
    var tossBat = true
    var archived = false
    val log = listOf(mutableListOf<Delivery>(), mutableListOf<Delivery>())

    fun innings(i: Int) = Innings(log[i], squads[i])
    val target get() = innings(0).total + 1
    fun allOut(s: Innings) = s.noBatterLeft || s.wickets >= s.players.size - 1
    fun over(i: Int): Boolean {
        val s = innings(i)
        return (i == 1 && s.total >= target) || allOut(s) || s.balls >= overs * 6
    }
    val finished get() = no == 1 && over(1)

    /** টাই বা খেলা বাকি থাকলে null */
    val winner: Int? get() {
        if (!finished) return null
        val t = innings(1).total
        return if (t >= target) 1 else if (t == target - 1) null else 0
    }

    val status: String get() {
        val s = innings(no)
        if (no == 0) return if (over(0)) "ইনিংস শেষ। লক্ষ্য ${bn(target)}" else "প্রথম ইনিংস, ${bn(overs)} ওভার"
        if (!finished) return "${bn(overs * 6 - s.balls)} বলে দরকার ${bn(target - s.total)} রান"
        return when (winner) {
            null -> "ম্যাচ টাই"
            1 -> "${teams[1]} ${bn(squads[1].size - 1 - s.wickets)} উইকেটে জয়ী"
            else -> "${teams[0]} ${bn(target - 1 - s.total)} রানে জয়ী"
        }
    }

    val tossText get() = "${teams[tossWinner]} টস জিতে আগে ${if (tossBat) "ব্যাটিং" else "বোলিং"} নিয়েছে।"

    fun row(): JSONObject {
        val data = JSONObject().put("a", teams[0]).put("b", teams[1]).put("pa", JSONArray(squads[0])).put("pb", JSONArray(squads[1]))
            .put("overs", overs).put("no", no).put("log", JSONArray(log.map { l -> JSONArray(l.map { it.json() }) }))
            .put("rules", rules.json()).put("tw", tossWinner).put("bat", tossBat).put("arch", archived)
        return JSONObject().put("id", id).put("tournament_id", tournament ?: JSONObject.NULL).put("data", data)
    }

    companion object {
        fun from(row: JSONObject): Match {
            val j = row.getJSONObject("data")
            val m = Match(row.getString("id"), if (row.isNull("tournament_id")) null else row.getString("tournament_id"),
                listOf(j.getString("a"), j.getString("b")), listOf(j.getJSONArray("pa").strings(), j.getJSONArray("pb").strings()), j.getInt("overs"))
            m.no = j.getInt("no")
            m.rules = Rules.from(j.optJSONObject("rules"))
            m.tossWinner = j.optInt("tw", 0)
            m.tossBat = j.optBoolean("bat", true)
            m.archived = j.optBoolean("arch", false)
            val logs = j.getJSONArray("log")
            for (i in 0..1) m.log[i].addAll(logs.getJSONArray(i).objects().map { Delivery.from(it) })
            return m
        }
    }
}

class TeamRow(val name: String) {
    var played = 0; var won = 0; var lost = 0; var points = 0
    var scored = 0; var faced = 0; var given = 0; var bowled = 0
    val nrr get() = (if (faced == 0) 0.0 else scored * 6.0 / faced) - (if (bowled == 0) 0.0 else given * 6.0 / bowled)
}

fun pointsTable(matches: List<Match>): List<TeamRow> {
    val rows = LinkedHashMap<String, TeamRow>()
    for (m in matches.filter { it.finished }) for (i in 0..1) {
        val row = rows.getOrPut(m.teams[i]) { TeamRow(m.teams[i]) }
        val mine = m.innings(i)
        val theirs = m.innings(1 - i)
        row.played++
        when (m.winner) {
            null -> row.points++
            i -> { row.won++; row.points += 2 }
            else -> row.lost++
        }
        row.scored += mine.total
        row.faced += if (m.allOut(mine)) m.overs * 6 else mine.balls
        row.given += theirs.total
        row.bowled += if (m.allOut(theirs)) m.overs * 6 else theirs.balls
    }
    return rows.values.sortedWith(compareByDescending<TeamRow> { it.points }.thenByDescending { it.nrr })
}

class PlayerMatch(val m: Match, val side: Int, val bat: Bat?, val bowl: Bowl?) {
    val opponent get() = m.teams[1 - side]
}

fun playerHistory(matches: List<Match>, team: String, name: String): List<PlayerMatch> {
    val list = mutableListOf<PlayerMatch>()
    for (m in matches) for (side in 0..1) {
        val index = m.squads[side].indexOf(name)
        if (m.teams[side] != team || index < 0) continue
        val bat = if (side <= m.no && m.log[side].isNotEmpty()) m.innings(side).bats[index] else null
        val bowl = if (1 - side <= m.no) m.innings(1 - side).bowls[name] else null
        list.add(PlayerMatch(m, side, bat, bowl))
    }
    return list
}

class Summary(list: List<PlayerMatch>) {
    val matches = list.size
    private val bats = list.mapNotNull { it.bat }
    private val bowls = list.mapNotNull { it.bowl }
    val innings = bats.size
    val runs = bats.sumOf { it.runs }
    val balls = bats.sumOf { it.balls }
    val outs = bats.count { it.out != null && !it.hurt }
    val fours = bats.sumOf { it.fours }
    val sixes = bats.sumOf { it.sixes }
    val best = bats.maxOfOrNull { it.runs } ?: 0
    val bowled = bowls.sumOf { it.balls }
    val given = bowls.sumOf { it.runs }
    val wickets = bowls.sumOf { it.wickets }
}

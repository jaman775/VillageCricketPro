package com.village.cricket

data class Ball(val extra: String, val runs: Int, val out: String, val bowler: Int, val pen: Int = 1) {
    val legal get() = extra != "WD" && extra != "NB"
    val delivery get() = extra !in listOf("PEN", "BON", "SW", "DEC", "RET")
    val total get() = runs + if (legal) 0 else pen
}
data class Match(val teams: List<String>, val squads: List<List<String>>, val overs: Int, val per: Int = 6)
data class Bat(var runs: Int = 0, var balls: Int = 0, var out: String = "", var fours: Int = 0, var sixes: Int = 0)
data class Bowl(var balls: Int = 0, var runs: Int = 0, var wickets: Int = 0)

class Innings(balls: List<Ball>, val players: Int, overs: Int, target: Int?, per: Int = 6) {
    var score = 0; var wickets = 0; var legal = 0; var extras = 0
    var striker = 0; var other = 1
    val fall = mutableListOf<String>()
    val overRuns = mutableListOf<Int>()
    val stands = mutableListOf<String>()
    var standRuns = 0; var standBalls = 0
    var declared = false
    var retired = 0
    val bats = mutableMapOf(0 to Bat(), 1 to Bat())
    val bowls = mutableMapOf<Int, Bowl>()
    init {
        var next = 2
        for (b in balls) {
            if (b.extra == "PEN" || b.extra == "BON") { score += b.runs; extras += b.runs; continue }
            if (b.extra == "SW") { swap(); continue }
            if (b.extra == "DEC") { declared = true; continue }
            // অবসর বা আহত ব্যাটার: উইকেট নয়, পরের জন নামেন
            if (b.extra == "RET") {
                if (next < players) { bats.getValue(striker).out = "অবসর"; bats[next] = Bat(); striker = next; next++; retired++; standRuns = 0; standBalls = 0 }
                continue
            }
            val bat = bats.getValue(striker)
            val bowl = bowls.getOrPut(b.bowler) { Bowl() }
            val offBat = b.extra == "" || b.extra == "NB"
            score += b.total
            if (overRuns.size <= legal / per) overRuns.add(0)
            overRuns[legal / per] += b.total
            standRuns += b.total
            if (b.extra != "WD") standBalls++
            extras += if (offBat) b.total - b.runs else b.total
            if (offBat) bat.runs += b.runs
            if (offBat && b.runs == 4) bat.fours++
            if (offBat && b.runs == 6) bat.sixes++
            if (b.extra != "WD") bat.balls++
            if (b.extra != "B" && b.extra != "LB") bowl.runs += b.total
            if (b.legal) { legal++; bowl.balls++ }
            if (b.runs % 2 == 1) swap()
            if (b.out != "") {
                wickets++
                stands += "$standRuns ($standBalls)"
                standRuns = 0; standBalls = 0
                fall += "$wickets-$score (${legal / per}.${legal % per})"
                if (!b.out.startsWith("রান আউট")) bowl.wickets++
                // রান আউটে আপাতত স্ট্রাইকারকেই আউট ধরা হয়
                // বলের আগে যে ব্যাটার যে প্রান্তে ছিলেন, সেই হিসেবে
                val atStrike = if (b.runs % 2 == 1) other else striker
                val atOther = if (b.runs % 2 == 1) striker else other
                val gone = if (b.out.endsWith("*")) atOther else atStrike
                bats.getValue(gone).out = b.out.removeSuffix("*")
                if (next < players) {
                    bats[next] = Bat()
                    if (gone == striker) striker = next else other = next
                    next++
                }
            }
            if (b.legal && legal % per == 0) swap()
        }
    }
    private fun swap() { striker = other.also { other = striker } }
    val oversText = "${legal / per}.${legal % per}"
    val allOut = wickets >= players - 1 - retired
    val done = declared || legal >= overs * per || allOut || (target != null && score >= target)
}

package com.village.cricket

import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.text.font.FontWeight
import org.json.JSONArray
import org.json.JSONObject

fun parseBalls(s: String) = s.lines().filter { it.isNotEmpty() }
    .map { val p = it.split(","); Ball(p[0], p[1].toInt(), p[2], p[3].toInt(), p.getOrNull(4)?.toInt() ?: 1) }

// শেষ হওয়া ম্যাচ ইতিহাসে রাখে
fun archive(current: SharedPreferences, history: SharedPreferences) {
    val all = JSONArray(history.getString("all", "[]"))
    val o = JSONObject()
    listOf("teams", "a", "b", "balls0", "balls1", "info", "field", "events").forEach { o.put(it, current.getString(it, "")) }
    o.put("tour", current.getString("tour", "")).put("stage", current.getString("stage", ""))
    o.put("date", java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()))
    o.put("overs", current.getInt("overs", 6)).put("per", current.getInt("per", 6))
    history.edit().putString("all", all.put(o).toString()).apply()
}

private class Team { var played = 0; var won = 0; var lost = 0; var tied = 0
    var runsFor = 0; var ballsFor = 0; var runsAgainst = 0; var ballsAgainst = 0
    val points get() = won * 2 + tied
    val nrr get() = runsFor * 6.0 / maxOf(ballsFor, 1) - runsAgainst * 6.0 / maxOf(ballsAgainst, 1) }
private class Career { var runs = 0; var faced = 0; var outs = 0; var best = 0; var wickets = 0; var given = 0; var bowled = 0
    var matches = 0; var points = 0; val recent = mutableListOf<Int>(); var thirties = 0; var fifties = 0; var hundreds = 0; var fours = 0; var sixes = 0; var bestW = 0; var bestR = 0 }

@Composable
fun Records(history: SharedPreferences, tour: String? = null, after: @Composable (List<String>) -> Unit = {}) {
    var team by remember { mutableStateOf("") }
    val squadsOf = mutableMapOf<String, MutableSet<String>>()
    val month = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())
    val monthly = mutableMapOf<String, Int>()
    var version by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf("") }
    version // রিস্টোরের পর স্ক্রিন নতুন করে আঁকা হয়
    val all = JSONArray(history.getString("all", "[]"))
    val teams = mutableMapOf<String, Team>()
    val players = mutableMapOf<String, Career>()
    val results = mutableListOf<String>()
    val fielding = mutableMapOf<String, Int>()
    val fieldNotes = mutableMapOf<String, Int>()
    for (i in 0 until all.length()) {
        val o = all.getJSONObject(i)
        if (tour != null && o.optString("tour") != tour) continue
        o.optString("field").lines().filter { it.isNotEmpty() }.forEach {
            val (who, what, n) = it.split("|")
            fieldNotes.merge("$who: $what", n.toInt(), Int::plus)
            if (what == "রান বাঁচিয়েছেন") fielding.merge(who, n.toInt(), Int::plus)
        }
        val knockout = o.optString("stage") !in listOf("", "league")
        val names = o.getString("teams").split("\n")
        val squads = listOf("a", "b").map { o.getString(it).split("\n") }
        val overs = o.getInt("overs")
        val per = o.optInt("per", 6)
        val one = Innings(parseBalls(o.getString("balls0")), squads[0].size, overs, null, per)
        val two = Innings(parseBalls(o.getString("balls1")), squads[1].size, overs, one.score + 1, per)
        val inns = listOf(one, two)
        val abandoned = JSONObject(o.optString("info").ifEmpty { "{}" }).optString("ফলাফল") == "পরিত্যক্ত"
        names.forEachIndexed { side, n -> squadsOf.getOrPut(n) { mutableSetOf() }.addAll(squads[side]) }
        // একাদশের সবার ম্যাচ সংখ্যা
        squads.forEachIndexed { side, squad ->
            squad.forEach { players.getOrPut("$it (${names[side]})") { Career() }.matches++ }
        }
        val score = mutableMapOf<String, Int>()
        inns.forEachIndexed { side, inn ->
            inn.bats.forEach { (p, s) -> score.merge("${squads[side][p]} (${names[side]})", s.runs + s.fours + s.sixes * 2, Int::plus) }
            inn.bowls.forEach { (p, s) -> score.merge("${squads[1 - side][p]} (${names[1 - side]})", s.wickets * 20, Int::plus) }
            val me = teams.getOrPut(names[side]) { Team() }
            val them = teams.getOrPut(names[1 - side]) { Team() }
            // অল আউট হলে NRR-এ পুরো ওভার ধরা হয়
            val used = if (inn.allOut) overs * per else inn.legal
            if (!knockout && abandoned) { me.played++; me.tied++ }
            if (!knockout && !abandoned) {
            me.runsFor += inn.score; me.ballsFor += used
            them.runsAgainst += inn.score; them.ballsAgainst += used
            me.played++
            val chosen = infoOf(o, "বিজয়ী")
            val diff = if (chosen == "টাই") 0 else if (chosen != "") (if (names[side] == chosen) 1 else -1) else inn.score - inns[1 - side].score
            if (diff > 0) me.won++ else if (diff < 0) me.lost++ else me.tied++
            }
            inn.bats.forEach { (p, s) ->
                val c = players.getOrPut("${squads[side][p]} (${names[side]})") { Career() }
                if (s.runs >= 100) c.hundreds++ else if (s.runs >= 50) c.fifties++ else if (s.runs >= 30) c.thirties++
                c.fours += s.fours; c.sixes += s.sixes
                if (o.optString("date").startsWith(month)) monthly.merge("${squads[side][p]} (${names[side]})", s.runs, Int::plus)
                c.runs += s.runs; c.recent.add(s.runs); c.faced += s.balls; c.best = maxOf(c.best, s.runs); if (s.out != "") c.outs++
            }
            inn.bowls.forEach { (p, s) ->
                val c = players.getOrPut("${squads[1 - side][p]} (${names[1 - side]})") { Career() }
                c.wickets += s.wickets; c.given += s.runs; c.bowled += s.balls
                if (s.wickets > c.bestW || (s.wickets == c.bestW && s.wickets > 0 && s.runs < c.bestR)) {
                    c.bestW = s.wickets; c.bestR = s.runs
                }
            }
        }
        score.forEach { (n, v) -> players.getOrPut(n) { Career() }.points += v }
        val hero = score.maxByOrNull { it.value }?.let { "\nম্যাচ হিরো: ${it.key}, ${it.value} পয়েন্ট" } ?: ""
        results += (infoOf(o, "বিজয়ী").let { if (it == "") "" else if (it == "টাই") "টাই (সংশোধিত লক্ষ্য): " else "$it জয়ী (হাতে দেওয়া): " }) + (if (abandoned) "পরিত্যক্ত: " else "") + (if (knockout) "নকআউট: " else "") + o.optString("date").let { if (it.isEmpty()) "" else "$it, " } + "${names[0]} ${one.score}/${one.wickets}, ${names[1]} ${two.score}/${two.wickets}" +
            hero + o.optString("events").trim().let { if (it.isEmpty()) "" else "\n$it" } + "\n" + infoText(o.optString("info")).let { if (it.isEmpty()) "" else "\n$it" }
    }
    if (tour == null) Backup(history) { version++ }
    if (tour == null) FullBackup(listOf("match", "history", "tour", "more")) { version++ }
    if (tour == null) { PlayerSearch(history); AreaRanking(history); TourRankings(history) }
    val pin = LocalContext.current.getSharedPreferences("app", 0).getString("pin", "")!!
    var unlockPin by remember { mutableStateOf("") }
    if (results.isEmpty()) { Text("এখনো কোনো ম্যাচ নেই। একটি ম্যাচ শেষ করে \"নতুন ম্যাচ\" চাপুন।"); return }

    Title("পয়েন্ট টেবিল")
    val table = teams.entries.sortedWith(compareByDescending<Map.Entry<String, Team>> { it.value.points }.thenByDescending { it.value.nrr })
    table.forEachIndexed { rank, (n, t) -> Text("${rank + 1}. $n: ম্যাচ ${t.played}, জয় ${t.won}, হার ${t.lost}, টাই ${t.tied}, পয়েন্ট ${t.points}, NRR ${"%+.3f".format(t.nrr)}") }
    val sharer = LocalContext.current
    table.forEach { (n, t) ->
        TextButton({ team = if (team == n) "" else n }) { Text("$n দলের পাতা") }
        if (team == n) {
            val profile = "$n\nখেলোয়াড়: ${squadsOf[n]?.joinToString()}\nম্যাচ ${t.played}, জয় ${t.won}, হার ${t.lost}, রান ${t.runsFor}"
            Text(profile)
            Text("গড় রান ${"%.1f".format(t.runsFor.toDouble() / maxOf(t.played, 1))}, জয়ের হার ${t.won * 100 / maxOf(t.played, 1)}%, টাই/পরিত্যক্ত ${t.tied}")
            // মুখোমুখি হিসাব ও দল তুলনা
            table.filter { it.key != n }.forEach { (other, u) ->
                val meet = results.count { n in it && other in it }
                Text("$other: মুখোমুখি $meet ম্যাচ। পয়েন্ট ${t.points} বনাম ${u.points}, NRR ${"%+.2f".format(t.nrr)} বনাম ${"%+.2f".format(u.nrr)}")
            }
            Photos(history, "team:$n:logo", "দলের লোগো")
            listOf("মালিক", "অ্যাডমিন", "অধিনায়ক", "অধিনায়কত্বের ইতিহাস").forEach { label ->
                val key = "team:$n:$label"
                var value by remember(key) { mutableStateOf(history.getString(key, "")!!) }
                OutlinedTextField(value, { value = it; history.edit().putString(key, it).apply() }, label = { Text(label) })
            }
            players.filterKeys { it.endsWith("($n)") }.forEach { (p, c) -> Text("$p: ম্যাচ ${c.matches}, রান ${c.runs}, উইকেট ${c.wickets}") }
            results.filter { n in it }.forEach { Text(it) }
            OutlinedButton({
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, profile)
                sharer.startActivity(Intent.createChooser(send, "দল শেয়ার"))
            }) { Text("দলের তথ্য শেয়ার করুন") }
        }
    }
    after(table.map { it.key })
    Title("বাউন্ডারি")
    Text("মোট চার ${players.values.sumOf { it.fours }}, ছক্কা ${players.values.sumOf { it.sixes }}")
    players.entries.filter { it.value.fours + it.value.sixes > 0 }.sortedByDescending { it.value.fours + it.value.sixes }.take(10)
        .forEach { (n, c) -> Text("$n: চার ${c.fours}, ছক্কা ${c.sixes}") }
    Title("সেরা ব্যাটার")
    val batters = players.entries.filter { it.value.faced > 0 }.sortedByDescending { it.value.runs }.take(10)
    batters.forEach { (n, c) ->
        val average = if (c.outs > 0) "%.1f".format(c.runs.toDouble() / c.outs) else "-"
        TextButton({ open = if (open == n) "" else n }) { Text("$n: ${c.runs} রান") }
        if (open == n) Text("সর্বোচ্চ ${c.best}, গড় $average, স্ট্রাইক রেট ${"%.1f".format(c.runs * 100.0 / c.faced)}, বল ${c.faced}, ৩০+ ${c.thirties}, ৫০+ ${c.fifties}, ১০০+ ${c.hundreds}, উইকেট ${c.wickets}, ম্যাচ ${c.matches}")
    }
    Title("এই মাসের সেরা ব্যাটার")
    monthly.entries.sortedByDescending { it.value }.take(5).forEach { (n, r) -> Text("$n: $r রান") }
    Title("দুই খেলোয়াড়ের তুলনা")
    var left by remember { mutableStateOf("") }
    var right by remember { mutableStateOf("") }
    OutlinedTextField(left, { left = it }, label = { Text("প্রথম খেলোয়াড়") })
    OutlinedTextField(right, { right = it }, label = { Text("দ্বিতীয় খেলোয়াড়") })
    listOf(left, right).filter { it.isNotBlank() }.forEach { q ->
        players.entries.firstOrNull { it.key.contains(q.trim(), ignoreCase = true) }?.let { (n, c) ->
            Text("$n: ম্যাচ ${c.matches}, রান ${c.runs}, সর্বোচ্চ ${c.best}, চার ${c.fours}, ছক্কা ${c.sixes}, উইকেট ${c.wickets}")
        }
    }
    if (tour != null) {
        Title("টুর্নামেন্টের হিরো")
        players.maxByOrNull { it.value.runs }?.let { Text("সর্বোচ্চ রান: ${it.key}, ${it.value.runs}") }
        players.maxByOrNull { it.value.wickets }?.let { Text("সর্বোচ্চ উইকেট: ${it.key}, ${it.value.wickets}") }
        players.maxByOrNull { it.value.points }?.let { Text("সেরা খেলোয়াড়: ${it.key}, ${it.value.points} পয়েন্ট") }
    }
    Title("খেলার বিশ্লেষণ")
    players.filterValues { it.faced >= 10 }.maxByOrNull { it.value.runs.toDouble() / it.value.faced }
        ?.let { Text("সবচেয়ে দ্রুত রান তোলেন ${it.key}, স্ট্রাইক রেট ${"%.1f".format(it.value.runs * 100.0 / it.value.faced)}") }
    players.filterValues { it.bowled >= 12 }.minByOrNull { it.value.given.toDouble() / it.value.bowled }
        ?.let { Text("সবচেয়ে কম রান দেন ${it.key}, ইকোনমি ${"%.2f".format(it.value.given * 6.0 / it.value.bowled)}") }
    players.filterValues { it.recent.size >= 3 }.maxByOrNull { it.value.recent.takeLast(3).sum() }
        ?.let { Text("সেরা ফর্মে ${it.key}, শেষ ৩ ইনিংসে ${it.value.recent.takeLast(3).sum()} রান") }
    Text("স্ট্রাইক রেটের জন্য অন্তত ১০ বল, ইকোনমির জন্য ১২ বল, ফর্মের জন্য ৩ ইনিংস লাগে।")
    Title("MVP র‍্যাঙ্কিং")
    Text("রান ১, চার অতিরিক্ত ১, ছক্কা অতিরিক্ত ২, উইকেট ২০ পয়েন্ট")
    players.entries.sortedByDescending { it.value.points }.take(10).forEachIndexed { i, (n, c) ->
        val badges = listOfNotNull("অর্ধশতক".takeIf { c.fifties > 0 }, "শতক".takeIf { c.hundreds > 0 },
            "৫ উইকেট".takeIf { c.bestW >= 5 }, "ছক্কা মাস্টার".takeIf { c.sixes >= 10 }, "১০০ রান ক্লাব".takeIf { c.runs >= 100 })
        val line = "${i + 1}. $n: ${c.points} পয়েন্ট। সাম্প্রতিক রান ${c.recent.takeLast(5).joinToString()}" +
            if (badges.isEmpty()) "" else "\nব্যাজ: ${badges.joinToString()}"
        Text(line)
        Medals(badges)
        if (badges.isNotEmpty()) TextButton({
            sharer.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, line), "অর্জন শেয়ার"))
        }) { Text("অর্জন শেয়ার করুন") }
    }
    Title("সেরা বোলিং ফিগার")
    players.entries.filter { it.value.bestW > 0 }.sortedWith(compareByDescending<Map.Entry<String, Career>> { it.value.bestW }.thenBy { it.value.bestR })
        .take(5).forEach { (n, c) -> Text("$n: ${c.bestW}/${c.bestR}") }
    Title("সেরা ফিল্ডার (বাঁচানো রান)")
    fielding.entries.sortedByDescending { it.value }.take(5).forEach { (n, r) -> Text("$n: $r") }
    fieldNotes.forEach { (k, v) -> Text("$k $v") }
    Title("সেরা বোলার")
    players.entries.filter { it.value.bowled > 0 }.sortedByDescending { it.value.wickets }.take(10).forEach { (n, c) ->
        val bowlingAverage = if (c.wickets > 0) "%.1f".format(c.given.toDouble() / c.wickets) else "-"
        val best = if (c.wickets > 0) "${c.bestW}/${c.bestR}" else "-"
        Text("$n: ${c.wickets} উইকেট, ইকোনমি ${"%.2f".format(c.given * 6.0 / c.bowled)}, গড় $bowlingAverage, সেরা $best")
    }
    val context = LocalContext.current
    OutlinedButton({
        fun cell(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val csv = "player,runs,balls,best,wickets,runs_given,balls_bowled\n" + players.entries.joinToString("\n") { (n, c) ->
            "${cell(n)},${c.runs},${c.faced},${c.best},${c.wickets},${c.given},${c.bowled}"
        }
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, csv)
        context.startActivity(Intent.createChooser(send, "CSV শেয়ার"))
    }) { Text("পরিসংখ্যান CSV শেয়ার করুন") }
    XlsxButton(listOf(listOf("খেলোয়াড়", "ম্যাচ", "রান", "বল", "সর্বোচ্চ", "চার", "ছক্কা", "উইকেট")) +
        players.map { (n, c) -> listOf(n) + listOf(c.matches, c.runs, c.faced, c.best, c.fours, c.sixes, c.wickets).map { it.toString() } })
    PdfButton(listOf("পয়েন্ট টেবিল") +
        table.map { (n, t) -> "$n: ম্যাচ ${t.played}, পয়েন্ট ${t.points}, NRR ${"%+.3f".format(t.nrr)}" } +
        "খেলোয়াড়" + players.map { (n, c) -> "$n: ${c.runs} রান, ${c.wickets} উইকেট" } +
        "ম্যাচ" + results)
    var query by remember { mutableStateOf("") }
    var doomed by remember { mutableIntStateOf(-1) }
    OutlinedTextField(query, { query = it }, label = { Text("খেলোয়াড় বা দল খুঁজুন") })
    if (query.isNotBlank()) players.filterKeys { it.contains(query.trim(), ignoreCase = true) }
        .forEach { (n, c) -> Text("$n: ${c.runs} রান, ${c.wickets} উইকেট") }
    if (tour == null) Corrections(history) { version++ }
    Title("ম্যাচ ইতিহাস")
    val tags = results.flatMap { r -> r.lines().filter { it.startsWith("বলের ধরন: ") || it.startsWith("ম্যাচের ধরন: ") } }.distinct()
    Column {
        (listOf("") + month + teams.keys + tags).forEach { tag ->
            FilterChip(query == tag, { query = tag }, { Text(if (tag == "") "সব ম্যাচ" else if (tag == month) "এই মাস" else tag) })
        }
    }
    results.indices.reversed().filter { results[it].contains(query.trim(), ignoreCase = true) }.forEach { i ->
        Text(results[i])
        // টুর্নামেন্ট পাতায় ক্রম আলাদা, তাই মোছা শুধু রেকর্ড পাতায়
        val match = all.getJSONObject(i)
        val lock = "lock:" + (match.getString("teams") + match.getString("balls0") + match.getString("balls1")).hashCode()
        var locked by remember(lock) { mutableStateOf(history.getBoolean(lock, false)) }
        if (tour == null) TextButton({
            if (!locked || unlockPin == pin) {
                locked = !locked
                history.edit().putBoolean(lock, locked).apply()
                audit(history, (if (locked) "লক: " else "আনলক: ") + match.getString("teams").replace("\n", " বনাম "))
            }
        }) { Text(if (locked) "আনলক করুন" else "ম্যাচ লক করুন") }
        if (tour == null && locked && pin.isNotEmpty()) OutlinedTextField(unlockPin, { unlockPin = it }, label = { Text("আনলক করতে PIN") })
        if (tour == null && !locked) TextButton({
            if (doomed == i) {
                audit(history, "ম্যাচ মোছা: " + match.getString("teams").replace("\n", " বনাম "))
                all.remove(i)
                history.edit().putString("all", all.toString()).apply()
                doomed = -1
                version++
            } else doomed = i
        }) { Text(if (doomed == i) "নিশ্চিত? ম্যাচটি মুছে যাবে" else "ম্যাচ মুছুন", color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun Title(t: String) = Text(t, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)

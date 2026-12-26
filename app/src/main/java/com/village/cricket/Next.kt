package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject

fun infoOf(o: JSONObject, key: String) = JSONObject(o.optString("info").ifEmpty { "{}" }).optString(key)

private fun matchesIn(history: SharedPreferences) =
    JSONArray(history.getString("all", "[]")).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

// নাম সংশোধন সবার জন্য; চোট বদলি শুধু যিনি এখনো ব্যাট বা বল করেননি
@Composable
fun SquadEdit(team: String, names: List<String>, used: Set<Int>, rename: (Int, String, Boolean) -> Unit) {
    var picked by remember { mutableIntStateOf(-1) }
    var name by remember { mutableStateOf("") }
    TextButton({ picked = if (picked >= 0) -1 else 0 }) { Text("$team: নাম ঠিক করুন বা চোট বদলি") }
    if (picked < 0) return
    names.forEachIndexed { i, n -> FilterChip(picked == i, { picked = i }, { Text(n) }) }
    OutlinedTextField(name, { name = it.replace("\n", "").replace(",", "") }, label = { Text("নতুন নাম") })
    val ok = name.isNotBlank() && name.trim() !in names
    TextButton({ rename(picked, name.trim(), false); name = "" }, enabled = ok) { Text("বানান ঠিক করুন") }
    TextButton({ rename(picked, name.trim(), true); name = "" }, enabled = ok && picked !in used) { Text("চোটের বদলি নামান") }
}

@Composable
fun ManualEnd(store: SharedPreferences, teams: List<String>, end: () -> Unit) {
    var winner by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    val needed = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("app", 0).getString("pin", "")!!
    TextButton({ show = !show }) { Text("ম্যাচ হাতে শেষ করুন") }
    if (!show) return
    teams.forEach { t -> FilterChip(winner == t, { winner = t }, { Text("$t জয়ী") }) }
    if (needed.isNotEmpty()) OutlinedTextField(pin, { pin = it }, label = { Text("PIN") })
    Button({
        val o = JSONObject(store.getString("info", "{}")!!).put("বিজয়ী", winner)
        store.edit().putString("info", o.toString()).apply()
        end()
    }, enabled = winner.isNotEmpty() && (needed.isEmpty() || pin == needed)) { Text("ফলাফল সেভ করে ম্যাচ শেষ করুন") }
}

@Composable
fun PlayerSearch(history: SharedPreferences) {
    var query by remember { mutableStateOf("") }
    OutlinedTextField(query, { query = it }, label = { Text("সব ম্যাচের খেলোয়াড় খুঁজুন") })
    VoiceButton { query = it }
    if (query.isBlank()) return
    val found = matchesIn(history).flatMap { o ->
        val t = o.getString("teams").split("\n")
        listOf("a", "b").flatMapIndexed { side, k -> o.getString(k).split("\n").map { it to t[side] } }
    }.filter { it.first.contains(query.trim(), true) }.groupBy({ it.first }, { it.second })
    if (found.isEmpty()) Text("কাউকে পাওয়া যায়নি")
    found.forEach { (n, t) -> Text("$n: ${t.distinct().joinToString()} (${t.size} ম্যাচ)") }
}

// এই ফোনে রাখা ম্যাচ থেকে এলাকা ও কর্মকর্তাদের ক্রম
@Composable
fun AreaRanking(history: SharedPreferences) {
    var show by remember { mutableStateOf(false) }
    var area by remember { mutableStateOf("") }
    TextButton({ show = !show }) { Text("এলাকা ও কর্মকর্তার ক্রম") }
    if (!show) return
    val all = matchesIn(history)
    val areas = all.flatMap { listOf(infoOf(it, "বিভাগ").trim(), infoOf(it, "শহর").trim()) }.filter { it.isNotEmpty() }.distinct()
    (listOf("") + areas).forEach { a -> FilterChip(area == a, { area = a }, { Text(a.ifEmpty { "জাতীয় (সব ম্যাচ)" }) }) }
    Text("অন্য স্কোরারের ব্যাকআপ ফাইল \"ব্যাকআপ থেকে ফিরিয়ে আনুন\" দিয়ে যোগ করলে তাঁর ম্যাচও গোনা হবে।")
    val wickets = mutableMapOf<String, Int>()
    val wins = mutableMapOf<String, Int>()
    val runs = mutableMapOf<String, Int>()
    all.filter { area.isEmpty() || infoOf(it, "শহর").trim() == area || infoOf(it, "বিভাগ").trim() == area }.forEach { o ->
        val t = o.getString("teams").split("\n")
        val squads = listOf("a", "b").map { o.getString(it).split("\n") }
        var target: Int? = null
        val totals = mutableListOf<Int>()
        (0..1).forEach { side ->
            val inn = Innings(parseBalls(o.getString("balls$side")), squads[side].size, o.getInt("overs"), target, o.optInt("per", 6))
            target = inn.score + 1
            totals += inn.score
            inn.bowls.forEach { (p, s) -> wickets.merge("${squads[1 - side][p]} (${t[1 - side]})", s.wickets, Int::plus) }
            inn.bats.forEach { (p, s) -> runs.merge("${squads[side][p]} (${t[side]})", s.runs, Int::plus) }
        }
        val chosen = infoOf(o, "বিজয়ী")
        if (infoOf(o, "ফলাফল") != "পরিত্যক্ত") {
            val winner = if (chosen != "") chosen else if (totals[0] > totals[1]) t[0] else if (totals[1] > totals[0]) t[1] else ""
            t.forEach { wins.merge(it, if (it == winner) 1 else 0, Int::plus) }
        }
    }
    Text("দলের ক্রম (জয়)")
    wins.entries.sortedByDescending { it.value }.take(10).forEachIndexed { i, (n, w) -> Text("${i + 1}. $n: $w জয়") }
    Text("বোলারের ক্রম")
    wickets.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(10).forEachIndexed { i, (n, w) -> Text("${i + 1}. $n: $w উইকেট") }
    Text("ব্যাটারের ক্রম")
    runs.entries.sortedByDescending { it.value }.take(10).forEachIndexed { i, (n, r) -> Text("${i + 1}. $n: $r রান") }
    Text("আম্পায়ার ও স্কোরার (কত ম্যাচে দায়িত্ব)")
    all.flatMap { o -> infoOf(o, "আম্পায়ার ও স্কোরার").split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
        .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.forEach { (n, c) -> Text("$n: $c ম্যাচ") }
}

@Composable
fun Academy(prefs: SharedPreferences) {
    var list by remember { mutableStateOf(JSONArray(prefs.getString("students", "[]"))) }
    var name by remember { mutableStateOf("") }
    fun keep(a: JSONArray) { prefs.edit().putString("students", a.toString()).apply(); list = JSONArray(a.toString()) }
    fun change(i: Int, key: String, by: Int) {
        val a = JSONArray(list.toString()); val o = a.getJSONObject(i); o.put(key, o.getInt(key) + by); keep(a)
    }
    Text("একাডেমির শিক্ষার্থী", style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(name, { name = it }, label = { Text("শিক্ষার্থীর নাম") })
    Button({ keep(JSONArray(list.toString()).put(JSONObject().put("n", name.trim()).put("days", 0).put("fee", 0))); name = "" },
        enabled = name.isNotBlank()) { Text("ভর্তি করুন") }
    for (i in 0 until list.length()) {
        val o = list.getJSONObject(i)
        Text("${o.getString("n")}: উপস্থিতি ${o.getInt("days")} দিন, ফি জমা ${o.getInt("fee")} টাকা")
        Row {
            TextButton({ change(i, "days", 1) }) { Text("উপস্থিত +১") }
            TextButton({ change(i, "fee", 100) }) { Text("ফি +১০০") }
            TextButton({ change(i, "fee", -100) }, enabled = o.getInt("fee") >= 100) { Text("ফি −১০০") }
        }
    }
}

@Composable
fun TourReport(name: String, matches: List<JSONObject>, scores: List<String>, fixtures: Int, filled: Int, fields: Int) {
    val rows = matches.mapIndexed { i, o ->
        val result = when {
            infoOf(o, "ফলাফল") == "পরিত্যক্ত" -> "পরিত্যক্ত"
            infoOf(o, "বিজয়ী") == "টাই" -> "টাই"
            infoOf(o, "বিজয়ী") != "" -> infoOf(o, "বিজয়ী") + " জয়ী (হাতে দেওয়া)"
            else -> ""
        }
        listOf(o.optString("date"), o.optString("stage"), scores[i], result)
    }
    val league = matches.count { it.optString("stage") == "league" }
    val score = minOf(league, fixtures) * 60 / maxOf(fixtures, 1) + filled * 40 / maxOf(fields, 1)
    Text("টুর্নামেন্ট মান স্কোর: $score/১০০ (লিগ ম্যাচ শেষ ৬০, তথ্য পূরণ ৪০)")
    XlsxButton(listOf(listOf("তারিখ", "পর্ব", "স্কোর", "বিশেষ ফলাফল")) + rows)
    PdfButton(listOf("$name: ফলাফল রিপোর্ট", "মান স্কোর $score/100") + rows.map { r -> r.filter { it.isNotEmpty() }.joinToString(", ") })
}

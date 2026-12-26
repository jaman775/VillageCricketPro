package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import org.json.JSONArray

@Composable
fun Tournament(prefs: SharedPreferences, history: SharedPreferences, busy: Boolean, start: (Match, String, String) -> Unit) {
    var id by remember { mutableStateOf(prefs.getString("id", "")!!) }
    var name by remember { mutableStateOf("") }
    var overs by remember { mutableStateOf("6") }
    var per by remember { mutableStateOf("6") }
    var input by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }

    if (id.isEmpty()) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("টুর্নামেন্টের নাম") })
        OutlinedTextField(overs, { overs = it }, Modifier.fillMaxWidth(), label = { Text("ওভার") })
        OutlinedTextField(per, { per = it }, Modifier.fillMaxWidth(), label = { Text("প্রতি ওভারে বল") })
        OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), minLines = 5,
            label = { Text("প্রতি লাইনে একটি দল") }, placeholder = { Text("দলের নাম: খেলোয়াড় ১, খেলোয়াড় ২") })
        val teams = parseTeams(input)
        val ready = name.isNotBlank() && (overs.toIntOrNull() ?: 0) > 0 && (per.toIntOrNull() ?: 0) > 0 && teams.size >= 2 &&
            teams.map { it.first }.distinct().size == teams.size && teams.all { it.second.size >= 2 }
        if (!ready) Text("অন্তত ২টি আলাদা দল দিন, প্রতি দলে অন্তত ২ জন")
        Button({
            id = System.currentTimeMillis().toString()
            prefs.edit().putString("id", id).putString("name", name).putString("teams", input)
                .putInt("overs", overs.toInt()).putInt("per", per.toInt()).apply()
        }, Modifier.fillMaxWidth(), enabled = ready) { Text("টুর্নামেন্ট তৈরি করুন") }
        return
    }

    history.edit().putString("tourmeta:$id", org.json.JSONObject().put("name", prefs.getString("name", ""))
        .put("organizer", prefs.getString("আয়োজক", "")).put("city", prefs.getString("স্থান", ""))
        .put("start", prefs.getString("শুরুর তারিখ", "")).toString()).apply()

    var version by remember { mutableIntStateOf(0) }
    version // দল বদলালে স্ক্রিন নতুন করে আঁকা হয়
    val teams = parseTeams(prefs.getString("teams", "")!!)
    val total = prefs.getInt("overs", 6)
    val all = JSONArray(history.getString("all", "[]"))
    val played = (0 until all.length()).map { all.getJSONObject(it) }.filter { it.optString("tour") == id }
        .map { it.optString("stage") to it.getString("teams").split("\n").toSet() }

    // নকআউট ম্যাচের বিজয়ী; খেলা না হলে বা টাই হলে null
    fun winner(a: String, b: String, stage: String): String? {
        for (i in all.length() - 1 downTo 0) {
            val o = all.getJSONObject(i)
            val names = o.getString("teams").split("\n")
            if (o.optString("tour") != id || o.optString("stage") != stage || names.toSet() != setOf(a, b)) continue
            if (infoOf(o, "ফলাফল") == "পরিত্যক্ত") continue
            if (infoOf(o, "বিজয়ী") == "টাই") return null
            if (infoOf(o, "বিজয়ী") != "") return infoOf(o, "বিজয়ী")
            val sizes = listOf("a", "b").map { o.getString(it).split("\n").size }
            val per = o.optInt("per", 6)
            val one = Innings(parseBalls(o.getString("balls0")), sizes[0], o.getInt("overs"), null, per)
            val two = Innings(parseBalls(o.getString("balls1")), sizes[1], o.getInt("overs"), one.score + 1, per)
            return if (one.score > two.score) names[0] else if (two.score > one.score) names[1] else null
        }
        return null
    }

    @Composable
    fun Fixture(a: String, b: String, stage: String) {
        val done = if (stage == "league") (stage to setOf(a, b)) in played else winner(a, b, stage) != null
        Text("$a বনাম $b" + if (done) " (খেলা শেষ)" else "", fontWeight = FontWeight.Bold)
        if (!done && !busy) listOf(a to b, b to a).forEach { (first, second) ->
            OutlinedButton({
                val squads = listOf(first, second).map { t -> teams.first { it.first == t }.second }
                start(Match(listOf(first, second), squads, total, prefs.getInt("per", 6)), id, stage)
            }, Modifier.fillMaxWidth()) { Text("শুরু করুন, আগে ব্যাট করবে $first") }
        }
    }

    var shade by remember(id) { mutableIntStateOf(prefs.getInt("color", 0)) }
    val shades = listOf("সবুজ" to 0xFF1B7F5C, "নীল" to 0xFF2F6FD0, "লাল" to 0xFFC0392B, "বেগুনি" to 0xFF8E44AD)
    Text(prefs.getString("name", "")!!, style = MaterialTheme.typography.headlineMedium, color = androidx.compose.ui.graphics.Color(shades[shade].second))
    Column {
        shades.chunked(2).forEachIndexed { row, pair ->
            Row { pair.forEachIndexed { n, c -> FilterChip(shade == row * 2 + n, { shade = row * 2 + n; prefs.edit().putInt("color", shade).apply() }, { Text(c.first) }) } }
        }
    }
    listOf("বিবরণ ও নিয়ম", "স্থান", "শুরুর তারিখ", "শেষের তারিখ", "বিভাগ বা বয়সসীমা", "মাঠ", "বলের ধরন", "কর্মকর্তা", "স্কোরার", "আয়োজক").forEach { label ->
        var text by remember(id) { mutableStateOf(prefs.getString(label, "")!!) }
        OutlinedTextField(text, { text = it; prefs.edit().putString(label, it).apply() }, Modifier.fillMaxWidth(), label = { Text(label) })
    }
    Photos(prefs, "logo", "টুর্নামেন্টের লোগো")
    Photos(prefs, "banner", "টুর্নামেন্টের ব্যানার")
    Photos(prefs, "sponsorBanner", "স্পনসর ব্যানার")
    Photos(prefs, "gallery", "গ্যালারির ছবি", single = false)
    if (busy) Text("চলমান ম্যাচটি শেষ করে রেকর্ডে জমা দিন, তারপর পরের ম্যাচ শুরু করুন।")
    var grouped by remember(id) { mutableStateOf(prefs.getBoolean("grouped", false)) }
    var quarter by remember(id) { mutableStateOf(prefs.getBoolean("quarter", false)) }
    if (teams.size >= 4) Row {
        Switch(grouped, { grouped = it; prefs.edit().putBoolean("grouped", it).apply() }, enabled = played.isEmpty())
        Text("  দুই গ্রুপে খেলা")
    }
    if (teams.size >= 8 && !grouped) Row {
        Switch(quarter, { quarter = it; prefs.edit().putBoolean("quarter", it).apply() }, enabled = played.isEmpty())
        Text("  কোয়ার্টার ফাইনাল")
    }
    val useGroups = grouped && teams.size >= 4
    val groupA = teams.take((teams.size + 1) / 2).map { it.first }
    if (useGroups) Text("গ্রুপ ক: ${groupA.joinToString()}\nগ্রুপ খ: ${teams.map { it.first }.filter { it !in groupA }.joinToString()}")
    val pairs = teams.indices.flatMap { i -> (i + 1 until teams.size).map { teams[i].first to teams[it].first } }
        .filter { !useGroups || (it.first in groupA) == (it.second in groupA) }
    pairs.forEach { (a, b) -> Fixture(a, b, "league") }

    TourManage(prefs, id, all, teams) { version++ }

    Records(history, id) { ranked ->
        val leagueOver = pairs.all { (a, b) -> ("league" to setOf(a, b)) in played }
        if (leagueOver && teams.size >= 4) {
            var four: List<String>? = ranked
            if (useGroups) {
                val first = ranked.filter { it in groupA }
                val second = ranked.filter { it !in groupA }
                four = listOf(first[0], second[0], first[1], second[1])
                groupA.let { Text("গ্রুপ ক ক্রম: ${first.joinToString()}\nগ্রুপ খ ক্রম: ${second.joinToString()}") }
            } else if (quarter && teams.size >= 8) {
                Text("কোয়ার্টার ফাইনাল", style = MaterialTheme.typography.titleLarge)
                val winners = (0..3).map { i ->
                    Fixture(ranked[i], ranked[7 - i], "qf$i")
                    winner(ranked[i], ranked[7 - i], "qf$i")
                }
                four = if (winners.all { it != null }) winners.filterNotNull() else null
            }
            four?.let { f ->
                Text("সেমিফাইনাল", style = MaterialTheme.typography.titleLarge)
                Fixture(f[0], f[3], "semi1")
                Fixture(f[1], f[2], "semi2")
                val x = winner(f[0], f[3], "semi1")
                val y = winner(f[1], f[2], "semi2")
                if (x != null && y != null) {
                    Text("ফাইনাল", style = MaterialTheme.typography.titleLarge)
                    Fixture(x, y, "final")
                }
            }
        } else if (leagueOver && teams.size == 3) {
            Text("ফাইনাল", style = MaterialTheme.typography.titleLarge)
            Fixture(ranked[0], ranked[1], "final")
        }
    }

    TextButton({
        if (confirm) { prefs.edit().clear().apply(); id = ""; confirm = false } else confirm = true
    }) { Text(if (confirm) "নিশ্চিত? টুর্নামেন্টের তথ্য মুছে যাবে" else "টুর্নামেন্ট মুছে নতুন শুরু করুন") }
}

private fun parseTeams(s: String) = s.lines().filter { ":" in it }.map { line ->
    line.substringBefore(":").trim() to line.substringAfter(":").split(",").map { it.trim() }.filter { it.isNotEmpty() }
}.filter { it.first.isNotEmpty() }

@Composable
private fun TourManage(prefs: SharedPreferences, id: String, all: JSONArray, teams: List<Pair<String, List<String>>>, changed: () -> Unit) {
    var tab by remember { mutableStateOf("") }
    Column {
        listOf("দল সম্পাদনা", "স্পনসর ও পুরস্কার", "টাকার হিসাব", "পরিসংখ্যান ও সব ম্যাচ").forEach { t ->
            FilterChip(tab == t, { tab = if (tab == t) "" else t }, { Text(t) })
        }
    }
    @Composable
    fun Saved(key: String, label: String) {
        var text by remember(id, key) { mutableStateOf(prefs.getString(key, "")!!) }
        OutlinedTextField(text, { text = it; prefs.edit().putString(key, it).apply() }, Modifier.fillMaxWidth(), minLines = 2, label = { Text(label) })
    }
    val matches = (0 until all.length()).map { all.getJSONObject(it) }.filter { it.optString("tour") == id }
    if (tab == "দল সম্পাদনা") {
        var open by remember { mutableStateOf(prefs.getBoolean("open", true)) }
        Row {
            Switch(open, { open = it; prefs.edit().putBoolean("open", it).apply() })
            Text(if (open) "  রেজিস্ট্রেশন খোলা" else "  রেজিস্ট্রেশন বন্ধ")
        }
        var text by remember(id) { mutableStateOf(prefs.getString("teams", "")!!) }
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), minLines = 4, label = { Text("দলের নাম: খেলোয়াড় ১, খেলোয়াড় ২") })
        val new = parseTeams(text)
        val names = new.map { it.first }
        // যে দল খেলেছে তার নাম থাকতে হবে, আর রেজিস্ট্রেশন বন্ধ থাকলে নতুন দল নয়
        val kept = matches.flatMap { it.getString("teams").split("\n") }.all { it in names }
        val valid = new.size >= 2 && names.distinct().size == names.size && new.all { it.second.size >= 2 } && kept &&
            (open || names.all { n -> teams.any { it.first == n } })
        if (!valid) Text("অন্তত ২টি দল ও প্রতি দলে ২ জন দিন। খেলা দল মোছা যাবে না, রেজিস্ট্রেশন বন্ধ থাকলে নতুন দল যোগ হবে না।")
        Button({ prefs.edit().putString("teams", text).apply(); changed() }, enabled = valid) { Text("দল সংরক্ষণ করুন") }
    }
    if (tab == "স্পনসর ও পুরস্কার") {
        Saved("sponsors", "স্পনসর (প্রতি লাইনে একজন)")
        Saved("awards", "পুরস্কার ও বিজয়ী")
    }
    if (tab == "টাকার হিসাব") {
        val kinds = listOf("এন্ট্রি ফি", "পুরস্কার", "আম্পায়ার", "স্কোরার")
        var kind by remember { mutableStateOf(kinds[0]) }
        var who by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var ledger by remember(id) { mutableStateOf(prefs.getString("ledger", "")!!) }
        fun keep(v: String) { ledger = v; prefs.edit().putString("ledger", v).apply() }
        Column { kinds.forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k) }) } }
        OutlinedTextField(who, { who = it.replace("|", "").replace("\n", "") }, Modifier.fillMaxWidth(), label = { Text("নাম") })
        OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), label = { Text("টাকা (ইংরেজি সংখ্যায়)") })
        Button({ keep(ledger + "$kind|$who|${amount.toInt()}\n"); who = ""; amount = "" },
            enabled = who.isNotBlank() && (amount.toIntOrNull() ?: 0) > 0) { Text("হিসাবে যোগ করুন") }
        val rows = ledger.lines().filter { it.isNotEmpty() }.map { it.split("|") }
        rows.forEach { Text("${it[0]}: ${it[1]}, ${it[2]} টাকা") }
        kinds.forEach { k -> Text("মোট $k: ${rows.filter { it[0] == k }.sumOf { it[2].toLong() }} টাকা") }
        TextButton({ keep(rows.dropLast(1).joinToString("") { it.joinToString("|") + "\n" }) }) { Text("শেষ হিসাব মুছুন") }
    }
    if (tab == "পরিসংখ্যান ও সব ম্যাচ") {
        var runs = 0; var wickets = 0
        val lines = matches.map { o ->
            val names = o.getString("teams").split("\n")
            val sizes = listOf("a", "b").map { o.getString(it).split("\n").size }
            val per = o.optInt("per", 6)
            val one = Innings(parseBalls(o.getString("balls0")), sizes[0], o.getInt("overs"), null, per)
            val two = Innings(parseBalls(o.getString("balls1")), sizes[1], o.getInt("overs"), one.score + 1, per)
            runs += one.score + two.score; wickets += one.wickets + two.wickets
            "${names[0]} ${one.score}/${one.wickets}, ${names[1]} ${two.score}/${two.wickets}"
        }
        Text("ম্যাচ ${matches.size}, মোট রান $runs, মোট উইকেট $wickets")
        lines.forEach { Text(it) }
        val labels = listOf("বিবরণ ও নিয়ম", "স্থান", "শুরুর তারিখ", "শেষের তারিখ", "মাঠ", "কর্মকর্তা", "স্কোরার")
        TourReport(prefs.getString("name", "")!!, matches, lines, teams.size * (teams.size - 1) / 2,
            labels.count { prefs.getString(it, "")!!.isNotBlank() }, labels.size)
        teams.forEach { (n, p) -> Text("$n: ${p.joinToString()}") }
    }
}

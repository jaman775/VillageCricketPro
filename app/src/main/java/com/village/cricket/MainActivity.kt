package com.village.cricket

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Pitch = Color(0xFF0F5C4A)
private val Leather = Color(0xFFA8243A)

class MainActivity : ComponentActivity() {
    private val store by lazy { getSharedPreferences("match", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var theme by remember { mutableStateOf(getSharedPreferences("app", MODE_PRIVATE).getString("theme", "auto")!!) }
            val dark = theme == "dark" || (theme == "auto" && isSystemInDarkTheme())
            var accent by remember { mutableIntStateOf(getSharedPreferences("app", MODE_PRIVATE).getInt("accent", 0)) }
            val colors = if (accent != 0) {
                val c = if (accent == 1) Color(if (dark) 0xFF9DBBFF else 0xFF1D4E9E) else Color(if (dark) 0xFFD7B3FF else 0xFF6A2C91)
                if (dark) darkColorScheme(primary = c, error = Color(0xFFFF8A9A)) else lightColorScheme(primary = c, error = Leather)
            } else if (dark) darkColorScheme(primary = Color(0xFF6FD0B4), error = Color(0xFFFF8A9A))
                else lightColorScheme(primary = Pitch, error = Leather)
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    PinGate(getSharedPreferences("app", MODE_PRIVATE)) {
                    var match by remember { mutableStateOf(loadMatch()) }
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        var screen by remember { mutableStateOf("match") }
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("match" to "ম্যাচ", "tour" to "টুর্নামেন্ট", "records" to "রেকর্ড", "more" to "আরও").forEach { (key, label) ->
                                FilterChip(screen == key, { screen = key }, { Text(label) }, Modifier.padding(end = 8.dp))
                            }
                        }
                        Row {
                            listOf("auto" to "ফোনের মতো", "light" to "লাইট", "dark" to "ডার্ক").forEach { (key, label) ->
                                FilterChip(theme == key, { theme = key; getSharedPreferences("app", MODE_PRIVATE).edit().putString("theme", key).apply() },
                                    { Text(label) }, Modifier.padding(end = 8.dp))
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("সবুজ", "নীল", "বেগুনি").forEachIndexed { i, label ->
                                FilterChip(accent == i, { accent = i; getSharedPreferences("app", MODE_PRIVATE).edit().putInt("accent", i).apply() },
                                    { Text(label) }, Modifier.padding(end = 8.dp))
                            }
                        }
                        val m = match
                        val history = getSharedPreferences("history", MODE_PRIVATE)
                        LanguageSwitch()
                        QuickActions { screen = it }
                        if (screen == "more") More(getSharedPreferences("more", MODE_PRIVATE), m != null) { new, info ->
                            save(new); store.edit().putString("info", info).apply(); match = new; screen = "match"
                        }
                        else if (screen == "records") Records(history)
                        else if (screen == "tour") Tournament(getSharedPreferences("tour", MODE_PRIVATE), history, m != null) { new, id, stage ->
                            save(new); store.edit().putString("tour", id).putString("stage", stage).apply()
                            match = new; screen = "match"
                        }
                        else if (m == null) Setup { save(it); match = it }
                        else Scoring(m) { finished ->
                            if (finished) archive(store, history)
                            store.edit().clear().apply(); match = null
                        }
                    }
                    }
                }
            }
        }
    }

    private fun save(m: Match) = store.edit()
        .putString("teams", m.teams.joinToString("\n"))
        .putString("a", m.squads[0].joinToString("\n"))
        .putString("b", m.squads[1].joinToString("\n"))
        .putInt("overs", m.overs).putInt("per", m.per).apply()

    private fun loadMatch(): Match? {
        val t = store.getString("teams", null) ?: return null
        return Match(t.split("\n"), listOf("a", "b").map { store.getString(it, "")!!.split("\n") }, store.getInt("overs", 6), store.getInt("per", 6))
    }
    private fun loadBalls(i: Int) = parseBalls(store.getString("balls$i", "")!!)
    private fun saveBalls(i: Int, list: List<Ball>) = store.edit()
        .putString("balls$i", list.joinToString("\n") { "${it.extra},${it.runs},${it.out},${it.bowler},${it.pen}" }).apply()

    @Composable
    private fun Setup(start: (Match) -> Unit) {
        var a by remember { mutableStateOf("") }
        var b by remember { mutableStateOf("") }
        var pa by remember { mutableStateOf("") }
        var pb by remember { mutableStateOf("") }
        var overs by remember { mutableStateOf("6") }
        var per by remember { mutableStateOf("6") }
        fun names(s: String) = s.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        Text("নতুন ম্যাচ", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        val past = org.json.JSONArray(getSharedPreferences("history", MODE_PRIVATE).getString("all", "[]"))
        if (past.length() > 0) OutlinedButton({
            val o = past.getJSONObject(past.length() - 1)
            val t = o.getString("teams").split("\n")
            a = t[0]; b = t[1]
            pa = o.getString("a").replace("\n", ", "); pb = o.getString("b").replace("\n", ", ")
            overs = o.getInt("overs").toString(); per = o.optInt("per", 6).toString()
        }) { Text("শেষ ম্যাচের দল দিয়ে দ্রুত শুরু") }
        val saved = getSharedPreferences("history", MODE_PRIVATE)
        SavedTeams(saved, "ব্যাটিং দল") { n, p -> a = n; pa = p }
        SavedTeams(saved, "বোলিং দল") { n, p -> b = n; pb = p }
        TextButton({ a = b.also { b = a }; pa = pb.also { pb = pa } }) { Text("ব্যাটিং ও বোলিং দল অদলবদল") }
        Field("প্রথমে ব্যাট করবে (দলের নাম)", a) { a = it }
        Field("খেলোয়াড় (কমা দিয়ে লিখুন)", pa) { pa = it }
        Field("প্রতিপক্ষ দল", b) { b = it }
        Field("প্রতিপক্ষের খেলোয়াড়", pb) { pb = it }
        OutlinedTextField(overs, { overs = it }, Modifier.fillMaxWidth(), label = { Text("ওভার") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(per, { per = it }, Modifier.fillMaxWidth(), label = { Text("প্রতি ওভারে বল") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        var toss by remember { mutableStateOf("") }
        OutlinedButton({ toss = listOf(a, b).random() }, enabled = a.isNotBlank() && b.isNotBlank()) { Text("টস করুন") }
        if (toss.isNotEmpty()) Text("টস জিতেছে $toss")
        var out by remember { mutableStateOf(setOf<String>()) }
        fun eleven(t: String, s: String) = names(s).filter { "$t:$it" !in out }
        listOf("a" to pa, "b" to pb).forEach { (t, s) ->
            if (names(s).isNotEmpty()) Text("একাদশ: ${eleven(t, s).size} জন (বাদ দিতে নামে চাপুন)")
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                names(s).forEach { p -> FilterChip("$t:$p" !in out, { out = if ("$t:$p" in out) out - "$t:$p" else out + "$t:$p" }, { Text(p) }) }
            }
        }
        val n = overs.toIntOrNull() ?: 0
        val balls = per.toIntOrNull() ?: 0
        val ready = a.isNotBlank() && b.isNotBlank() && a.trim() != b.trim() && eleven("a", pa).size in 2..11 && eleven("b", pb).size in 2..11 && n > 0 && balls > 0
        if (!ready) Text("দুই দলের নাম, অন্তত ২ জন করে খেলোয়াড় ও ওভার দিন")
        Rules()
        Button({ val bench = listOf("a" to pa, "b" to pb).flatMap { (t, s) -> names(s).filter { "$t:$it" in out } }
            store.edit().putString("info", org.json.JSONObject().put("বদলি ও ১২তম খেলোয়াড়", bench.joinToString()).toString()).apply()
            start(Match(listOf(a, b), listOf(eleven("a", pa), eleven("b", pb)), n, balls)) }, Modifier.fillMaxWidth(), enabled = ready) {
            Text("ম্যাচ শুরু করুন")
        }
    }

    @Composable
    private fun Field(label: String, value: String, change: (String) -> Unit) =
        OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) })

    @Composable
    private fun Scoring(begin: Match, reset: (Boolean) -> Unit) {
        var overs by remember { mutableIntStateOf(begin.overs) }
        var squads by remember { mutableStateOf(begin.squads) }
        var revOvers by remember { mutableIntStateOf(store.getInt("revOvers", 0)) }
        var revTarget by remember { mutableIntStateOf(store.getInt("revTarget", 0)) }
        var first by remember { mutableStateOf(loadBalls(0)) }
        var second by remember { mutableStateOf(loadBalls(1)) }
        var chasing by remember { mutableStateOf(store.getBoolean("chasing", false)) }
        var extra by remember { mutableStateOf("") }
        var bowler by remember { mutableIntStateOf(-1) }
        val m = begin.copy(overs = if (chasing && revOvers > 0) revOvers else overs, squads = squads)
        val side = if (chasing) 1 else 0
        val balls = if (chasing) second else first
        val one = Innings(first, m.squads[0].size, overs, null, m.per)
        val target = if (!chasing) null else if (revTarget > 0) revTarget else one.score + 1
        val inn = if (chasing) Innings(second, m.squads[1].size, m.overs, target, m.per) else one
        val bat = m.squads[side]
        val field = m.squads[1 - side]
        val bowled = balls.filter { it.delivery }
        val newOver = inn.legal % m.per == 0 && (bowled.isEmpty() || bowled.last().legal)
        val current = if (bowler >= 0) bowler else if (newOver) -1 else bowled.last().bowler
        var changing by remember { mutableStateOf(false) }
        var aerialOut by remember { mutableStateOf(store.getBoolean("aerialOut", true)) }
        var rolling by remember { mutableIntStateOf(store.getInt("rolling", 2)) }

        var freeHitRule by remember { mutableStateOf(store.getBoolean("freehit", false)) }
        // নো বলের পর পরের বৈধ বল পর্যন্ত ফ্রি হিট
        val freeHit = freeHitRule && bowled.takeLastWhile { !it.legal }.any { it.extra == "NB" }

        fun update(list: List<Ball>) { if (chasing) second = list else first = list; saveBalls(side, list) }
        fun setChasing(v: Boolean) { chasing = v; bowler = -1; extra = ""; store.edit().putBoolean("chasing", v).apply() }
        fun add(runs: Int, out: String = "") { val app = getSharedPreferences("app", MODE_PRIVATE)
            val pen = if (extra == "WD") app.getInt("wdRun", 1) else if (extra == "NB") app.getInt("nbRun", 1) else 1
            update(balls + Ball(extra, runs, out, current, pen)); extra = ""; bowler = -1 }

        Column(Modifier.fillMaxWidth().background(Pitch, RoundedCornerShape(20.dp)).padding(20.dp)) {
            Text(m.teams[side], color = Color.White)
            Text("${inn.score}/${inn.wickets}", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Black)
            val rate = if (inn.legal > 0) "%.2f".format(inn.score * m.per.toDouble() / inn.legal) else "0.00"
            Text("ওভার ${inn.oversText}/${m.overs}, রান রেট $rate, অতিরিক্ত ${inn.extras}", color = Color.White)
            if (target != null && !inn.done) Text("${m.overs * m.per - inn.legal} বলে দরকার ${target - inn.score} রান, প্রয়োজনীয় রান রেট ${"%.2f".format((target - inn.score) * m.per.toDouble() / (m.overs * m.per - inn.legal))}", color = Color.White)
        }

        var paused by remember { mutableStateOf(store.getBoolean("paused", false)) }
        fun pause(v: Boolean) { paused = v; store.edit().putBoolean("paused", v).apply() }
        if (inn.done) {
            if (!chasing) Button({ setChasing(true) }, Modifier.fillMaxWidth()) { Text("দ্বিতীয় ইনিংস শুরু করুন") }
            else {
                val result = when {
                    inn.score >= target!! -> "${m.teams[1]} জয়ী"
                    inn.score == target - 1 -> "ম্যাচ টাই"
                    else -> "${m.teams[0]} ${target - 1 - inn.score} রানে জয়ী"
                }
                Text(result, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        } else if (paused) {
            Text("স্কোরিং বিরতিতে আছে")
            Button({ pause(false) }, Modifier.fillMaxWidth()) { Text("আবার শুরু করুন") }
        } else if (current < 0 || changing) {
            Text("কে বল করবেন?")
            field.forEachIndexed { i, name ->
                OutlinedButton({ bowler = i; changing = false }, Modifier.fillMaxWidth(), enabled = i != (if (newOver) bowled.lastOrNull()?.bowler else current)) { Text(name) }
            }
        } else {
            Row {
                Switch(freeHitRule, { freeHitRule = it; store.edit().putBoolean("freehit", it).apply() })
                Text("  নো বলের পর ফ্রি হিট")
            }
            if (freeHit) Text("ফ্রি হিট: শুধু রান আউট হবে", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            Text("স্ট্রাইকে ${bat[inn.striker]}, অপর প্রান্তে ${bat[inn.other]}। বোলার ${field[current]}")
            TextButton({ changing = true }) { Text("বোলার বদলান") }
            Row {
                Switch(aerialOut, { aerialOut = it; store.edit().putBoolean("aerialOut", it).apply() })
                Text("  আকাশে বাউন্ডারিতে আউট")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("গড়িয়ে বাউন্ডারির রান")
                listOf(2, 4).forEach { r -> FilterChip(rolling == r, { rolling = r; store.edit().putInt("rolling", r).apply() }, { Text("$r") }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("WD" to "ওয়াইড", "NB" to "নো", "B" to "বাই", "LB" to "লেগ বাই").forEach { (code, label) ->
                    FilterChip(extra == code, { extra = if (extra == code) "" else code }, { Text(label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..3).forEach { r -> Button({ add(r) }, Modifier.weight(1f).height(56.dp)) { Text("$r", fontSize = 20.sp) } }
            }
            Text("দৌড়ে বা ওভারথ্রোতে বেশি রান")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (4..6).forEach { r -> OutlinedButton({ add(r) }, Modifier.weight(1f)) { Text("$r") } }
            }
            Button({ add(rolling) }, Modifier.fillMaxWidth()) { Text("গড়িয়ে বাউন্ডারি ($rolling রান)") }
            // নো বলে আকাশে বাউন্ডারি হলে আউট নয়
            Button({ if (!aerialOut) add(6) else add(0, if (extra == "NB" || freeHit) "" else "আকাশে বাউন্ডারি") }, Modifier.fillMaxWidth(), enabled = extra == "" || extra == "NB",
                colors = ButtonDefaults.buttonColors(containerColor = Leather)) { Text(if (aerialOut) "আকাশে বাউন্ডারি (আউট)" else "আকাশে বাউন্ডারি (৬ রান)") }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("বোল্ড", "ক্যাচ").forEach { type ->
                    OutlinedButton({ add(0, type) }, Modifier.weight(1f), enabled = !freeHit && extra != "WD" && extra != "NB") { Text(type) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("স্টাম্পড", "হিট উইকেট").forEach { type ->
                    OutlinedButton({ add(0, type) }, Modifier.weight(1f), enabled = !freeHit && extra != "NB") { Text(type) }
                }
            }
            var ran by remember { mutableIntStateOf(0) }
            Text("রান আউট: আগে কত রান সম্পন্ন হয়েছে")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..3).forEach { r -> FilterChip(ran == r, { ran = r }, { Text("$r") }) }
            }
            listOf(inn.striker to "রান আউট", inn.other to "রান আউট*").forEach { (p, type) ->
                OutlinedButton({ add(ran, type); ran = 0 }, Modifier.fillMaxWidth()) { Text("রান আউট হলেন ${bat[p]}") }
            }
        }

        if (!inn.done && !paused) {
            TextButton({ pause(true) }) { Text("স্কোরিং বিরতি") }
            fun event(code: String, runs: Int = 0) { update(balls + Ball(code, runs, "", current)) }
            TextButton({ event("BON", 1) }) { Text("বোনাস +১ রান") }
            TextButton({ event("RET") }) { Text("স্ট্রাইকার অবসর বা আহত, নতুন ব্যাটার") }
            Row {
                TextButton({ event("PEN", 5) }) { Text("পেনাল্টি +৫") }
                TextButton({ event("SW") }) { Text("স্ট্রাইক বদল") }
                TextButton({ event("DEC") }) { Text("ডিক্লেয়ার") }
            }
        }
        val pin = getSharedPreferences("app", MODE_PRIVATE).getString("pin", "")!!
        var approval by remember { mutableStateOf("") }
        var needApproval by remember { mutableStateOf(getSharedPreferences("app", MODE_PRIVATE).getBoolean("approve", false)) }
        if (pin.isNotEmpty()) {
            Row {
                // বন্ধ করতেও PIN লাগে
                Switch(needApproval, { needApproval = it; getSharedPreferences("app", MODE_PRIVATE).edit().putBoolean("approve", it).apply() },
                    enabled = !needApproval || approval == pin)
                Text("  স্কোর সংশোধনে অনুমোদন লাগবে")
            }
            if (needApproval) OutlinedTextField(approval, { approval = it }, label = { Text("অনুমোদনের PIN") })
        }
        TextButton({
            if (balls.isNotEmpty()) update(balls.dropLast(1)) else if (chasing) setChasing(false)
            bowler = -1; extra = ""
            approval = ""
        }, enabled = !paused && (pin.isEmpty() || !needApproval || approval == pin)) { Text("শেষ বল বাতিল করুন") }
        BallEditor(balls, field, !paused && (pin.isEmpty() || !needApproval || approval == pin)) { list, what -> update(list); audit(getSharedPreferences("history", MODE_PRIVATE), what) }

        if (inn.fall.isNotEmpty()) Text("উইকেট পতন: ${inn.fall.joinToString()}")
        if (inn.stands.isNotEmpty()) Text("আগের পার্টনারশিপ: ${inn.stands.joinToString()}")
        if (!inn.done) Text("চলমান পার্টনারশিপ: ${inn.standRuns} রান, ${inn.standBalls} বল")
        fun sum(code: String) = balls.filter { it.extra == code }.sumOf { it.total }
        val breakdown = "ওয়াইড ${sum("WD")}, নো ${balls.count { it.extra == "NB" }}, বাই ${sum("B")}, লেগ বাই ${sum("LB")}, পেনাল্টি ${sum("PEN")}, বোনাস ${sum("BON")}"
        Text("অতিরিক্তের হিসাব: $breakdown")
        BallLog(balls, inn, bat, field, m.per)
        var power by remember { mutableIntStateOf(store.getInt("power", 0)) }
        Row {
            TextButton({ power--; store.edit().putInt("power", power).apply() }, enabled = power > 0) { Text("−") }
            TextButton({ power++; store.edit().putInt("power", power).apply() }, enabled = power < m.overs) { Text("+") }
            Text("পাওয়ারপ্লে: $power ওভার")
        }
        if (power > 0) Text((if (inn.legal < power * m.per && !inn.done) "পাওয়ারপ্লে চলছে, " else "পাওয়ারপ্লেতে ") + "${inn.overRuns.take(power).sum()} রান")
        RunChart(inn.overRuns)
        if (chasing) WormChart(one.overRuns, inn.overRuns, m.overs)
        val context = LocalContext.current
        val text = "${m.teams[side]} ${inn.score}/${inn.wickets} (${inn.oversText} ওভার)" +
                (target?.let { ", লক্ষ্য $it" } ?: "") +
                "\n\nব্যাটিং\n" + inn.bats.entries.joinToString("\n") { (i, p) -> "${bat[i]}: ${p.runs} (${p.balls}) ${p.out}" } +
                "\n\nবোলিং\n" + inn.bowls.entries.joinToString("\n") { (i, p) -> "${field[i]}: ${p.balls / m.per}.${p.balls % m.per} ওভার, ${p.runs} রান, ${p.wickets} উইকেট" } +
                "\n\nঅতিরিক্ত: $breakdown"
        var preview by remember { mutableStateOf(false) }
        TextButton({ preview = !preview }) { Text(if (preview) "প্রিভিউ লুকান" else "স্কোরকার্ড প্রিভিউ") }
        if (preview) Text(text)
        OutlinedButton({
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            context.startActivity(Intent.createChooser(send, "স্কোর শেয়ার"))
        }) { Text("স্কোর শেয়ার করুন") }
        Text("ডট বল: ${balls.count { it.delivery && it.total == 0 }}")
        val outs = balls.filter { it.out != "" }.groupingBy { it.out.removeSuffix("*") }.eachCount()
        if (outs.isNotEmpty()) Text("আউটের ধরন: ${outs.entries.joinToString { "${it.key} ${it.value}" }}")
        if (chasing) Text("তুলনা: ${m.teams[0]} ${one.score}/${one.wickets}, ${m.teams[1]} ${inn.score}/${inn.wickets}")
        if (inn.done) {
            inn.bats.maxByOrNull { it.value.runs }?.let { Text("সর্বোচ্চ রান: ${bat[it.key]} ${it.value.runs}") }
            inn.bowls.maxByOrNull { it.value.wickets * 1000 - it.value.runs }?.let { Text("সেরা বোলিং: ${field[it.key]} ${it.value.wickets}/${it.value.runs}") }
        }
        MatchTools(store, balls, inn, bat, paused || inn.done || current < 0 || freeHit || extra == "WD" || extra == "NB",
            { add(0, it) }, { reset(true) })
        if (chasing) RainRule(one.score, overs, inn.legal, m.per) { o, t ->
            revOvers = o; revTarget = t
            store.edit().putInt("revOvers", o).putInt("revTarget", t).apply()
        }
        ExtraRules()
        Text("ম্যাচ সম্পাদনা", fontWeight = FontWeight.Bold)
        Row {
            TextButton({ overs--; store.edit().putInt("overs", overs).apply() }, enabled = !chasing && overs > 1 && (overs - 1) * m.per >= inn.legal) { Text("ওভার কমান") }
            TextButton({ overs++; store.edit().putInt("overs", overs).apply() }, enabled = !chasing) { Text("ওভার বাড়ান") }
        }
        var newName by remember { mutableStateOf("") }
        Field("নতুন খেলোয়াড়ের নাম", newName) { newName = it.replace("\n", "") }
        Row {
            listOf(0, 1).forEach { t ->
                TextButton({
                    squads = squads.mapIndexed { i, list -> if (i == t) list + newName.trim() else list }
                    store.edit().putString(if (t == 0) "a" else "b", squads[t].joinToString("\n")).apply()
                    newName = ""
                }, enabled = newName.isNotBlank() && newName.trim() !in squads[t]) { Text("${m.teams[t]} দলে যোগ") }
            }
        }
        listOf(0, 1).forEach { t ->
            val used = (if (t == 0) one.bats.keys else one.bowls.keys) + (if (!chasing) emptySet() else if (t == 1) inn.bats.keys else inn.bowls.keys)
            SquadEdit(m.teams[t], squads[t], used) { i, new, injury ->
                val old = squads[t][i]
                squads = squads.mapIndexed { j, list -> if (j == t) list.toMutableList().also { it[i] = new } else list }
                store.edit().putString(if (t == 0) "a" else "b", squads[t].joinToString("\n")).apply()
                audit(getSharedPreferences("history", MODE_PRIVATE), (if (injury) "চোট বদলি: " else "নাম সংশোধন: ") + "$old থেকে $new")
            }
        }
        ManualEnd(store, m.teams) { reset(true) }
        var keeper by remember(side) { mutableStateOf(store.getString("keeper$side", "")!!) }
        Text("উইকেটকিপার বেছে নিন বা বদলান")
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            field.forEach { n -> FilterChip(keeper == n, { keeper = n; store.edit().putString("keeper$side", n).apply() }, { Text(n) }) }
        }
        Photos(getSharedPreferences("more", MODE_PRIVATE), "matchPhotos", "ম্যাচের ছবি", single = false)
        WagonWheel(store, bat[inn.striker])
        Fielding(store, m.teams[1 - side], field)
        MatchInfo(store)
        Text("ব্যাটিং", fontWeight = FontWeight.Bold)
        inn.bats.forEach { (i, s) -> Text("${bat[i]}: ${s.runs} (${s.balls}) ${s.out}") }
        Text("বোলিং", fontWeight = FontWeight.Bold)
        inn.bowls.forEach { (i, s) -> Text("${field[i]}: ${s.balls / m.per}.${s.balls % m.per} ওভার, ${s.runs} রান, ${s.wickets} উইকেট") }

        var confirm by remember { mutableStateOf(false) }
        TextButton({ if (confirm) {
            if (chasing && inn.done && revTarget > 0) saveRevisedResult(store, m.teams, inn.score, revTarget)
            reset(chasing && inn.done)
        } else confirm = true }) {
            Text(if (confirm) "নিশ্চিত? এই ম্যাচ মুছে যাবে" else "নতুন ম্যাচ", color = MaterialTheme.colorScheme.error)
        }
    }
}

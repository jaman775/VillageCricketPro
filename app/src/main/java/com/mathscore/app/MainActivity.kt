package com.mathscore.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import org.json.JSONArray
import org.json.JSONObject

private const val GREEN = 0xFF00836A.toInt()
private const val RED = 0xFFD32F22.toInt()
private const val BLUE = 0xFF1E88E5.toInt()
private const val GREY = 0xFF8A8A8A.toInt()
private const val WHITE = -1

private class Page(val title: String, val tabs: List<String> = emptyList(), val actions: List<Pair<String, () -> Unit>> = emptyList(), val build: MainActivity.(LinearLayout, Int) -> Unit) {
    var tab = 0
    var scroll = 0
}

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("data", MODE_PRIVATE) }
    private val stack = mutableListOf<Page>()
    private var section = 0
    private var scroller: ScrollView? = null
    private val darkMode get() = prefs.getBoolean("dark", false)
    private val ink get() = if (darkMode) 0xFFEEEEEE.toInt() else 0xFF222222.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(if (darkMode) R.style.AppDark else R.style.AppLight)
        super.onCreate(savedInstanceState)
        section = savedInstanceState?.getInt("section") ?: 0
        stack.add(root())
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("section", section)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            render()
        } else finish()
    }

    // ---------- ডেটা ----------
    private fun read(key: String) = JSONArray(prefs.getString(key, "[]")).objects()
    private fun write(key: String, list: List<JSONObject>) = prefs.edit().putString(key, JSONArray(list).toString()).apply()
    private fun put(key: String, row: JSONObject) {
        val list = read(key).toMutableList()
        val i = list.indexOfFirst { it.getString("id") == row.getString("id") }
        if (i < 0) list.add(0, row) else list[i] = row
        write(key, list)
    }
    private fun delete(key: String, id: String) = write(key, read(key).filter { it.getString("id") != id })
    private fun matches() = read("matches").map { Match.from(it) }
    private fun save(m: Match) = put("matches", m.row())
    private fun newId() = (System.currentTimeMillis() * 1000).toString()
    private fun date(m: Match): String {
        val t = m.id.toLongOrNull() ?: return ""
        return bn(java.text.SimpleDateFormat("d/M/yyyy", java.util.Locale.US).format(java.util.Date(t / 1000)))
    }

    // ---------- স্ক্রিন কাঠামো ----------
    private fun go(page: Page) {
        stack.last().scroll = scroller?.scrollY ?: 0
        stack.add(page)
        render()
    }
    private fun back() = onBackPressed()
    private fun refresh() {
        stack.last().scroll = scroller?.scrollY ?: 0
        render()
    }

    private fun render() {
        val page = stack.last()
        val screen = column()
        screen.setBackgroundColor(if (darkMode) 0xFF121212.toInt() else 0xFFEEEEEE.toInt())
        val top = column()
        top.setBackgroundColor(GREEN)
        val title = text(page.title, 20f, WHITE, true)
        title.setPadding(dp(16), dp(14), dp(16), dp(14))
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        for ((label, action) in page.actions) {
            val a = text(label, 14f, WHITE, true)
            a.setPadding(dp(10), dp(14), dp(10), dp(14))
            a.setOnClickListener { action() }
            head.addView(a)
        }
        top.addView(head)
        if (page.tabs.isNotEmpty()) {
            val tabs = LinearLayout(this)
            page.tabs.forEachIndexed { i, name ->
                val t = text(name, 15f, if (i == page.tab) WHITE else 0xAAFFFFFF.toInt(), i == page.tab)
                t.setPadding(dp(16), dp(8), dp(16), dp(12))
                t.setOnClickListener { page.tab = i; page.scroll = 0; render() }
                tabs.addView(t)
            }
            val h = HorizontalScrollView(this)
            h.addView(tabs)
            top.addView(h)
        }
        screen.addView(top)
        val body = column()
        body.setPadding(dp(8), dp(8), dp(8), dp(8))
        page.build(this, body, page.tab)
        val scroll = ScrollView(this)
        scroll.addView(body)
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        scroller = scroll
        if (stack.size == 1) screen.addView(navigation())
        val frame = column()
        frame.setBackgroundColor(GREEN)
        frame.addView(screen, LinearLayout.LayoutParams(-1, -1))
        // Android 15+ এ সিস্টেম বারের নিচে লেখা যাতে না ঢাকে
        frame.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(frame)
        frame.requestApplyInsets()
        scroll.post { scroll.scrollTo(0, page.scroll) }
    }

    private fun navigation(): View {
        val bar = LinearLayout(this)
        bar.setBackgroundColor(if (darkMode) 0xFF1E1E1E.toInt() else WHITE)
        listOf("ম্যাচ", "দল", "টুর্নামেন্ট", "পরিসংখ্যান", "আরও").forEachIndexed { i, name ->
            val t = text(name, 13f, if (i == section) GREEN else GREY, i == section)
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(16), 0, dp(16))
            t.setOnClickListener {
                section = i
                stack.clear()
                stack.add(root())
                render()
            }
            bar.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        return bar
    }

    // ---------- ছোট ভিউ ----------
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun text(s: String, size: Float = 15f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun round(color: Int, radius: Int = 6) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun LinearLayout.line(s: String, size: Float = 15f, color: Int = ink, bold: Boolean = false) = addView(text(s, size, color, bold))
    private fun LinearLayout.card(fill: LinearLayout.() -> Unit): LinearLayout {
        val box = column()
        box.background = round(if (darkMode) 0xFF1E1E1E.toInt() else WHITE)
        box.setPadding(dp(12), dp(10), dp(12), dp(10))
        box.fill()
        addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        return box
    }
    private fun LinearLayout.button(label: String, color: Int = GREEN, onClick: () -> Unit) {
        val b = Button(this@MainActivity)
        b.text = label
        b.isAllCaps = false
        b.setTextColor(WHITE)
        b.background = round(color)
        b.setOnClickListener { onClick() }
        addView(b, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
    }

    /** প্রথম সারি শিরোনাম; onRow দিলে সারিতে চাপা যায় */
    private fun LinearLayout.table(rows: List<List<String>>, onRow: ((Int) -> Unit)? = null) = card {
        rows.forEachIndexed { i, cells ->
            val row = LinearLayout(this@MainActivity)
            cells.forEachIndexed { j, s ->
                val t = text(s, 14f, if (onRow != null && i > 0 && j == 0) BLUE else ink, i == 0)
                t.gravity = if (j == 0) Gravity.START else Gravity.END
                row.addView(t, LinearLayout.LayoutParams(0, -2, if (j == 0) 2.6f else 1f))
            }
            row.setPadding(0, dp(7), 0, dp(7))
            if (onRow != null && i > 0) row.setOnClickListener { onRow(i - 1) }
            addView(row)
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun choose(title: String, options: List<String>, pick: (Int) -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setItems(options.toTypedArray()) { _, i -> pick(i) }.show()
    }
    private fun confirm(message: String, yes: () -> Unit) {
        AlertDialog.Builder(this).setMessage(message).setPositiveButton("হ্যাঁ") { _, _ -> yes() }.setNegativeButton("না", null).show()
    }

    private fun LinearLayout.actionRow(actions: List<Pair<String, () -> Unit>>) {
        val row = LinearLayout(this@MainActivity)
        for ((label, action) in actions) {
            val t = text(label, 14f, GREEN, true)
            t.gravity = Gravity.CENTER
            t.setPadding(dp(4), dp(12), dp(4), dp(6))
            t.setOnClickListener { action() }
            row.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addView(row)
    }

    private fun avatar(name: String): TextView {
        val colors = intArrayOf(0xFFE6A23C.toInt(), 0xFF8D6E63.toInt(), 0xFF78909C.toInt(), 0xFFE57373.toInt(), 0xFFEC407A.toInt(), 0xFFAB47BC.toInt(), 0xFF5C6BC0.toInt())
        val t = text(name.take(1), 20f, WHITE, true)
        t.gravity = Gravity.CENTER
        t.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(colors[Math.floorMod(name.hashCode(), colors.size)]) }
        return t
    }

    private fun ring() = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(if (darkMode) 0xFF1E1E1E.toInt() else WHITE)
        setStroke(dp(2), GREEN)
    }

    private fun circles(balls: List<Delivery>): View {
        val row = LinearLayout(this)
        for (d in balls) {
            val color = if (d.isWicket) RED else if (d.batRuns >= 4) 0xFFD87715.toInt() else 0xFF607D8B.toInt()
            val t = text(d.label, 12f, WHITE, true)
            t.gravity = Gravity.CENTER
            t.background = GradientDrawable().apply { setColor(color); cornerRadius = dp(18).toFloat() }
            t.minWidth = dp(36)
            t.setPadding(dp(6), 0, dp(6), 0)
            row.addView(t, LinearLayout.LayoutParams(-2, dp(36)).apply { setMargins(0, dp(4), dp(6), dp(4)) })
        }
        return HorizontalScrollView(this).apply { addView(row) }
    }

    private fun field(hintText: String, value: String, number: Boolean = false, changed: (String) -> Unit) = EditText(this).apply {
        hint = hintText
        setSingleLine()
        if (number) inputType = InputType.TYPE_CLASS_NUMBER
        setText(value)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = changed(s.toString())
        })
    }

    private fun radios(options: List<String>, selected: Int, changed: (Int) -> Unit) = RadioGroup(this).apply {
        orientation = RadioGroup.HORIZONTAL
        options.forEachIndexed { i, label ->
            val b = RadioButton(this@MainActivity)
            b.text = label
            b.id = View.generateViewId()
            b.setPadding(0, 0, dp(20), 0)
            addView(b)
            if (i == selected) this.check(b.id)
            b.setOnClickListener { changed(i) }
        }
    }

    private fun check(label: String, on: Boolean, changed: (Boolean) -> Unit) = CheckBox(this).apply {
        text = label
        isChecked = on
        setOnCheckedChangeListener { _, value -> changed(value) }
    }

    private fun toggle(label: String, on: Boolean, changed: (Boolean) -> Unit) = Switch(this).apply {
        text = label
        isChecked = on
        setPadding(0, dp(8), 0, dp(8))
        setOnCheckedChangeListener { _, value -> changed(value) }
    }

    private fun info(title: String, message: String) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message.ifEmpty { "এখনো কিছু নেই" }).setPositiveButton("ঠিক আছে", null).show()
    }

    // ---------- মূল পাতা ----------
    private fun root(): Page = when (section) {
        0 -> matchList()
        1 -> Page("আমার দল") { body, _ ->
            body.button("+ দল যোগ করুন") { editTeam(null) }
            val all = matches()
            for (t in read("teams")) body.card {
                val name = t.getString("name")
                val played = all.filter { name in it.teams }
                val done = played.filter { it.finished && it.winner != null }
                val won = done.count { it.teams[it.winner!!] == name }
                val head = LinearLayout(this@MainActivity)
                head.gravity = Gravity.CENTER_VERTICAL
                head.addView(avatar(name), LinearLayout.LayoutParams(dp(44), dp(44)).apply { rightMargin = dp(12) })
                val info = column()
                info.line(name, 17f, bold = true)
                info.line("ম্যাচ ${bn(played.size)}   জয় ${bn(won)}   হার ${bn(done.size - won)}", 13f, GREY)
                head.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
                addView(head)
                actionRow(listOf(
                    "খেলোয়াড়" to { go(squadPage(name, t.getJSONArray("players").strings())) },
                    "বদলান" to { editTeam(t) },
                    "মুছুন" to { confirm("দলটি মুছবেন?") { delete("teams", t.getString("id")); refresh() } },
                ))
            }
        }
        2 -> Page("টুর্নামেন্ট") { body, _ ->
            body.button("টুর্নামেন্ট তৈরি") {
                val name = EditText(this@MainActivity)
                AlertDialog.Builder(this@MainActivity).setTitle("টুর্নামেন্টের নাম").setView(name)
                    .setPositiveButton("সেভ") { _, _ ->
                        val n = name.text.toString().trim()
                        if (n.isNotEmpty()) { put("tournaments", JSONObject().put("id", newId()).put("name", n)); refresh() }
                    }.setNegativeButton("বাতিল", null).show()
            }
            for (t in read("tournaments")) body.card {
                line(t.getString("name"), 17f, bold = true)
                setOnClickListener { go(points(t)) }
            }
        }
        3 -> Page("পরিসংখ্যান", listOf("রান", "উইকেট")) { body, tab ->
            val all = matches()
            val players = all.flatMap { m -> (0..1).flatMap { i -> m.squads[i].map { m.teams[i] to it } } }.distinct()
            val list = players.map { it to Summary(playerHistory(all, it.first, it.second)) }
                .sortedByDescending { if (tab == 0) it.second.runs else it.second.wickets }.take(50)
            body.table(listOf(listOf("খেলোয়াড়", "ম্যাচ", if (tab == 0) "রান" else "উইকেট")) +
                list.map { listOf("${it.first.second}\n${it.first.first}", bn(it.second.matches), bn(if (tab == 0) it.second.runs else it.second.wickets)) }) { i ->
                go(player(list[i].first.first, list[i].first.second))
            }
        }
        else -> Page("আরও") { body, _ ->
            body.button(if (darkMode) "লাইট মোড" else "ডার্ক মোড") { prefs.edit().putBoolean("dark", !darkMode).commit(); recreate() }
            body.button("ব্যাকআপ কপি করুন") {
                val all = JSONObject()
                for (k in listOf("teams", "tournaments", "matches")) all.put(k, JSONArray(read(k)))
                (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("mathscore", all.toString()))
                toast("কপি হয়েছে। কোথাও পেস্ট করে রাখুন।")
            }
            body.button("ব্যাকআপ ফিরিয়ে আনুন") { confirm("এখনকার সব ডেটা বদলে যাবে। চালিয়ে যাবেন?") { restore() } }
        }
    }

    private fun restore() {
        val clip = (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
        try {
            val j = JSONObject(clip?.getItemAt(0)?.text.toString())
            val lists = listOf("teams", "tournaments", "matches").associateWith { j.getJSONArray(it).objects() }
            lists.getValue("matches").forEach { Match.from(it) }
            lists.forEach { write(it.key, it.value) }
            toast("ডেটা ফিরেছে")
        } catch (e: Exception) {
            toast("ক্লিপবোর্ডে সঠিক ব্যাকআপ নেই")
        }
    }

    private fun editTeam(team: JSONObject?) {
        val form = column()
        form.setPadding(dp(20), 0, dp(20), 0)
        val name = EditText(this).apply { hint = "দলের নাম"; setText(team?.getString("name") ?: "") }
        val players = EditText(this).apply {
            hint = "খেলোয়াড় (প্রতি লাইনে একজন, ব্যাটিং ক্রমে)"
            minLines = 6
            setText(team?.getJSONArray("players")?.strings()?.joinToString("\n") ?: "")
        }
        form.addView(name)
        form.addView(players)
        val scroll = ScrollView(this)
        scroll.addView(form)
        AlertDialog.Builder(this).setTitle("দল").setView(scroll).setPositiveButton("সেভ") { _, _ ->
            val n = name.text.toString().trim()
            val list = players.text.toString().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (n.isEmpty() || list.size !in 2..15 || list.distinct().size != list.size) toast("দলের নাম আর ২ থেকে ১৫ জন আলাদা খেলোয়াড় দিন")
            else {
                put("teams", JSONObject().put("id", team?.getString("id") ?: newId()).put("name", n).put("players", JSONArray(list)))
                refresh()
            }
        }.setNegativeButton("বাতিল", null).show()
    }

    // ---------- ম্যাচ ----------
    private fun matchList(): Page = Page("মাঠস্কোর", listOf("চলছে", "শেষ", "সব", "আর্কাইভ")) { body, tab ->
        body.button("+ নতুন ম্যাচ") { go(newMatch()) }
        val list = matches().filter { if (tab == 3) it.archived else !it.archived && (tab == 2 || it.finished == (tab == 1)) }
        if (list.isEmpty()) body.card { line("এখানে কোনো ম্যাচ নেই।") }
        for (m in list) matchCard(body, m)
    }

    private fun matchCard(body: LinearLayout, m: Match) {
        val name = read("tournaments").firstOrNull { it.getString("id") == m.tournament }?.getString("name") ?: "প্রীতি ম্যাচ"
        body.card {
            line("$name, ${bn(m.overs)} ওভার  ${date(m)}", 12f, GREY)
            for (i in 0..1) {
                val s = m.innings(i)
                line(m.teams[i] + if (i <= m.no) "   ${bn("${s.total}-${s.wickets}")} (${oversText(s.balls)})" else "", 16f, bold = true)
            }
            line(m.status, 14f, if (m.finished) BLUE else RED)
            line(m.tossText, 12f, GREY)
            val actions = mutableListOf<Pair<String, () -> Unit>>()
            if (!m.finished) actions.add("চালিয়ে যান" to { go(scoring(m)) })
            actions.add("স্কোরকার্ড" to { go(scorecard(m)) })
            actions.add((if (m.archived) "ফেরান" else "আর্কাইভ") to { m.archived = !m.archived; save(m); refresh() })
            actions.add("মুছুন" to { confirm("এই ম্যাচটি মুছবেন?") { delete("matches", m.id); refresh() } })
            actionRow(actions)
            setOnClickListener { go(if (m.finished) scorecard(m) else scoring(m)) }
        }
    }

    private fun newMatch(): Page {
        var host = ""
        var visitor = ""
        var oversInput = "16"
        var tossHost = true
        var bat = true
        var tournament: String? = null
        var rules = Rules.from(prefs.getString("rules", null)?.let { JSONObject(it) })
        return Page("নতুন ম্যাচ") { body, _ ->
            val names = read("teams").map { it.getString("name") }
            body.line("দল", 16f, GREEN, true)
            body.card {
                addView(field("স্বাগতিক দল", host) { host = it })
                addView(field("সফরকারী দল", visitor) { visitor = it })
                if (names.isNotEmpty()) actionRow(listOf(
                    "তালিকা থেকে স্বাগতিক" to { choose("স্বাগতিক দল", names) { host = names[it]; refresh() } },
                    "তালিকা থেকে সফরকারী" to { choose("সফরকারী দল", names) { visitor = names[it]; refresh() } },
                ))
            }
            body.line("টস কে জিতেছে?", 16f, GREEN, true)
            body.card {
                addView(radios(listOf("স্বাগতিক", "সফরকারী"), if (tossHost) 0 else 1) { tossHost = it == 0 })
                actionRow(listOf("কয়েন ছুড়ুন" to { tossHost = (0..1).random() == 0; refresh() }))
            }
            body.line("কী নিল?", 16f, GREEN, true)
            body.card { addView(radios(listOf("ব্যাটিং", "বোলিং"), if (bat) 0 else 1) { bat = it == 0 }) }
            body.line("ওভার", 16f, GREEN, true)
            body.card { addView(field("ওভার সংখ্যা", oversInput, true) { oversInput = it }) }
            val tours = read("tournaments")
            val current = tours.firstOrNull { it.getString("id") == tournament }?.getString("name") ?: "প্রীতি ম্যাচ"
            body.button("টুর্নামেন্ট: $current", 0xFF4A4A4A.toInt()) {
                choose("টুর্নামেন্ট", listOf("প্রীতি ম্যাচ") + tours.map { it.getString("name") }) { tournament = if (it == 0) null else tours[it - 1].getString("id"); refresh() }
            }
            body.button("অ্যাডভান্সড সেটিংস (${bn(rules.players)} জন)", 0xFF4A4A4A.toInt()) { go(settings(rules) { rules = it }) }
            body.button("খেলা শুরু") {
                val h = host.trim()
                val v = visitor.trim()
                val overs = oversInput.toIntOrNull() ?: 0
                if (h.isEmpty() || v.isEmpty() || h == v) toast("দুটি আলাদা দলের নাম দিন")
                else if (overs !in 1..100) toast("ওভার ১ থেকে ১০০ এর মধ্যে দিন")
                else {
                    val winner = if (tossHost) h else v
                    val loser = if (tossHost) v else h
                    val order = if (bat) listOf(winner, loser) else listOf(loser, winner)
                    val m = Match(newId(), tournament, order, order.map { squad(it, rules.players) }, overs)
                    m.rules = rules
                    m.tossBat = bat
                    m.tossWinner = order.indexOf(winner)
                    save(m)
                    stack.removeAt(stack.lastIndex)
                    stack.add(scoring(m))
                    render()
                }
            }
        }
    }

    /** দল না থাকলে বানায়, খেলোয়াড় কম থাকলে নাম দিয়ে পূরণ করে */
    private fun squad(name: String, size: Int): List<String> {
        val team = read("teams").firstOrNull { it.getString("name") == name }
        val players = (team?.getJSONArray("players")?.strings() ?: emptyList()).toMutableList()
        var i = 1
        while (players.size < size) {
            val p = "$name ${i++}"
            if (p !in players) players.add(p)
        }
        put("teams", JSONObject().put("id", team?.getString("id") ?: (newId() + name.hashCode())).put("name", name).put("players", JSONArray(players)))
        return players.take(size)
    }

    private fun settings(start: Rules, done: (Rules) -> Unit): Page {
        var r = start
        var size = start.players.toString()
        var nbRun = start.noBallRun.toString()
        var wdRun = start.wideRun.toString()
        return Page("ম্যাচ সেটিংস") { body, _ ->
            body.line("প্রতি দলে খেলোয়াড়", 16f, GREEN, true)
            body.card { addView(field("২ থেকে ১৫", size, true) { size = it }) }
            body.card {
                addView(toggle("নো বল", r.noBall) { r = r.copy(noBall = it) })
                addView(toggle("আবার বল (Re-ball)", r.noBallReball) { r = r.copy(noBallReball = it) })
                addView(field("নো বলের রান", nbRun, true) { nbRun = it })
            }
            body.card {
                addView(toggle("ওয়াইড বল", r.wide) { r = r.copy(wide = it) })
                addView(toggle("আবার বল (Re-ball)", r.wideReball) { r = r.copy(wideReball = it) })
                addView(field("ওয়াইডের রান", wdRun, true) { wdRun = it })
            }
            body.button("সেটিংস সেভ করুন") {
                val n = size.toIntOrNull() ?: 0
                val a = nbRun.toIntOrNull() ?: -1
                val b = wdRun.toIntOrNull() ?: -1
                if (n !in 2..15 || a !in 0..10 || b !in 0..10) toast("খেলোয়াড় ২-১৫ আর রান ০-১০ দিন")
                else {
                    val saved = r.copy(players = n, noBallRun = a, wideRun = b)
                    prefs.edit().putString("rules", saved.json().toString()).apply()
                    done(saved)
                    back()
                }
            }
        }
    }

    private fun squadPage(team: String, players: List<String>): Page = Page(team) { body, _ ->
        for (p in players) body.card {
            line(p, 16f, bold = true)
            setOnClickListener { go(player(team, p)) }
        }
    }

    // ---------- লাইভ স্কোরিং ----------
    private fun scoring(m: Match): Page {
        var picked: String? = null
        var wheel = false
        var wd = false
        var nb = false
        var by = false
        var lb = false
        var wk = false
        val actions = listOf<Pair<String, () -> Unit>>("গ্রাফ" to { go(graph(m)) }, "স্কোরকার্ড" to { go(scorecard(m)) })
        return Page("${m.teams[0]} বনাম ${m.teams[1]}", actions = actions) { body, _ ->
            val s = m.innings(m.no)
            val names = m.squads[m.no]
            val bowlers = m.squads[1 - m.no]
            val last = m.log[m.no].lastOrNull { it.isBall }?.bowler
            val bowler = picked ?: if (s.newOver) null else last
            val done = m.over(m.no)
            body.card {
                line("${m.teams[m.no]}, ${if (m.no == 0) "১ম" else "২য়"} ইনিংস", 13f, GREY)
                line("${bn("${s.total}-${s.wickets}")} (${oversText(s.balls)})", 30f, bold = true)
                line("CRR ${ratio(s.total, s.balls, 6)}" + if (m.no == 1 && !done) "   RRR ${ratio(m.target - s.total, m.overs * 6 - s.balls, 6)}" else "")
                line(m.status, 14f, RED)
            }
            body.table(listOf(listOf("ব্যাটার", "রান", "বল", "৪", "৬", "SR")) + listOf(s.striker, s.other).filter { s.bats[it]?.out == null }.map {
                val b = s.bats.getValue(it)
                listOf(names[it] + if (it == s.striker) " *" else "", bn(b.runs), bn(b.balls), bn(b.fours), bn(b.sixes), ratio(b.runs, b.balls, 100))
            })
            if (bowler != null) {
                val b = s.bowls[bowler] ?: Bowl()
                body.table(listOf(listOf("বোলার", "ওভার", "মে.", "রান", "উই.", "ইকো."),
                    listOf(bowler, oversText(b.balls), bn(s.maidens(bowler)), bn(b.runs), bn(b.wickets), ratio(b.runs, b.balls, 6))))
            }
            body.card {
                line("এই ওভার", 13f, GREY)
                addView(circles(s.thisOver))
            }

            fun chooseBowler(then: (String) -> Unit) {
                val options = bowlers.filter { !s.newOver || it != last }
                choose("বোলার বেছে নিন", options) { then(options[it]) }
            }
            fun commit(d: Delivery) {
                m.log[m.no].add(d)
                if (d.isBall) picked = null
                wd = false; nb = false; by = false; lb = false; wk = false
                save(m)
                refresh()
            }
            fun direction(d: Delivery) {
                if (!wheel || d.batRuns == 0) return commit(d)
                var dialog: AlertDialog? = null
                val view = WheelView(this@MainActivity, emptyList()) { angle -> dialog?.dismiss(); commit(d.copy(angle = angle)) }
                val holder = column()
                holder.gravity = Gravity.CENTER
                holder.addView(view, LinearLayout.LayoutParams(dp(250), dp(250)))
                dialog = AlertDialog.Builder(this@MainActivity).setTitle("শট কোন দিকে গেল?").setView(holder).show()
            }
            fun deliver(runs: Int, who: String) {
                val type = if (wd) WIDE else if (nb) NOBALL else if (by) BYE else if (lb) LEGBYE else RUN
                val d = Delivery(type, runs, who,
                    sub = if (nb && by) BYE else if (nb && lb) LEGBYE else 0,
                    pen = if (wd) m.rules.wideRun else if (nb) m.rules.noBallRun else 0,
                    reball = if (wd) m.rules.wideReball else m.rules.noBallReball)
                if (!wk) return direction(d)
                val how = when {
                    wd -> listOf("স্টাম্পড", "রান আউট", NS_RUNOUT, "হিট উইকেট")
                    nb -> listOf("রান আউট", NS_RUNOUT)
                    by || lb -> listOf("রান আউট", NS_RUNOUT)
                    else -> listOf("বোল্ড", "ক্যাচ", "এলবিডব্লিউ", "স্টাম্পড", "রান আউট", NS_RUNOUT, "হিট উইকেট")
                }
                choose("কীভাবে আউট?", how) { direction(d.copy(how = how[it])) }
            }
            fun tap(runs: Int) {
                if ((by || lb) && runs == 0) return toast("বাই বা লেগ বাইয়ে রান বেছে নিন")
                if (bowler != null) deliver(runs, bowler) else chooseBowler { deliver(runs, it) }
            }
            fun retire() {
                choose("কে অবসর নিচ্ছে?", listOf(names[s.striker], names[s.other])) { who ->
                    choose("অবসরের ধরন", listOf(HURT, RETIRED_OUT)) { kind ->
                        val free = s.available()
                        if (free.isEmpty()) toast("নামার মতো ব্যাটার নেই")
                        else choose("নতুন ব্যাটার", free.map { names[it] }) {
                            commit(Delivery(RETIRE, how = if (kind == 0) HURT else RETIRED_OUT, next = free[it], ns = who == 1))
                        }
                    }
                }
            }

            body.button("বোলার: ${bowler ?: "বেছে নিন"}", 0xFF4A4A4A.toInt()) { chooseBowler { picked = it; refresh() } }
            if (!done) {
                body.card {
                    val first = LinearLayout(this@MainActivity)
                    if (m.rules.wide) first.addView(check("ওয়াইড", wd) { wd = it; if (it) { nb = false; by = false; lb = false }; refresh() }, LinearLayout.LayoutParams(0, -2, 1f))
                    if (m.rules.noBall) first.addView(check("নো বল", nb) { nb = it; if (it) wd = false; refresh() }, LinearLayout.LayoutParams(0, -2, 1f))
                    first.addView(check("আউট", wk) { wk = it; refresh() }, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(first)
                    val second = LinearLayout(this@MainActivity)
                    second.addView(check("বাই", by) { by = it; if (it) { lb = false; wd = false }; refresh() }, LinearLayout.LayoutParams(0, -2, 1f))
                    second.addView(check("লেগ বাই", lb) { lb = it; if (it) { by = false; wd = false }; refresh() }, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(second)
                    actionRow(listOf("রিটায়ার" to { retire() }, "ব্যাটার অদলবদল" to { commit(Delivery(SWAP)) }))
                }
                for (four in (0..7).chunked(4)) {
                    val row = LinearLayout(this@MainActivity)
                    for (n in four) {
                        val b = Button(this@MainActivity)
                        b.text = if (n == 7) "..." else bn(n)
                        b.textSize = 18f
                        b.setTextColor(ink)
                        b.background = ring()
                        b.setOnClickListener {
                            if (n < 7) tap(n)
                            else choose("অন্যান্য", listOf("৭ রান", "৮ রান", "পেনাল্টি ৫ রান")) { if (it == 2) commit(Delivery(PENALTY, 5)) else tap(7 + it) }
                        }
                        row.addView(b, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(dp(5), dp(4), dp(5), dp(4)) })
                    }
                    body.addView(row)
                }
            }
            body.card {
                actionRow(listOf(
                    "আনডু" to {
                        if (m.log[m.no].isNotEmpty()) {
                            m.log[m.no].removeAt(m.log[m.no].lastIndex)
                            picked = null
                            save(m)
                            refresh()
                        }
                    },
                    "জুটি" to { info("জুটি", s.partnerships().mapIndexed { i, p -> "${bn(i + 1)} নম্বর: ${bn(p.first)} রান, ${bn(p.second)} বল" }.joinToString("\n")) },
                    "অতিরিক্ত" to { info("অতিরিক্ত ${bn(s.extras)}", extrasText(s)) },
                ))
            }
            body.addView(check("শটের দিক রাখুন (ওয়াগন হুইল)", wheel) { wheel = it })
            if (m.no == 0 && done) body.button("দ্বিতীয় ইনিংস শুরু") { m.no = 1; picked = null; save(m); refresh() }
        }
    }

    private fun extrasText(s: Innings) = "বাই ${bn(s.byes)}, লেগ বাই ${bn(s.legByes)}, ওয়াইড ${bn(s.wides)}, নো বল ${bn(s.noBalls)}, পেনাল্টি ${bn(s.penalty)}"

    // ---------- স্কোরকার্ড ----------
    private fun scorecard(m: Match): Page {
        val closed = mutableSetOf<Int>()
        val actions = listOf<Pair<String, () -> Unit>>("গ্রাফ" to { go(graph(m)) }, "শেয়ার" to { share(m) })
        return Page("${m.teams[0]} বনাম ${m.teams[1]}", listOf("স্কোরবোর্ড", "ওভার", "বল বাই বল", "তথ্য"), actions) { body, tab ->
            when (tab) {
                0 -> {
                    body.card { line(m.tossText); line(m.status, 15f, if (m.finished) BLUE else RED) }
                    for (n in 0..m.no) {
                        val s = m.innings(n)
                        body.button("${m.teams[n]}   ${bn("${s.total}-${s.wickets}")} (${oversText(s.balls)})   ${if (n in closed) "▼" else "▲"}") {
                            if (!closed.remove(n)) closed.add(n)
                            refresh()
                        }
                        if (n !in closed) innings(body, m, n)
                    }
                }
                1 -> {
                    for (n in m.no downTo 0) {
                        body.line(m.teams[n], 17f, bold = true)
                        for ((over, balls) in m.innings(n).events.groupBy { it.over }.entries.reversed()) body.card {
                            val who = balls.map { m.squads[n][it.batter] }.distinct().joinToString(" ও ")
                            line("ওভার ${bn(over + 1)}   ${balls.map { it.d.bowler }.distinct().joinToString(", ")} → $who", 14f, bold = true)
                            line("${bn(balls.sumOf { it.d.total })} রান", 13f, GREY)
                            addView(circles(balls.map { it.d }))
                        }
                    }
                }
                2 -> {
                    for (n in m.no downTo 0) {
                        body.line(m.teams[n], 17f, bold = true)
                        for (e in m.innings(n).events.asReversed()) ballCard(body, m, n, e, "${e.d.bowler} থেকে ${m.squads[n][e.batter]}")
                    }
                }
                else -> {
                    body.card { line("${bn(m.overs)} ওভার, ${bn(m.rules.players)} জন  ${date(m)}"); line(m.tossText) }
                    for (i in 0..1) body.card { line(m.teams[i], bold = true); line(m.squads[i].joinToString(", ")) }
                }
            }
        }
    }

    private fun share(m: Match) {
        val out = StringBuilder("${m.teams[0]} বনাম ${m.teams[1]}\n${m.tossText}\n")
        for (n in 0..m.no) {
            val s = m.innings(n)
            out.append("\n${m.teams[n]} ${bn("${s.total}-${s.wickets}")} (${oversText(s.balls)})\n")
            for ((i, b) in s.bats) out.append("${m.squads[n][i]}: ${bn(b.runs)} (${bn(b.balls)}) ${b.out ?: "অপরাজিত"}\n")
            out.append("অতিরিক্ত ${bn(s.extras)}\n")
            for ((name, b) in s.bowls) out.append("$name: ${oversText(b.balls)}-${bn(s.maidens(name))}-${bn(b.runs)}-${bn(b.wickets)}\n")
        }
        out.append("\n${m.status}")
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, out.toString())
        startActivity(Intent.createChooser(send, "স্কোর শেয়ার"))
    }

    private fun graph(m: Match): Page = Page("গ্রাফ") { body, _ ->
        val series = (0..m.no).map { n ->
            var total = 0
            listOf(0) + m.innings(n).events.groupBy { it.over }.values.map { o -> total += o.sumOf { it.d.total }; total }
        }
        body.card {
            line("ওভার অনুযায়ী মোট রান", bold = true)
            addView(WormView(this@MainActivity, series, m.overs), LinearLayout.LayoutParams(-1, dp(240)))
            line("সবুজ: ${m.teams[0]}", 13f, GREEN)
            if (m.no == 1) line("লাল: ${m.teams[1]}", 13f, RED)
        }
    }

    private fun ballCard(body: LinearLayout, m: Match, n: Int, e: BallEvent, title: String) {
        body.card {
            line("${e.number}   [${e.d.label}]   ${e.d.result}", 15f, if (e.d.isWicket) RED else if (e.d.batRuns >= 4) GREEN else ink, true)
            line(title, 14f)
            e.outBatter?.let { line("আউট: ${m.squads[n][it]}", 14f, RED) }
            line("স্কোর ${bn("${e.score}-${e.wickets}")}", 12f, GREY)
        }
    }

    private fun innings(body: LinearLayout, m: Match, n: Int) {
        val s = m.innings(n)
        val names = m.squads[n]
        val batters = s.bats.entries.toList()
        val bowlers = s.bowls.entries.toList()
        body.line("${m.teams[n]}  ${bn("${s.total}-${s.wickets}")} (${oversText(s.balls)})", 18f, bold = true)
        body.line("বিস্তারিত দেখতে খেলোয়াড়ের নামে চাপুন", 12f, GREY)
        body.table(listOf(listOf("ব্যাটিং", "রান", "বল", "৪", "৬", "SR")) + batters.map { (i, b) ->
            listOf("${names[i]}\n${b.out ?: "অপরাজিত"}", bn(b.runs), bn(b.balls), bn(b.fours), bn(b.sixes), ratio(b.runs, b.balls, 100))
        }) { go(batter(m, n, batters[it].key)) }
        body.card {
            line("অতিরিক্ত ${bn(s.extras)}", bold = true)
            line(extrasText(s), 13f, GREY)
            line("মোট ${bn("${s.total}-${s.wickets}")} (${oversText(s.balls)})   CRR ${ratio(s.total, s.balls, 6)}", bold = true)
        }
        body.table(listOf(listOf("বোলিং", "ওভার", "মে.", "রান", "উই.", "ইকো.")) + bowlers.map { (name, b) ->
            listOf(name, oversText(b.balls), bn(s.maidens(name)), bn(b.runs), bn(b.wickets), ratio(b.runs, b.balls, 6))
        }) { go(bowler(m, n, bowlers[it].key)) }
        if (s.wickets > 0) body.table(listOf(listOf("উইকেট পতন", "স্কোর", "ওভার")) + s.events.mapNotNull { e ->
            e.outBatter?.let { listOf(names[it], bn("${e.score}-${e.wickets}"), e.number) }
        })
        body.table(listOf(listOf("জুটি", "রান", "বল")) + s.partnerships().mapIndexed { i, p -> listOf("${bn(i + 1)} নম্বর জুটি", bn(p.first), bn(p.second)) })
        val runs = s.events.groupBy { it.over }.values.map { o -> o.sumOf { it.d.total } }
        if (runs.isNotEmpty()) body.card {
            line("ওভারপ্রতি রান", bold = true)
            val top = maxOf(1, runs.max())
            val chart = LinearLayout(this@MainActivity)
            chart.gravity = Gravity.BOTTOM
            for (r in runs) {
                val bar = View(this@MainActivity)
                bar.setBackgroundColor(GREEN)
                chart.addView(bar, LinearLayout.LayoutParams(0, maxOf(dp(2), dp(100) * r / top), 1f).apply { setMargins(dp(1), 0, dp(1), 0) })
            }
            addView(chart, LinearLayout.LayoutParams(-1, dp(105)))
            line("সর্বোচ্চ এক ওভারে ${bn(top)} রান", 12f, GREY)
        }
        val shots = s.events.mapNotNull { e -> e.d.angle?.let { e.d.batRuns to it } }
        if (shots.isNotEmpty()) body.card {
            line("ওয়াগন হুইল", bold = true)
            addView(WheelView(this@MainActivity, shots), LinearLayout.LayoutParams(-1, dp(260)))
        }
    }

    private fun batter(m: Match, n: Int, index: Int): Page = Page(m.squads[n][index]) { body, _ ->
        val s = m.innings(n)
        val bat = s.bats.getValue(index)
        val faced = s.events.filter { it.batter == index && it.d.type != WIDE }
        body.button("সব ম্যাচের রেকর্ড") { go(player(m.teams[n], m.squads[n][index])) }
        body.card {
            line("${bn(bat.runs)} রান, ${bn(bat.balls)} বল, ডট ${bn(faced.count { it.d.batRuns == 0 })}", 17f, bold = true)
            for (r in 1..6) line("${bn(r)} রান: ${bn(faced.count { it.d.batRuns == r })} বার")
            line(bat.out ?: "অপরাজিত")
        }
        faced.forEachIndexed { i, e -> ballCard(body, m, n, e, "বল ${bn(i + 1)}, বোলার ${e.d.bowler}") }
    }

    private fun bowler(m: Match, n: Int, name: String): Page = Page(name) { body, _ ->
        body.button("সব ম্যাচের রেকর্ড") { go(player(m.teams[1 - n], name)) }
        for ((over, balls) in m.innings(n).events.filter { it.d.bowler == name }.groupBy { it.over }) {
            body.line("ওভার ${bn(over + 1)}: ${bn(balls.sumOf { it.d.bowlerRuns })} রান, ${bn(balls.count { it.d.credited })} উইকেট", 16f, bold = true)
            for (e in balls) ballCard(body, m, n, e, "ব্যাটার ${m.squads[n][e.batter]}")
        }
    }

    private fun player(team: String, name: String): Page = Page(name, listOf("সারাংশ", "ব্যাটিং", "বোলিং", "প্রতিপক্ষ")) { body, tab ->
        val list = playerHistory(matches(), team, name)
        fun row(p: PlayerMatch, detail: String) {
            val box = body.card {
                line("বনাম ${p.opponent}", 16f, bold = true)
                line("${date(p.m)}  ${p.m.status}", 12f, GREY)
                line(detail)
            }
            box.setOnClickListener { go(scorecard(p.m)) }
        }
        when (tab) {
            0 -> {
                val a = Summary(list)
                body.line(team, 17f, bold = true)
                body.table(listOf(listOf("ব্যাটিং", ""), listOf("ম্যাচ", bn(a.matches)), listOf("ইনিংস", bn(a.innings)), listOf("রান", bn(a.runs)),
                    listOf("বল", bn(a.balls)), listOf("সর্বোচ্চ", bn(a.best)), listOf("গড়", ratio(a.runs, a.outs)),
                    listOf("স্ট্রাইক রেট", ratio(a.runs, a.balls, 100)), listOf("৪ / ৬", "${bn(a.fours)} / ${bn(a.sixes)}")))
                body.table(listOf(listOf("বোলিং", ""), listOf("ওভার", oversText(a.bowled)), listOf("রান দিয়েছেন", bn(a.given)),
                    listOf("উইকেট", bn(a.wickets)), listOf("ইকোনমি", ratio(a.given, a.bowled, 6)), listOf("গড়", ratio(a.given, a.wickets))))
            }
            1 -> {
                for (p in list) p.bat?.let {
                    row(p, "${bn(it.runs)} রান (${bn(it.balls)} বল), ৪: ${bn(it.fours)}, ৬: ${bn(it.sixes)}\n${it.out ?: "অপরাজিত"}")
                }
            }
            2 -> {
                for (p in list) p.bowl?.let { row(p, "${oversText(it.balls)} ওভার, ${bn(it.runs)} রান, ${bn(it.wickets)} উইকেট") }
            }
            else -> { for ((opponent, games) in list.groupBy { it.opponent }) {
                val a = Summary(games)
                body.card {
                    line("বনাম $opponent (${bn(a.matches)} ম্যাচ)", 16f, bold = true)
                    line("ব্যাটিং: ${bn(a.runs)} রান, ${bn(a.balls)} বল, স্ট্রাইক রেট ${ratio(a.runs, a.balls, 100)}")
                    line("বোলিং: ${oversText(a.bowled)} ওভার, ${bn(a.given)} রান, ${bn(a.wickets)} উইকেট")
                }
            } }
        }
    }

    private fun points(t: JSONObject): Page = Page(t.getString("name")) { body, _ ->
        val list = matches().filter { it.tournament == t.getString("id") }
        body.table(listOf(listOf("দল", "ম্যা", "জ", "হা", "পয়েন্ট", "NRR")) + pointsTable(list).map {
            listOf(it.name, bn(it.played), bn(it.won), bn(it.lost), bn(it.points), bn(String.format(java.util.Locale.US, "%.2f", it.nrr)))
        })
        for (m in list) matchCard(body, m)
    }
}

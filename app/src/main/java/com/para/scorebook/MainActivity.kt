package com.para.scorebook

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SAVE_BACKUP = 1
private const val OPEN_BACKUP = 2
private const val SAVE_PDF = 3

class MainActivity : Activity() {
    private lateinit var store: Store
    private lateinit var drive: Drive
    private val stack = mutableListOf<Pair<String, () -> View>>()
    private val ticks = BooleanArray(5) // wide, no ball, bye, leg bye, wicket
    private var pdfMatch: Match? = null
    private var dock: View? = null // a screen may place controls here, fixed at the bottom

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        drive = Drive(this, store) { render() }
        push("পাড়ার স্কোরবুক") { home() }
    }

    override fun onResume() {
        super.onResume()
        drive.autoBackup()
    }

    private fun push(title: String, screen: () -> View) {
        stack.add(title to screen)
        render()
    }

    private fun replaceTop(title: String, screen: () -> View) {
        stack.removeAt(stack.lastIndex)
        push(title, screen)
    }

    private fun goHome() {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        render()
    }

    private fun render() {
        val (title, screen) = stack.last()
        val old = (findViewById<View>(android.R.id.content) as android.view.ViewGroup)
        val scrollY = old.findViewWithTag<ScrollView>(title)?.scrollY ?: 0
        val bar = LinearLayout(this)
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setBackgroundColor(INK_DEEP)
        bar.setPadding(dp(8), dp(6), dp(16), dp(6))
        if (stack.size > 1) {
            val arrow = ImageView(this)
            arrow.setImageResource(R.drawable.ic_back)
            arrow.contentDescription = "পেছনে"
            arrow.setPadding(dp(12), dp(12), dp(12), dp(12))
            arrow.background = pressable(INK_DEEP, 24)
            arrow.setOnClickListener { back() }
            bar.addView(arrow, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        val heading = text(title, 19f, Color.WHITE, true)
        heading.setSingleLine()
        heading.ellipsize = TextUtils.TruncateAt.END
        heading.setPadding(dp(8), dp(12), 0, dp(12))
        bar.addView(heading, LinearLayout.LayoutParams(0, WRAP, 1f))

        dock = null
        val content = screen()
        content.setPadding(dp(14), dp(14), dp(14), dp(24))
        val body = column(content)
        val scroll = ScrollView(this)
        scroll.tag = title
        scroll.addView(body)
        val root = column(bar)
        root.setBackgroundColor(PAPER)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        dock?.let {
            // in landscape there is no room to pin it, so it scrolls with the page
            if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) body.addView(it)
            else root.addView(it)
        }
        setContentView(root)
        scroll.post { scroll.scrollTo(0, scrollY) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (dock != null) render()
    }

    private fun back() {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            ticks.fill(false)
            render()
        } else {
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = back()

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun date(m: Match) = SimpleDateFormat("d MMM yyyy, h:mm a", Locale("bn", "BD")).format(Date(m.date))

    // ---------------------------------------------------------------- home

    private fun tile(icon: Int, label: String, action: () -> Unit): View {
        val badge = ImageView(this)
        badge.setImageResource(icon)
        badge.setPadding(dp(10), dp(10), dp(10), dp(10))
        badge.background = shape(INK, 12)
        val box = column()
        box.addView(badge, LinearLayout.LayoutParams(dp(44), dp(44)))
        box.addView(text(label, 15f, INK, true).apply { setPadding(0, dp(10), 0, 0) })
        box.background = pressable(Color.WHITE, 16)
        box.elevation = dp(1).toFloat()
        box.setPadding(dp(16), dp(16), dp(16), dp(16))
        box.minimumHeight = dp(116)
        box.setOnClickListener { action() }
        return box
    }

    private fun hero(vararg views: View) = card(*views).apply { background = shape(INK, 20) }

    private fun home(): View {
        val page = column()
        val live = store.matches.lastOrNull { !it.finished && !it.archived }
        if (live != null) {
            val index = live.innings.lastIndex
            val s = live.state(index)
            page.addView(hero(
                text("●  চলমান ম্যাচ", 13f, ON_INK_MUTED, true),
                text(title(live), 17f, Color.WHITE, true),
                text("${live.teams[live.innings[index].batting]}  ${s.runs}/${s.wickets}", 30f, Color.WHITE, true),
                text("${s.oversText} / ${live.settings.overs} ওভার", 14f, ON_INK_MUTED),
                button("স্কোর করা চালিয়ে যান", true) { openMatch(live) },
            ))
        } else {
            page.addView(hero(
                text("মাঠে নামার সময়", 24f, Color.WHITE, true),
                text("টস থেকে শেষ বল পর্যন্ত পুরো স্কোরকার্ড", 14f, ON_INK_MUTED),
            ))
        }
        page.addView(button("নতুন ম্যাচ", true) { push("নতুন ম্যাচ") { newMatch() } }.apply {
            minHeight = dp(58)
            textSize = 17f
        })
        page.addView(row(
            tile(R.drawable.ic_team, "দল ও খেলোয়াড়") { push("দল") { teamsScreen() } },
            tile(R.drawable.ic_history, "ম্যাচের ইতিহাস") { push("ইতিহাস") { history(false) } },
        ))
        page.addView(row(
            tile(R.drawable.ic_cloud, "Drive ব্যাকআপ") { push("Drive ব্যাকআপ") { driveScreen() } },
            tile(R.drawable.ic_settings, "সেটিংস") { push("সেটিংস") { settingsScreen() } },
        ))
        return page
    }

    // ---------------------------------------------------------------- new match and settings

    private fun settingsFields(s: Settings): Pair<View, () -> Settings?> {
        val players = number(s.players)
        val wide = number(s.wideRun)
        val noBall = number(s.noBallRun)
        val reBall = check("ওয়াইড ও নো বলে আবার বল (re-ball)", s.reBall)
        val view = column(
            text("প্রতি দলে খেলোয়াড়", 13f, MUTED), players,
            text("ওয়াইডে রান", 13f, MUTED), wide,
            text("নো বলে রান", 13f, MUTED), noBall,
            reBall,
        )
        return view to {
            val p = players.value.toIntOrNull()
            val w = wide.value.toIntOrNull()
            val n = noBall.value.toIntOrNull()
            if (p == null || p !in 2..30 || w == null || n == null) null
            else s.copy(players = p, wideRun = w, noBallRun = n, reBall = reBall.isChecked)
        }
    }

    private fun newMatch(): View {
        val names = store.teams.keys.toList()
        val one = input("স্বাগতিক দল", suggestions = names)
        val two = input("অতিথি দল", suggestions = names)
        val toss = choices(listOf("স্বাগতিক", "অতিথি"))
        val opted = choices(listOf("ব্যাটিং", "বোলিং"))
        val overs = number(store.defaults.overs)
        val max = number(store.defaults.maxPerBowler)
        var advanced = store.defaults.copy()
        return column(
            card(text("দল", 13f, MUTED), one, two),
            card(text("টস জিতেছে", 13f, MUTED), toss, text("নিয়েছে", 13f, MUTED), opted),
            card(text("ওভার", 13f, MUTED), overs, text("এক বোলার সর্বোচ্চ কত ওভার", 13f, MUTED), max),
            button("অ্যাডভান্সড সেটিংস") {
                val (view, read) = settingsFields(advanced)
                form("এই ম্যাচের সেটিংস", view) {
                    val v = read()
                    if (v == null) "সংখ্যাগুলো ঠিক করুন (খেলোয়াড় ২–৩০)" else { advanced = v; null }
                }
            },
            button("ম্যাচ শুরু", true) {
                val a = one.value
                val b = two.value
                val o = overs.value.toIntOrNull()
                val mx = max.value.toIntOrNull()
                when {
                    a.isEmpty() || b.isEmpty() -> toast("দুই দলের নাম দিন")
                    a.equals(b, true) -> toast("দুই দলের নাম এক হতে পারবে না")
                    o == null || o < 1 || mx == null || mx < 1 -> toast("ওভার ঠিক করে লিখুন")
                    mx.toLong() * advanced.players < o -> toast("এত কম বোলার-ওভারে ইনিংস শেষ করা যাবে না")
                    else -> {
                        val m = Match(
                            System.currentTimeMillis().toString(), System.currentTimeMillis(), listOf(a, b),
                            advanced.copy(overs = o, maxPerBowler = mx), toss.picked, opted.picked == 0,
                        )
                        replaceTop("ওপেনার বাছাই") { openers(m) }
                    }
                }
            },
        )
    }

    private fun openers(m: Match): View {
        val batting = if (m.innings.isEmpty()) m.battingFirst else 1 - m.innings[0].batting
        val bat = store.teams[m.teams[batting]].orEmpty()
        val field = store.teams[m.teams[1 - batting]].orEmpty()
        val striker = input("স্ট্রাইকার", suggestions = bat)
        val other = input("নন-স্ট্রাইকার", suggestions = bat)
        val bowler = input("প্রথম বোলার", suggestions = field)
        return column(
            card(text("${m.teams[batting]}: ব্যাটিং", bold = true), striker, other),
            card(text("${m.teams[1 - batting]}: বোলিং", bold = true), bowler),
            button("খেলা শুরু", true) {
                val a = striker.value
                val b = other.value
                val c = bowler.value
                when {
                    a.isEmpty() || b.isEmpty() || c.isEmpty() -> toast("তিনটি নামই দিন")
                    a == b -> toast("দুই ওপেনার একই হতে পারবে না")
                    else -> {
                        m.innings.add(Innings(batting, a, b, c))
                        if (m !in store.matches) store.matches.add(m)
                        store.addPlayer(m.teams[batting], a)
                        store.addPlayer(m.teams[batting], b)
                        store.addPlayer(m.teams[1 - batting], c)
                        store.save()
                        replaceTop(title(m)) { scoring(m) }
                    }
                }
            },
        )
    }

    private fun settingsScreen(): View {
        val overs = number(store.defaults.overs)
        val max = number(store.defaults.maxPerBowler)
        val (view, read) = settingsFields(store.defaults)
        return column(
            card(text("নতুন ম্যাচের ডিফল্ট", bold = true), text("ওভার", 13f, MUTED), overs,
                text("এক বোলার সর্বোচ্চ", 13f, MUTED), max, view),
            button("সেভ করুন", true) {
                val v = read()
                val o = overs.value.toIntOrNull()
                val mx = max.value.toIntOrNull()
                if (v == null || o == null || o < 1 || mx == null || mx < 1) {
                    toast("সংখ্যাগুলো ঠিক করুন")
                } else {
                    store.defaults = v.copy(overs = o, maxPerBowler = mx)
                    store.save()
                    back()
                }
            },
            button("আর্কাইভ করা ম্যাচ") { push("আর্কাইভ") { history(true) } },
            button("ব্যাকআপ ফাইল সেভ করুন") {
                pick(Intent.ACTION_CREATE_DOCUMENT, "application/json", "scorebook-backup.json", SAVE_BACKUP)
            },
            button("ব্যাকআপ থেকে ফিরিয়ে আনুন") {
                confirm("এখনকার সব তথ্য ব্যাকআপের তথ্য দিয়ে বদলে যাবে। এগোবেন?") {
                    pick(Intent.ACTION_OPEN_DOCUMENT, "*/*", null, OPEN_BACKUP)
                }
            },
        )
    }

    private fun pick(action: String, type: String, name: String?, code: Int) {
        val intent = Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType(type)
        if (name != null) intent.putExtra(Intent.EXTRA_TITLE, name)
        startActivityForResult(intent, code)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == DRIVE_AUTH_REQUEST) return drive.onAuthResult(data)
        val uri: Uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        try {
            when (requestCode) {
                SAVE_BACKUP -> contentResolver.openOutputStream(uri)!!.use { it.write(store.export().toByteArray()) }
                OPEN_BACKUP -> {
                    store.load(contentResolver.openInputStream(uri)!!.use { it.readBytes() }.toString(Charsets.UTF_8))
                    store.save()
                }
                SAVE_PDF -> writePdf(pdfMatch ?: return, uri)
            }
            toast("হয়ে গেছে")
            if (requestCode == OPEN_BACKUP) goHome()
        } catch (e: Exception) {
            toast("ফাইলটি পড়া বা লেখা গেল না")
        }
    }

    private fun driveScreen(): View {
        val last = if (drive.lastBackup == 0L) "এখনো হয়নি"
        else SimpleDateFormat("d MMM yyyy, h:mm a", Locale("bn", "BD")).format(Date(drive.lastBackup))
        val account = card(
            text("Google অ্যাকাউন্ট", 13f, MUTED),
            text(drive.email.ifEmpty { "লগইন করা নেই" }, 17f, bold = true),
            text("শেষ ব্যাকআপ: $last", 13f, MUTED),
        )
        if (drive.email.isEmpty()) {
            account.addView(button("Google দিয়ে লগইন", true) { drive.signIn() })
        } else {
            account.addView(button("লগ আউট") {
                confirm("লগ আউট করলে স্বয়ংক্রিয় ব্যাকআপ বন্ধ হবে। এগোবেন?") { drive.signOut() }
            })
        }

        val frequency = spinner(listOf("শুধু আমি চাপলে", "প্রতিদিন", "প্রতি সপ্তাহে", "প্রতি মাসে"))
        frequency.setSelection(drive.frequency)
        frequency.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                drive.frequency = position
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        val wifi = check("শুধু Wi-Fi-তে স্বয়ংক্রিয় ব্যাকআপ", drive.wifiOnly)
        wifi.setOnCheckedChangeListener { _, on -> drive.wifiOnly = on }

        return column(
            account,
            button("এখনই ব্যাকআপ করুন", true) { drive.backup() },
            button("Drive থেকে ফিরিয়ে আনুন") {
                confirm("ফোনের এখনকার সব তথ্য Drive-এর ব্যাকআপ দিয়ে বদলে যাবে। এগোবেন?") { drive.restore() }
            },
            card(
                text("স্বয়ংক্রিয় ব্যাকআপ", 13f, MUTED), frequency, wifi,
                text("প্রথমবার নিজে ব্যাকআপ বা রিস্টোর করার পর চালু হয়। সময় হলে অ্যাপ খোলার সময় ব্যাকআপ নেয়।", 12f, MUTED),
            ),
        )
    }

    // ---------------------------------------------------------------- live scoring

    private fun title(m: Match) = "${m.teams[0]} বনাম ${m.teams[1]}"

    private fun openMatch(m: Match) {
        ticks.fill(false)
        when {
            m.finished -> push("স্কোরকার্ড") { scorecard(m) }
            else -> push(title(m)) { scoring(m) }
        }
    }

    private fun add(m: Match, event: Event) {
        m.innings.last().events.add(event)
        ticks.fill(false)
        store.save()
        render()
    }

    private fun undo(m: Match) {
        val inn = m.innings.last()
        if (inn.events.isEmpty()) {
            if (m.innings.size < 2) return toast("আর কিছু ফেরানোর নেই")
            m.innings.removeAt(m.innings.lastIndex)
        } else {
            val removed = inn.events.removeAt(inn.events.lastIndex)
            // a bowler change is undone together with the ball before it
            if (removed is Event.Bowler && inn.events.isNotEmpty()) inn.events.removeAt(inn.events.lastIndex)
        }
        ticks.fill(false)
        store.save()
        render()
    }

    private fun scoring(m: Match): View {
        val index = m.innings.lastIndex
        val inn = m.innings[index]
        val s = m.state(index)
        val batting = m.teams[inn.batting]
        val target = if (index == 1) m.state(0).runs + 1 else null

        val head = hero(
            text("$batting  •  ${if (index == 0) "১ম" else "২য়"} ইনিংস", 14f, ON_INK_MUTED, true),
            text("${s.runs}/${s.wickets}", 52f, Color.WHITE, true),
            text("ওভার ${s.oversText} / ${m.settings.overs}     রান রেট ${"%.2f".format(s.runRate)}", 14f, ON_INK_MUTED),
        )
        if (target != null) {
            val need = maxOf(0, target - s.runs)
            val left = m.settings.overs * 6 - s.balls
            val rrr = if (left > 0) need * 6.0 / left else 0.0
            val chase = text("$left বলে $need রান দরকার  •  RRR ${"%.2f".format(rrr)}", 14f, Color.WHITE, true)
            chase.background = shape(BALL, 10)
            chase.setPadding(dp(12), dp(8), dp(12), dp(8))
            head.addView(chase, LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(8) })
        }
        val batters = card(tableRow(listOf("ব্যাটার", "R", "B", "4s", "6s", "SR"), true))
        listOf(s.striker to "*", s.nonStriker to "").forEach { (name, mark) ->
            if (name != null) {
                val b = s.bat(name)
                val row = tableRow(listOf(name + mark, "${b.runs}", "${b.balls}", "${b.fours}", "${b.sixes}", "%.0f".format(b.strikeRate)))
                row.setOnClickListener { rename(m, inn.batting, name) }
                batters.addView(row)
            }
        }
        batters.addView(tableRow(listOf("বোলার", "O", "M", "R", "W", "ER"), true))
        (s.bowler ?: s.lastBowler)?.let { name ->
            val b = s.bowl(name)
            val row = tableRow(listOf(name, oversText(b.balls), "${b.maidens}", "${b.runs}", "${b.wickets}", "%.1f".format(b.economy)))
            row.setOnClickListener { rename(m, 1 - inn.batting, name) }
            batters.addView(row)
        }

        val current = s.overs.lastOrNull()?.takeIf { it.legal < 6 }
        val balls = LinearLayout(this)
        current?.labels?.forEach { label ->
            val dot = text(label, 13f, Color.WHITE, true)
            dot.gravity = Gravity.CENTER
            dot.minWidth = dp(36)
            dot.minHeight = dp(36)
            dot.setPadding(dp(8), 0, dp(8), 0)
            dot.background = shape(if ('W' in label && !label.endsWith("Wd")) BALL else if (label == "4" || label == "6") INK_DEEP else MUTED, 18)
            balls.addView(dot, LinearLayout.LayoutParams(WRAP, WRAP).apply { setMargins(0, 0, dp(6), 0) })
        }
        if (current == null || current.labels.isEmpty()) balls.addView(text("এখনো কোনো বল হয়নি", 14f, MUTED))
        val thisOver = HorizontalScrollView(this)
        thisOver.addView(balls)

        val page = column(head, batters, card(text("এই ওভার", 13f, MUTED, true), thisOver))

        val controls = column()
        controls.setBackgroundColor(Color.WHITE)
        controls.elevation = dp(8).toFloat()
        controls.setPadding(dp(10), dp(8), dp(10), dp(8))
        when {
            s.complete && index == 0 -> {
                controls.addView(text("১ম ইনিংস শেষ। টার্গেট ${s.runs + 1}", 16f, INK, true))
                controls.addView(button("২য় ইনিংস শুরু", true) { replaceTop("ওপেনার বাছাই") { openers(m) } })
            }
            s.complete -> {
                controls.addView(text(m.resultText(), 18f, BALL, true))
                controls.addView(button("স্কোরকার্ড দেখুন", true) { replaceTop("স্কোরকার্ড") { scorecard(m) } })
            }
            s.bowler == null -> controls.addView(button("নতুন বোলার বাছুন", true) { newBowler(m, s) })
            else -> controls.addView(pad(m, s))
        }
        controls.addView(row(button("↶ আনডু") { undo(m) }, button("আরও অপশন") { more(m, s) }))
        dock = controls

        page.addView(row(
            button("স্কোরকার্ড") { push("স্কোরকার্ড") { scorecard(m) } },
            button("বিশ্লেষণ") { push("বিশ্লেষণ") { analysis(m) } },
        ))
        return page
    }

    private fun more(m: Match, s: State) {
        val actions = mutableListOf<Pair<String, () -> Unit>>(
            "জুটি" to { partnerships(s) },
            "অতিরিক্ত রান" to { extras(s) },
        )
        if (!s.complete) {
            if (s.bowler != null) {
                actions.add("ব্যাটার অদলবদল" to { add(m, Event.Swap) })
                actions.add("ব্যাটার রিটায়ার" to { retire(m, s) })
            }
            actions.add("পেনাল্টি রান" to { penalty(m) })
            actions.add("ইনিংস শেষ করুন" to { confirm("এই ইনিংস এখানেই শেষ করবেন?") { add(m, Event.End) } })
        }
        AlertDialog.Builder(this)
            .setItems(actions.map { it.first }.toTypedArray()) { _, i -> actions[i].second() }
            .show()
    }

    private fun pad(m: Match, s: State): View {
        val boxes = listOf("ওয়াইড", "নো বল", "বাই", "লেগ বাই", "উইকেট").mapIndexed { i, label ->
            check(label, ticks[i]).also { toggle(it, if (i == 4) BALL else INK) }
        }
        boxes.forEachIndexed { i, box ->
            box.setOnCheckedChangeListener { _, on ->
                ticks[i] = on
                // a delivery cannot be both of these
                val clash = when (i) { 0 -> listOf(1, 2, 3); 1 -> listOf(0); 2 -> listOf(0, 3); 3 -> listOf(0, 2); else -> emptyList() }
                if (on) clash.forEach { boxes[it].isChecked = false }
            }
        }
        fun key(label: String, strong: Boolean, action: () -> Unit) = button(label, strong, action).apply {
            textSize = 22f
            minHeight = dp(56)
            minimumHeight = dp(56)
        }
        fun run(runs: Int) = key("$runs", runs == 4 || runs == 6) { ball(m, s, runs) }
        return column(
            row(boxes[0], boxes[1], boxes[2]),
            row(boxes[3], boxes[4]),
            row(run(0), run(1), run(2), run(3)),
            row(run(4), run(5), run(6), key("…", false) {
                val n = number(7)
                form("কত রান? (ওভারথ্রো সহ)", n) {
                    val v = n.value.toIntOrNull()
                    if (v == null || v !in 0..30) "০ থেকে ৩০ এর মধ্যে লিখুন" else { ball(m, s, v); null }
                }
            }),
        )
    }

    private fun ball(m: Match, s: State, runs: Int) {
        val e = Event.Ball(runs, ticks[0], ticks[1], ticks[2], ticks[3])
        if (ticks[4]) wicket(m, s, e) else record(m, e)
    }

    private fun record(m: Match, event: Event) {
        add(m, event)
        val s = m.state(m.innings.lastIndex)
        if (s.bowler == null && !s.complete) newBowler(m, s)
    }

    /** Names that may come in next: anyone not out and not already at the crease, within the team size. */
    private fun nextError(m: Match, s: State, name: String): String? {
        val b = s.batters[name]
        return when {
            name.isEmpty() -> "নতুন ব্যাটারের নাম দিন"
            name == s.striker || name == s.nonStriker -> "এই ব্যাটার এখন ক্রিজে আছে"
            b?.out != null -> "এই ব্যাটার আগেই আউট হয়েছে"
            b == null && s.batters.size >= m.settings.players -> "সব খেলোয়াড় নেমে গেছে। রিটায়ার করা কারও নাম দিন"
            else -> null
        }
    }

    private fun retiredNames(s: State) = s.batters.values.filter { it.retired }.map { it.name }

    private fun nextInput(m: Match, s: State): android.widget.AutoCompleteTextView {
        val roster = store.teams[m.teams[m.innings.last().batting]].orEmpty()
        return input("নতুন ব্যাটার", suggestions = (retiredNames(s) + roster).distinct().filter { nextError(m, s, it) == null })
    }

    private fun wicket(m: Match, s: State, base: Event.Ball) {
        val allowed = when {
            base.wide -> listOf(Out.RUN_OUT, Out.STUMPED, Out.HIT_WICKET)
            base.noBall || base.bye || base.legBye -> listOf(Out.RUN_OUT)
            else -> Out.values().toList()
        }.filter { base.runs == 0 || it == Out.RUN_OUT }
        if (allowed.isEmpty()) return toast("রান সহ এই ডেলিভারিতে উইকেট হয় না")
        val inn = m.innings.last()
        val batting = m.teams[inn.batting]
        val fielding = m.teams[1 - inn.batting]
        val type = spinner(allowed.map { it.label })
        val who = choices(listOf(s.striker.orEmpty(), s.nonStriker.orEmpty()))
        val fielder = input("কে সাহায্য করল (ক্যাচ/রান আউট/স্ট্যাম্পিং)", suggestions = store.teams[fielding].orEmpty())
        val crossed = check("ব্যাটাররা ক্রস করেছিল")
        val next = nextInput(m, s)
        val lastOne = s.wickets + 1 >= m.settings.players - 1
        val noneLeft = s.batters.size >= m.settings.players && retiredNames(s).isEmpty()
        val target = if (m.innings.size == 2) m.state(0).runs + 1 else null
        val noNext = lastOne || noneLeft || endsInnings(s, m.settings, target, base)
        val body = column(text("কীভাবে আউট", 13f, MUTED), type, text("রান আউট হলে কে", 13f, MUTED), who, fielder, crossed)
        if (!noNext) body.addView(next)
        form("উইকেট", body) {
            val out = allowed[type.selectedItemPosition]
            val helper = fielder.value
            val needsHelper = out == Out.CAUGHT || out == Out.RUN_OUT || out == Out.STUMPED
            val name = if (noNext) "" else next.value
            val problem = if (noNext) null else nextError(m, s, name)
            when {
                needsHelper && helper.isEmpty() -> "ফিল্ডারের নাম দিন"
                problem != null -> problem
                else -> {
                    if (needsHelper) store.addPlayer(fielding, helper)
                    store.addPlayer(batting, name)
                    record(m, base.copy(wicket = Wicket(
                        out, out != Out.RUN_OUT || who.picked == 0, if (needsHelper) helper else "",
                        name, crossed.isChecked,
                    )))
                    null
                }
            }
        }
    }

    private fun retire(m: Match, s: State) {
        val who = choices(listOf(s.striker.orEmpty(), s.nonStriker.orEmpty()))
        val kind = choices(listOf("নট আউট", "আউট"))
        val next = nextInput(m, s)
        form("ব্যাটার রিটায়ার", column(who, kind, next)) {
            val out = kind.picked == 1
            val lastOne = out && s.wickets + 1 >= m.settings.players - 1
            val name = if (lastOne) "" else next.value
            val problem = if (lastOne) null else nextError(m, s, name)
            if (problem == null) {
                store.addPlayer(m.teams[m.innings.last().batting], name)
                add(m, Event.Retire(who.picked == 0, out, name))
            }
            problem
        }
    }

    private fun newBowler(m: Match, s: State) {
        val team = m.teams[1 - m.innings.last().batting]
        fun problem(name: String) = when {
            name.isEmpty() -> "বোলারের নাম দিন"
            name == s.lastBowler -> "পরপর দুই ওভার একই বোলার করতে পারে না"
            (s.bowlers[name]?.balls ?: 0) >= m.settings.maxPerBowler.toLong() * 6 -> "এই বোলারের ওভার শেষ"
            else -> null
        }
        val name = input("বোলার", suggestions = store.teams[team].orEmpty().filter { problem(it) == null })
        form("নতুন বোলার", name) {
            val error = problem(name.value)
            if (error == null) {
                store.addPlayer(team, name.value)
                add(m, Event.Bowler(name.value))
            }
            error
        }
    }

    private fun penalty(m: Match) {
        val n = number(5)
        form("ব্যাটিং দলের পেনাল্টি রান", n) {
            val v = n.value.toIntOrNull()
            if (v == null || v !in 1..30) "১ থেকে ৩০ এর মধ্যে লিখুন" else { add(m, Event.Penalty(v)); null }
        }
    }

    private fun rename(m: Match, side: Int, old: String) {
        val box = input("নতুন নাম", old)
        form("খেলোয়াড়ের নাম বদল", box) {
            val new = box.value
            val used = m.innings.indices.any { i ->
                val s = m.state(i)
                if (m.innings[i].batting == side) new in s.batters else new in s.bowlers
            }
            when {
                new.isEmpty() -> "নাম দিন"
                new == old -> null
                used -> "এই নাম আগেই ব্যবহার হয়েছে"
                else -> {
                    renameInMatch(m, side, old, new)
                    store.addPlayer(m.teams[side], new)
                    store.save()
                    render()
                    null
                }
            }
        }
    }

    private fun renameInMatch(m: Match, side: Int, old: String, new: String) {
        fun swap(n: String) = if (n == old) new else n
        m.innings.forEach { inn ->
            val bats = inn.batting == side
            if (bats) {
                inn.striker = swap(inn.striker)
                inn.nonStriker = swap(inn.nonStriker)
            } else {
                inn.bowler = swap(inn.bowler)
            }
            for (i in inn.events.indices) {
                val e = inn.events[i]
                inn.events[i] = when {
                    e is Event.Bowler && !bats -> Event.Bowler(swap(e.name))
                    e is Event.Retire && bats -> e.copy(next = swap(e.next))
                    e is Event.Ball && e.wicket != null -> {
                        val w = e.wicket
                        e.copy(wicket = if (bats) w.copy(next = swap(w.next)) else w.copy(fielder = swap(w.fielder)))
                    }
                    else -> e
                }
            }
        }
    }

    private fun partnerships(s: State) {
        val body = column()
        s.partnerships.forEachIndexed { i, p ->
            body.addView(text("${i + 1}. ${p.a} ও ${p.b}: ${p.runs} (${p.balls} বল), অতিরিক্ত ${p.extras}"))
        }
        info("জুটি", body)
    }

    private fun extrasLine(s: State) =
        "${s.byes} B, ${s.legByes} LB, ${s.wides} WD, ${s.noBalls} NB, ${s.penalty} P"

    private fun extras(s: State) = info("অতিরিক্ত ${s.extras}", column(text(extrasLine(s))))

    // ---------------------------------------------------------------- scorecard and analysis

    private fun scorecard(m: Match): View {
        val page = column(card(text(title(m), 18f, bold = true), text(m.resultText(), 15f, BALL), text(date(m), 12f, MUTED)))
        m.innings.indices.forEach { i ->
            val s = m.state(i)
            val bat = card(
                text("${m.teams[m.innings[i].batting]}  ${s.runs}/${s.wickets} (${s.oversText})", 18f, bold = true),
                tableRow(listOf("ব্যাটার", "R", "B", "4s", "6s", "SR"), true),
            )
            s.batters.values.forEach { b ->
                bat.addView(tableRow(listOf(b.name, "${b.runs}", "${b.balls}", "${b.fours}", "${b.sixes}", "%.0f".format(b.strikeRate))))
                bat.addView(text(b.out ?: if (b.retired) "রিটায়ার্ড" else "অপরাজিত", 12f, MUTED))
            }
            bat.addView(text("অতিরিক্ত ${s.extras} (${extrasLine(s)})", 14f))
            val bowl = card(tableRow(listOf("বোলার", "O", "M", "R", "W", "ER"), true))
            s.bowlers.values.forEach { b ->
                bowl.addView(tableRow(listOf(b.name, oversText(b.balls), "${b.maidens}", "${b.runs}", "${b.wickets}", "%.1f".format(b.economy))))
            }
            page.addView(bat)
            page.addView(bowl)
            if (s.falls.isNotEmpty()) {
                val falls = card(tableRow(listOf("উইকেট পতন", "স্কোর", "ওভার"), true))
                s.falls.forEach { falls.addView(tableRow(listOf("${it.wicket}. ${it.name}", "${it.score}", oversText(it.balls)))) }
                page.addView(falls)
            }
        }
        page.addView(button("শেয়ার করুন", true) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, m.scorecardText())
            startActivity(Intent.createChooser(send, "স্কোরকার্ড শেয়ার"))
        })
        page.addView(button("কপি করুন") {
            val board = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            board.setPrimaryClip(ClipData.newPlainText("scorecard", m.scorecardText()))
            toast("কপি হয়েছে")
        })
        page.addView(button("PDF সেভ করুন") {
            pdfMatch = m
            pick(Intent.ACTION_CREATE_DOCUMENT, "application/pdf", "scorecard.pdf", SAVE_PDF)
        })
        page.addView(button("বিশ্লেষণ") { push("বিশ্লেষণ") { analysis(m) } })
        if (m.finished) {
            page.addView(button("শেষ বল আনডু করুন") {
                confirm("ম্যাচ আবার চালু হবে। শেষ বলটি বাদ দেবেন?") {
                    replaceTop(title(m)) { scoring(m) }
                    undo(m)
                }
            })
        }
        return page
    }

    private fun writePdf(m: Match, uri: Uri) {
        val doc = PdfDocument()
        val paint = android.graphics.Paint().apply { textSize = 11f }
        m.scorecardText().lines().chunked(50).forEachIndexed { n, lines ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, n + 1).create())
            lines.forEachIndexed { i, line -> page.canvas.drawText(line, 40f, 50f + i * 15f, paint) }
            doc.finishPage(page)
        }
        try {
            contentResolver.openOutputStream(uri)!!.use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    private fun analysis(m: Match): View {
        val colors = listOf(INK, Color.parseColor("#D08A1E"))
        val states = m.innings.indices.map { m.state(it) }
        fun series(value: (List<Over>) -> List<Float>) = states.mapIndexed { i, s ->
            Series(m.teams[m.innings[i].batting], colors[i], value(s.overs), s.overs.map { it.wickets })
        }
        val perOver = series { overs -> overs.map { it.runs.toFloat() } }
        val worm = series { overs ->
            var total = 0
            overs.map { total += it.runs; total.toFloat() }
        }
        val rate = series { overs ->
            var total = 0
            var balls = 0
            overs.map { total += it.runs; balls += it.legal; if (balls == 0) 0f else total * 6f / balls }
        }
        val page = column()
        val legend = card()
        perOver.forEach { legend.addView(text("■ ${it.name}", 15f, it.color, true)) }
        legend.addView(text("লাল বিন্দু মানে ওই ওভারে উইকেট", 12f, MUTED))
        page.addView(legend)
        page.addView(card(text("ওভার প্রতি রান", bold = true), ChartView(this, perOver, true)))
        page.addView(card(text("মোট রান (ওয়ার্ম)", bold = true), ChartView(this, worm, false)))
        page.addView(card(text("রান রেট", bold = true), ChartView(this, rate, false)))
        states.forEachIndexed { i, s ->
            val overs = card(text("${m.teams[m.innings[i].batting]}: ওভার", bold = true))
            s.overs.forEachIndexed { n, o ->
                overs.addView(text("${n + 1}. ${o.bowler}: ${o.labels.joinToString("  ")}  (${o.runs})", 14f))
            }
            page.addView(overs)
        }
        return page
    }

    // ---------------------------------------------------------------- history, teams, players

    private fun history(archived: Boolean): View {
        val page = column()
        val list = store.matches.filter { it.archived == archived }.asReversed()
        if (list.isEmpty()) page.addView(card(text("কোনো ম্যাচ নেই", color = MUTED)))
        list.forEach { m ->
            val box = card(text(title(m), 17f, bold = true), text(m.resultText(), 14f, BALL), text(date(m), 12f, MUTED))
            box.addView(row(
                button("খুলুন") { openMatch(m) },
                button(if (archived) "ফেরত আনুন" else "আর্কাইভ") {
                    m.archived = !archived
                    store.save()
                    render()
                },
                button("মুছুন") {
                    confirm("ম্যাচটি মুছবেন? খেলোয়াড়দের পরিসংখ্যান থেকেও বাদ যাবে।") {
                        store.matches.remove(m)
                        store.save()
                        render()
                    }
                },
            ))
            page.addView(box)
        }
        return page
    }

    private fun teamsScreen(): View {
        val page = column(button("নতুন দল", true) {
            val name = input("দলের নাম")
            form("নতুন দল", name) {
                when {
                    name.value.isEmpty() -> "নাম দিন"
                    name.value in store.teams -> "এই দল আগেই আছে"
                    else -> {
                        store.teams[name.value] = mutableListOf()
                        store.save()
                        render()
                        null
                    }
                }
            }
        })
        store.teams.keys.forEach { team ->
            val played = store.matches.filter { team in it.teams && it.finished }
            val won = played.count { it.winner() == it.teams.indexOf(team) }
            val tied = played.count { it.resultText() == "ম্যাচ টাই" }
            val box = card(
                text(team, 18f, bold = true),
                text("ম্যাচ ${played.size} • জয় $won • হার ${played.size - won - tied} • টাই $tied", 13f, MUTED),
            )
            box.setOnClickListener { push(team) { teamScreen(team) } }
            page.addView(box)
        }
        return page
    }

    private fun teamScreen(team: String): View {
        val page = column(button("খেলোয়াড় যোগ করুন", true) {
            val name = input("খেলোয়াড়ের নাম")
            form("নতুন খেলোয়াড়", name) {
                if (name.value.isEmpty()) "নাম দিন" else {
                    store.addPlayer(team, name.value)
                    store.save()
                    render()
                    null
                }
            }
        })
        store.teams[team].orEmpty().forEach { player ->
            val box = card(text(player, 17f))
            box.setOnClickListener { push(player) { playerScreen(team, player) } }
            page.addView(box)
        }
        page.addView(button("দল মুছুন") {
            confirm("দলটি মুছবেন? আগের ম্যাচগুলো থেকে যাবে।") {
                store.teams.remove(team)
                store.save()
                back()
            }
        })
        return page
    }

    private fun playerScreen(team: String, player: String): View {
        val c = career(store.matches, team, player)
        fun two(a: Int, b: Int, scale: Int = 1) = if (b == 0) "-" else "%.2f".format(a.toDouble() * scale / b)
        fun block(title: String, lines: List<Pair<String, String>>): View {
            val box = card(text(title, 13f, BALL, true))
            lines.forEach { box.addView(tableRow(listOf(it.first, it.second), nameWeight = 2f)) }
            return box
        }
        return column(
            block("ব্যাটিং", listOf(
                "ম্যাচ" to "${c.matches}", "ইনিংস" to "${c.innings}", "নট আউট" to "${c.notOuts}",
                "রান" to "${c.runs}", "সেরা" to if (c.best < 0) "-" else "${c.best}${if (c.bestNotOut) "*" else ""}",
                "গড়" to two(c.runs, c.innings - c.notOuts), "স্ট্রাইক রেট" to two(c.runs, c.balls, 100),
                "৪ / ৬" to "${c.fours} / ${c.sixes}", "৩০ / ৫০ / ১০০" to "${c.thirties} / ${c.fifties} / ${c.hundreds}",
                "ডাক" to "${c.ducks}",
            )),
            block("বোলিং", listOf(
                "ওভার" to oversText(c.bowled), "মেডেন" to "${c.maidens}", "রান" to "${c.conceded}",
                "উইকেট" to "${c.wickets}", "সেরা" to if (c.bestWickets < 0) "-" else "${c.bestWickets}/${c.bestRuns}",
                "ইকোনমি" to two(c.conceded, c.bowled, 6), "গড়" to two(c.conceded, c.wickets),
                "৪ / ৫ উইকেট" to "${c.fourWickets} / ${c.fiveWickets}", "ডট বল" to "${c.dots}",
                "ওয়াইড / নো বল" to "${c.wides} / ${c.noBalls}",
            )),
            block("ফিল্ডিং", listOf("ক্যাচ" to "${c.catches}", "স্ট্যাম্পিং" to "${c.stumpings}", "রান আউট" to "${c.runOuts}")),
            button("দল থেকে বাদ দিন") {
                confirm("$player-কে দল থেকে বাদ দেবেন?") {
                    store.teams[team]?.remove(player)
                    store.save()
                    back()
                }
            },
        )
    }
}

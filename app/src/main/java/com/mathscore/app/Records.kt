package com.mathscore.app

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

fun MainActivity.partnershipPage(m: Match, n: Int): Page = Page("জুটি") {
    val list = m.innings(n).partnerships()
    if (list.isEmpty()) empty(this, R.drawable.empty_stats, "এখনো জুটি হয়নি", "প্রথম বলের পর এখানে দেখা যাবে।")
    else grid(this, listOf(listOf("জুটি", "রান", "বল")) + list.mapIndexed { i, p -> listOf("${bn(i + 1)} নম্বর জুটি", bn(p.first), bn(p.second)) })
}

fun MainActivity.graphPage(m: Match): Page = Page("রান গ্রাফ") {
    val series = (0..m.no).map { n ->
        var total = 0
        listOf(0) + m.innings(n).events.groupBy { it.over }.values.map { o -> total += o.sumOf { it.d.total }; total }
    }
    group(this, "ওভার অনুযায়ী মোট রান") {
        setPadding(dp(12), dp(14), dp(12), dp(14))
        addView(WormView(context, series, m.overs, c), LinearLayout.LayoutParams(-1, dp(240)))
        addView(words("● ${m.teams[0]}", 13f, c.accent, true))
        if (m.no == 1) addView(words("● ${m.teams[1]}", 13f, c.amber, true))
    }
}

fun MainActivity.scorecardPage(m: Match): Page {
    var view = 0
    var inning = m.no
    val actions = listOf(
        Action(R.drawable.ic_chart, "রান গ্রাফ") { go(graphPage(m)) },
        Action(R.drawable.ic_share, "শেয়ার") { share(m) },
    )
    return Page("স্কোরকার্ড", actions) {
        group(this) {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            for (i in 0..m.no) {
                val s = m.innings(i)
                val row = LinearLayout(context)
                row.gravity = Gravity.CENTER_VERTICAL
                row.addView(words(m.teams[i], 17f, c.ink, true), LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(words(bn("${s.total}/${s.wickets}"), 22f, c.ink, true))
                row.addView(words("  ${oversText(s.balls)}", 13f, c.secondary))
                addView(row)
            }
            addView(words(m.status, 14f, c.accent, true).apply { setPadding(0, dp(8), 0, 0) })
            addView(words(m.tossText, 13f, c.secondary))
        }
        segmented(this, listOf("স্কোর", "ওভার", "বল বাই বল", "তথ্য"), view) { view = it; refresh() }
        if (view < 3 && m.no == 1) segmented(this, m.teams, inning) { inning = it; refresh() }
        val s = m.innings(inning)
        val names = m.squads[inning]
        when (view) {
            0 -> inningsCard(this, m, inning)
            1 -> {
                if (s.events.isEmpty()) empty(this, R.drawable.empty_matches, "এখনো কোনো ওভার নেই", "বল হলে এখানে দেখা যাবে।")
                for ((over, balls) in s.events.groupBy { it.over }.entries.reversed()) group(this) {
                    setPadding(dp(16), dp(12), dp(16), dp(12))
                    addView(words("ওভার ${bn(over + 1)} · ${bn(balls.sumOf { it.d.total })} রান", 15f, c.ink, true))
                    val who = balls.map { names[it.batter] }.distinct().joinToString(", ")
                    addView(words("${balls.map { it.d.bowler }.distinct().joinToString(", ")} → $who", 13f, c.secondary).apply { setPadding(0, 0, 0, dp(8)) })
                    addView(ballRow(balls.map { it.d }))
                }
            }
            2 -> {
                if (s.events.isEmpty()) empty(this, R.drawable.empty_matches, "এখনো কোনো বল নেই", "বল হলে এখানে দেখা যাবে।")
                else group(this) { for (e in s.events.asReversed()) ballEntry(this, names, e, "${e.d.bowler} → ${names[e.batter]}") }
            }
            else -> {
                group(this, "ম্যাচ") {
                    entry(this, "তারিখ", value = date(m))
                    entry(this, "ওভার", value = bn(m.overs))
                    entry(this, "খেলোয়াড়", value = bn(m.rules.players))
                }
                for (i in 0..1) group(this, m.teams[i]) {
                    for (p in m.squads[i]) entry(this, p, chevron = true) { go(playerPage(m.teams[i], p)) }
                }
            }
        }
    }
}

fun MainActivity.ballEntry(into: LinearLayout, names: List<String>, e: BallEvent, title: String) {
    val badge = words(e.d.label, 12f, if (e.d.isWicket) WHITE else c.ink, true)
    badge.gravity = Gravity.CENTER
    badge.background = shape(if (e.d.isWicket) c.red else c.fill, 20)
    badge.layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
    val out = e.outBatter?.let { " · আউট: ${names[it]}" } ?: ""
    entry(into, title, "${e.d.result}$out\nস্কোর ${bn("${e.score}/${e.wickets}")}", value = e.number, lead = badge)
}

private fun MainActivity.inningsCard(into: LinearLayout, m: Match, n: Int) {
    val s = m.innings(n)
    val names = m.squads[n]
    val batters = s.bats.entries.toList()
    val bowlers = s.bowls.entries.toList()
    grid(into, listOf(listOf("ব্যাটার", "রান", "বল", "৪", "৬", "SR")) + batters.map { (i, b) ->
        listOf("${names[i]}\n${b.out ?: "অপরাজিত"}", bn(b.runs), bn(b.balls), bn(b.fours), bn(b.sixes), ratio(b.runs, b.balls, 100))
    }, "ব্যাটিং") { go(batterPage(m, n, batters[it].key)) }
    group(into) {
        entry(this, "অতিরিক্ত", extrasText(s), bn(s.extras))
        entry(this, "মোট", "রান রেট ${ratio(s.total, s.balls, 6)} · ${oversText(s.balls)} ওভার", bn("${s.total}/${s.wickets}"))
    }
    if (bowlers.isNotEmpty()) grid(into, listOf(listOf("বোলার", "ওভার", "মে.", "রান", "উই.", "ইকো.")) + bowlers.map { (name, b) ->
        listOf(name, oversText(b.balls), bn(s.maidens(name)), bn(b.runs), bn(b.wickets), ratio(b.runs, b.balls, 6))
    }, "বোলিং") { go(bowlerPage(m, n, bowlers[it].key)) }
    if (s.wickets > 0) grid(into, listOf(listOf("উইকেট পতন", "স্কোর", "ওভার")) + s.events.mapNotNull { e ->
        e.outBatter?.let { listOf(names[it], bn("${e.score}/${e.wickets}"), e.number) }
    })
    val shots = s.events.mapNotNull { e -> e.d.angle?.let { e.d.batRuns to it } }
    group(into) {
        entry(this, "জুটি", chevron = true) { go(partnershipPage(m, n)) }
    }
    if (shots.isNotEmpty()) group(into, "ওয়াগন হুইল") {
        setPadding(0, dp(12), 0, dp(12))
        addView(WheelView(context, shots, c), LinearLayout.LayoutParams(-1, dp(260)))
    }
}

fun MainActivity.batterPage(m: Match, n: Int, index: Int): Page = Page(m.squads[n][index]) {
    val s = m.innings(n)
    val bat = s.bats.getValue(index)
    val faced = s.events.filter { it.batter == index && it.d.type != WIDE }
    stats(this, listOf("রান" to bn(bat.runs), "বল" to bn(bat.balls), "ডট" to bn(faced.count { it.d.batRuns == 0 })))
    group(this) {
        entry(this, bat.out ?: "অপরাজিত", (1..6).joinToString(" · ") { r -> "${bn(r)}×${bn(faced.count { it.d.batRuns == r })}" })
        entry(this, "সব ম্যাচের রেকর্ড", color = c.accent, chevron = true) { go(playerPage(m.teams[n], m.squads[n][index])) }
    }
    if (faced.isNotEmpty()) group(this, "প্রতিটি বল") { for (e in faced) ballEntry(this, m.squads[n], e, "বোলার ${e.d.bowler}") }
}

fun MainActivity.bowlerPage(m: Match, n: Int, name: String): Page = Page(name) {
    val balls = m.innings(n).events.filter { it.d.bowler == name }
    stats(this, listOf("বল" to bn(balls.count { it.d.legal }), "রান" to bn(balls.sumOf { it.d.bowlerRuns }), "উইকেট" to bn(balls.count { it.d.credited })))
    group(this) { entry(this, "সব ম্যাচের রেকর্ড", color = c.accent, chevron = true) { go(playerPage(m.teams[1 - n], name)) } }
    for ((over, list) in balls.groupBy { it.over }) group(this, "ওভার ${bn(over + 1)} · ${bn(list.sumOf { it.d.bowlerRuns })} রান") {
        for (e in list) ballEntry(this, m.squads[n], e, "ব্যাটার ${m.squads[n][e.batter]}")
    }
}

/** তিনটি বড় সংখ্যা পাশাপাশি */
fun MainActivity.stats(into: LinearLayout, items: List<Pair<String, String>>) {
    val row = LinearLayout(this)
    for ((label, value) in items) {
        val box = column()
        box.gravity = Gravity.CENTER
        box.setPadding(dp(4), dp(14), dp(4), dp(14))
        box.background = shape(c.surface, 14, if (c.dark) 0 else c.line)
        box.addView(words(value, 26f, c.ink, true).apply { gravity = Gravity.CENTER })
        box.addView(words(label, 12f, c.secondary).apply { gravity = Gravity.CENTER })
        row.addView(box, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), dp(10)) })
    }
    into.addView(row)
}

fun MainActivity.playerPage(team: String, name: String): Page {
    var view = 0
    return Page(name) {
        val list = playerHistory(matches(), team, name)
        val all = Summary(list)
        val head = column()
        head.gravity = Gravity.CENTER
        head.addView(avatar(name, 76))
        head.addView(words(team, 14f, c.secondary).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(12)) })
        addView(head)
        stats(this, listOf("ম্যাচ" to bn(all.matches), "রান" to bn(all.runs), "উইকেট" to bn(all.wickets)))
        segmented(this, listOf("সারাংশ", "ব্যাটিং", "বোলিং", "প্রতিপক্ষ"), view) { view = it; refresh() }

        fun record(into: LinearLayout, p: PlayerMatch, title: String, value: String) =
            entry(into, "বনাম ${p.opponent}", "$title\n${date(p.m)} · ${p.m.status}", value, chevron = true) { go(scorecardPage(p.m)) }

        when (view) {
            0 -> {
                group(this, "ব্যাটিং") {
                    for ((k, v) in listOf("ইনিংস" to bn(all.innings), "বল" to bn(all.balls), "সর্বোচ্চ" to bn(all.best), "গড়" to ratio(all.runs, all.outs),
                        "স্ট্রাইক রেট" to ratio(all.runs, all.balls, 100), "৪ / ৬" to "${bn(all.fours)} / ${bn(all.sixes)}")) entry(this, k, value = v)
                }
                group(this, "বোলিং") {
                    for ((k, v) in listOf("ওভার" to oversText(all.bowled), "রান দিয়েছেন" to bn(all.given), "ইকোনমি" to ratio(all.given, all.bowled, 6),
                        "গড়" to ratio(all.given, all.wickets))) entry(this, k, value = v)
                }
            }
            1 -> if (list.none { it.bat != null }) empty(this, R.drawable.empty_stats, "ব্যাটিং নেই", "ব্যাট করলে ম্যাচ ধরে দেখা যাবে।")
            else group(this) {
                for (p in list) p.bat?.let { record(this, p, "${bn(it.balls)} বল · ৪: ${bn(it.fours)} · ৬: ${bn(it.sixes)} · ${it.out ?: "অপরাজিত"}", bn(it.runs)) }
            }
            2 -> if (list.none { it.bowl != null }) empty(this, R.drawable.empty_stats, "বোলিং নেই", "বল করলে ম্যাচ ধরে দেখা যাবে।")
            else group(this) {
                for (p in list) p.bowl?.let { record(this, p, "${oversText(it.balls)} ওভার · ${bn(it.runs)} রান", "${bn(it.wickets)} উই.") }
            }
            else -> {
                if (list.isEmpty()) empty(this, R.drawable.empty_stats, "ম্যাচ নেই", "খেললে প্রতিপক্ষ অনুযায়ী দেখা যাবে।")
                for ((opponent, games) in list.groupBy { it.opponent }) {
                    val a = Summary(games)
                    group(this, "বনাম $opponent · ${bn(a.matches)} ম্যাচ") {
                        entry(this, "ব্যাটিং", "${bn(a.balls)} বল · স্ট্রাইক রেট ${ratio(a.runs, a.balls, 100)}", "${bn(a.runs)} রান")
                        entry(this, "বোলিং", "${oversText(a.bowled)} ওভার · ${bn(a.given)} রান", "${bn(a.wickets)} উই.")
                    }
                }
            }
        }
    }
}

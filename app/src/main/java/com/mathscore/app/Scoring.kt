package com.mathscore.app

import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

fun MainActivity.ballRow(balls: List<Delivery>): View {
    val row = LinearLayout(this)
    for (d in balls) {
        val back = if (d.isWicket) c.red else if (d.batRuns >= 6) c.amber else if (d.batRuns >= 4) c.accent else c.fill
        val front = if (d.isWicket || d.batRuns >= 6) WHITE else if (d.batRuns >= 4) c.onAccent else c.ink
        val v = words(d.label, 13f, front, true)
        v.gravity = Gravity.CENTER
        v.minWidth = dp(34)
        v.setPadding(dp(7), 0, dp(7), 0)
        v.background = shape(back, 17)
        row.addView(v, LinearLayout.LayoutParams(-2, dp(34)).apply { rightMargin = dp(7) })
    }
    val scroll = HorizontalScrollView(this)
    scroll.isHorizontalScrollBarEnabled = false
    scroll.addView(row)
    scroll.post { scroll.fullScroll(View.FOCUS_RIGHT) }
    return scroll
}

fun extrasText(s: Innings) = "বাই ${bn(s.byes)} · লেগ বাই ${bn(s.legByes)} · ওয়াইড ${bn(s.wides)} · নো বল ${bn(s.noBalls)} · পেনাল্টি ${bn(s.penalty)}"

fun MainActivity.scoringPage(m: Match): Page {
    var picked: String? = null
    var wheel = prefs.getBoolean("wheel", false)
    var extra = -1 // 0 ওয়াইড, 1 নো বল, 2 বাই, 3 লেগ বাই
    var noBallBye = 0

    fun lastBowler() = m.log[m.no].lastOrNull { it.isBall }?.bowler
    fun currentBowler(s: Innings) = picked ?: if (s.newOver) null else lastBowler()

    fun chooseBowler(then: (String) -> Unit) {
        val s = m.innings(m.no)
        val options = m.squads[1 - m.no].filter { !s.newOver || it != lastBowler() }
        choose("এই ওভার কে করবে?", options) { then(options[it]) }
    }

    fun commit(d: Delivery) {
        m.log[m.no].add(d)
        if (d.isBall) picked = null
        extra = -1
        noBallBye = 0
        save(m)
        refresh()
        val after = m.innings(m.no)
        if (m.over(m.no)) notice(if (m.no == 0) "ইনিংস শেষ" else m.status)
        else if (d.isBall && after.newOver) notice("ওভার শেষ")
    }

    fun direction(d: Delivery) {
        if (!wheel || d.batRuns == 0) return commit(d)
        sheet("শট কোন দিকে গেল?") { dialog ->
            val holder = FrameLayout(context)
            val view = WheelView(context, emptyList(), c) { angle -> dialog.dismiss(); commit(d.copy(angle = angle)) }
            holder.addView(view, FrameLayout.LayoutParams(dp(260), dp(260), Gravity.CENTER))
            addView(holder)
            plainButton(this, "দিক ছাড়াই রাখুন") { dialog.dismiss(); commit(d) }
        }
    }

    fun delivery(runs: Int, who: String): Delivery {
        val type = when (extra) { 0 -> WIDE; 1 -> NOBALL; 2 -> BYE; 3 -> LEGBYE; else -> RUN }
        return Delivery(type, runs, who,
            sub = if (type == NOBALL) noBallBye else 0,
            pen = if (type == WIDE) m.rules.wideRun else if (type == NOBALL) m.rules.noBallRun else 0,
            reball = if (type == WIDE) m.rules.wideReball else m.rules.noBallReball)
    }

    fun withBowler(then: (String) -> Unit) {
        val who = currentBowler(m.innings(m.no))
        if (who != null) then(who) else chooseBowler(then)
    }

    fun tap(runs: Int) {
        if ((extra == 2 || extra == 3) && runs == 0) return notice("বাই হলে অন্তত ১ রান দিন")
        withBowler { direction(delivery(runs, it)) }
    }

    fun wicket() = withBowler { who ->
        val how = when (extra) {
            0 -> listOf("স্টাম্পড", "রান আউট", NS_RUNOUT, "হিট উইকেট")
            1, 2, 3 -> listOf("রান আউট", NS_RUNOUT)
            else -> listOf("বোল্ড", "ক্যাচ", "এলবিডব্লিউ", "স্টাম্পড", "রান আউট", NS_RUNOUT, "হিট উইকেট")
        }
        choose("কীভাবে আউট?", how) { i ->
            if (how[i].startsWith("রান আউট")) choose("আউটের আগে কত রান?", (0..4).map { bn(it) }) { r -> direction(delivery(r, who).copy(how = how[i])) }
            else commit(delivery(0, who).copy(how = how[i]))
        }
    }

    fun retire() {
        val s = m.innings(m.no)
        val names = m.squads[m.no]
        choose("কে অবসর নিচ্ছে?", listOf(names[s.striker], names[s.other])) { who ->
            choose("অবসরের ধরন", listOf(HURT, RETIRED_OUT)) { kind ->
                val free = s.available()
                if (free.isEmpty()) notice("নামার মতো ব্যাটার নেই")
                else choose("নতুন ব্যাটার", free.map { names[it] }) {
                    commit(Delivery(RETIRE, how = if (kind == 0) HURT else RETIRED_OUT, next = free[it], ns = who == 1))
                }
            }
        }
    }

    fun undo() {
        if (m.log[m.no].isEmpty()) return notice("বাতিল করার কিছু নেই")
        val gone = m.log[m.no].removeAt(m.log[m.no].lastIndex)
        picked = null
        save(m)
        refresh()
        notice("বাতিল হয়েছে: ${if (gone.isBall) gone.label else "শেষ পরিবর্তন"}")
    }

    fun moreMenu() {
        sheet("আরও") { dialog ->
            group(this, "রান") {
                for (n in listOf(5, 7, 8)) entry(this, "${bn(n)} রান") { dialog.dismiss(); tap(n) }
                entry(this, "পেনাল্টি ৫ রান") { dialog.dismiss(); commit(Delivery(PENALTY, 5)) }
            }
            group(this, "ব্যাটার") {
                entry(this, "স্ট্রাইক অদলবদল") { dialog.dismiss(); commit(Delivery(SWAP)) }
                entry(this, "রিটায়ার") { dialog.dismiss(); retire() }
            }
            group(this, "তথ্য") {
                val s = m.innings(m.no)
                entry(this, "জুটি", chevron = true) { dialog.dismiss(); go(partnershipPage(m, m.no)) }
                entry(this, "অতিরিক্ত ${bn(s.extras)}", extrasText(s))
                entry(this, "রান গ্রাফ", chevron = true) { dialog.dismiss(); go(graphPage(m)) }
            }
            group(this) {
                toggle(this, "শটের দিক জিজ্ঞেস করুন", wheel) { wheel = it; prefs.edit().putBoolean("wheel", it).apply() }
            }
        }
    }

    val footer: LinearLayout.() -> Unit = {
        if (m.over(m.no)) {
            if (m.no == 0) primaryButton(this, "দ্বিতীয় ইনিংস শুরু করুন") { m.no = 1; picked = null; extra = -1; save(m); refresh() }
            else primaryButton(this, "ফলাফল দেখুন") { replace(scorecardPage(m)) }
            plainButton(this, "শেষ বল বাতিল") { undo() }
        } else {
            val kinds = mutableListOf<Int>()
            if (m.rules.wide) kinds.add(0)
            if (m.rules.noBall) kinds.add(1)
            kinds.add(2)
            kinds.add(3)
            val labels = listOf("ওয়াইড", "নো বল", "বাই", "লেগ বাই")
            chips(this, kinds.map { labels[it] }, { i ->
                val k = kinds[i]
                k == extra || (extra == 1 && ((k == 2 && noBallBye == BYE) || (k == 3 && noBallBye == LEGBYE)))
            }) { i ->
                val k = kinds[i]
                if (extra == 1 && k == 2) noBallBye = if (noBallBye == BYE) 0 else BYE
                else if (extra == 1 && k == 3) noBallBye = if (noBallBye == LEGBYE) 0 else LEGBYE
                else {
                    extra = if (extra == k) -1 else k
                    noBallBye = 0
                }
                refresh()
            }
            val keys = listOf("0", "1", "2", "3", "4", "6", "আউট", "more")
            for (line in keys.chunked(4)) {
                val row = LinearLayout(context)
                for (k in line) {
                    val out = k == "আউট"
                    val back = if (out) c.red else if (k == "4") c.accent else if (k == "6") c.amber else c.surface
                    val front = if (out || k == "6") WHITE else if (k == "4") c.onAccent else c.ink
                    val key: View = if (k == "more") picture(R.drawable.ic_more, c.ink).apply { setPadding(0, dp(16), 0, dp(16)); contentDescription = "আরও অপশন" }
                    else words(if (out) k else bn(k), if (out) 18f else 24f, front, true).apply { gravity = Gravity.CENTER }
                    key.background = touchable(shape(back, 14, if (back == c.surface && !c.dark) c.line else 0))
                    key.setOnClickListener { if (k == "more") moreMenu() else if (out) wicket() else tap(k.toInt()) }
                    row.addView(key, LinearLayout.LayoutParams(0, dp(56), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
                }
                addView(row)
            }
        }
    }

    val actions = listOf(
        Action(R.drawable.ic_undo, "শেষ বল বাতিল") { undo() },
        Action(R.drawable.ic_card, "স্কোরকার্ড") { go(scorecardPage(m)) },
    )
    return Page("${m.teams[0]} বনাম ${m.teams[1]}", actions, footer) {
        val s = m.innings(m.no)
        val names = m.squads[m.no]
        val bowler = currentBowler(s)

        group(this) {
            setPadding(dp(18), dp(14), dp(18), dp(14))
            addView(words("${m.teams[m.no]} · ${if (m.no == 0) "১ম" else "২য়"} ইনিংস", 13f, c.secondary, true))
            val score = LinearLayout(context)
            score.gravity = Gravity.BOTTOM
            score.addView(words(bn("${s.total}/${s.wickets}"), 48f, c.ink, true))
            score.addView(words("   ${oversText(s.balls)} / ${bn(m.overs)} ওভার", 15f, c.secondary).apply { setPadding(0, 0, 0, dp(10)) })
            addView(score)
            val rate = "রান রেট ${ratio(s.total, s.balls, 6)}" + if (m.no == 1 && !m.over(1)) " · দরকার ${ratio(m.target - s.total, m.overs * 6 - s.balls, 6)}" else ""
            addView(words(rate, 13f, c.secondary))
            if (m.no == 1 || m.over(0)) addView(words(m.status, 15f, c.accent, true).apply { setPadding(0, dp(6), 0, 0) })
        }
        grid(this, listOf(listOf("ব্যাটার", "রান", "বল", "৪", "৬", "SR")) + listOf(s.striker, s.other).filter { s.bats[it]?.out == null }.map {
            val b = s.bats.getValue(it)
            listOf(names[it] + if (it == s.striker) "  ●" else "", bn(b.runs), bn(b.balls), bn(b.fours), bn(b.sixes), ratio(b.runs, b.balls, 100))
        })
        if (!m.over(m.no)) group(this) {
            val b = bowler?.let { s.bowls[it] } ?: Bowl()
            val figures = if (bowler == null) "নতুন ওভার শুরু করতে চাপুন" else
                "${oversText(b.balls)} ওভার · ${bn(s.maidens(bowler))} মেডেন · ${bn(b.runs)} রান · ${bn(b.wickets)} উইকেট"
            entry(this, bowler ?: "বোলার বেছে নিন", figures, color = if (bowler == null) c.accent else c.ink, chevron = true) {
                chooseBowler { picked = it; refresh() }
            }
        }
        caption(this, "এই ওভার")
        if (s.thisOver.isEmpty()) addView(words("এখনো কোনো বল হয়নি", 14f, c.secondary).apply { setPadding(dp(4), 0, 0, 0) })
        else addView(ballRow(s.thisOver))
    }
}

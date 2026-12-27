package com.mathscore.app

import android.content.Intent
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import org.json.JSONArray
import org.json.JSONObject

fun MainActivity.matchesPage(): Page {
    var filter = 0
    return Page("ম্যাচ", listOf(Action(R.drawable.ic_plus, "নতুন ম্যাচ") { go(newMatchPage()) })) {
        val all = matches()
        segmented(this, listOf("সব", "চলছে", "শেষ", "আর্কাইভ"), filter) { filter = it; refresh() }
        val list = all.filter {
            when (filter) {
                1 -> !it.archived && !it.finished
                2 -> !it.archived && it.finished
                3 -> it.archived
                else -> !it.archived
            }
        }
        if (list.isEmpty()) {
            empty(this, R.drawable.empty_matches, if (all.isEmpty()) "প্রথম ম্যাচ শুরু করুন" else "এখানে কিছু নেই",
                if (all.isEmpty()) "দুটি দলের নাম দিলেই স্কোর রাখা যাবে।" else "অন্য ভাগে দেখুন।")
        }
        for (m in list) matchCard(this, m)
        if (filter != 3) primaryButton(this, "নতুন ম্যাচ") { go(newMatchPage()) }
    }
}

fun MainActivity.matchCard(into: LinearLayout, m: Match) {
    val tour = read("tournaments").firstOrNull { it.getString("id") == m.tournament }?.getString("name") ?: "প্রীতি ম্যাচ"
    fun open() = go(if (m.finished) scorecardPage(m) else scoringPage(m))
    val box = group(into) {
        setPadding(dp(16), dp(12), dp(16), dp(12))
        val head = LinearLayout(context)
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(words("$tour · ${bn(m.overs)} ওভার · ${date(m)}", 12f, c.secondary), LinearLayout.LayoutParams(0, -2, 1f))
        if (!m.finished) head.addView(words("● চলছে", 12f, c.red, true))
        addView(head)
        for (i in 0..1) {
            val s = m.innings(i)
            val faded = m.winner != null && m.winner != i
            val line = LinearLayout(context)
            line.gravity = Gravity.CENTER_VERTICAL
            line.setPadding(0, dp(8), 0, 0)
            line.addView(avatar(m.teams[i], 28))
            line.addView(words(m.teams[i], 17f, if (faded) c.secondary else c.ink, true).apply { setPadding(dp(10), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
            if (i <= m.no) {
                line.addView(words(bn("${s.total}/${s.wickets}"), 20f, if (faded) c.secondary else c.ink, true))
                line.addView(words("  ${oversText(s.balls)}", 13f, c.secondary))
            }
            addView(line)
        }
        addView(words(m.status, 14f, c.accent).apply { setPadding(0, dp(10), 0, 0) })
    }
    box.background = touchable(shape(c.surface, 14, if (c.dark) 0 else c.line))
    box.setOnClickListener { open() }
    box.setOnLongClickListener { matchMenu(m); true }
    val more = box.getChildAt(0) as LinearLayout
    more.addView(iconButton(R.drawable.ic_more, "ম্যাচের অপশন", c.secondary) { matchMenu(m) }.apply { layoutParams = LinearLayout.LayoutParams(dp(40), dp(32)).apply { marginStart = dp(6) }; setPadding(dp(8), dp(4), dp(8), dp(4)) })
}

fun MainActivity.matchMenu(m: Match) {
    sheet("${m.teams[0]} বনাম ${m.teams[1]}") { dialog ->
        group(this) {
            if (!m.finished) entry(this, "স্কোর চালিয়ে যান") { dialog.dismiss(); go(scoringPage(m)) }
            entry(this, "স্কোরকার্ড") { dialog.dismiss(); go(scorecardPage(m)) }
            entry(this, "শেয়ার করুন") { dialog.dismiss(); share(m) }
            entry(this, if (m.archived) "আর্কাইভ থেকে ফেরান" else "আর্কাইভ করুন") {
                dialog.dismiss()
                m.archived = !m.archived
                save(m)
                refresh()
                notice(if (m.archived) "আর্কাইভে রাখা হয়েছে" else "ফিরিয়ে আনা হয়েছে")
            }
            entry(this, "মুছুন", color = c.red) {
                dialog.dismiss()
                confirm("ম্যাচটি স্থায়ীভাবে মুছবেন?", "ম্যাচ মুছুন") { remove("matches", m.id); refresh(); notice("ম্যাচ মোছা হয়েছে") }
            }
        }
    }
}

/** দল না থাকলে বানায়, খেলোয়াড় কম থাকলে নাম দিয়ে পূরণ করে */
private fun MainActivity.squad(name: String, size: Int): List<String> {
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

fun MainActivity.newMatchPage(): Page {
    val names = arrayOf("", "")
    var overs = prefs.getInt("overs", 10)
    var tossWinner = 0
    var bat = true
    var more = false
    var tournament: String? = null
    var rules = Rules.from(prefs.getString("rules", null)?.let { JSONObject(it) })

    fun start() {
        val h = names[0].trim()
        val v = names[1].trim()
        if (h.isEmpty() || v.isEmpty()) return notice("দুই দলের নাম দিন")
        if (h == v) return notice("দুটি আলাদা দল দিন")
        val pair = listOf(h, v)
        val winner = pair[tossWinner]
        val loser = pair[1 - tossWinner]
        val order = if (bat) listOf(winner, loser) else listOf(loser, winner)
        val m = Match(newId(), tournament, order, order.map { squad(it, rules.players) }, overs)
        m.rules = rules
        m.tossBat = bat
        m.tossWinner = order.indexOf(winner)
        save(m)
        prefs.edit().putInt("overs", overs).putString("rules", rules.json().toString()).apply()
        replace(scoringPage(m))
    }

    return Page("নতুন ম্যাচ", footer = { primaryButton(this, "খেলা শুরু করুন") { start() } }) {
        val saved = read("teams").map { it.getString("name") }
        group(this, "দল") {
            for (i in 0..1) {
                val field = input(this, if (i == 0) "স্বাগতিক দলের নাম" else "সফরকারী দলের নাম", names[i]) { names[i] = it }
                if (saved.isNotEmpty()) entry(this, "সেভ করা দল থেকে নিন", color = c.accent, chevron = true) {
                    choose("দল বেছে নিন", saved) { field.setText(saved[it]) }
                }
            }
        }
        group(this, "ওভার") {
            stepper(this, "ওভার সংখ্যা", overs, 1, 100) { overs = it }
        }
        caption(this, "টস জিতেছে")
        segmented(this, listOf("স্বাগতিক", "সফরকারী"), tossWinner) { tossWinner = it; refresh() }
        plainButton(this, "কয়েন ছুড়ে ঠিক করুন") {
            tossWinner = (0..1).random()
            refresh()
            notice("টস জিতেছে ${if (tossWinner == 0) "স্বাগতিক" else "সফরকারী"} দল")
        }
        caption(this, "সিদ্ধান্ত")
        segmented(this, listOf("আগে ব্যাটিং", "আগে বোলিং"), if (bat) 0 else 1) { bat = it == 0; refresh() }

        val tours = read("tournaments")
        group(this, "আরও") {
            val current = tours.firstOrNull { it.getString("id") == tournament }?.getString("name") ?: "নেই"
            entry(this, "টুর্নামেন্ট", value = current, chevron = true) {
                choose("টুর্নামেন্ট", listOf("নেই") + tours.map { it.getString("name") }) {
                    tournament = if (it == 0) null else tours[it - 1].getString("id")
                    refresh()
                }
            }
            entry(this, "ম্যাচের নিয়ম", value = if (more) "লুকান" else "${bn(rules.players)} জন", chevron = !more) { more = !more; refresh() }
        }
        if (more) {
            group(this) {
                stepper(this, "প্রতি দলে খেলোয়াড়", rules.players, 2, 15) { rules = rules.copy(players = it) }
            }
            group(this, "নো বল") {
                toggle(this, "নো বল গণনা", rules.noBall) { rules = rules.copy(noBall = it) }
                toggle(this, "বলটি আবার হবে", rules.noBallReball) { rules = rules.copy(noBallReball = it) }
                stepper(this, "নো বলের রান", rules.noBallRun, 0, 10) { rules = rules.copy(noBallRun = it) }
            }
            group(this, "ওয়াইড") {
                toggle(this, "ওয়াইড গণনা", rules.wide) { rules = rules.copy(wide = it) }
                toggle(this, "বলটি আবার হবে", rules.wideReball) { rules = rules.copy(wideReball = it) }
                stepper(this, "ওয়াইডের রান", rules.wideRun, 0, 10) { rules = rules.copy(wideRun = it) }
            }
        }
    }
}

fun MainActivity.share(m: Match) {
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

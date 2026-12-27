package com.mathscore.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.widget.LinearLayout
import org.json.JSONArray
import org.json.JSONObject

fun MainActivity.teamsPage(): Page = Page("দল", listOf(Action(R.drawable.ic_plus, "দল যোগ করুন") { go(teamEditor(null)) })) {
    val teams = read("teams")
    val all = matches()
    if (teams.isEmpty()) {
        empty(this, R.drawable.empty_team, "কোনো দল নেই", "দল আর খেলোয়াড়ের নাম একবার দিলেই হবে।")
        primaryButton(this, "দল যোগ করুন") { go(teamEditor(null)) }
    } else group(this) {
        for (t in teams) {
            val name = t.getString("name")
            val played = all.filter { name in it.teams }
            val done = played.filter { it.finished && it.winner != null }
            val won = done.count { it.teams[it.winner!!] == name }
            entry(this, name, "ম্যাচ ${bn(played.size)} · জয় ${bn(won)} · হার ${bn(done.size - won)}", lead = avatar(name), chevron = true) { go(teamPage(t.getString("id"))) }
        }
    }
}

fun MainActivity.teamPage(id: String): Page = Page("দলের বিবরণ") {
    val t = read("teams").firstOrNull { it.getString("id") == id }
    if (t != null) {
        val name = t.getString("name")
        group(this) { entry(this, name, "${bn(t.getJSONArray("players").length())} জন খেলোয়াড়", lead = avatar(name, 52)) }
        group(this, "খেলোয়াড়") {
            for (p in t.getJSONArray("players").strings()) entry(this, p, lead = avatar(p, 32), chevron = true) { go(playerPage(name, p)) }
        }
        primaryButton(this, "দল বদলান") { go(teamEditor(t)) }
        plainButton(this, "দল মুছুন", c.red) {
            confirm("“$name” মুছবেন? আগের ম্যাচ থাকবে।", "দল মুছুন") { remove("teams", id); back(); notice("দল মোছা হয়েছে") }
        }
    }
}

fun MainActivity.teamEditor(team: JSONObject?): Page {
    var name = team?.getString("name") ?: ""
    var players = team?.getJSONArray("players")?.strings()?.joinToString("\n") ?: ""
    fun saveTeam() {
        val n = name.trim()
        val list = players.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (n.isEmpty()) return notice("দলের নাম দিন")
        if (list.size !in 2..15) return notice("২ থেকে ১৫ জন খেলোয়াড় দিন")
        if (list.distinct().size != list.size) return notice("একই নাম দুবার আছে")
        put("teams", JSONObject().put("id", team?.getString("id") ?: newId()).put("name", n).put("players", JSONArray(list)))
        back()
        notice("দল সেভ হয়েছে")
    }
    return Page(if (team == null) "নতুন দল" else "দল বদলান", footer = { primaryButton(this, "সেভ করুন") { saveTeam() } }) {
        group(this, "দলের নাম") { input(this, "যেমন: ঢাকা টাইগার্স", name) { name = it } }
        group(this, "খেলোয়াড় · প্রতি লাইনে একজন, ব্যাটিং ক্রমে") { input(this, "রাকিব\nতানভীর", players, 8) { players = it } }
    }
}

fun MainActivity.tournamentsPage(): Page {
    fun create() {
        var name = ""
        sheet("নতুন টুর্নামেন্ট") { dialog ->
            group(this) { input(this, "টুর্নামেন্টের নাম", "") { name = it } }
            primaryButton(this, "তৈরি করুন") {
                if (name.trim().isEmpty()) notice("একটি নাম দিন")
                else {
                    put("tournaments", JSONObject().put("id", newId()).put("name", name.trim()))
                    dialog.dismiss()
                    refresh()
                }
            }
        }
    }
    return Page("টুর্নামেন্ট", listOf(Action(R.drawable.ic_plus, "টুর্নামেন্ট তৈরি") { create() })) {
        val tours = read("tournaments")
        val all = matches()
        if (tours.isEmpty()) {
            empty(this, R.drawable.empty_trophy, "কোনো টুর্নামেন্ট নেই", "তৈরি করে ম্যাচ যোগ করুন, পয়েন্ট টেবিল নিজেই হবে।")
            primaryButton(this, "টুর্নামেন্ট তৈরি") { create() }
        } else group(this) {
            for (t in tours) entry(this, t.getString("name"), "${bn(all.count { it.tournament == t.getString("id") })}টি ম্যাচ", chevron = true) { go(pointsPage(t)) }
        }
    }
}

private fun MainActivity.pointsPage(t: JSONObject): Page = Page(t.getString("name")) {
    val list = matches().filter { it.tournament == t.getString("id") }
    val rows = pointsTable(list)
    if (rows.isNotEmpty()) grid(this, listOf(listOf("দল", "ম্যা", "জ", "হা", "পয়েন্ট", "NRR")) + rows.map {
        listOf(it.name, bn(it.played), bn(it.won), bn(it.lost), bn(it.points), bn(String.format(java.util.Locale.US, "%.2f", it.nrr)))
    }, "পয়েন্ট টেবিল")
    if (list.isEmpty()) empty(this, R.drawable.empty_trophy, "ম্যাচ যোগ হয়নি", "নতুন ম্যাচের সময় এই টুর্নামেন্ট বেছে নিন।")
    for (m in list) matchCard(this, m)
    primaryButton(this, "নতুন ম্যাচ") { go(newMatchPage()) }
}

fun MainActivity.statsPage(): Page {
    var bowling = false
    return Page("পরিসংখ্যান") {
        val all = matches()
        segmented(this, listOf("ব্যাটিং", "বোলিং"), if (bowling) 1 else 0) { bowling = it == 1; refresh() }
        val players = all.flatMap { m -> (0..1).flatMap { i -> m.squads[i].map { m.teams[i] to it } } }.distinct()
        val list = players.map { it to Summary(playerHistory(all, it.first, it.second)) }
            .filter { if (bowling) it.second.bowled > 0 else it.second.balls > 0 }
            .sortedByDescending { if (bowling) it.second.wickets else it.second.runs }.take(50)
        if (list.isEmpty()) empty(this, R.drawable.empty_stats, "এখনো হিসাব নেই", "ম্যাচ খেললে সেরা খেলোয়াড় এখানে আসবে।")
        else group(this, if (bowling) "সবচেয়ে বেশি উইকেট" else "সবচেয়ে বেশি রান") {
            list.forEachIndexed { i, (who, sum) ->
                entry(this, who.second, "${bn(i + 1)} · ${who.first} · ${bn(sum.matches)} ম্যাচ", bn(if (bowling) sum.wickets else sum.runs),
                    lead = avatar(who.second), chevron = true) { go(playerPage(who.first, who.second)) }
            }
        }
    }
}

private val KEYS = listOf("teams", "tournaments", "matches")

fun MainActivity.settingsPage(): Page = Page("সেটিংস") {
    caption(this, "চেহারা")
    segmented(this, listOf("ফোনের মতো", "লাইট", "ডার্ক"), themeChoice) { if (it != themeChoice) themeChoice = it }
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    group(this, "ডেটা") {
        entry(this, "ব্যাকআপ কপি করুন", "সব দল ও ম্যাচ ক্লিপবোর্ডে যাবে", chevron = true) {
            val all = JSONObject()
            for (k in KEYS) all.put(k, JSONArray(read(k)))
            clipboard.setPrimaryClip(ClipData.newPlainText("mathscore", all.toString()))
            notice("কপি হয়েছে। কোথাও পেস্ট করে রাখুন।")
        }
        entry(this, "ব্যাকআপ ফিরিয়ে আনুন", "কপি করা লেখা থেকে", chevron = true) {
            confirm("এখনকার সব ডেটা বদলে যাবে।", "ফিরিয়ে আনুন") {
                try {
                    val j = JSONObject(clipboard.primaryClip?.getItemAt(0)?.text.toString())
                    val lists = KEYS.associateWith { j.getJSONArray(it).objects() }
                    lists.getValue("matches").forEach { Match.from(it) }
                    lists.forEach { write(it.key, it.value) }
                    notice("ডেটা ফিরেছে")
                } catch (e: Exception) {
                    notice("ক্লিপবোর্ডে সঠিক ব্যাকআপ নেই। আগে ব্যাকআপ কপি করুন।")
                }
            }
        }
    }
    val about = column()
    about.gravity = android.view.Gravity.CENTER
    about.setPadding(0, dp(32), 0, dp(8))
    about.addView(logo(44))
    about.addView(words("মাঠস্কোর ${bn("6.0")}", 13f, c.secondary).apply { gravity = android.view.Gravity.CENTER; setPadding(0, dp(8), 0, 0) })
    about.addView(words("ডেটা শুধু আপনার ফোনে থাকে", 12f, c.secondary).apply { gravity = android.view.Gravity.CENTER })
    addView(about)
}

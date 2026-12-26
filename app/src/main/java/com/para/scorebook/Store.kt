package com.para.scorebook

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** All data lives in one JSON file in private storage; the same format is used for backup. */
class Store(context: Context) {
    private val file = File(context.filesDir, "data.json")
    var defaults = Settings()
    val matches = mutableListOf<Match>()
    val teams = LinkedHashMap<String, MutableList<String>>()

    init {
        if (file.exists()) {
            try {
                load(file.readText())
            } catch (e: Exception) {
                // keep the unreadable file for recovery instead of overwriting it
                file.copyTo(File(context.filesDir, "data.broken.json"), overwrite = true)
            }
        }
    }

    fun save() {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(export())
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    fun addPlayer(team: String, name: String) {
        val list = teams.getOrPut(team) { mutableListOf() }
        if (name.isNotEmpty() && name !in list) list.add(name)
    }

    fun export(): String = JSONObject()
        .put("defaults", settingsJson(defaults))
        .put("teams", JSONObject().also { o -> teams.forEach { (k, v) -> o.put(k, JSONArray(v)) } })
        .put("matches", JSONArray().also { a -> matches.forEach { a.put(matchJson(it)) } })
        .toString()

    /** Parses fully before replacing anything, so a bad backup leaves current data untouched. */
    fun load(text: String) {
        val root = JSONObject(text)
        val newDefaults = settings(root.getJSONObject("defaults"))
        val newTeams = LinkedHashMap<String, MutableList<String>>()
        val t = root.getJSONObject("teams")
        t.keys().forEach { k ->
            val a = t.getJSONArray(k)
            newTeams[k] = MutableList(a.length()) { a.getString(it) }
        }
        val a = root.getJSONArray("matches")
        val newMatches = List(a.length()) { match(a.getJSONObject(it)) }
        defaults = newDefaults
        teams.clear()
        teams.putAll(newTeams)
        matches.clear()
        matches.addAll(newMatches)
    }

    private fun settingsJson(s: Settings) = JSONObject()
        .put("overs", s.overs).put("max", s.maxPerBowler).put("players", s.players)
        .put("wide", s.wideRun).put("nb", s.noBallRun).put("reball", s.reBall)

    private fun settings(o: JSONObject) = Settings(
        o.getInt("overs"), o.getInt("max"), o.getInt("players"),
        o.getInt("wide"), o.getInt("nb"), o.getBoolean("reball"),
    )

    private fun matchJson(m: Match) = JSONObject()
        .put("id", m.id).put("date", m.date).put("teams", JSONArray(m.teams))
        .put("settings", settingsJson(m.settings)).put("toss", m.tossWinner).put("bat", m.optedBat)
        .put("archived", m.archived)
        .put("innings", JSONArray().also { a ->
            m.innings.forEach { i ->
                a.put(
                    JSONObject().put("batting", i.batting).put("s", i.striker).put("ns", i.nonStriker)
                        .put("bowler", i.bowler)
                        .put("events", JSONArray().also { ev -> i.events.forEach { ev.put(eventJson(it)) } })
                )
            }
        })

    private fun match(o: JSONObject): Match {
        val teams = o.getJSONArray("teams")
        val m = Match(
            o.getString("id"), o.getLong("date"), listOf(teams.getString(0), teams.getString(1)),
            settings(o.getJSONObject("settings")), o.getInt("toss"), o.getBoolean("bat"),
            archived = o.optBoolean("archived"),
        )
        val a = o.getJSONArray("innings")
        for (n in 0 until a.length()) {
            val i = a.getJSONObject(n)
            val ev = i.getJSONArray("events")
            m.innings.add(
                Innings(
                    i.getInt("batting"), i.getString("s"), i.getString("ns"), i.getString("bowler"),
                    MutableList(ev.length()) { event(ev.getJSONObject(it)) },
                )
            )
        }
        return m
    }

    private fun eventJson(e: Event): JSONObject = when (e) {
        is Event.Ball -> JSONObject().put("t", "ball").put("r", e.runs).put("wd", e.wide).put("nb", e.noBall)
            .put("b", e.bye).put("lb", e.legBye).also { o ->
                e.wicket?.let {
                    o.put("w", JSONObject().put("type", it.type.name).put("striker", it.strikerOut)
                        .put("fielder", it.fielder).put("next", it.next).put("crossed", it.crossed))
                }
            }
        is Event.Bowler -> JSONObject().put("t", "bowler").put("name", e.name)
        is Event.Retire -> JSONObject().put("t", "retire").put("striker", e.strikerOut)
            .put("out", e.out).put("next", e.next)
        is Event.Swap -> JSONObject().put("t", "swap")
        is Event.Penalty -> JSONObject().put("t", "penalty").put("r", e.runs)
        is Event.End -> JSONObject().put("t", "end")
    }

    private fun event(o: JSONObject): Event = when (o.getString("t")) {
        "ball" -> {
            val w = o.optJSONObject("w")
            Event.Ball(
                o.getInt("r"), o.getBoolean("wd"), o.getBoolean("nb"), o.getBoolean("b"), o.getBoolean("lb"),
                if (w == null) null else Wicket(
                    Out.valueOf(w.getString("type")), w.getBoolean("striker"), w.getString("fielder"),
                    w.getString("next"), w.getBoolean("crossed"),
                ),
            )
        }
        "bowler" -> Event.Bowler(o.getString("name"))
        "retire" -> Event.Retire(o.getBoolean("striker"), o.getBoolean("out"), o.getString("next"))
        "swap" -> Event.Swap
        "penalty" -> Event.Penalty(o.getInt("r"))
        "end" -> Event.End
        else -> throw IllegalArgumentException("unknown event")
    }
}

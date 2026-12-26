package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONArray

// কে কখন কী বদলেছে তার খাতা (এই ফোনের ভেতরে)
fun audit(history: SharedPreferences, what: String) {
    val time = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())
    history.edit().putString("log", "$time $what\n" + history.getString("log", "")).apply()
}

// খেলোয়াড়ের নামের ভুল সব পুরোনো ম্যাচে ঠিক করা, আর পরিবর্তনের খাতা
@Composable
fun Corrections(history: SharedPreferences, changed: () -> Unit) {
    var team by remember { mutableStateOf("") }
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var showLog by remember { mutableStateOf(false) }
    Text("নাম সংশোধন", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(team, { team = it }, label = { Text("দলের নাম") })
    OutlinedTextField(old, { old = it }, label = { Text("ভুল নাম") })
    OutlinedTextField(new, { new = it.replace("\n", "").replace(",", "") }, label = { Text("সঠিক নাম") })
    Button({
        val all = JSONArray(history.getString("all", "[]"))
        var count = 0
        for (i in 0 until all.length()) {
            val o = all.getJSONObject(i)
            val side = o.getString("teams").split("\n").indexOf(team.trim())
            if (side < 0) continue
            val key = if (side == 0) "a" else "b"
            val squad = o.getString(key).split("\n")
            // একই ম্যাচে দুজনের এক নাম হয়ে গেলে বদলানো হয় না
            if (old.trim() in squad && new.trim() !in squad) {
                o.put(key, squad.joinToString("\n") { if (it == old.trim()) new.trim() else it })
                count++
            }
        }
        if (count > 0) {
            history.edit().putString("all", all.toString()).apply()
            audit(history, "$team: $old থেকে $new ($count ম্যাচ)")
            changed()
        }
        message = "$count টি ম্যাচে বদলানো হয়েছে"
    }, enabled = team.isNotBlank() && old.isNotBlank() && new.isNotBlank()) { Text("নাম ঠিক করুন") }
    Text(message)
    TextButton({ showLog = !showLog }) { Text("পরিবর্তনের খাতা") }
    if (showLog) Text(history.getString("log", "")!!.ifEmpty { "এখনো কিছু নেই" })
}

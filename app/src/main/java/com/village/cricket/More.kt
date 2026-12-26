package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
private fun Input(label: String, value: String, change: (String) -> Unit) =
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) })

// আগাম ম্যাচ সূচি, খেলোয়াড় প্রোফাইল ও নিয়ম
@Composable
fun More(prefs: SharedPreferences, busy: Boolean, start: (Match, String) -> Unit) {
    var plans by remember { mutableStateOf(prefs.getString("plans", "[]")!!) }
    val fields = remember { mutableStateMapOf<String, String>() }
    fun names(s: String) = s.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    fun keep(a: JSONArray) { plans = a.toString(); prefs.edit().putString("plans", plans).apply() }

    Text("আগাম ম্যাচ", style = MaterialTheme.typography.titleLarge)
    listOf("প্রথম দল", "প্রথম দলের খেলোয়াড় (কমা দিয়ে)", "দ্বিতীয় দল", "দ্বিতীয় দলের খেলোয়াড় (কমা দিয়ে)", "ওভার", "তারিখ ও সময়", "মাঠ")
        .forEach { key -> Input(key, fields[key] ?: "") { fields[key] = it } }
    val grounds = JSONArray(prefs.getString("directory", "[]"))
    for (i in 0 until grounds.length()) {
        val g = grounds.getJSONArray(i)
        if (g.getString(0) == "মাঠ") FilterChip(fields["মাঠ"] == g.getString(1), { fields["মাঠ"] = g.getString(1) }, { Text(g.getString(1)) })
    }
    val v = listOf("প্রথম দল", "প্রথম দলের খেলোয়াড় (কমা দিয়ে)", "দ্বিতীয় দল", "দ্বিতীয় দলের খেলোয়াড় (কমা দিয়ে)", "ওভার", "তারিখ ও সময়", "মাঠ").map { (fields[it] ?: "").trim() }
    val ready = v[0].isNotEmpty() && v[2].isNotEmpty() && v[0] != v[2] && names(v[1]).size >= 2 && names(v[3]).size >= 2 && (v[4].toIntOrNull() ?: 0) > 0
    Button({ keep(JSONArray(plans).put(JSONArray(v))); fields.clear() }, enabled = ready) { Text("সূচিতে রাখুন") }
    val list = JSONArray(plans)
    for (i in 0 until list.length()) {
        val p = list.getJSONArray(i)
        Text("${p.getString(0)} বনাম ${p.getString(2)}, ${p.getString(5)} ${p.getString(6)}")
        TextButton({
            val match = Match(listOf(p.getString(0), p.getString(2)), listOf(names(p.getString(1)), names(p.getString(3))), p.getString(4).toInt())
            val info = JSONObject().put("মাঠ", p.getString(6)).toString()
            list.remove(i); keep(list); start(match, info)
        }, enabled = !busy) { Text("এই ম্যাচ শুরু করুন") }
        TextButton({ val a = JSONArray(plans); a.remove(i); keep(a) }) { Text("সূচি থেকে মুছুন") }
    }

    Text("খেলোয়াড় প্রোফাইল", style = MaterialTheme.typography.titleLarge)
    var player by remember { mutableStateOf("") }
    Input("খেলোয়াড়ের নাম", player) { player = it }
    if (player.isNotBlank()) listOf("ব্যাটিং স্টাইল", "বোলিং স্টাইল", "গ্রাম বা ঠিকানা").forEach { label ->
        val key = "p:${player.trim()}:$label"
        var text by remember(key) { mutableStateOf(prefs.getString(key, "")!!) }
        Input(label, text) { text = it; prefs.edit().putString(key, it).apply() }
    }

    PinSettings(LocalContext.current.getSharedPreferences("app", 0))

    if (player.isNotBlank()) {
        val key = "p:${player.trim()}:rating"
        var stars by remember(key) { mutableIntStateOf(prefs.getInt(key, 0)) }
        Text("${player.trim()} এর রেটিং")
        (1..5).forEach { n -> TextButton({ stars = n; prefs.edit().putInt(key, n).apply() }) { Text("★".repeat(n) + if (stars == n) " (বাছাই করা)" else "") } }
    }

    if (player.isNotBlank()) {
        Photos(prefs, "p:${player.trim()}:photo", "প্রোফাইল ছবি")
        val key = "p:${player.trim()}:awards"
        var awards by remember(key) { mutableStateOf(prefs.getString(key, "")!!) }
        Input("পাওয়া পুরস্কার", awards) { awards = it; prefs.edit().putString(key, it).apply() }
    }

    Text("ম্যাচের ছবি", style = MaterialTheme.typography.titleLarge)
    Photos(prefs, "matchPhotos", "ম্যাচের ছবি", single = false)

    if (player.isNotBlank()) {
        val key = "p:${player.trim()}"
        var cheers by remember(key) { mutableIntStateOf(prefs.getInt("$key:cheer", 0)) }
        TextButton({ cheers++; prefs.edit().putInt("$key:cheer", cheers).apply() }) { Text("উৎসাহ দিন 👏 $cheers") }
        var note by remember(key) { mutableStateOf(prefs.getString("$key:feedback", "")!!) }
        Input("খেলোয়াড় সম্পর্কে মতামত", note) { note = it; prefs.edit().putString("$key:feedback", it).apply() }
    }

    Board(prefs)

    Poll(prefs)

    Directory(prefs)

    Quiz()

    Text("খেলার নিয়ম", style = MaterialTheme.typography.titleLarge)
    Text("আকাশে বাউন্ডারি পার হলে ব্যাটার আউট (স্কোরিং পাতায় বন্ধ করা যায়)। গড়িয়ে বাউন্ডারিতে ২ বা ৪ রান। ওয়াইড ও নো বলে ১ অতিরিক্ত রান, এবং বলটি আবার করতে হয়।")
}

package com.village.cricket

import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray

// খবর ও খোঁজ: এই ফোনে থাকে, শেয়ার করে অন্যদের পাঠানো যায়
@Composable
fun Board(prefs: SharedPreferences) {
    val kinds = listOf("খবর", "দল খুঁজছি", "খেলোয়াড় চাই", "প্রতিপক্ষ চাই", "ম্যাচের সুযোগ")
    var kind by remember { mutableStateOf(kinds[0]) }
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(prefs.getString("board", "[]")!!) }
    fun keep(a: JSONArray) { saved = a.toString(); prefs.edit().putString("board", saved).apply() }
    val context = LocalContext.current
    Text("নোটিশ বোর্ড", style = MaterialTheme.typography.titleLarge)
    Column { kinds.forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k) }) } }
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("লেখা ও যোগাযোগ") })
    Button({ keep(JSONArray(saved).put("$kind: ${text.trim()}")); text = "" }, enabled = text.isNotBlank()) { Text("পোস্ট রাখুন") }
    val list = JSONArray(saved)
    for (i in list.length() - 1 downTo 0) {
        val post = list.getString(i)
        Text(post)
        Row {
            TextButton({
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, post)
                context.startActivity(Intent.createChooser(send, "পোস্ট শেয়ার"))
            }) { Text("শেয়ার") }
            TextButton({ val a = JSONArray(saved); a.remove(i); keep(a) }) { Text("মুছুন") }
        }
    }
}

// ওয়াগন হুইল: শট কোন দিকে গেল
@Composable
fun WagonWheel(store: SharedPreferences, batter: String) {
    val directions = listOf("সোজা", "মিড অন", "মিড উইকেট", "ফাইন লেগ", "পেছনে", "থার্ড ম্যান", "পয়েন্ট", "কভার")
    var log by remember { mutableStateOf(store.getString("wheel", "")!!) }
    var show by remember { mutableStateOf(false) }
    fun keep(s: String) { log = s; store.edit().putString("wheel", s).apply() }
    TextButton({ show = !show }) { Text("ওয়াগন হুইল") }
    if (!show) return
    Text("$batter এর শট কোন দিকে গেল (ডানহাতি ব্যাটার ধরে)")
    directions.chunked(2).forEachIndexed { row, pair ->
        Row { pair.forEachIndexed { n, d -> TextButton({ keep(log + "${row * 2 + n}\n") }) { Text(d) } } }
    }
    val shots = log.lines().mapNotNull { it.toIntOrNull() }
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(220.dp)) {
        drawCircle(color.copy(alpha = 0.12f))
        shots.forEachIndexed { i, d ->
            // একই দিকের শটগুলো সামান্য ছড়িয়ে আঁকা হয়
            val angle = Math.toRadians(d * -45.0 - 90 + (i % 5 - 2) * 4)
            val r = size.width / 2
            drawLine(color, center, center + Offset((r * Math.cos(angle)).toFloat(), (r * Math.sin(angle)).toFloat()), strokeWidth = 3f)
        }
    }
    directions.forEachIndexed { i, d -> if (i in shots) Text("$d: ${shots.count { it == i }}") }
    TextButton({ keep(shots.dropLast(1).joinToString("") { "$it\n" }) }) { Text("শেষ শট মুছুন") }
}

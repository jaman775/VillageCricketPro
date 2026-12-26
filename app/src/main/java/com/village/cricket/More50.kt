package com.village.cricket

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun QuickActions(go: (String) -> Unit) {
    Row {
        listOf("match" to "দ্রুত ম্যাচ", "tour" to "টুর্নামেন্ট", "records" to "ফলাফল").forEach { (key, label) ->
            TextButton({ go(key) }) { Text(label) }
        }
    }
}

@Composable
fun VoiceButton(heard: (String) -> Unit) {
    val launcher = rememberLauncherForActivityResult(StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(heard)
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    TextButton({
        val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        runCatching { launcher.launch(ask) }
            .onFailure { android.widget.Toast.makeText(context, "এই ফোনে ভয়েস সার্চ নেই", 1).show() }
    }) { Text("মুখে বলে খুঁজুন") }
}

// উজ্জ্বলতা ও ছায়া দিয়ে ত্রিমাত্রিক দেখতে ব্যাজ
@Composable
fun Medals(names: List<String>) {
    names.forEach { n ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) {
                val r = size.minDimension * 0.44f
                drawCircle(Color(0x55000000), r, center + Offset(3f, 5f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B0), Color(0xFFD4A017), Color(0xFF7A5200)),
                    center = center - Offset(r / 3, r / 3), radius = r * 1.6f), r)
                drawCircle(Color(0x66FFFFFF), r * 0.22f, center - Offset(r / 3, r / 3))
            }
            Text("  $n")
        }
    }
}

// এই ফোনের টুর্নামেন্টগুলোর ক্রম ও খোঁজ
@Composable
fun TourRankings(history: SharedPreferences) {
    var show by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    TextButton({ show = !show }) { Text("টুর্নামেন্ট, আয়োজক ও শহরের ক্রম") }
    if (!show) return
    OutlinedTextField(query, { query = it }, label = { Text("টুর্নামেন্ট, আয়োজক বা স্থান খুঁজুন") })
    val all = JSONArray(history.getString("all", "[]"))
    val count = (0 until all.length()).map { all.getJSONObject(it).optString("tour") }.groupingBy { it }.eachCount()
    val tours = history.all.keys.filter { it.startsWith("tourmeta:") }
        .map { it.removePrefix("tourmeta:") to JSONObject(history.getString(it, "{}")!!) }
    fun matches(id: String) = count[id] ?: 0
    tours.filter { (_, o) -> listOf("name", "organizer", "city").any { o.optString(it).contains(query.trim(), true) } }
        .sortedByDescending { matches(it.first) }.forEachIndexed { i, (id, o) ->
            Text("${i + 1}. ${o.optString("name")}: ${matches(id)} ম্যাচ। আয়োজক ${o.optString("organizer")}, স্থান ${o.optString("city")}। সূচি স্কোর ${early(id, o.optString("start"))}")
        }
    listOf("organizer" to "আয়োজকের ক্রম", "city" to "স্থানভিত্তিক ক্রম").forEach { (key, title) ->
        Text(title, style = MaterialTheme.typography.titleMedium)
        tours.filter { it.second.optString(key).isNotBlank() }.groupBy { it.second.optString(key).trim() }
            .map { (n, list) -> n to list.sumOf { matches(it.first) } }.sortedByDescending { it.second }
            .forEachIndexed { i, (n, m) -> Text("${i + 1}. $n: $m ম্যাচ") }
    }
}

// শুরুর কত দিন আগে সূচি তৈরি হয়েছে: প্রতি দিনে ১০, সর্বোচ্চ ১০০
private fun early(id: String, start: String): String {
    val date = runCatching { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(start.trim()) }.getOrNull() ?: return "তারিখ নেই"
    return "${((date.time - (id.toLongOrNull() ?: date.time)) / 86400000 * 10).coerceIn(0L, 100L)}/১০০"
}

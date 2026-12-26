package com.village.cricket

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*

// যেকোনো আগের বল সংশোধন। স্কোর ও স্ট্রাইক Innings নতুন করে হিসাব করে।
@Composable
fun BallEditor(balls: List<Ball>, field: List<String>, enabled: Boolean, change: (List<Ball>, String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    val app = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("app", 0)
    var picked by remember { mutableIntStateOf(-1) }
    TextButton({ show = !show; picked = -1 }, enabled = enabled) { Text(if (show) "সংশোধন বন্ধ করুন" else "আগের যেকোনো বল ঠিক করুন") }
    if (!show || !enabled) return
    balls.forEachIndexed { i, b ->
        if (!b.delivery) return@forEachIndexed
        TextButton({ picked = if (picked == i) -1 else i }) {
            Text("ডেলিভারি ${balls.take(i + 1).count { it.delivery }}: ${mark(b)}, ${field.getOrNull(b.bowler) ?: ""}")
        }
        if (picked != i) return@forEachIndexed
        fun put(new: Ball) = change(balls.toMutableList().also { it[i] = new }, "বল সংশোধন: $b থেকে $new")
        Row {
            TextButton({ put(b.copy(runs = b.runs - 1)) }, enabled = b.runs > 0) { Text("রান −") }
            TextButton({ put(b.copy(runs = b.runs + 1)) }, enabled = b.runs < 7) { Text("রান +") }
            TextButton({ put(b.copy(bowler = (b.bowler + 1) % field.size)) }) { Text("বোলার বদল") }
        }
        if (b.out == "") Row {
            listOf("" to "সাধারণ", "WD" to "ওয়াইড", "NB" to "নো", "B" to "বাই", "LB" to "লেগ বাই").forEach { (code, label) ->
                TextButton({ put(b.copy(extra = code, pen = if (code == "WD") app.getInt("wdRun", 1) else if (code == "NB") app.getInt("nbRun", 1) else 1)) }, enabled = b.extra != code) { Text(label) }
            }
        } else TextButton({ put(b.copy(out = "")) }) { Text("উইকেট বাতিল") }
        TextButton({ picked = -1; change(balls.filterIndexed { j, _ -> j != i }, "বল মোছা: $b") }) { Text("এই বল মুছুন (পরের ওভারের হিসাব সরে যাবে)") }
    }
}

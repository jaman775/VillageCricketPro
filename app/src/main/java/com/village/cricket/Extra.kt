package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// ফিল্ডিং: ক্যাচ ফেলা, রান বাঁচানো ও রান ফসকানো
@Composable
fun Fielding(store: SharedPreferences, team: String, names: List<String>) {
    var type by remember { mutableStateOf("ক্যাচ ফেলেছেন") }
    var runs by remember { mutableIntStateOf(1) }
    var log by remember { mutableStateOf(store.getString("field", "")!!) }
    var show by remember { mutableStateOf(false) }
    fun keep(s: String) { log = s; store.edit().putString("field", s).apply() }
    TextButton({ show = !show }) { Text("ফিল্ডিং রেকর্ড") }
    if (!show) return
    Column {
        listOf("ক্যাচ ফেলেছেন", "রান বাঁচিয়েছেন", "রান ফসকেছেন").forEach { t -> FilterChip(type == t, { type = t }, { Text(t) }) }
    }
    if (type != "ক্যাচ ফেলেছেন") Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..4).forEach { r -> FilterChip(runs == r, { runs = r }, { Text("$r") }) }
    }
    names.forEach { n ->
        OutlinedButton({ keep(log + "$n ($team)|$type|${if (type == "ক্যাচ ফেলেছেন") 1 else runs}\n") }, Modifier.fillMaxWidth()) { Text(n) }
    }
    log.lines().filter { it.isNotEmpty() }.forEach { Text(it.replace("|", ", ")) }
    TextButton({ keep(log.trimEnd('\n').substringBeforeLast('\n', "").let { if (it.isEmpty()) "" else "$it\n" }) }) { Text("শেষ ফিল্ডিং রেকর্ড মুছুন") }
}

@Composable
fun Quiz() {
    val questions = listOf(
        Triple("সাধারণ নিয়মে এক ওভারে কয়টি বৈধ বল?", listOf("৫", "৬", "৮"), 1),
        Triple("ক্রিকেট পিচের দৈর্ঘ্য কত?", listOf("২২ গজ", "২০ গজ", "২৪ গজ"), 0),
        Triple("একটি দলে একাদশে কয়জন খেলেন?", listOf("৯", "১০", "১১"), 2))
    var at by remember { mutableIntStateOf(0) }
    var picked by remember { mutableIntStateOf(-1) }
    val (question, options, answer) = questions[at]
    Text("ক্রিকেট কুইজ", style = MaterialTheme.typography.titleLarge)
    Text(question)
    options.forEachIndexed { i, o -> FilterChip(picked == i, { picked = i }, { Text(o) }) }
    if (picked >= 0) Text(if (picked == answer) "সঠিক" else "ভুল। সঠিক উত্তর ${options[answer]}")
    TextButton({ at = (at + 1) % questions.size; picked = -1 }) { Text("পরের প্রশ্ন") }
}

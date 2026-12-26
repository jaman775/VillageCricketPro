package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject

// ওয়াইড ও নো বলে কত রান: প্রতিটি বলের সঙ্গে সেভ হয়, তাই পুরোনো ম্যাচ বদলায় না
@Composable
fun ExtraRules() {
    val app = LocalContext.current.getSharedPreferences("app", 0)
    listOf("wdRun" to "ওয়াইডে রান", "nbRun" to "নো বলে রান").forEach { (key, label) ->
        var v by remember { mutableIntStateOf(app.getInt(key, 1)) }
        fun set(n: Int) { v = n; app.edit().putInt(key, n).apply() }
        Row {
            TextButton({ set(v - 1) }, enabled = v > 0) { Text("−") }
            TextButton({ set(v + 1) }, enabled = v < 5) { Text("+") }
            Text("$label: $v")
        }
    }
}

// বৃষ্টির পর সরল রান রেট হিসাব (DLS নয়); লক্ষ্য হাতেও বদলানো যায়
@Composable
fun RainRule(first: Int, overs: Int, used: Int, per: Int, apply: (Int, Int) -> Unit) {
    var show by remember { mutableStateOf(false) }
    var newOvers by remember { mutableStateOf("") }
    var manual by remember { mutableStateOf("") }
    TextButton({ show = !show }) { Text("বৃষ্টিতে লক্ষ্য সংশোধন") }
    if (!show) return
    val n = newOvers.toIntOrNull() ?: 0
    val valid = n in 1..overs && n * per >= used
    val target = manual.toIntOrNull() ?: (first * n / maxOf(overs, 1) + 1)
    OutlinedTextField(newOvers, { newOvers = it }, label = { Text("নতুন ওভার (ইংরেজি সংখ্যায়)") })
    OutlinedTextField(manual, { manual = it }, label = { Text("লক্ষ্য হাতে দিন (ঐচ্ছিক)") })
    if (valid) Text("নতুন লক্ষ্য $target (রান রেট হিসাব, DLS নয়)")
    Button({ apply(n, target); show = false }, enabled = valid && target > 0) { Text("নতুন লক্ষ্য চালু করুন") }
    TextButton({ apply(0, 0); show = false }) { Text("সংশোধন বাতিল") }
}

fun saveRevisedResult(store: SharedPreferences, teams: List<String>, score: Int, target: Int) {
    val winner = if (score >= target) teams[1] else if (score == target - 1) "টাই" else teams[0]
    val o = JSONObject(store.getString("info", "{}")!!).put("বিজয়ী", winner).put("সংশোধিত লক্ষ্য", target.toString())
    store.edit().putString("info", o.toString()).apply()
}

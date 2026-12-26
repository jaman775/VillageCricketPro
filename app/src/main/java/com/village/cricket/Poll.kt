package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.material3.*
import androidx.compose.runtime.*

// একই ফোন হাতে হাতে দিয়ে ভোট
@Composable
fun Poll(prefs: SharedPreferences) {
    var question by remember { mutableStateOf(prefs.getString("poll:q", "")!!) }
    var options by remember { mutableStateOf(prefs.getString("poll:o", "")!!) }
    var version by remember { mutableIntStateOf(0) }
    version
    Text("ভোট", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(question, { question = it; prefs.edit().putString("poll:q", it).apply() }, label = { Text("প্রশ্ন") })
    OutlinedTextField(options, { options = it; prefs.edit().putString("poll:o", it).apply() }, label = { Text("বিকল্প (কমা দিয়ে)") })
    val list = options.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    list.forEach { o ->
        val key = "vote:$question:$o"
        OutlinedButton({ prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply(); version++ }) { Text("$o: ${prefs.getInt(key, 0)} ভোট") }
    }
    if (list.isNotEmpty()) TextButton({
        val edit = prefs.edit()
        list.forEach { edit.remove("vote:$question:$it") }
        edit.apply(); version++
    }) { Text("ভোট শূন্য করুন") }
}

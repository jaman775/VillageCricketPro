package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.json.JSONObject

private val labels = listOf("মাঠ", "টস", "অধিনায়ক (দুই দল)", "উইকেটকিপার (দুই দল)", "ম্যাচ সেরা", "ম্যাচ নোট", "ম্যাচের ধরন", "বলের ধরন", "আম্পায়ার ও স্কোরার", "বদলি ও ১২তম খেলোয়াড়", "বিরতি বা আবহাওয়া", "অভিযোগ বা বিরোধ", "শহর", "বিভাগ")

fun infoText(json: String): String {
    val o = JSONObject(json.ifEmpty { "{}" })
    return labels.filter { o.optString(it).isNotBlank() }.joinToString("\n") { "$it: ${o.optString(it)}" }
}

@Composable
fun MatchInfo(store: SharedPreferences) {
    var show by remember { mutableStateOf(false) }
    var json by remember { mutableStateOf(store.getString("info", "{}")!!) }
    TextButton({ show = !show }) { Text(if (show) "ম্যাচের তথ্য লুকান" else "ম্যাচের তথ্য লিখুন") }
    if (show) labels.forEach { label ->
        OutlinedTextField(JSONObject(json).optString(label), {
            json = JSONObject(json).put(label, it).toString()
            store.edit().putString("info", json).apply()
        }, Modifier.fillMaxWidth(), label = { Text(label) })
    }
}

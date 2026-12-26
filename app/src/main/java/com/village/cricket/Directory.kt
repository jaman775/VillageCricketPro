package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.json.JSONArray

// কর্মকর্তা, কোচ, একাডেমি ও মাঠের তালিকা (এই ফোনেই থাকে)
@Composable
fun Directory(prefs: SharedPreferences) {
    val roles = listOf("স্কোরার", "আম্পায়ার", "ধারাভাষ্যকার", "কোচ", "একাডেমি", "মাঠ", "মাঠের মালিক", "ক্লাব", "আয়োজক", "অ্যাসোসিয়েশন")
    var role by remember { mutableStateOf(roles[0]) }
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var doomed by remember { mutableIntStateOf(-1) }
    var saved by remember { mutableStateOf(prefs.getString("directory", "[]")!!) }
    fun keep(a: JSONArray) { saved = a.toString(); prefs.edit().putString("directory", saved).apply(); doomed = -1 }

    Text("ডিরেক্টরি", style = MaterialTheme.typography.titleLarge)
    Column {
        roles.chunked(3).forEach { line ->
            Row { line.forEach { r -> FilterChip(role == r, { role = r; doomed = -1 }, { Text(r) }) } }
        }
    }
    if (role == "একাডেমি") Academy(prefs)
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("$role: নাম") })
    OutlinedTextField(contact, { contact = it }, Modifier.fillMaxWidth(), label = { Text("ফোন নম্বর") })
    OutlinedTextField(place, { place = it }, Modifier.fillMaxWidth(), label = { Text("ঠিকানা ও অন্যান্য তথ্য") })
    Button({
        keep(JSONArray(saved).put(JSONArray(listOf(role, name.trim(), contact.trim(), place.trim()))))
        name = ""; contact = ""; place = ""
    }, enabled = name.isNotBlank()) { Text("তালিকায় যোগ করুন") }
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("নাম বা ঠিকানা দিয়ে খুঁজুন") })
    val app = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("app", 0)
    var hide by remember { mutableStateOf(app.getBoolean("hidePhone", false)) }
    var pin by remember { mutableStateOf("") }
    val needed = app.getString("pin", "")!!
    Row {
        Switch(hide, { hide = it; app.edit().putBoolean("hidePhone", it).apply(); pin = "" }, enabled = !hide || needed.isEmpty() || pin == needed)
        Text("  ফোন নম্বর লুকান")
    }
    if (hide && needed.isNotEmpty()) OutlinedTextField(pin, { pin = it }, label = { Text("নম্বর দেখতে PIN") })
    val list = JSONArray(saved)
    for (i in 0 until list.length()) {
        val e = list.getJSONArray(i)
        val line = "${e.getString(1)}, ${e.getString(2)}, ${e.getString(3)}"
        if (e.getString(0) != role || !line.contains(query.trim(), ignoreCase = true)) continue
        Text(if (hide) "${e.getString(1)}, ${e.getString(3)}" else line)
        TextButton({
            if (doomed == i) { val a = JSONArray(saved); a.remove(i); keep(a) } else doomed = i
        }) { Text(if (doomed == i) "নিশ্চিত? মুছে যাবে" else "মুছুন") }
    }
}

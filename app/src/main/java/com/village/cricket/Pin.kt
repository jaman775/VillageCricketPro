package com.village.cricket

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// অ্যাপ খোলার PIN (সাধারণ স্ক্রিন লক, ডেটা এনক্রিপ্ট করে না)
@Composable
fun PinGate(prefs: SharedPreferences, content: @Composable () -> Unit) {
    var unlocked by rememberSaveable { mutableStateOf(prefs.getString("pin", "")!!.isEmpty()) }
    var entry by remember { mutableStateOf("") }
    if (unlocked) content()
    else Column(Modifier.safeDrawingPadding().padding(24.dp)) {
        OutlinedTextField(entry, { entry = it }, label = { Text("PIN দিন") })
        Button({ if (entry == prefs.getString("pin", "")) unlocked = true else entry = "" }) { Text("খুলুন") }
    }
}

@Composable
fun PinSettings(prefs: SharedPreferences) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(prefs.getString("pin", "")!!) }
    var message by remember { mutableStateOf("") }
    Text("অ্যাপ PIN", style = MaterialTheme.typography.titleLarge)
    Text("PIN ভুলে গেলে উদ্ধার করা যাবে না, তাই লিখে রাখুন।")
    if (saved.isNotEmpty()) OutlinedTextField(old, { old = it }, label = { Text("আগের PIN") })
    OutlinedTextField(new, { new = it }, label = { Text("নতুন PIN (৪ থেকে ৬ অঙ্ক, ফাঁকা রাখলে লক বন্ধ)") })
    Button({
        if (old != saved) message = "আগের PIN মেলেনি"
        else if (new.isNotEmpty() && (new.length !in 4..6 || !new.all { it.isDigit() })) message = "৪ থেকে ৬ অঙ্ক দিন"
        else { prefs.edit().putString("pin", new).apply(); saved = new; old = ""; new = ""; message = "সংরক্ষণ হয়েছে" }
    }) { Text("PIN সংরক্ষণ করুন") }
    Text(message)
}

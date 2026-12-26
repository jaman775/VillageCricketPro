package com.village.cricket

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// ফোনের ছবি বেছে রাখা। single হলে আগের ছবি বদলে যায়, না হলে গ্যালারি
@Composable
fun Photos(prefs: SharedPreferences, key: String, label: String, single: Boolean = true) {
    val context = LocalContext.current
    var saved by remember(key) { mutableStateOf(prefs.getString(key, "")!!) }
    fun keep(list: List<String>) { saved = list.joinToString("\n"); prefs.edit().putString(key, saved).apply() }
    val list = saved.lines().filter { it.isNotEmpty() }
    val pick = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            keep(if (single) listOf(uri.toString()) else list + uri.toString())
        }
    }
    OutlinedButton({ pick.launch(arrayOf("image/*")) }) { Text("$label যোগ করুন") }
    list.forEach { item ->
        val image = remember(item) {
            runCatching {
                // বড় ছবি ছোট করে পড়া হয়, যাতে মেমোরি না ফুরায়
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(Uri.parse(item))!!.use { BitmapFactory.decodeStream(it, null, options) }!!.asImageBitmap()
            }.getOrNull()
        }
        if (image == null) Text("ছবিটি আর পাওয়া যাচ্ছে না")
        else Image(image, label, Modifier.fillMaxWidth().height(160.dp))
        Row {
            TextButton({
                val send = Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, Uri.parse(item))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, "ছবি শেয়ার"))
            }) { Text("শেয়ার") }
            TextButton({ keep(list - item) }) { Text("সরান") }
        }
    }
}

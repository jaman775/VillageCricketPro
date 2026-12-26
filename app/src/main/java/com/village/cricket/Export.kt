package com.village.cricket

import android.content.SharedPreferences
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray

@Composable
fun PdfButton(lines: List<String>) {
    val context = LocalContext.current
    val save = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val doc = PdfDocument()
            val paint = Paint().apply { textSize = 11f }
            // লম্বা লাইন ভেঙে নেওয়া হয়
            val rows = lines.flatMap { it.chunked(80) }
            rows.chunked(45).forEachIndexed { i, page ->
                val p = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, i + 1).create())
                page.forEachIndexed { n, line -> p.canvas.drawText(line, 36f, 48f + n * 17f, paint) }
                doc.finishPage(p)
            }
            context.contentResolver.openOutputStream(uri)!!.use { doc.writeTo(it) }
            doc.close()
        }.onFailure { Toast.makeText(context, "PDF সেভ হয়নি", Toast.LENGTH_LONG).show() }
    }
    OutlinedButton({ save.launch("cricket-report.pdf") }) { Text("PDF রিপোর্ট সেভ করুন") }
}

@Composable
fun Backup(history: SharedPreferences, restored: () -> Unit) {
    val context = LocalContext.current
    fun toast(s: String) = Toast.makeText(context, s, Toast.LENGTH_LONG).show()
    val save = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)!!.use { it.write(history.getString("all", "[]")!!.toByteArray()) }
        }.onSuccess { toast("ব্যাকআপ হয়েছে") }.onFailure { toast("ব্যাকআপ হয়নি") }
    }
    val load = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val new = JSONArray(context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() })
            val old = JSONArray(history.getString("all", "[]"))
            val seen = (0 until old.length()).map { old.getJSONObject(it).toString() }.toMutableSet()
            for (i in 0 until new.length()) {
                val o = new.getJSONObject(i)
                // ভুল ফাইল হলে এখানেই থেমে যাবে
                listOf("teams", "a", "b", "balls0", "balls1").forEach { o.getString(it) }
                o.getInt("overs"); parseBalls(o.getString("balls0")); parseBalls(o.getString("balls1"))
                if (seen.add(o.toString())) old.put(o)
            }
            history.edit().putString("all", old.toString()).apply()
        }.onSuccess { toast("রিস্টোর হয়েছে"); restored() }.onFailure { toast("ফাইলটি পড়া যায়নি") }
    }
    OutlinedButton({ save.launch("cricket-backup.json") }) { Text("ব্যাকআপ নিন") }
    OutlinedButton({ load.launch(arrayOf("*/*")) }) { Text("ব্যাকআপ থেকে ফিরিয়ে আনুন") }
}

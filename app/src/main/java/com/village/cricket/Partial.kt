package com.village.cricket

import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// আগের ম্যাচের দল থেকে বেছে নেওয়া
@Composable
fun SavedTeams(history: SharedPreferences, label: String, pick: (String, String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    TextButton({ show = !show }) { Text("$label: সেভ করা দল বাছুন") }
    if (!show) return
    OutlinedTextField(query, { query = it }, label = { Text("দল খুঁজুন") })
    val all = JSONArray(history.getString("all", "[]"))
    val teams = linkedMapOf<String, String>()
    for (i in 0 until all.length()) {
        val o = all.getJSONObject(i)
        o.getString("teams").split("\n").forEachIndexed { side, n -> teams[n] = o.getString(if (side == 0) "a" else "b").replace("\n", ", ") }
    }
    teams.filterKeys { it.contains(query.trim(), true) }.forEach { (n, p) -> TextButton({ pick(n, p); show = false }) { Text(n) } }
}

@Composable
fun MatchTools(store: SharedPreferences, balls: List<Ball>, inn: Innings, bat: List<String>, blocked: Boolean,
               dismiss: (String) -> Unit, abandon: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    TextButton({ show = !show }) { Text(if (show) "ম্যাচ টুল লুকান" else "বিশ্লেষণ, ঘটনা ও অন্যান্য") }
    if (!show) return
    inn.bats.forEach { (i, p) ->
        val rate = if (p.balls > 0) "%.1f".format(p.runs * 100.0 / p.balls) else "-"
        Text("${bat[i]}: স্ট্রাইক রেট $rate, চার ${p.fours}, ছক্কা ${p.sixes}")
    }
    val legal = balls.filter { it.delivery && it.legal }
    Text("বাউন্ডারি: চার ${inn.bats.values.sumOf { it.fours }}, ছক্কা ${inn.bats.values.sumOf { it.sixes }}। ডট বল ${legal.count { it.total == 0 }}/${legal.size}")

    var custom by remember { mutableStateOf("") }
    OutlinedTextField(custom, { custom = it.replace(",", "").replace("\n", "").replace("*", "") }, label = { Text("স্থানীয় নিয়মের আউট (নাম)") })
    Button({ dismiss(custom.trim()); custom = "" }, enabled = !blocked && custom.isNotBlank()) { Text("এই নিয়মে ব্যাটার আউট") }

    var log by remember { mutableStateOf(store.getString("events", "")!!) }
    var note by remember { mutableStateOf("") }
    fun keep(s: String) { log = s; store.edit().putString("events", s).apply() }
    OutlinedTextField(note, { note = it.replace("\n", " ") }, label = { Text("ঘটনার বিবরণ") })
    listOf("বিরতি", "আবহাওয়া", "চোট", "অভিযোগ").forEach { type ->
        TextButton({ keep(log + "$type (${inn.score}/${inn.wickets}, ${inn.oversText}): $note\n"); note = "" }) { Text("$type লিখে রাখুন") }
    }
    log.lines().filter { it.isNotEmpty() }.forEach { line ->
        Text(line)
        if (line.startsWith("অভিযোগ") && !line.endsWith("[মীমাংসিত]")) TextButton({ keep(log.replace("$line\n", "$line [মীমাংসিত]\n")) }) { Text("মীমাংসা হয়েছে") }
    }

    var sure by remember { mutableStateOf(false) }
    TextButton({
        if (!sure) sure = true else {
            val o = JSONObject(store.getString("info", "{}")!!).put("ফলাফল", "পরিত্যক্ত")
            store.edit().putString("info", o.toString()).apply()
            abandon()
        }
    }) { Text(if (sure) "নিশ্চিত? ম্যাচ পরিত্যক্ত হিসেবে সেভ হবে" else "ম্যাচ পরিত্যক্ত", color = MaterialTheme.colorScheme.error) }
}

@Composable
fun Rules() {
    var show by remember { mutableStateOf(false) }
    TextButton({ show = !show }) { Text("ক্রিকেটের নিয়ম") }
    if (show) Text(listOf(
        "ওয়াইড ও নো বলে ১ রান যোগ হয় এবং বলটি আবার করতে হয়।",
        "নো বলে বোল্ড বা ক্যাচ আউট হয় না; রান আউট হতে পারে।",
        "ওয়াইড বলে স্টাম্পড, রান আউট ও হিট উইকেট হতে পারে।",
        "বাই ও লেগ বাই বোলারের রানে যোগ হয় না।",
        "বিজোড় রান নিলে স্ট্রাইক বদলায়; ওভার শেষেও বদলায়।",
        "গ্রামের নিয়ম (সেটিং অনুযায়ী): আকাশে সীমানা পার হলে আউট, গড়িয়ে পার হলে ২ রান।"
    ).joinToString("\n\n"))
}

// আসল .xlsx ফাইল: একটি শিট
@Composable
fun XlsxButton(rows: List<List<String>>) {
    val context = LocalContext.current
    val save = rememberLauncherForActivityResult(CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri ->
        if (uri != null) runCatching {
            fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
            val data = rows.joinToString("") { r -> "<row>" + r.joinToString("") {
                if (it.toDoubleOrNull() != null) "<c><v>$it</v></c>" else "<c t=\"inlineStr\"><is><t>${esc(it)}</t></is></c>" } + "</row>" }
            val ns = "http://schemas.openxmlformats.org"
            val kind = "application/vnd.openxmlformats-officedocument.spreadsheetml"
            val files = mapOf(
                "[Content_Types].xml" to "<Types xmlns=\"$ns/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"$kind.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"$kind.worksheet+xml\"/></Types>",
                "_rels/.rels" to "<Relationships xmlns=\"$ns/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"$ns/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>",
                "xl/workbook.xml" to "<workbook xmlns=\"$ns/spreadsheetml/2006/main\" xmlns:r=\"$ns/officeDocument/2006/relationships\"><sheets><sheet name=\"Stats\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>",
                "xl/_rels/workbook.xml.rels" to "<Relationships xmlns=\"$ns/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"$ns/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>",
                "xl/worksheets/sheet1.xml" to "<worksheet xmlns=\"$ns/spreadsheetml/2006/main\"><sheetData>$data</sheetData></worksheet>")
            ZipOutputStream(context.contentResolver.openOutputStream(uri)!!).use { zip ->
                files.forEach { (n, x) -> zip.putNextEntry(ZipEntry(n)); zip.write(x.toByteArray()); zip.closeEntry() }
            }
        }.onFailure { Toast.makeText(context, "Excel সেভ হয়নি", Toast.LENGTH_LONG).show() }
    }
    OutlinedButton({ save.launch("cricket-stats.xlsx") }) { Text("Excel ফাইল সেভ করুন") }
}

// সব তথ্যের ব্যাকআপ (PIN বাদে)
@Composable
fun FullBackup(names: List<String>, restored: () -> Unit) {
    val context = LocalContext.current
    fun prefs(n: String) = context.getSharedPreferences(n, Context.MODE_PRIVATE)
    fun toast(s: String) = Toast.makeText(context, s, Toast.LENGTH_LONG).show()
    val save = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val o = JSONObject()
            names.forEach { n -> o.put(n, JSONObject(prefs(n).all)) }
            context.contentResolver.openOutputStream(uri)!!.use { it.write(o.toString().toByteArray()) }
        }.onSuccess { toast("ব্যাকআপ হয়েছে") }.onFailure { toast("ব্যাকআপ হয়নি") }
    }
    val load = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val o = JSONObject(context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() })
            val parts = names.map { it to o.getJSONObject(it) }
            parts.forEach { (n, p) ->
                val e = prefs(n).edit().clear()
                p.keys().forEach { k -> when (val v = p.get(k)) { is Boolean -> e.putBoolean(k, v); is Int -> e.putInt(k, v); else -> e.putString(k, v.toString()) } }
                e.apply()
            }
        }.onSuccess { toast("রিস্টোর হয়েছে। অ্যাপ বন্ধ করে আবার খুলুন।"); restored() }.onFailure { toast("ফাইলটি পড়া যায়নি") }
    }
    var sure by remember { mutableStateOf(false) }
    OutlinedButton({ save.launch("cricket-full-backup.json") }) { Text("সব তথ্যের ব্যাকআপ") }
    OutlinedButton({ if (sure) { load.launch(arrayOf("*/*")); sure = false } else sure = true }) {
        Text(if (sure) "নিশ্চিত? এখনকার সব তথ্য বদলে যাবে" else "সব তথ্য ফিরিয়ে আনুন")
    }
}

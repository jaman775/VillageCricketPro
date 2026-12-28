package com.crickpulse.app.data.local

import android.content.Context
import com.crickpulse.app.data.repository.ProgressStore

class PrefsProgressStore(context: Context) : ProgressStore {
    private val prefs = context.applicationContext.getSharedPreferences("demo_progress", Context.MODE_PRIVATE)

    override fun load(): Map<String, Int> =
        prefs.all.mapNotNull { (key, value) -> (value as? Int)?.let { key to it } }.toMap()

    override fun save(cursors: Map<String, Int>) {
        val editor = prefs.edit().clear()
        cursors.forEach { (id, cursor) -> editor.putInt(id, cursor) }
        editor.apply()
    }
}

/** Small synchronous mirror of settings needed before DataStore loads or with no activity open. */
class UiMirror(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ui_mirror", Context.MODE_PRIVATE)
    var theme: String
        get() = prefs.getString("theme", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        set(value) = prefs.edit().putString("theme", value).apply()
    var language: String?
        get() = prefs.getString("language", null)
        set(value) = prefs.edit().putString("language", value).apply()
    var reminders: Boolean
        get() = prefs.getBoolean("reminders", true)
        set(value) = prefs.edit().putBoolean("reminders", value).apply()
}

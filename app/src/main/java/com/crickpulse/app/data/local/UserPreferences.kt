package com.crickpulse.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore("crickpulse")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class SavedKind { TEAM, PLAYER, MATCH, NEWS }
enum class Toggle(val default: Boolean) {
    SIMULATION(true), WICKETS(false), RESULTS(false), REMINDERS(true), FAVORITES_ONLY(false)
}

data class UserState(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val saved: Map<SavedKind, Set<String>> = emptyMap(),
    val toggles: Set<Toggle> = Toggle.entries.filter { it.default }.toSet(),
    val recentSearches: List<String> = emptyList()
) {
    fun isSaved(kind: SavedKind, id: String) = id in saved[kind].orEmpty()
    fun isOn(toggle: Toggle) = toggle in toggles
}

fun toggled(set: Set<String>, id: String): Set<String> = if (id in set) set - id else set + id

class UserPreferences(context: Context) {
    private val store = context.applicationContext.dataStore
    private val themeKey = stringPreferencesKey("theme")
    private val recentKey = stringPreferencesKey("recent")
    private fun savedKey(k: SavedKind) = stringSetPreferencesKey("saved_${k.name}")
    private fun toggleKey(t: Toggle) = booleanPreferencesKey("toggle_${t.name}")

    val state: Flow<UserState> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            UserState(
                theme = ThemeMode.entries.firstOrNull { it.name == p[themeKey] } ?: ThemeMode.SYSTEM,
                saved = SavedKind.entries.associateWith { p[savedKey(it)].orEmpty() },
                toggles = Toggle.entries.filter { p[toggleKey(it)] ?: it.default }.toSet(),
                recentSearches = p[recentKey]?.split("\n")?.filter { it.isNotBlank() }.orEmpty()
            )
        }

    suspend fun toggleSaved(kind: SavedKind, id: String) {
        store.edit { p ->
            val current = p[savedKey(kind)].orEmpty()
            p[savedKey(kind)] = toggled(current, id)
        }
    }

    suspend fun setToggle(toggle: Toggle, on: Boolean) { store.edit { it[toggleKey(toggle)] = on } }
    suspend fun setTheme(mode: ThemeMode) { store.edit { it[themeKey] = mode.name } }

    suspend fun addSearch(query: String) {
        val q = query.trim().replace("\n", " ")
        if (q.isEmpty()) return
        store.edit { p ->
            val old = p[recentKey]?.split("\n").orEmpty()
            p[recentKey] = (listOf(q) + old.filter { !it.equals(q, true) }).take(6).joinToString("\n")
        }
    }

    suspend fun clearSearches() { store.edit { it.remove(recentKey) } }
}

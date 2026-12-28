package com.crickpulse.app

import androidx.test.platform.app.InstrumentationRegistry
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.data.local.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FavoritesStoreTest {
    @Test fun favoriteIsPersisted() = runBlocking {
        val prefs = UserPreferences(InstrumentationRegistry.getInstrumentation().targetContext)
        val before = prefs.state.first().isSaved(SavedKind.TEAM, "BAN")
        prefs.toggleSaved(SavedKind.TEAM, "BAN")
        assertNotEquals(before, prefs.state.first().isSaved(SavedKind.TEAM, "BAN"))
        prefs.toggleSaved(SavedKind.TEAM, "BAN")
    }
}

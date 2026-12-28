package com.crickpulse.app

import com.crickpulse.app.data.local.toggled
import com.crickpulse.app.data.repository.CricketDataSource
import com.crickpulse.app.data.repository.CricketRepositoryImpl
import com.crickpulse.app.domain.model.CricketData
import com.crickpulse.app.domain.repository.DataState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class AppLogicTest {
    @Test fun favoritesToggle() {
        assertEquals(setOf("BAN"), toggled(emptySet(), "BAN"))
        assertEquals(emptySet<String>(), toggled(setOf("BAN"), "BAN"))
    }

    @Test fun repositoryReportsErrorsAndKeepsLastGoodData() = runBlocking {
        var fail = true
        val source = object : CricketDataSource {
            override suspend fun load(): CricketData {
                if (fail) error("offline")
                return CricketData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), true)
            }
        }
        val repository = CricketRepositoryImpl(source, Dispatchers.Unconfined)
        repository.refresh()
        assertTrue(repository.state.value is DataState.Error)
        fail = false
        repository.refresh()
        assertTrue(repository.state.value is DataState.Ready)
        fail = true
        repository.refresh()
        assertTrue(repository.state.value is DataState.Ready)
    }

    @Test fun bothLanguagesHaveTheSameStringsAndPlaceholders() {
        fun read(folder: String) = Regex("<string name=\"(\\w+)\">(.*?)</string>")
            .findAll(File("src/main/res/$folder/strings.xml").readText())
            .associate { match ->
                match.groupValues[1] to Regex("%\\d\\$[sd]").findAll(match.groupValues[2]).map { it.value }.sorted().toList()
            }
        assertEquals(read("values"), read("values-bn"))
    }
}

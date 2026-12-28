package com.crickpulse.app.data.repository

import com.crickpulse.app.domain.model.CricketData

interface CricketDataSource {
    suspend fun load(): CricketData
}

/** Implemented only by sources that generate their own live updates. */
interface SimulatedFeed {
    fun advance(): CricketData
    /** Forgets progress; the next load starts the demo again. */
    fun reset()
}

/** Remembers how far each simulated match has been played. */
interface ProgressStore {
    fun load(): Map<String, Int>
    fun save(cursors: Map<String, Int>)

    object None : ProgressStore {
        override fun load(): Map<String, Int> = emptyMap()
        override fun save(cursors: Map<String, Int>) = Unit
    }
}

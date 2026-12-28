package com.crickpulse.app.domain.repository

import com.crickpulse.app.domain.model.CricketData
import kotlinx.coroutines.flow.StateFlow

sealed interface DataState {
    data object Loading : DataState
    data class Ready(val data: CricketData) : DataState
    data class Error(val cause: Throwable) : DataState
}

interface CricketRepository {
    val state: StateFlow<DataState>
    suspend fun refresh()
    /** Advances simulated matches by one delivery. No-op for real providers. */
    suspend fun tick()
    /** Restarts the simulated matches. No-op for real providers. */
    suspend fun resetDemo()
}

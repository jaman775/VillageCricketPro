package com.crickpulse.app.data.repository

import com.crickpulse.app.domain.repository.CricketRepository
import com.crickpulse.app.domain.repository.DataState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class CricketRepositoryImpl(
    private val source: CricketDataSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : CricketRepository {
    private val _state = MutableStateFlow<DataState>(DataState.Loading)
    override val state = _state.asStateFlow()
    private val mutex = Mutex()

    override suspend fun refresh(): Unit = mutex.withLock {
        try {
            _state.value = DataState.Ready(withContext(dispatcher) { source.load() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keep showing the last good data if a refresh fails.
            if (_state.value !is DataState.Ready) _state.value = DataState.Error(e)
        }
    }

    override suspend fun resetDemo() {
        val feed = source as? SimulatedFeed ?: return
        mutex.withLock { withContext(dispatcher) { feed.reset() } }
        refresh()
    }

    override suspend fun tick(): Unit = mutex.withLock {
        val feed = source as? SimulatedFeed ?: return@withLock
        if (_state.value is DataState.Ready) {
            _state.value = DataState.Ready(withContext(dispatcher) { feed.advance() })
        }
    }
}

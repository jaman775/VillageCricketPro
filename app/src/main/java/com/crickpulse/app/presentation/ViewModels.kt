package com.crickpulse.app.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.crickpulse.app.data.local.*
import com.crickpulse.app.di.AppContainer
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.domain.usecase.SearchResults
import com.crickpulse.app.domain.usecase.SearchUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CricketViewModel(private val container: AppContainer) : ViewModel() {
    val data = container.repository.state
    val user = container.preferences.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserState())
    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()

    init { viewModelScope.launch { container.repository.refresh() } }

    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            container.repository.refresh()
            delay(400)
            _refreshing.value = false
        }
    }

    fun restartDemo() { viewModelScope.launch { container.repository.resetDemo() } }
    fun toggleSaved(kind: SavedKind, id: String) { viewModelScope.launch { container.preferences.toggleSaved(kind, id) } }
    fun setToggle(toggle: Toggle, on: Boolean) { viewModelScope.launch { container.preferences.setToggle(toggle, on) } }
    fun setTheme(mode: ThemeMode) { viewModelScope.launch { container.preferences.setTheme(mode) } }
    fun addSearch(query: String) { viewModelScope.launch { container.preferences.addSearch(query) } }
    fun clearSearches() { viewModelScope.launch { container.preferences.clearSearches() } }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory { initializer { CricketViewModel(container) } }
    }
}

enum class MatchFilter {
    ALL, INTERNATIONAL, T20, ODI, TEST, DOMESTIC, LEAGUES;

    fun accepts(m: CricketMatch) = when (this) {
        ALL -> true
        INTERNATIONAL -> m.category == MatchCategory.INTERNATIONAL
        T20 -> m.format == Format.T20
        ODI -> m.format == Format.ODI
        TEST -> m.format == Format.TEST
        DOMESTIC -> m.category == MatchCategory.DOMESTIC
        LEAGUES -> m.category == MatchCategory.LEAGUE
    }
}

class MatchesViewModel(private val saved: SavedStateHandle) : ViewModel() {
    val filter = saved.getStateFlow("filter", MatchFilter.ALL.name)
    fun select(filter: MatchFilter) { saved["filter"] = filter.name }

    companion object {
        val factory = viewModelFactory { initializer { MatchesViewModel(createSavedStateHandle()) } }
    }
}

class SearchViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val search = SearchUseCase()
    val query = saved.getStateFlow("query", "")
    fun onQuery(value: String) { saved["query"] = value }
    fun results(data: CricketData, query: String): SearchResults = search(data, query)

    companion object {
        val factory = viewModelFactory { initializer { SearchViewModel(createSavedStateHandle()) } }
    }
}

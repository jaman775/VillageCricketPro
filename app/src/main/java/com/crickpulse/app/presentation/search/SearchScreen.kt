package com.crickpulse.app.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crickpulse.app.R
import com.crickpulse.app.data.local.UserState
import com.crickpulse.app.domain.model.CricketData
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.SearchViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav

@Composable
fun SearchScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav) {
    val search: SearchViewModel = viewModel(factory = SearchViewModel.factory)
    val query by search.query.collectAsStateWithLifecycle()
    val results = remember(data, query) { search.results(data, query) }
    fun open(action: () -> Unit) { vm.addSearch(query); action() }
    val suggestions = listOf("BAN", "IND", "AUS", "PAK").map { data.team(it).name.str() }

    Page(stringResource(R.string.search), nav::back) {
        Column {
            OutlinedTextField(
                value = query, onValueChange = search::onQuery, singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { search.onQuery("") }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.clear))
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.addSearch(query) })
            )
            LazyColumn(Modifier.fillMaxSize()) {
                if (query.isBlank()) {
                    item { SectionHeader(stringResource(R.string.suggestions)) }
                    item { ChipRow(suggestions, "", { it }, search::onQuery) }
                    if (user.recentSearches.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.recent_searches)) }
                        items(user.recentSearches) {
                            ListItem(headlineContent = { Text(it) }, modifier = Modifier.clickable { search.onQuery(it) })
                        }
                        item { TextButton(onClick = vm::clearSearches) { Text(stringResource(R.string.clear)) } }
                    }
                } else if (results.isEmpty) {
                    item { EmptyState(stringResource(R.string.no_results)) }
                } else {
                    if (results.teams.isNotEmpty()) item { SectionHeader(stringResource(R.string.teams)) }
                    items(results.teams) { TeamRow(it, { open { nav.team(it.id) } }) }
                    if (results.players.isNotEmpty()) item { SectionHeader(stringResource(R.string.players)) }
                    items(results.players) { PlayerRow(data, it, { open { nav.player(it.id) } }) }
                    if (results.matches.isNotEmpty()) item { SectionHeader(stringResource(R.string.matches)) }
                    items(results.matches) {
                        MatchCard(data, it, { open { nav.match(it.id) } }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    }
                    if (results.series.isNotEmpty()) item { SectionHeader(stringResource(R.string.series)) }
                    items(results.series) {
                        ListItem(headlineContent = { Text(it.name.str()) },
                            modifier = Modifier.clickable { open { nav.series(it.id) } })
                    }
                    if (results.news.isNotEmpty()) item { SectionHeader(stringResource(R.string.news)) }
                    items(results.news) { NewsCard(it) { open { nav.article(it.id) } } }
                }
            }
        }
    }
}

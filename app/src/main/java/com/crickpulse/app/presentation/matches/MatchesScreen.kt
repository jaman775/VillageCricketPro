package com.crickpulse.app.presentation.matches

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.MatchFilter
import com.crickpulse.app.presentation.MatchesViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun filterLabel(f: MatchFilter) = when (f) {
    MatchFilter.ALL -> R.string.all
    MatchFilter.INTERNATIONAL -> R.string.international
    MatchFilter.T20 -> R.string.t20
    MatchFilter.ODI -> R.string.odi
    MatchFilter.TEST -> R.string.test
    MatchFilter.DOMESTIC -> R.string.domestic
    MatchFilter.LEAGUES -> R.string.leagues
}

private fun dayOf(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

@Composable
fun MatchesScreen(data: CricketData, nav: Nav, initialTab: Int) {
    val vm: MatchesViewModel = viewModel(factory = MatchesViewModel.factory)
    val filterName by vm.filter.collectAsStateWithLifecycle()
    val filter = MatchFilter.valueOf(filterName)
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var day by rememberSaveable { mutableIntStateOf(0) }

    val shown = data.matches.filter(filter::accepts).filter { m ->
        when {
            tab == 0 -> m.status == MatchStatus.LIVE
            tab == 2 -> m.status == MatchStatus.COMPLETED
            day == 0 -> dayOf(m.startMillis) == LocalDate.now()
            day == 1 -> dayOf(m.startMillis) == LocalDate.now().plusDays(1)
            else -> m.status == MatchStatus.UPCOMING
        }
    }.let { list -> if (tab == 2) list.sortedByDescending { it.startMillis } else list.sortedBy { it.startMillis } }

    Page(stringResource(R.string.nav_matches)) {
        Column {
            TabRow(selectedTabIndex = tab) {
                listOf(R.string.live, R.string.schedule, R.string.results).forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(label)) })
                }
            }
            if (tab == 1) ChipRow(listOf(0, 1, 2), day, {
                stringResource(listOf(R.string.today, R.string.tomorrow, R.string.upcoming)[it])
            }) { day = it }
            ChipRow(MatchFilter.entries, filter, { stringResource(filterLabel(it)) }, vm::select)
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (shown.isEmpty()) item { EmptyState() }
                items(shown, key = { it.id }) { MatchCard(data, it, { nav.match(it.id) }) }
            }
        }
    }
}

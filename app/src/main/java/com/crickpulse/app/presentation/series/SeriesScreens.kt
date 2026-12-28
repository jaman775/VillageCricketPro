package com.crickpulse.app.presentation.series

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.domain.usecase.PointsTableUseCase
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.decimal

private fun typeLabel(type: SeriesType?) = when (type) {
    null -> R.string.all
    SeriesType.INTERNATIONAL -> R.string.international
    SeriesType.ICC -> R.string.icc
    SeriesType.DOMESTIC -> R.string.domestic
    SeriesType.LEAGUE -> R.string.leagues
}

@Composable
fun SeriesScreen(data: CricketData, nav: Nav) {
    var type by rememberSaveable { mutableStateOf<SeriesType?>(null) }
    Page(stringResource(R.string.nav_series)) {
        Column {
            ChipRow(listOf<SeriesType?>(null) + SeriesType.entries, type, { stringResource(typeLabel(it)) }) { type = it }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(data.series.filter { type == null || it.type == type }, key = { it.id }) { s ->
                    ElevatedCard(onClick = { nav.series(s.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(s.name.str(), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(typeLabel(s.type)), color = MaterialTheme.colorScheme.primary)
                            Text(s.teamIds.joinToString(" ") { data.team(it).flag })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeriesDetailScreen(data: CricketData, nav: Nav, id: String) {
    val series = data.series.firstOrNull { it.id == id }
    if (series == null) {
        Page(stringResource(R.string.nav_series), nav::back) { EmptyState() }
        return
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val table = remember(series) { PointsTableUseCase()(series) }
    Page(series.name.str(), nav::back) {
        Column {
            TabRow(selectedTabIndex = tab) {
                listOf(R.string.tab_info, R.string.series_matches, R.string.points_table).forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(label), maxLines = 2) })
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                when (tab) {
                    0 -> {
                        item { Text(series.description.str(), Modifier.padding(16.dp)) }
                        items(series.teamIds) { TeamRow(data.team(it), { nav.team(it) }) }
                    }
                    1 -> {
                        val matches = data.matches.filter { it.seriesId == id }.sortedBy { it.startMillis }
                        if (matches.isEmpty()) item { EmptyState() }
                        items(matches, key = { it.id }) {
                            MatchCard(data, it, { nav.match(it.id) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        }
                    }
                    else -> {
                        item {
                            PointsLine(listOf(R.string.pos, R.string.team, R.string.played, R.string.won, R.string.lost,
                                R.string.tied, R.string.nr, R.string.pts, R.string.nrr).map { stringResource(it) })
                            HorizontalDivider()
                        }
                        items(table.size) { i ->
                            val r = table[i]
                            val sign = if (r.netRunRate > 0) "+" else ""
                            PointsLine(listOf("${i + 1}", data.team(r.teamId).code, "${r.played}", "${r.won}", "${r.lost}",
                                "${r.tied}", "${r.noResult}", "${r.points}", sign + decimal(r.netRunRate)),
                                Modifier.clickable { nav.team(r.teamId) })
                            HorizontalDivider()
                        }
                        item {
                            Text(stringResource(R.string.table_note), Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PointsLine(cells: List<String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp)) {
        cells.forEachIndexed { i, cell ->
            val size = when (i) {
                0 -> Modifier.width(22.dp)
                1 -> Modifier.weight(1f)
                8 -> Modifier.width(52.dp)
                else -> Modifier.width(30.dp)
            }
            Text(cell, size, textAlign = if (i > 1) TextAlign.End else TextAlign.Start,
                style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}

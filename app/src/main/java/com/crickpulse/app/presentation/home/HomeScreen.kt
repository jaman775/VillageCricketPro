package com.crickpulse.app.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crickpulse.app.R
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.data.local.Toggle
import com.crickpulse.app.data.local.UserState
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.presentation.settings.LanguageButton

@Composable
fun HomeScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav) {
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val live = data.matches.filter { it.status == MatchStatus.LIVE }
    val recent = data.matches.filter { it.status == MatchStatus.COMPLETED }.sortedByDescending { it.startMillis }.take(3)
    val upcoming = data.matches.filter { it.status == MatchStatus.UPCOMING }.sortedBy { it.startMillis }.take(3)
    val stars = remember(data.players) { data.players.sortedByDescending { it.stats.battingRating }.take(8) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.ic_logo), null, Modifier.size(32.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.app_name), maxLines = 1)
                }
            },
            actions = {
                IconButton(onClick = { nav.go("search") }) { Icon(Icons.Filled.Search, stringResource(R.string.search)) }
                IconButton(onClick = { nav.go("notifications") }) { Icon(Icons.Filled.Notifications, stringResource(R.string.notifications)) }
                LanguageButton()
            }
        )
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                if (data.isDemo) item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(stringResource(R.string.demo_banner), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.simulate), Modifier.weight(1f))
                            Switch(user.isOn(Toggle.SIMULATION), { vm.setToggle(Toggle.SIMULATION, it) })
                        }
                    }
                }
                item { SectionHeader(stringResource(R.string.live_matches)) { nav.tab("matches") } }
                item {
                    if (live.isEmpty()) EmptyState() else LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(live, key = { it.id }) { MatchCard(data, it, { nav.match(it.id) }, Modifier.width(310.dp)) }
                    }
                }
                item { SectionHeader(stringResource(R.string.recent_matches)) { nav.go("matches?tab=2") } }
                items(recent, key = { it.id }) {
                    MatchCard(data, it, { nav.match(it.id) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                }
                item { SectionHeader(stringResource(R.string.upcoming_matches)) { nav.go("matches?tab=1") } }
                items(upcoming, key = { it.id }) {
                    MatchCard(data, it, { nav.match(it.id) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                }
                item { SectionHeader(stringResource(R.string.featured_series)) { nav.tab("series") } }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(data.series, key = { it.id }) { s ->
                            OutlinedCard(onClick = { nav.series(s.id) }, modifier = Modifier.width(220.dp).height(96.dp)) {
                                Text(s.name.str(), Modifier.padding(14.dp), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
                item { SectionHeader(stringResource(R.string.top_news)) { nav.tab("news") } }
                items(data.news.take(3), key = { it.id }) { NewsCard(it) { nav.article(it.id) } }
                val favorites = data.teams.filter { user.isSaved(SavedKind.TEAM, it.id) }
                item { SectionHeader(stringResource(R.string.favorite_teams)) { nav.go("favorites") } }
                if (favorites.isEmpty()) item { EmptyState() }
                items(favorites, key = { "favorite-${it.id}" }) { TeamRow(it, { nav.team(it.id) }) }
                item { SectionHeader(stringResource(R.string.popular_teams)) { nav.go("teams") } }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                        items(data.teams.filter { it.isNational }, key = { it.id }) { t ->
                            Column(Modifier.width(88.dp).clickable { nav.team(t.id) }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(t.flag, style = MaterialTheme.typography.headlineMedium)
                                Text(t.name.str(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                item { SectionHeader(stringResource(R.string.featured_players)) { nav.go("players") } }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                        items(stars, key = { it.id }) { p ->
                            Column(Modifier.width(96.dp).clickable { nav.player(p.id) }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Avatar(p, 56)
                                Text(p.name.str(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

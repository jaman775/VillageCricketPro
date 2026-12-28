package com.crickpulse.app.presentation.teams

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crickpulse.app.R
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.data.local.UserState
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.domain.usecase.RankingsUseCase
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav

@Composable
fun TeamsScreen(data: CricketData, nav: Nav) {
    Page(stringResource(R.string.teams), nav::back) {
        LazyColumn { items(data.teams, key = { it.id }) { TeamRow(it, { nav.team(it.id) }) } }
    }
}

@Composable
fun TeamScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav, id: String) {
    val team = data.team(id)
    val squadIds = data.matches.firstOrNull { it.teamAId == id }?.squadA
        ?: data.matches.firstOrNull { it.teamBId == id }?.squadB
        ?: data.players.filter { it.teamId == id }.map { it.id }
    val played = data.matches.filter { it.status == MatchStatus.COMPLETED && (it.teamAId == id || it.teamBId == id) }
    val results = played.mapNotNull { it.result }
    val won = results.count { it.winner == id }
    val lost = results.count { it.winner != null && it.winner != id }
    Page(team.name.str(), nav::back, actions = {
        SaveButton(SavedKind.TEAM, user.isSaved(SavedKind.TEAM, id)) { vm.toggleSaved(SavedKind.TEAM, id) }
    }) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(team.flag, style = MaterialTheme.typography.displayMedium)
                    Text(team.name.str(), style = MaterialTheme.typography.headlineSmall)
                }
            }
            item { SectionHeader(stringResource(R.string.team_stats)) }
            item { Text(stringResource(
                R.string.record, "${played.size}", "$won", "$lost", "${results.count { it == MatchResult.Tie }}",
                "${results.count { it == MatchResult.Draw }}", "${results.count { it == MatchResult.NoResult }}"
            ), Modifier.padding(horizontal = 16.dp)) }
            if (team.isNational) {
                item { SectionHeader(stringResource(R.string.team_rankings)) { nav.go("rankings") } }
                items(Format.entries) { f ->
                    val rank = RankingsUseCase().teams(data, f).indexOfFirst { it.id == id } + 1
                    Text(stringResource(R.string.rank_value, formatLabel(f), "$rank", "${team.ratings[f] ?: 0}"),
                        Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
            }
            item { SectionHeader(stringResource(R.string.players)) }
            items(squadIds.mapNotNull(data::playerOrNull)) { p -> PlayerRow(data, p, { nav.player(p.id) }) }
        }
    }
}

package com.crickpulse.app.presentation.rankings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.domain.usecase.RankingType
import com.crickpulse.app.domain.usecase.RankingsUseCase
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.decimal

private fun label(type: RankingType) = when (type) {
    RankingType.TEAMS -> R.string.rank_teams
    RankingType.BATTING -> R.string.rank_bat
    RankingType.BOWLING -> R.string.rank_bowl
    RankingType.ALL_ROUNDERS -> R.string.rank_all
    RankingType.RUNS -> R.string.top_runs
    RankingType.WICKETS -> R.string.top_wickets
    RankingType.SIXES -> R.string.most_sixes
    RankingType.AVERAGE -> R.string.best_avg
    RankingType.FIGURES -> R.string.best_figures
}

private fun value(type: RankingType, s: CareerStats) = when (type) {
    RankingType.BATTING -> "${s.battingRating}"
    RankingType.BOWLING -> "${s.bowlingRating}"
    RankingType.ALL_ROUNDERS -> "${(s.battingRating + s.bowlingRating) / 2}"
    RankingType.RUNS -> "${s.runs}"
    RankingType.WICKETS -> "${s.wickets}"
    RankingType.SIXES -> "${s.sixes}"
    RankingType.AVERAGE -> decimal(s.average)
    RankingType.FIGURES -> "${s.bestWickets}/${s.bestRuns}"
    RankingType.TEAMS -> ""
}

@Composable
fun RankingsScreen(data: CricketData, nav: Nav) {
    var type by rememberSaveable { mutableStateOf(RankingType.TEAMS) }
    var format by rememberSaveable { mutableStateOf(Format.T20) }
    val useCase = remember { RankingsUseCase() }
    Page(stringResource(R.string.rankings), nav::back) {
        Column {
            Text(stringResource(R.string.sample_note), Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall)
            ChipRow(RankingType.entries, type, { stringResource(label(it)) }) { type = it }
            // Only team ratings differ by format; player numbers are career-wide samples.
            if (type == RankingType.TEAMS) ChipRow(Format.entries, format, { formatLabel(it) }) { format = it }
            key(type, format) {
                LazyColumn {
                    if (type == RankingType.TEAMS) {
                        val teams = useCase.teams(data, format)
                        items(teams.size) { i ->
                            val t = teams[i]
                            TeamRow(t, { nav.team(t.id) }, "${t.ratings[format] ?: 0}", i + 1)
                        }
                    } else {
                        val players = useCase.players(data, type)
                        items(players.size) { i ->
                            val p = players[i]
                            PlayerRow(data, p, { nav.player(p.id) }, value(type, p.stats), i + 1)
                        }
                    }
                }
            }
        }
    }
}

package com.crickpulse.app.presentation.players

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.crickpulse.app.domain.usecase.PlayerRecordUseCase
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crickpulse.app.R
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.data.local.UserState
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.decimal

@Composable
fun PlayersScreen(data: CricketData, nav: Nav) {
    Page(stringResource(R.string.players), nav::back) {
        LazyColumn { items(data.players, key = { it.id }) { PlayerRow(data, it, { nav.player(it.id) }) } }
    }
}

@Composable
private fun Stat(label: Int, value: String) {
    ListItem(headlineContent = { Text(stringResource(label)) }, trailingContent = { Text(value) })
}

@Composable
fun PlayerScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav, id: String) {
    val p = data.playerOrNull(id)
    Page(p?.name?.str() ?: stringResource(R.string.players), nav::back, actions = {
        if (p != null) SaveButton(SavedKind.PLAYER, user.isSaved(SavedKind.PLAYER, id)) {
            vm.toggleSaved(SavedKind.PLAYER, id)
        }
    }) {
        if (p == null) EmptyState() else Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(p, 96)
                Text(p.name.str(), style = MaterialTheme.typography.headlineSmall)
                DemoTag()
            }
            val team = data.team(p.teamId)
            ListItem(
                modifier = Modifier.clickable { nav.team(team.id) },
                headlineContent = { Text(stringResource(R.string.country)) },
                trailingContent = { Text("${team.flag} ${team.name.str()}") }
            )
            Stat(R.string.role, stringResource(when (p.role) {
                Role.BATTER -> R.string.role_bat
                Role.KEEPER -> R.string.role_wk
                Role.ALL_ROUNDER -> R.string.role_all
                Role.BOWLER -> R.string.role_bowl
            }))
            Stat(R.string.batting_style, stringResource(if (p.battingStyle == BatStyle.RIGHT) R.string.right_hand else R.string.left_hand))
            Stat(R.string.bowling_style, stringResource(when (p.bowlingStyle) {
                BowlStyle.PACE -> R.string.pace
                BowlStyle.LEFT_PACE -> R.string.left_pace
                BowlStyle.OFF_SPIN -> R.string.off_spin
                BowlStyle.LEG_SPIN -> R.string.leg_spin
                BowlStyle.NONE -> R.string.none
            }))
            val record = remember(data.matches, id) { PlayerRecordUseCase()(data, id) }
            SectionHeader(stringResource(R.string.match_record))
            Text(stringResource(R.string.record_batting, "${record.innings}", "${record.runs}", "${record.balls}"),
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            Text(stringResource(R.string.record_bowling, "${record.wickets}", "${record.conceded}"),
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            SectionHeader(stringResource(R.string.career))
            val s = p.stats
            Stat(R.string.stat_matches, "${s.matches}")
            Stat(R.string.stat_runs, "${s.runs}")
            Stat(R.string.stat_avg, decimal(s.average))
            Stat(R.string.stat_sr, decimal(s.strikeRate))
            Stat(R.string.stat_sixes, "${s.sixes}")
            if (s.wickets > 0) {
                Stat(R.string.stat_wickets, "${s.wickets}")
                Stat(R.string.stat_economy, decimal(s.economy))
                Stat(R.string.stat_best, "${s.bestWickets}/${s.bestRuns}")
            }
            SectionHeader(stringResource(R.string.recent_form))
            Text(p.recentScores.joinToString(", "), Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
        }
    }
}

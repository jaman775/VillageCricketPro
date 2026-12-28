package com.crickpulse.app.presentation.scorecard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.os.Build
import android.widget.Toast
import com.crickpulse.app.R
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.data.local.Toggle
import com.crickpulse.app.data.local.UserState
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.commentary.commentaryItems
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.*

@Composable
fun MatchScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav, id: String) {
    val match = data.match(id)
    if (match == null) {
        Page(stringResource(R.string.nav_matches), nav::back) { EmptyState() }
        return
    }
    var tab by rememberSaveable { mutableIntStateOf(if (match.status == MatchStatus.LIVE) 1 else 0) }
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    val all = match.allInnings
    val inningsIndex = (picked ?: all.lastIndex).coerceIn(0, all.lastIndex.coerceAtLeast(0))
    val title = "${data.team(match.teamAId).name.str()} – ${data.team(match.teamBId).name.str()}"

    Page(title, nav::back, actions = {
        if (data.isDemo) DemoTag()
        SaveButton(SavedKind.MATCH, user.isSaved(SavedKind.MATCH, id)) { vm.toggleSaved(SavedKind.MATCH, id) }
    }) {
        Column {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                listOf(R.string.tab_info, R.string.tab_live, R.string.tab_scorecard, R.string.tab_commentary, R.string.tab_squads)
                    .forEachIndexed { i, label ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(label)) })
                    }
            }
            if ((tab == 2 || tab == 3) && all.size > 1) {
                ChipRow(all.indices.toList(), inningsIndex, {
                    val label = if (it >= match.innings.size) stringResource(R.string.super_over)
                    else stringResource(R.string.innings_n, (it + 1).toString())
                    "${data.team(all[it].battingTeamId).code} $label"
                }) { picked = it }
            }
            key(tab, inningsIndex) {
                val listState = rememberLazyListState()
                // Follow new deliveries only while the reader is already at the top.
                LaunchedEffect(all.getOrNull(inningsIndex)?.deliveries?.size) {
                    if (tab == 3 && listState.firstVisibleItemIndex <= 1) listState.scrollToItem(0)
                }
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
                    val innings = all.getOrNull(inningsIndex)
                    when (tab) {
                        0 -> item { InfoTab(vm, data, user, match) }
                        1 -> item { LiveTab(data, match, nav) { tab = 2 } }
                        2 -> if (innings == null) item { EmptyState(stringResource(R.string.yet_to_start)) }
                             else scorecardItems(data, innings, nav)
                        3 -> if (innings == null) item { EmptyState(stringResource(R.string.yet_to_start)) }
                             else commentaryItems(data, innings, match.format)
                        else -> {
                            listOf(match.teamAId to match.squadA, match.teamBId to match.squadB).forEach { (teamId, squad) ->
                                item { SectionHeader(data.team(teamId).name.str()) { nav.team(teamId) } }
                                items(squad.mapNotNull(data::playerOrNull)) { p -> PlayerRow(data, p, { nav.player(p.id) }) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: Int, value: String) {
    ListItem(overlineContent = { Text(stringResource(label)) }, headlineContent = { Text(value) })
}

@Composable
private fun InfoTab(vm: CricketViewModel, data: CricketData, user: UserState, m: CricketMatch) {
    val context = LocalContext.current
    val series = data.series.firstOrNull { it.id == m.seriesId }
    val label = "${data.team(m.teamAId).name.str()} – ${data.team(m.teamBId).name.str()}"
    val set = stringResource(R.string.reminder_set)
    val denied = stringResource(R.string.allow_notifications)
    fun remind() {
        if (Notifier.allowed(context)) {
            vm.setToggle(Toggle.REMINDERS, true)
            Notifier.scheduleReminder(context, m.number, label, m.startMillis)
            Toast.makeText(context, set, Toast.LENGTH_SHORT).show()
        } else Toast.makeText(context, denied, Toast.LENGTH_LONG).show()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { remind() }

    Column {
        Text(label, Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall)
        InfoRow(R.string.tournament, series?.name?.str().orEmpty())
        InfoRow(R.string.format, "${formatLabel(m.format)}, #${m.number}")
        m.dayAndSession?.let { (day, session) ->
            InfoRow(R.string.status, stringResource(R.string.day_session, "$day", "$session"))
        }
        InfoRow(R.string.venue, m.venue.str())
        InfoRow(R.string.date_time, dateText(m.startMillis, isBangla()))
        val toss = m.toss
        InfoRow(R.string.toss, if (toss == null) stringResource(R.string.toss_pending) else stringResource(
            if (toss.choseToBat) R.string.toss_bat else R.string.toss_field, data.team(toss.winnerId).name.str()
        ))
        InfoRow(R.string.status, stringResource(when (m.status) {
            MatchStatus.LIVE -> R.string.live
            MatchStatus.UPCOMING -> R.string.upcoming
            MatchStatus.COMPLETED -> R.string.completed
        }))
        if (m.result != null) InfoRow(R.string.result, resultText(context, data, m, isBangla()))
        if (m.status == MatchStatus.UPCOMING && user.isOn(Toggle.REMINDERS)) {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= 33 && !Notifier.allowed(context))
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else remind()
                },
                modifier = Modifier.padding(16.dp)
            ) { Text(stringResource(R.string.remind_me)) }
        }
    }
}

@Composable
private fun LiveTab(data: CricketData, m: CricketMatch, nav: Nav, openScorecard: () -> Unit) {
    val inn = m.current
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MatchCard(data, m, openScorecard)
        m.dayAndSession?.let { (day, session) -> Text(stringResource(R.string.day_session, "$day", "$session")) }
        if (inn == null) return@Column
        m.target?.let { Text(stringResource(R.string.target, it.toString())) }
        if (m.status == MatchStatus.LIVE) {
            Text(stringResource(R.string.current_innings) + ": " + data.team(inn.battingTeamId).name.str())
            Text(stringResource(R.string.at_crease), style = MaterialTheme.typography.titleMedium)
            listOfNotNull(inn.strikerId, inn.nonStrikerId).forEach { id ->
                val line = inn.batting.firstOrNull { it.playerId == id } ?: return@forEach
                val star = if (id == inn.strikerId) " *" else ""
                Row(Modifier.fillMaxWidth().clickable { nav.player(id) }.padding(vertical = 8.dp)) {
                    Text((data.playerOrNull(id)?.name?.str() ?: id) + star, Modifier.weight(1f))
                    Text("${line.runs} (${line.balls})")
                }
            }
            val bowlerId = inn.deliveries.lastOrNull()?.bowlerId
            inn.bowling.firstOrNull { it.playerId == bowlerId }?.let { b ->
                Text(stringResource(R.string.current_bowler), style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth().clickable { nav.player(b.playerId) }.padding(vertical = 8.dp)) {
                    Text(data.playerOrNull(b.playerId)?.name?.str() ?: b.playerId, Modifier.weight(1f))
                    Text("${oversText(b.balls)}-${b.maidens}-${b.runs}-${b.wickets}")
                }
            }
        }
        Text(stringResource(R.string.recent_balls), style = MaterialTheme.typography.titleMedium)
        PulseStrip(inn.deliveries)
    }
}

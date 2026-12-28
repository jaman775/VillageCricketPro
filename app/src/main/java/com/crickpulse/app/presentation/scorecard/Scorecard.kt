package com.crickpulse.app.presentation.scorecard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.decimal
import com.crickpulse.app.utils.oversText

@Composable
private fun nameOf(data: CricketData, id: String) = data.playerOrNull(id)?.name?.str() ?: id

@Composable
private fun TableRow(
    name: String, cells: List<String>, header: Boolean = false, note: String? = null, onClick: (() -> Unit)? = null
) {
    val base = Modifier.fillMaxWidth()
        .then(if (header) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 12.dp, vertical = 8.dp)
    Row(base) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        cells.forEachIndexed { i, cell ->
            Text(cell, Modifier.width(if (i == cells.lastIndex) 48.dp else 32.dp), textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (i == 0 && !header) FontWeight.Bold else null)
        }
    }
}

@Composable
private fun dismissalText(data: CricketData, d: Dismissal?): String {
    if (d == null) return stringResource(R.string.not_out)
    val bowler = nameOf(data, d.bowlerId)
    val fielder = nameOf(data, d.fielderId)
    return when (d.kind) {
        DismissalKind.BOWLED -> stringResource(R.string.d_bowled, bowler)
        DismissalKind.CAUGHT -> stringResource(R.string.d_caught, fielder, bowler)
        DismissalKind.LBW -> stringResource(R.string.d_lbw, bowler)
        DismissalKind.RUN_OUT -> stringResource(R.string.d_runout, fielder)
        DismissalKind.STUMPED -> stringResource(R.string.d_stumped, fielder, bowler)
    }
}

fun LazyListScope.scorecardItems(data: CricketData, innings: Innings, nav: Nav) {
    item {
        Column(Modifier.padding(16.dp)) {
            Text(data.team(innings.battingTeamId).name.str(), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.summary, innings.runs.toString(), innings.wickets.toString(), oversText(innings.balls)))
            if (innings.followOn) Text(stringResource(R.string.follow_on), color = MaterialTheme.colorScheme.primary)
            if (innings.declared) Text(stringResource(R.string.declared), color = MaterialTheme.colorScheme.primary)
        }
    }
    item {
        TableRow(stringResource(R.string.batter), listOf(
            stringResource(R.string.r), stringResource(R.string.b), stringResource(R.string.fours),
            stringResource(R.string.sixes), stringResource(R.string.sr)), header = true)
    }
    items(innings.batting) { line ->
        TableRow(
            nameOf(data, line.playerId),
            listOf("${line.runs}", "${line.balls}", "${line.fours}", "${line.sixes}", decimal(line.strikeRate, 1)),
            note = if (line.retiredHurt) stringResource(R.string.d_retired) else dismissalText(data, line.dismissal),
            onClick = { nav.player(line.playerId) }
        )
        HorizontalDivider()
    }
    item {
        val e = innings.extras
        TableRow(stringResource(R.string.extras), listOf("${e.total}"),
            note = stringResource(R.string.extras_detail, "${e.wides}", "${e.noBalls}", "${e.byes}", "${e.legByes}"))
        TableRow(stringResource(R.string.total), listOf("${innings.runs}/${innings.wickets}"))
    }
    item {
        TableRow(stringResource(R.string.bowler), listOf(
            stringResource(R.string.o), stringResource(R.string.m), stringResource(R.string.r),
            stringResource(R.string.w), stringResource(R.string.econ)), header = true)
    }
    items(innings.bowling) { line ->
        TableRow(
            nameOf(data, line.playerId),
            listOf(oversText(line.balls), "${line.maidens}", "${line.runs}", "${line.wickets}", decimal(line.economy, 1)),
            onClick = { nav.player(line.playerId) }
        )
        HorizontalDivider()
    }
    item { SectionHeader(stringResource(R.string.fow)) }
    if (innings.fallOfWickets.isEmpty()) item { EmptyState() }
    items(innings.fallOfWickets) { f ->
        TableRow(nameOf(data, f.playerId), listOf("${f.wicket}-${f.score}"),
            note = stringResource(R.string.overs_short, oversText(f.balls)))
    }
    item { SectionHeader(stringResource(R.string.partnerships)) }
    items(innings.partnerships) { p ->
        ListItem(
            headlineContent = { Text("${nameOf(data, p.batterA)}, ${nameOf(data, p.batterB)}") },
            trailingContent = { Text(stringResource(R.string.partnership_value, "${p.runs}", "${p.balls}")) }
        )
    }
}

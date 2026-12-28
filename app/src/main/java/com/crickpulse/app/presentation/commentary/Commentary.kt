package com.crickpulse.app.presentation.commentary

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.components.*

private data class Line(val ball: Ball, val index: Int, val runs: Int, val wickets: Int, val overRuns: Int, val overWickets: Int, val endsOver: Boolean, val legalBefore: Int)

private fun lines(balls: List<Ball>): List<Line> {
    var runs = 0
    var wickets = 0
    var overRuns = 0
    var overWickets = 0
    var legal = 0
    var inningsLegal = 0
    return balls.mapIndexed { i, b ->
        if (i == 0 || balls[i - 1].over != b.over) { overRuns = 0; overWickets = 0; legal = 0 }
        runs += b.totalRuns
        overRuns += b.totalRuns
        if (b.dismissal != null) { wickets++; overWickets++ }
        val before = inningsLegal
        if (b.isLegal) { legal++; inningsLegal++ }
        Line(b, i, runs, wickets, overRuns, overWickets, b.isLegal && legal == 6, before)
    }.asReversed()
}

@Composable
private fun commentaryText(data: CricketData, b: Ball): String {
    val bangla = isBangla()
    b.text?.let { return it.str() }
    fun name(id: String) = data.playerOrNull(id)?.name?.get(bangla) ?: id
    val out = b.outPlayerId
    if (b.dismissal?.kind == DismissalKind.RUN_OUT && out != null) {
        return stringResource(R.string.cm_runout, name(b.bowlerId), name(b.batterId), name(out))
    }
    val id = when {
        b.dismissal != null -> R.string.cm_wicket
        b.extra == ExtraType.WIDE -> R.string.cm_wide
        b.extra == ExtraType.NO_BALL -> R.string.cm_noball
        b.extra == ExtraType.BYE -> R.string.cm_bye
        b.extra == ExtraType.LEG_BYE -> R.string.cm_legbye
        b.runs == 0 -> if ((b.over + b.ball) % 2 == 0) R.string.cm_dot_1 else R.string.cm_dot_2
        b.runs == 1 -> R.string.cm_one
        b.runs == 2 -> R.string.cm_two
        b.runs == 3 -> R.string.cm_three
        b.runs == 4 -> R.string.cm_four
        else -> R.string.cm_six
    }
    val text = stringResource(id, name(b.bowlerId), name(b.batterId))
    val retired = b.retiredHurtId ?: return text
    return text + " " + stringResource(R.string.cm_retired, name(retired))
}

/** Newest first, with a summary above each completed over. */
fun LazyListScope.commentaryItems(data: CricketData, innings: Innings, format: Format) {
    val list = lines(innings.deliveries)
    items(list.size, key = { list[it].index }) { position ->
        val line = list[position]
        Column {
            if (line.endsOver) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.over_summary, "${line.ball.over + 1}", "${line.overRuns}",
                            "${line.overWickets}", "${line.runs}/${line.wickets}"),
                        Modifier.padding(12.dp), style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            val latest = position == 0
            Surface(color = if (latest) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface) {
                ListItem(
                    leadingContent = { BallDot(line.ball, highlight = latest) },
                    overlineContent = {
                        val number = "${line.ball.over}.${line.ball.ball}"
                        val at = innings.startBall + line.legalBefore
                        val day = if (format == Format.TEST) "  " + stringResource(
                            R.string.day_session, "${at / 540 + 1}", "${at % 540 / 180 + 1}"
                        ) else ""
                        val newest = if (latest) "  " + stringResource(R.string.latest_ball) else ""
                        Text(number + newest + day)
                    },
                    headlineContent = { Text(commentaryText(data, line.ball), style = MaterialTheme.typography.bodyMedium) }
                )
            }
            HorizontalDivider()
        }
    }
}

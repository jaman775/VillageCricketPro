package com.crickpulse.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.crickpulse.app.R
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.theme.BoundaryBlue
import com.crickpulse.app.presentation.theme.WicketRed
import com.crickpulse.app.utils.*

@Composable @ReadOnlyComposable
fun isBangla() = LocalConfiguration.current.locales[0].language == "bn"

@Composable @ReadOnlyComposable
fun LText.str() = get(isBangla())

@Composable
fun formatLabel(format: Format) = stringResource(
    when (format) { Format.T20 -> R.string.t20; Format.ODI -> R.string.odi; Format.TEST -> R.string.test }
)

@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            },
            actions = actions
        )
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
fun SectionHeader(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (onSeeAll != null) TextButton(onClick = onSeeAll) { Text(stringResource(R.string.see_all)) }
    }
}

@Composable
fun <T> ChipRow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
        }
    }
}

@Composable
fun DemoTag() {
    Text(
        stringResource(R.string.demo),
        Modifier.clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
fun EmptyState(text: String = stringResource(R.string.empty)) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun SaveButton(kind: SavedKind, saved: Boolean, onClick: () -> Unit) {
    val star = kind == SavedKind.TEAM || kind == SavedKind.PLAYER
    val icon = if (star) { if (saved) Icons.Filled.Star else Icons.Filled.StarBorder }
    else { if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder }
    val label = if (star) { if (saved) R.string.remove_favorite else R.string.add_favorite }
    else { if (saved) R.string.remove_bookmark else R.string.bookmark }
    IconButton(onClick = onClick) {
        Icon(icon, stringResource(label), tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun BallDot(ball: Ball, highlight: Boolean = false) {
    val plain = MaterialTheme.colorScheme.outline
    val (label, color) = when {
        ball.dismissal != null -> stringResource(R.string.ball_w) to WicketRed
        ball.extra == ExtraType.WIDE -> stringResource(R.string.ball_wd) to plain
        ball.extra == ExtraType.NO_BALL -> stringResource(R.string.ball_nb) to plain
        ball.extra == ExtraType.BYE -> stringResource(R.string.ball_b, "${ball.extraRuns}") to plain
        ball.extra == ExtraType.LEG_BYE -> stringResource(R.string.ball_lb, "${ball.extraRuns}") to plain
        ball.runs == 4 || ball.runs == 6 -> "${ball.runs}" to BoundaryBlue
        else -> "${ball.runs}" to plain
    }
    Box(
        Modifier.size(if (highlight) 36.dp else 28.dp).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
}

/** The "pulse": the last six deliveries at a glance. */
@Composable
fun PulseStrip(balls: List<Ball>) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        val recent = balls.takeLast(6)
        recent.forEachIndexed { i, b -> BallDot(b, highlight = i == recent.lastIndex) }
    }
}

@Composable
fun scoreText(m: CricketMatch, teamId: String): String =
    m.innings.filter { it.battingTeamId == teamId }.map {
        "${it.runs}/${it.wickets} (${stringResource(R.string.overs_short, oversText(it.balls))})"
    }.joinToString(" & ")

/** One line describing where the match stands. */
@Composable
fun situation(data: CricketData, m: CricketMatch): String {
    if (m.status == MatchStatus.UPCOMING) return stringResource(R.string.starts_at, dateText(m.startMillis, isBangla()))
    if (m.status == MatchStatus.COMPLETED) return resultText(LocalContext.current, data, m, isBangla())
    if (m.superOvers.isNotEmpty()) return stringResource(R.string.super_over)
    val inn = m.current ?: return ""
    val batting = data.team(inn.battingTeamId).name.str()
    val target = m.target
    val other = if (inn.battingTeamId == m.teamAId) m.teamBId else m.teamAId
    if (target != null) {
        val need = (target - inn.runs).coerceAtLeast(0).toString()
        val left = m.ballsRemaining
        return if (left == null) stringResource(R.string.need_test, batting, need)
        else stringResource(R.string.need_runs, batting, need, left.toString())
    }
    if (m.innings.size == 1) return stringResource(R.string.first_innings, batting)
    val lead = m.runsFor(inn.battingTeamId) - m.runsFor(other)
    return when {
        lead > 0 -> stringResource(R.string.lead_by, batting, lead.toString())
        lead < 0 -> stringResource(R.string.trail_by, batting, (-lead).toString())
        else -> stringResource(R.string.level)
    }
}

@Composable
fun TeamScoreRow(team: Team, score: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(team.flag, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(10.dp))
        Text(team.name.str(), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 2)
        Spacer(Modifier.width(8.dp))
        Text(score, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
}

@Composable
fun MatchCard(data: CricketData, match: CricketMatch, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val series = data.series.firstOrNull { it.id == match.seriesId }
    ElevatedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${formatLabel(match.format)}, ${series?.name?.str().orEmpty()}", Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (match.status == MatchStatus.LIVE) {
                    Text(stringResource(R.string.live), color = WicketRed, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(6.dp))
                }
                if (data.isDemo) DemoTag()
            }
            TeamScoreRow(data.team(match.teamAId), scoreText(match, match.teamAId))
            TeamScoreRow(data.team(match.teamBId), scoreText(match, match.teamBId))
            Text(situation(data, match), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            val inn = match.current
            if (match.status == MatchStatus.LIVE && inn != null) {
                PulseStrip(inn.deliveries)
                val crr = stringResource(R.string.crr, decimal(inn.runRate))
                val rrr = match.requiredRunRate?.let { "   " + stringResource(R.string.rrr, decimal(it)) }.orEmpty()
                Text(crr + rrr, style = MaterialTheme.typography.labelMedium)
            }
            Text(match.venue.str(), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

fun artRes(art: ArticleArt) = when (art) {
    ArticleArt.STADIUM -> R.drawable.art_stadium
    ArticleArt.BALL -> R.drawable.art_ball
    ArticleArt.WICKET -> R.drawable.art_wicket
}

@Composable
fun NewsCard(article: NewsArticle, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = artRes(article.art), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(96.dp, 68.dp).clip(RoundedCornerShape(10.dp))
        )
        Column(Modifier.padding(start = 12.dp)) {
            Text(article.title.str(), style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(dateText(article.publishedMillis, isBangla(), withTime = false),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Avatar(player: Player, size: Int = 44) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(player.name.str().split(" ").joinToString("") { it.take(1) },
            color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PlayerRow(data: CricketData, player: Player, onClick: () -> Unit, trailing: String? = null, position: Int? = null) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (position != null) Text("$position", Modifier.width(28.dp))
                Avatar(player)
            }
        },
        headlineContent = { Text(player.name.str()) },
        supportingContent = { Text(data.team(player.teamId).name.str()) },
        trailingContent = trailing?.let { { Text(it, fontWeight = FontWeight.Bold) } }
    )
}

@Composable
fun TeamRow(team: Team, onClick: () -> Unit, trailing: String? = null, position: Int? = null) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (position != null) Text("$position", Modifier.width(28.dp))
                Text(team.flag, style = MaterialTheme.typography.headlineSmall)
            }
        },
        headlineContent = { Text(team.name.str()) },
        trailingContent = trailing?.let { { Text(it, fontWeight = FontWeight.Bold) } }
    )
}

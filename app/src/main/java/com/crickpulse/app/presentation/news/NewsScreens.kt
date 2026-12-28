package com.crickpulse.app.presentation.news

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.crickpulse.app.R
import com.crickpulse.app.data.local.SavedKind
import com.crickpulse.app.data.local.UserState
import com.crickpulse.app.domain.model.*
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.dateText

private val sections = listOf(
    R.string.news_latest to null,
    R.string.news_featured to null,
    R.string.international to NewsCategory.INTERNATIONAL,
    R.string.news_bangladesh to NewsCategory.BANGLADESH,
    R.string.news_india to NewsCategory.INDIA,
    R.string.news_pakistan to NewsCategory.PAKISTAN,
    R.string.leagues to NewsCategory.LEAGUES
)

@Composable
fun NewsScreen(data: CricketData, nav: Nav) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val shown = data.news.filter {
        if (selected == 1) it.featured else sections[selected].second.let { c -> c == null || it.category == c }
    }.sortedByDescending { it.publishedMillis }
    Page(stringResource(R.string.nav_news)) {
        Column {
            ChipRow(sections.indices.toList(), selected, { stringResource(sections[it].first) }) { selected = it }
            LazyColumn(Modifier.fillMaxSize()) {
                if (shown.isEmpty()) item { EmptyState() }
                items(shown, key = { it.id }) { NewsCard(it) { nav.article(it.id) } }
            }
        }
    }
}

@Composable
fun ArticleScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav, id: String) {
    val article = data.news.firstOrNull { it.id == id }
    Page(stringResource(R.string.nav_news), nav::back, actions = {
        if (article != null) SaveButton(SavedKind.NEWS, user.isSaved(SavedKind.NEWS, id)) {
            vm.toggleSaved(SavedKind.NEWS, id)
        }
    }) {
        if (article == null) EmptyState() else Column(Modifier.verticalScroll(rememberScrollState())) {
            AsyncImage(artRes(article.art), null, Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentScale = ContentScale.Crop)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DemoTag()
                Text(article.title.str(), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.published, dateText(article.publishedMillis, isBangla(), false)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(article.body.str(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

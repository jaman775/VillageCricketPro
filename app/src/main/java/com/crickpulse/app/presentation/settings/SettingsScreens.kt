package com.crickpulse.app.presentation.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.crickpulse.app.BuildConfig
import com.crickpulse.app.R
import com.crickpulse.app.data.local.*
import com.crickpulse.app.domain.model.CricketData
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.components.*
import com.crickpulse.app.presentation.navigation.Nav
import com.crickpulse.app.utils.Notifier

/** AppCompat persists the choice and recreates the activity. */
private fun setLanguage(tag: String) =
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

@Composable
fun LanguageButton() {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.Language, stringResource(R.string.language)) }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(text = { Text("English") }, onClick = { open = false; setLanguage("en") })
            DropdownMenuItem(text = { Text("বাংলা") }, onClick = { open = false; setLanguage("bn") })
        }
    }
}

@Composable
private fun Link(label: Int, onClick: () -> Unit) {
    ListItem(headlineContent = { Text(stringResource(label)) }, modifier = Modifier.clickable(onClick = onClick))
    HorizontalDivider()
}

@Composable
fun MoreScreen(nav: Nav) {
    Page(stringResource(R.string.nav_more)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Link(R.string.live_matches) { nav.tab("matches") }
            Link(R.string.schedule) { nav.go("matches?tab=1") }
            Link(R.string.teams) { nav.go("teams") }
            Link(R.string.players) { nav.go("players") }
            Link(R.string.rankings) { nav.go("rankings") }
            Link(R.string.search) { nav.go("search") }
            Link(R.string.favorites) { nav.go("favorites") }
            Link(R.string.notifications) { nav.go("notifications") }
            Link(R.string.settings) { nav.go("settings") }
        }
    }
}

@Composable
fun SettingsScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav) {
    Page(stringResource(R.string.settings), nav::back) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SectionHeader(stringResource(R.string.language))
            ChipRow(listOf("en", "bn"), if (isBangla()) "bn" else "en", { if (it == "bn") "বাংলা" else "English" }, ::setLanguage)
            SectionHeader(stringResource(R.string.theme))
            ChipRow(ThemeMode.entries, user.theme, {
                stringResource(when (it) {
                    ThemeMode.SYSTEM -> R.string.theme_system
                    ThemeMode.LIGHT -> R.string.theme_light
                    ThemeMode.DARK -> R.string.theme_dark
                })
            }, vm::setTheme)
            if (data.isDemo) {
                ToggleRow(vm, user, R.string.simulate, Toggle.SIMULATION)
                Link(R.string.restart_demo, vm::restartDemo)
            }
            Link(R.string.notifications) { nav.go("notifications") }
            Link(R.string.favorite_teams) { nav.go("favorites") }
            Link(R.string.about) { nav.go("info/about") }
            Link(R.string.privacy) { nav.go("info/privacy") }
            Link(R.string.terms) { nav.go("info/terms") }
            Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), Modifier.padding(16.dp))
        }
    }
}

@Composable
private fun ToggleRow(vm: CricketViewModel, user: UserState, label: Int, toggle: Toggle, onEnable: () -> Unit = {}) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        trailingContent = {
            Switch(user.isOn(toggle), { on -> vm.setToggle(toggle, on); if (on) onEnable() })
        }
    )
}

@Composable
fun NotificationsScreen(vm: CricketViewModel, user: UserState, nav: Nav) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun ask() {
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.allowed(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val title = stringResource(R.string.app_name)
    val body = stringResource(R.string.test_body)
    val denied = stringResource(R.string.allow_notifications)
    Page(stringResource(R.string.notifications), nav::back) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ToggleRow(vm, user, R.string.notify_reminders, Toggle.REMINDERS, ::ask)
            ToggleRow(vm, user, R.string.notify_wickets, Toggle.WICKETS, ::ask)
            ToggleRow(vm, user, R.string.notify_results, Toggle.RESULTS, ::ask)
            ToggleRow(vm, user, R.string.notify_favorites, Toggle.FAVORITES_ONLY)
            Button(
                onClick = {
                    if (Notifier.allowed(context)) Notifier.show(context, 9999, title, body)
                    else { Toast.makeText(context, denied, Toast.LENGTH_LONG).show(); ask() }
                },
                modifier = Modifier.padding(16.dp)
            ) { Text(stringResource(R.string.send_test)) }
        }
    }
}

@Composable
fun FavoritesScreen(vm: CricketViewModel, data: CricketData, user: UserState, nav: Nav) {
    val teams = data.teams.filter { user.isSaved(SavedKind.TEAM, it.id) }
    val players = data.players.filter { user.isSaved(SavedKind.PLAYER, it.id) }
    val matches = data.matches.filter { user.isSaved(SavedKind.MATCH, it.id) }
    val news = data.news.filter { user.isSaved(SavedKind.NEWS, it.id) }
    Page(stringResource(R.string.favorites), nav::back) {
        LazyColumn(Modifier.fillMaxSize()) {
            item { SectionHeader(stringResource(R.string.favorite_teams)) { nav.go("teams") } }
            if (teams.isEmpty()) item { EmptyState() }
            items(teams) { TeamRow(it, { nav.team(it.id) }) }
            item { SectionHeader(stringResource(R.string.favorite_players)) { nav.go("players") } }
            if (players.isEmpty()) item { EmptyState() }
            items(players) { PlayerRow(data, it, { nav.player(it.id) }) }
            item { SectionHeader(stringResource(R.string.bookmarked_matches)) }
            if (matches.isEmpty()) item { EmptyState() }
            items(matches) {
                MatchCard(data, it, { nav.match(it.id) }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }
            item { SectionHeader(stringResource(R.string.saved_news)) }
            if (news.isEmpty()) item { EmptyState() }
            items(news) { NewsCard(it) { nav.article(it.id) } }
        }
    }
}

@Composable
fun InfoScreen(nav: Nav, page: String) {
    val (title, body) = when (page) {
        "privacy" -> R.string.privacy to R.string.privacy_body
        "terms" -> R.string.terms to R.string.terms_body
        else -> R.string.about to R.string.about_body
    }
    Page(stringResource(title), nav::back) {
        Text(stringResource(body), Modifier.verticalScroll(rememberScrollState()).padding(16.dp))
    }
}

package com.crickpulse.app.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.crickpulse.app.R
import com.crickpulse.app.domain.model.CricketData
import com.crickpulse.app.domain.repository.DataState
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.home.HomeScreen
import com.crickpulse.app.presentation.matches.MatchesScreen
import com.crickpulse.app.presentation.news.ArticleScreen
import com.crickpulse.app.presentation.news.NewsScreen
import com.crickpulse.app.presentation.players.PlayerScreen
import com.crickpulse.app.presentation.players.PlayersScreen
import com.crickpulse.app.presentation.rankings.RankingsScreen
import com.crickpulse.app.presentation.scorecard.MatchScreen
import com.crickpulse.app.presentation.search.SearchScreen
import com.crickpulse.app.presentation.series.SeriesDetailScreen
import com.crickpulse.app.presentation.series.SeriesScreen
import com.crickpulse.app.presentation.settings.*
import com.crickpulse.app.presentation.teams.TeamScreen
import com.crickpulse.app.presentation.teams.TeamsScreen

class Nav(private val controller: NavHostController) {
    fun back() { controller.popBackStack() }
    fun go(route: String) { controller.navigate(route) { launchSingleTop = true } }
    fun tab(route: String) {
        controller.navigate(route) {
            popUpTo(controller.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun match(id: String) = go("match/$id")
    fun team(id: String) = go("team/$id")
    fun player(id: String) = go("player/$id")
    fun series(id: String) = go("seriesDetail/$id")
    fun article(id: String) = go("article/$id")
}

@Composable
fun CrickPulseNavHost(vm: CricketViewModel) {
    val state by vm.data.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize()) {
        when (val s = state) {
            DataState.Loading -> Column(
                Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.loading), Modifier.padding(top = 12.dp))
            }
            is DataState.Error -> Column(
                Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.error_load))
                Button(onClick = vm::refresh) { Text(stringResource(R.string.retry)) }
            }
            is DataState.Ready -> MainScaffold(vm, s.data)
        }
    }
}

@Composable
private fun MainScaffold(vm: CricketViewModel, data: CricketData) {
    val controller = rememberNavController()
    val nav = remember(controller) { Nav(controller) }
    val user by vm.user.collectAsStateWithLifecycle()
    val route = controller.currentBackStackEntryAsState().value?.destination?.route.orEmpty()
    // Remembers which bottom tab opened the current detail screen.
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("home") }
    val tabs = listOf(
        Triple("home", R.string.nav_home, Icons.Filled.Home),
        Triple("matches", R.string.nav_matches, Icons.Filled.SportsCricket),
        Triple("series", R.string.nav_series, Icons.Filled.EmojiEvents),
        Triple("news", R.string.nav_news, Icons.AutoMirrored.Filled.Article),
        Triple("more", R.string.nav_more, Icons.Filled.Menu)
    )
    LaunchedEffect(route) {
        tabs.firstOrNull { route == it.first || route.startsWith(it.first + "?") }?.let { section = it.first }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                tabs.forEach { (target, label, icon) ->
                    NavigationBarItem(
                        selected = section == target,
                        onClick = {
                            // Re-tapping the current section returns to its root.
                            if (section == target) controller.popBackStack(
                                if (target == "matches") "matches?tab={tab}" else target, false
                            ) else nav.tab(target)
                        },
                        icon = { Icon(icon, null) },
                        label = { Text(stringResource(label), maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            controller, startDestination = "home", modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(180)) }, popExitTransition = { fadeOut(tween(120)) }
        ) {
            composable("home") { HomeScreen(vm, data, user, nav) }
            composable(
                "matches?tab={tab}",
                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
            ) { MatchesScreen(data, nav, it.arguments?.getInt("tab") ?: 0) }
            composable("series") { SeriesScreen(data, nav) }
            composable("news") { NewsScreen(data, nav) }
            composable("more") { MoreScreen(nav) }
            composable("match/{id}") { MatchScreen(vm, data, user, nav, it.arguments?.getString("id").orEmpty()) }
            composable("seriesDetail/{id}") { SeriesDetailScreen(data, nav, it.arguments?.getString("id").orEmpty()) }
            composable("article/{id}") { ArticleScreen(vm, data, user, nav, it.arguments?.getString("id").orEmpty()) }
            composable("teams") { TeamsScreen(data, nav) }
            composable("team/{id}") { TeamScreen(vm, data, user, nav, it.arguments?.getString("id").orEmpty()) }
            composable("players") { PlayersScreen(data, nav) }
            composable("player/{id}") { PlayerScreen(vm, data, user, nav, it.arguments?.getString("id").orEmpty()) }
            composable("rankings") { RankingsScreen(data, nav) }
            composable("search") { SearchScreen(vm, data, user, nav) }
            composable("favorites") { FavoritesScreen(vm, data, user, nav) }
            composable("notifications") { NotificationsScreen(vm, user, nav) }
            composable("settings") { SettingsScreen(vm, data, user, nav) }
            composable("info/{page}") { InfoScreen(nav, it.arguments?.getString("page").orEmpty()) }
        }
    }
}

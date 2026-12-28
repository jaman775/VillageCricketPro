package com.crickpulse.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crickpulse.app.data.local.ThemeMode
import com.crickpulse.app.data.local.Toggle
import com.crickpulse.app.data.local.UiMirror
import com.crickpulse.app.utils.LocalPushHandler
import com.crickpulse.app.utils.PushMessageHandler
import com.crickpulse.app.utils.applyNightMode
import com.crickpulse.app.domain.model.CricketData
import com.crickpulse.app.domain.repository.DataState
import com.crickpulse.app.presentation.CricketViewModel
import com.crickpulse.app.presentation.navigation.CrickPulseNavHost
import com.crickpulse.app.presentation.theme.CrickPulseTheme
import com.crickpulse.app.utils.MatchEvent
import com.crickpulse.app.utils.detectEvents
import com.crickpulse.app.utils.resultText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as CrickPulseApp).container
        val mirror = UiMirror(this)
        mirror.language = resources.configuration.locales[0].language
        lifecycleScope.launch {
            container.preferences.state.collect { user ->
                mirror.reminders = user.isOn(Toggle.REMINDERS)
                mirror.theme = user.theme.name
                applyNightMode(user.theme.name)
            }
        }
        runSimulation()
        setContent {
            val vm: CricketViewModel = viewModel(factory = CricketViewModel.factory(container))
            val user by vm.user.collectAsStateWithLifecycle()
            val dark = when (user.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            CrickPulseTheme(dark) { CrickPulseNavHost(vm) }
        }
    }

    private val push: PushMessageHandler by lazy { LocalPushHandler(applicationContext) }

    /** Ticks and alerts run only while the app is visible. */
    private fun runSimulation() {
        val container = (application as CrickPulseApp).container
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    var previous: CricketData? = null
                    container.repository.state.collect { state ->
                        val data = (state as? DataState.Ready)?.data ?: return@collect
                        previous?.let { sendAlerts(it, data) }
                        previous = data
                    }
                }
                container.preferences.state.map { it.isOn(Toggle.SIMULATION) }
                    .distinctUntilChanged()
                    .collectLatest { on ->
                        while (on) {
                            delay(4_000)
                            container.repository.tick()
                        }
                    }
            }
        }
    }

    private suspend fun sendAlerts(old: CricketData, new: CricketData) {
        val user = (application as CrickPulseApp).container.preferences.state.first()
        val isBangla = resources.configuration.locales[0].language == "bn"
        detectEvents(old, new).forEach { event ->
            val m = event.match
            val favorite = user.saved.values.isNotEmpty() && (
                user.isSaved(com.crickpulse.app.data.local.SavedKind.TEAM, m.teamAId) ||
                    user.isSaved(com.crickpulse.app.data.local.SavedKind.TEAM, m.teamBId))
            if (user.isOn(Toggle.FAVORITES_ONLY) && !favorite) return@forEach
            val label = "${new.team(m.teamAId).name.get(isBangla)} – ${new.team(m.teamBId).name.get(isBangla)}"
            when (event) {
                is MatchEvent.Started -> if (user.isOn(Toggle.REMINDERS))
                    push.onMessage(2000 + m.number, getString(R.string.started_title), label)
                is MatchEvent.Wicket -> if (user.isOn(Toggle.WICKETS))
                    push.onMessage(m.number, getString(R.string.wicket_title), label)
                is MatchEvent.Finished -> if (user.isOn(Toggle.RESULTS))
                    push.onMessage(1000 + m.number, getString(R.string.result_title), resultText(this, new, m, isBangla))
            }
        }
    }
}

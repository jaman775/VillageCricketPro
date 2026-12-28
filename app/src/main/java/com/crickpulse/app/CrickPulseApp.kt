package com.crickpulse.app

import android.app.Application
import com.crickpulse.app.data.local.UiMirror
import com.crickpulse.app.di.AppContainer
import com.crickpulse.app.utils.applyNightMode
import com.crickpulse.app.utils.Notifier

class CrickPulseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        applyNightMode(UiMirror(this).theme)
        container = AppContainer(this)
        Notifier.createChannel(this)
    }
}

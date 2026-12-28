package com.crickpulse.app.di

import android.content.Context
import com.crickpulse.app.data.demo.DemoDataSource
import com.crickpulse.app.data.local.PrefsProgressStore
import com.crickpulse.app.data.local.UserPreferences
import com.crickpulse.app.data.repository.CricketRepositoryImpl
import com.crickpulse.app.domain.repository.CricketRepository

/** Swap DemoDataSource for RemoteDataSource here to go live. */
class AppContainer(context: Context) {
    val repository: CricketRepository = CricketRepositoryImpl(DemoDataSource(PrefsProgressStore(context)))
    val preferences = UserPreferences(context)
}

package com.example

import android.app.Application
import com.example.data.local.AlertPreferencesRepository
import com.example.notifications.AlertScheduler
import com.example.notifications.WeatherNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WorldLensApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        WeatherNotificationHelper.createNotificationChannel(this)
        appScope.launch {
            val prefs = AlertPreferencesRepository(this@WorldLensApplication).getCurrentPreferences()
            AlertScheduler.updateSchedule(
                context = this@WorldLensApplication,
                enabled = prefs.alertsEnabled,
                intervalMinutes = prefs.checkIntervalMinutes
            )
        }
    }
}

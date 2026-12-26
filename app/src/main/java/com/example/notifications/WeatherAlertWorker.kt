package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AlertPreferencesRepository
import com.example.data.local.AppDatabase
import com.example.data.repository.WorldCameraRepository
import java.util.concurrent.TimeUnit

class WeatherAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefsRepo = AlertPreferencesRepository(applicationContext)
            val prefs = prefsRepo.getCurrentPreferences()
            if (!prefs.alertsEnabled) return Result.success()

            val repository = WorldCameraRepository.getInstance(applicationContext)
            repository.scanWeatherAlerts(prefs = prefs, forceNotify = false)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object AlertScheduler {
    private const val WORK_NAME = "worldlens_periodic_weather_alerts"

    fun updateSchedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
        val workManager = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val safeInterval = intervalMinutes.coerceAtLeast(15).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<WeatherAlertWorker>(
            safeInterval,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

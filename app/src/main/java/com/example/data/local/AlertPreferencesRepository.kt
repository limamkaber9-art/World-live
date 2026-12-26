package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlertPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.alertPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "worldlens_alert_prefs"
)

class AlertPreferencesRepository(private val context: Context) {

    private object Keys {
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val STORM_ENABLED = booleanPreferencesKey("storm_enabled")
        val HEAVY_RAIN_ENABLED = booleanPreferencesKey("heavy_rain_enabled")
        val TEMP_CHANGE_ENABLED = booleanPreferencesKey("temp_change_enabled")
        val HIGH_WIND_ENABLED = booleanPreferencesKey("high_wind_enabled")
        val FOG_ENABLED = booleanPreferencesKey("fog_enabled")
        val TEMP_DELTA_THRESHOLD = floatPreferencesKey("temp_delta_threshold_c")
        val WIND_THRESHOLD = floatPreferencesKey("wind_threshold_kmh")
        val FAVORITES_ONLY = booleanPreferencesKey("favorites_only")
        val CHECK_INTERVAL_MINUTES = intPreferencesKey("check_interval_minutes")
        val CAMERA_REFRESH_SECONDS = intPreferencesKey("camera_refresh_seconds")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
    }

    val preferencesFlow: Flow<AlertPreferences> = context.alertPrefsDataStore.data.map { prefs ->
        AlertPreferences(
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
            stormEnabled = prefs[Keys.STORM_ENABLED] ?: true,
            heavyRainEnabled = prefs[Keys.HEAVY_RAIN_ENABLED] ?: true,
            tempChangeEnabled = prefs[Keys.TEMP_CHANGE_ENABLED] ?: true,
            highWindEnabled = prefs[Keys.HIGH_WIND_ENABLED] ?: true,
            fogEnabled = prefs[Keys.FOG_ENABLED] ?: false,
            tempDeltaThresholdC = prefs[Keys.TEMP_DELTA_THRESHOLD] ?: 5.0f,
            windThresholdKmh = prefs[Keys.WIND_THRESHOLD] ?: 45.0f,
            favoritesOnly = prefs[Keys.FAVORITES_ONLY] ?: false,
            checkIntervalMinutes = prefs[Keys.CHECK_INTERVAL_MINUTES] ?: 30,
            cameraRefreshSeconds = prefs[Keys.CAMERA_REFRESH_SECONDS] ?: 20,
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false
        )
    }

    suspend fun getCurrentPreferences(): AlertPreferences = preferencesFlow.first()

    suspend fun updatePreferences(transform: (AlertPreferences) -> AlertPreferences) {
        context.alertPrefsDataStore.edit { prefs ->
            val current = AlertPreferences(
                alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
                stormEnabled = prefs[Keys.STORM_ENABLED] ?: true,
                heavyRainEnabled = prefs[Keys.HEAVY_RAIN_ENABLED] ?: true,
                tempChangeEnabled = prefs[Keys.TEMP_CHANGE_ENABLED] ?: true,
                highWindEnabled = prefs[Keys.HIGH_WIND_ENABLED] ?: true,
                fogEnabled = prefs[Keys.FOG_ENABLED] ?: false,
                tempDeltaThresholdC = prefs[Keys.TEMP_DELTA_THRESHOLD] ?: 5.0f,
                windThresholdKmh = prefs[Keys.WIND_THRESHOLD] ?: 45.0f,
                favoritesOnly = prefs[Keys.FAVORITES_ONLY] ?: false,
                checkIntervalMinutes = prefs[Keys.CHECK_INTERVAL_MINUTES] ?: 30,
                cameraRefreshSeconds = prefs[Keys.CAMERA_REFRESH_SECONDS] ?: 20,
                useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false
            )
            val updated = transform(current)
            prefs[Keys.ALERTS_ENABLED] = updated.alertsEnabled
            prefs[Keys.STORM_ENABLED] = updated.stormEnabled
            prefs[Keys.HEAVY_RAIN_ENABLED] = updated.heavyRainEnabled
            prefs[Keys.TEMP_CHANGE_ENABLED] = updated.tempChangeEnabled
            prefs[Keys.HIGH_WIND_ENABLED] = updated.highWindEnabled
            prefs[Keys.FOG_ENABLED] = updated.fogEnabled
            prefs[Keys.TEMP_DELTA_THRESHOLD] = updated.tempDeltaThresholdC
            prefs[Keys.WIND_THRESHOLD] = updated.windThresholdKmh
            prefs[Keys.FAVORITES_ONLY] = updated.favoritesOnly
            prefs[Keys.CHECK_INTERVAL_MINUTES] = updated.checkIntervalMinutes
            prefs[Keys.CAMERA_REFRESH_SECONDS] = updated.cameraRefreshSeconds
            prefs[Keys.USE_FAHRENHEIT] = updated.useFahrenheit
        }
    }
}

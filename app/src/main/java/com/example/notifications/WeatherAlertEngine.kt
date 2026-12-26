package com.example.notifications

import android.content.Context
import com.example.data.local.WeatherAlertEntity
import com.example.data.local.WeatherDao
import com.example.data.local.WeatherSnapshotEntity
import com.example.model.AlertPreferences
import com.example.model.AlertSeverity
import com.example.model.AlertType
import com.example.model.WeatherAlertRecord
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherInfo
import com.example.model.WorldCamera
import kotlin.math.abs

class WeatherAlertEngine(
    private val context: Context,
    private val dao: WeatherDao
) {
    companion object {
        private const val ALERT_COOLDOWN_MS = 45L * 60L * 1000L
    }

    data class DetectedCandidate(
        val type: AlertType,
        val severity: AlertSeverity,
        val headlineAr: String,
        val detailsAr: String
    )

    suspend fun evaluateAndNotify(
        camerasWithWeather: List<Pair<WorldCamera, WeatherInfo>>,
        favoriteIds: Set<String>,
        prefs: AlertPreferences,
        forceNotify: Boolean = false
    ): List<WeatherAlertRecord> {
        val now = System.currentTimeMillis()
        val snapshots = dao.getAllSnapshots().associateBy { it.cameraId }
        val newlyTriggered = mutableListOf<WeatherAlertRecord>()
        val updatedSnapshots = mutableListOf<WeatherSnapshotEntity>()

        for ((camera, weather) in camerasWithWeather) {
            val prev = snapshots[camera.id]

            updatedSnapshots.add(
                WeatherSnapshotEntity(
                    cameraId = camera.id,
                    temperatureC = weather.temperatureC,
                    weatherCode = weather.weatherCode,
                    windSpeedKmh = weather.windSpeedKmh,
                    precipitationMm = weather.precipitationMm,
                    recordedAtMillis = now
                )
            )

            if (!prefs.alertsEnabled) continue
            if (prefs.favoritesOnly && camera.id !in favoriteIds) continue

            val candidates = detectWeatherChanges(camera, weather, prev, prefs)
            for (candidate in candidates) {
                if (!prefs.isTypeEnabled(candidate.type)) continue

                val lastSameAlert = dao.getLatestAlertForCameraAndType(camera.id, candidate.type.name)
                val withinCooldown = lastSameAlert != null && (now - lastSameAlert.createdAtMillis) < ALERT_COOLDOWN_MS
                if (withinCooldown && !forceNotify) continue

                val entity = WeatherAlertEntity(
                    cameraId = camera.id,
                    cameraTitleAr = camera.titleAr,
                    cityAr = camera.cityAr,
                    alertTypeName = candidate.type.name,
                    severityName = candidate.severity.name,
                    headlineAr = candidate.headlineAr,
                    detailsAr = candidate.detailsAr,
                    temperatureC = weather.temperatureC,
                    windSpeedKmh = weather.windSpeedKmh,
                    createdAtMillis = now,
                    isRead = false
                )
                val id = dao.insertAlert(entity)
                val domain = entity.copy(id = id).toDomain()
                newlyTriggered.add(domain)
                WeatherNotificationHelper.showWeatherAlertNotification(context, domain)
            }
        }

        if (updatedSnapshots.isNotEmpty()) {
            dao.upsertSnapshots(updatedSnapshots)
        }

        return newlyTriggered
    }

    private fun detectWeatherChanges(
        camera: WorldCamera,
        weather: WeatherInfo,
        previous: WeatherSnapshotEntity?,
        prefs: AlertPreferences
    ): List<DetectedCandidate> {
        val list = mutableListOf<DetectedCandidate>()
        val conditionAr = WeatherCodeMapper.descriptionAr(weather.weatherCode)
        val tempFormatted = formatTemp(weather.temperatureC, prefs.useFahrenheit)

        // 1. Storm / Thunderstorm detection
        if (weather.weatherCode in listOf(95, 96, 99)) {
            list.add(
                DetectedCandidate(
                    type = AlertType.STORM,
                    severity = AlertSeverity.SEVERE,
                    headlineAr = "عاصفة رعدية نشطة في ${camera.cityAr} ($tempFormatted)",
                    detailsAr = "الحالة المرصودة: $conditionAr • سرعة الرياح ${weather.windSpeedKmh.toInt()} كم/س."
                )
            )
        }

        // 2. Heavy rain or snow
        if (weather.weatherCode in listOf(63, 65, 67, 73, 75, 81, 82, 85, 86) || weather.precipitationMm >= 3.5) {
            val isExtreme = weather.weatherCode in listOf(65, 67, 75, 82, 86) || weather.precipitationMm >= 8.0
            list.add(
                DetectedCandidate(
                    type = AlertType.HEAVY_RAIN,
                    severity = if (isExtreme) AlertSeverity.SEVERE else AlertSeverity.HIGH,
                    headlineAr = "هطول غزير ($conditionAr) في ${camera.cityAr}",
                    detailsAr = "كمية الهطول ${String.format("%.1f", weather.precipitationMm)} ملم • الحرارة $tempFormatted."
                )
            )
        }

        // 3. Sudden temperature change (either from cached snapshot OR next 3-hour forecast jump)
        val observedDelta = if (previous != null) weather.temperatureC - previous.temperatureC else 0.0
        val forecastDelta = weather.nextThreeHourTempDeltaC
        val maxDelta = if (abs(observedDelta) >= abs(forecastDelta)) observedDelta else forecastDelta
        if (abs(maxDelta) >= prefs.tempDeltaThresholdC) {
            val direction = if (maxDelta > 0) "ارتفاع مفاجئ" else "انخفاض حاد"
            val absDelta = abs(maxDelta)
            val sourceDesc = if (abs(observedDelta) >= abs(forecastDelta) && previous != null) {
                "مقارنة بآخر رصد"
            } else {
                "خلال الساعات الثلاث القادمة"
            }
            list.add(
                DetectedCandidate(
                    type = AlertType.TEMP_CHANGE,
                    severity = if (absDelta >= prefs.tempDeltaThresholdC + 3f) AlertSeverity.HIGH else AlertSeverity.MODERATE,
                    headlineAr = "$direction بمقدار ${String.format("%.1f", absDelta)}° في ${camera.cityAr}",
                    detailsAr = "الحرارة الحالية $tempFormatted ($sourceDesc)."
                )
            )
        }

        // 4. High Wind Gusts
        if (weather.windSpeedKmh >= prefs.windThresholdKmh) {
            list.add(
                DetectedCandidate(
                    type = AlertType.HIGH_WIND,
                    severity = if (weather.windSpeedKmh >= prefs.windThresholdKmh + 20f) AlertSeverity.SEVERE else AlertSeverity.HIGH,
                    headlineAr = "رياح قوية (${weather.windSpeedKmh.toInt()} كم/س) في ${camera.cityAr}",
                    detailsAr = "اتجاه الرياح: ${WeatherCodeMapper.windDirectionAr(weather.windDirectionDeg)} • الحالة: $conditionAr."
                )
            )
        }

        // 5. Dense Fog
        if (weather.weatherCode in listOf(45, 48)) {
            list.add(
                DetectedCandidate(
                    type = AlertType.DENSE_FOG,
                    severity = AlertSeverity.MODERATE,
                    headlineAr = "ضباب كثيف في ${camera.cityAr}",
                    detailsAr = "انخفاض الرؤية الأفقية حول كاميرا ${camera.titleAr} • الحرارة $tempFormatted."
                )
            )
        }

        return list
    }

    private fun formatTemp(tempC: Double, useFahrenheit: Boolean): String {
        return if (useFahrenheit) {
            val f = tempC * 9.0 / 5.0 + 32.0
            "${f.toInt()}°F"
        } else {
            "${tempC.toInt()}°C"
        }
    }
}

package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.WeatherSnapshotEntity
import com.example.model.AlertPreferences
import com.example.model.AlertType
import com.example.model.CameraRegion
import com.example.model.WeatherInfo
import com.example.model.WorldCamera
import com.example.notifications.WeatherAlertEngine
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app_name matches WorldLens Arabic title`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("عدسة العالم", appName)
    }

    @Test
    fun `alert engine detects storm and respects disabled preferences`() = runTest {
        val dao = db.weatherDao()
        val engine = WeatherAlertEngine(context, dao)
        val camera = WorldCamera(
            id = "cam_1",
            titleAr = "لندن • وسط المدينة",
            subtitleEn = "Central London",
            cityAr = "لندن",
            countryAr = "المملكة المتحدة",
            region = CameraRegion.EUROPE,
            latitude = 51.5,
            longitude = -0.1,
            imageUrl = "https://example.com/cam.jpg",
            sourceNetwork = "TfL"
        )
        val stormyWeather = WeatherInfo(
            temperatureC = 14.0,
            apparentTempC = 12.0,
            humidityPercent = 88,
            windSpeedKmh = 55.0,
            windDirectionDeg = 220,
            precipitationMm = 9.0,
            cloudCoverPercent = 95,
            pressureHpa = 998.0,
            weatherCode = 95,
            isDay = true
        )

        val prefsStormOnly = AlertPreferences(
            alertsEnabled = true,
            stormEnabled = true,
            heavyRainEnabled = false,
            highWindEnabled = false,
            tempChangeEnabled = false
        )

        val alerts = engine.evaluateAndNotify(
            camerasWithWeather = listOf(camera to stormyWeather),
            favoriteIds = emptySet(),
            prefs = prefsStormOnly
        )

        assertEquals(1, alerts.size)
        assertEquals(AlertType.STORM, alerts.first().alertType)
    }

    @Test
    fun `alert engine detects sudden temperature drop from previous snapshot`() = runTest {
        val dao = db.weatherDao()
        dao.upsertSnapshot(
            WeatherSnapshotEntity(
                cameraId = "cam_nyc",
                temperatureC = 22.0,
                weatherCode = 0,
                windSpeedKmh = 12.0,
                precipitationMm = 0.0,
                recordedAtMillis = System.currentTimeMillis() - 600_000L
            )
        )

        val engine = WeatherAlertEngine(context, dao)
        val camera = WorldCamera(
            id = "cam_nyc",
            titleAr = "نيويورك • تايمز سكوير",
            subtitleEn = "Times Square",
            cityAr = "نيويورك",
            countryAr = "الولايات المتحدة",
            region = CameraRegion.NORTH_AMERICA,
            latitude = 40.75,
            longitude = -73.98,
            imageUrl = "https://example.com/nyc.jpg",
            sourceNetwork = "NYC DOT"
        )
        val cooledWeather = WeatherInfo(
            temperatureC = 15.0,
            apparentTempC = 13.0,
            humidityPercent = 60,
            windSpeedKmh = 18.0,
            windDirectionDeg = 310,
            precipitationMm = 0.0,
            cloudCoverPercent = 40,
            pressureHpa = 1012.0,
            weatherCode = 2,
            isDay = true
        )

        val alerts = engine.evaluateAndNotify(
            camerasWithWeather = listOf(camera to cooledWeather),
            favoriteIds = emptySet(),
            prefs = AlertPreferences(tempChangeEnabled = true, tempDeltaThresholdC = 5.0f)
        )

        assertTrue(alerts.any { it.alertType == AlertType.TEMP_CHANGE })
    }
}

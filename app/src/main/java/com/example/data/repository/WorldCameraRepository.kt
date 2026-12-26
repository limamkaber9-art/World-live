package com.example.data.repository

import android.content.Context
import com.example.data.local.AlertPreferencesRepository
import com.example.data.local.AppDatabase
import com.example.data.local.FavoriteCameraEntity
import com.example.data.remote.GlobalCameraNetwork
import com.example.data.remote.OpenMeteoAirQualityService
import com.example.data.remote.OpenMeteoBatchItem
import com.example.data.remote.OpenMeteoForecastService
import com.example.model.AlertPreferences
import com.example.model.CameraWithWeather
import com.example.model.DailyForecastPoint
import com.example.model.HourlyForecastPoint
import com.example.model.WeatherAlertRecord
import com.example.model.WeatherInfo
import com.example.model.WorldCamera
import com.example.notifications.WeatherAlertEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class WorldCameraRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val dao = db.weatherDao()
    val preferencesRepository = AlertPreferencesRepository(appContext)
    private val alertEngine = WeatherAlertEngine(appContext, dao)

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val forecastApi: OpenMeteoForecastService = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastService::class.java)

    private val airQualityApi: OpenMeteoAirQualityService = Retrofit.Builder()
        .baseUrl("https://air-quality-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoAirQualityService::class.java)

    private val cameraNetwork = GlobalCameraNetwork(okHttpClient)

    private var cachedCameras: List<WorldCamera> = emptyList()

    val alertsFlow: Flow<List<WeatherAlertRecord>> = dao.observeAlerts().map { list ->
        list.map { it.toDomain() }
    }

    val unreadAlertCountFlow: Flow<Int> = dao.observeUnreadAlertCount()

    val favoriteIdsFlow: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    val preferencesFlow: Flow<AlertPreferences> = preferencesRepository.preferencesFlow

    suspend fun loadCamerasWithWeather(
        forceRefreshCameras: Boolean = false
    ): List<CameraWithWeather> = withContext(Dispatchers.IO) {
        val cameras = if (forceRefreshCameras || cachedCameras.isEmpty()) {
            cameraNetwork.fetchLiveWorldCameras().also { cachedCameras = it }
        } else {
            cachedCameras
        }

        val weatherMap = fetchBatchWeather(cameras)
        val favoriteIds = dao.getFavoriteIds().toSet()
        val prefs = preferencesRepository.getCurrentPreferences()

        val pairs = cameras.mapNotNull { cam ->
            weatherMap[cam.id]?.let { cam to it }
        }

        val newAlerts = if (pairs.isNotEmpty()) {
            alertEngine.evaluateAndNotify(pairs, favoriteIds, prefs, forceNotify = false)
        } else {
            emptyList()
        }

        val alertByCamera = newAlerts.associateBy { it.cameraId }

        cameras.map { cam ->
            CameraWithWeather(
                camera = cam,
                weather = weatherMap[cam.id],
                isFavorite = cam.id in favoriteIds,
                activeAlert = alertByCamera[cam.id]
            )
        }
    }

    suspend fun scanWeatherAlerts(
        prefs: AlertPreferences,
        forceNotify: Boolean
    ): List<WeatherAlertRecord> = withContext(Dispatchers.IO) {
        val cameras = if (cachedCameras.isEmpty()) {
            cameraNetwork.fetchLiveWorldCameras().also { cachedCameras = it }
        } else {
            cachedCameras
        }
        val weatherMap = fetchBatchWeather(cameras)
        val favoriteIds = dao.getFavoriteIds().toSet()
        val pairs = cameras.mapNotNull { cam ->
            weatherMap[cam.id]?.let { cam to it }
        }
        if (pairs.isEmpty()) return@withContext emptyList()
        alertEngine.evaluateAndNotify(pairs, favoriteIds, prefs, forceNotify = forceNotify)
    }

    suspend fun getCameraById(cameraId: String): WorldCamera? = withContext(Dispatchers.IO) {
        if (cachedCameras.isEmpty()) {
            cachedCameras = cameraNetwork.fetchLiveWorldCameras()
        }
        cachedCameras.firstOrNull { it.id == cameraId }
    }

    suspend fun fetchDetailedWeather(camera: WorldCamera): WeatherInfo? = withContext(Dispatchers.IO) {
        supervisorScope {
            val forecastDeferred = async {
                runCatching {
                    forecastApi.getDetailedForecast(camera.latitude, camera.longitude)
                }.getOrNull()
            }
            val aqiDeferred = async {
                runCatching {
                    airQualityApi.getAirQuality(camera.latitude, camera.longitude)
                }.getOrNull()
            }

            val forecast = forecastDeferred.await() ?: return@supervisorScope null
            val current = forecast.current ?: return@supervisorScope null
            val aqi = aqiDeferred.await()?.current?.usAqi ?: aqiDeferred.await()?.current?.europeanAqi

            val hourlyPoints = mutableListOf<HourlyForecastPoint>()
            val hourly = forecast.hourly
            if (hourly != null) {
                for (i in hourly.time.indices) {
                    val iso = hourly.time[i]
                    val hourLabel = iso.substringAfter("T", iso).take(5)
                    hourlyPoints.add(
                        HourlyForecastPoint(
                            timeIso = iso,
                            hourLabel = hourLabel,
                            temperatureC = hourly.temperature2m.getOrNull(i) ?: current.temperature2m,
                            weatherCode = hourly.weatherCode.getOrNull(i) ?: current.weatherCode,
                            precipitationProb = hourly.precipitationProbability.getOrNull(i) ?: 0
                        )
                    )
                }
            }

            val dailyPoints = mutableListOf<DailyForecastPoint>()
            val daily = forecast.daily
            if (daily != null) {
                for (i in daily.time.indices) {
                    val dateIso = daily.time[i]
                    dailyPoints.add(
                        DailyForecastPoint(
                            dateIso = dateIso,
                            dayLabelAr = formatDayArabic(dateIso, i),
                            weatherCode = daily.weatherCode.getOrNull(i) ?: 0,
                            tempMaxC = daily.temperature2mMax.getOrNull(i) ?: current.temperature2m,
                            tempMinC = daily.temperature2mMin.getOrNull(i) ?: current.temperature2m,
                            uvIndexMax = daily.uvIndexMax.getOrNull(i) ?: 0.0,
                            sunriseIso = daily.sunrise.getOrNull(i)?.substringAfter("T")?.take(5),
                            sunsetIso = daily.sunset.getOrNull(i)?.substringAfter("T")?.take(5)
                        )
                    )
                }
            }

            val tempDelta3h = hourlyPoints.getOrNull(3)?.let { it.temperatureC - current.temperature2m } ?: 0.0

            WeatherInfo(
                temperatureC = current.temperature2m,
                apparentTempC = current.apparentTemperature,
                humidityPercent = current.relativeHumidity2m,
                windSpeedKmh = current.windSpeed10m,
                windDirectionDeg = current.windDirection10m,
                precipitationMm = current.precipitation,
                cloudCoverPercent = current.cloudCover,
                pressureHpa = current.surfacePressure,
                weatherCode = current.weatherCode,
                isDay = current.isDay == 1,
                nextThreeHourTempDeltaC = tempDelta3h,
                aqiIndex = aqi,
                hourlyForecast = hourlyPoints,
                dailyForecast = dailyPoints
            )
        }
    }

    private suspend fun fetchBatchWeather(cameras: List<WorldCamera>): Map<String, WeatherInfo> {
        if (cameras.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, WeatherInfo>()

        // Open-Meteo handles comma-separated batches cleanly; chunk into groups of 15
        val chunks = cameras.chunked(15)
        for (chunk in chunks) {
            if (chunk.size == 1) {
                val single = chunk.first()
                fetchDetailedWeather(single)?.let { result[single.id] = it }
                continue
            }
            val lats = chunk.joinToString(",") { String.format(Locale.US, "%.4f", it.latitude) }
            val lons = chunk.joinToString(",") { String.format(Locale.US, "%.4f", it.longitude) }
            val items: List<OpenMeteoBatchItem> = runCatching {
                forecastApi.getBatchCurrentWeather(lats, lons)
            }.getOrDefault(emptyList())

            chunk.forEachIndexed { idx, camera ->
                val dto = items.getOrNull(idx) ?: return@forEachIndexed
                val cur = dto.current ?: return@forEachIndexed
                val temps = dto.hourly?.temperature2m ?: emptyList()
                val futureTemp = temps.getOrNull(3) ?: temps.lastOrNull()
                val delta3h = if (futureTemp != null) futureTemp - cur.temperature2m else 0.0

                result[camera.id] = WeatherInfo(
                    temperatureC = cur.temperature2m,
                    apparentTempC = cur.apparentTemperature,
                    humidityPercent = cur.relativeHumidity2m,
                    windSpeedKmh = cur.windSpeed10m,
                    windDirectionDeg = cur.windDirection10m,
                    precipitationMm = cur.precipitation,
                    cloudCoverPercent = cur.cloudCover,
                    pressureHpa = cur.surfacePressure,
                    weatherCode = cur.weatherCode,
                    isDay = cur.isDay == 1,
                    nextThreeHourTempDeltaC = delta3h
                )
            }
        }
        return result
    }

    suspend fun toggleFavorite(cameraId: String) = withContext(Dispatchers.IO) {
        val favorites = dao.getFavoriteIds().toSet()
        if (cameraId in favorites) {
            dao.removeFavorite(cameraId)
        } else {
            dao.addFavorite(FavoriteCameraEntity(cameraId, System.currentTimeMillis()))
        }
    }

    suspend fun markAlertRead(alertId: Long) = withContext(Dispatchers.IO) {
        dao.markAlertRead(alertId)
    }

    suspend fun markAllAlertsRead() = withContext(Dispatchers.IO) {
        dao.markAllAlertsRead()
    }

    suspend fun clearAllAlerts() = withContext(Dispatchers.IO) {
        dao.clearAllAlerts()
    }

    private fun formatDayArabic(dateIso: String, index: Int): String {
        if (index == 0) return "اليوم"
        if (index == 1) return "غداً"
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return dateIso
            val formatter = SimpleDateFormat("EEEE", Locale("ar"))
            formatter.format(date)
        }.getOrDefault(dateIso)
    }

    companion object {
        @Volatile
        private var INSTANCE: WorldCameraRepository? = null

        fun getInstance(context: Context): WorldCameraRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WorldCameraRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}

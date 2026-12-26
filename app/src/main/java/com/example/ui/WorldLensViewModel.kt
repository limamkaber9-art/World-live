package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import com.example.data.repository.WorldCameraRepository
import com.example.model.AlertPreferences
import com.example.model.CameraRegion
import com.example.model.CameraWithWeather
import com.example.model.WeatherAlertRecord
import com.example.model.WeatherCategory
import com.example.model.WeatherCodeMapper
import com.example.notifications.AlertScheduler
import com.example.notifications.WeatherNotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface ExploreContentState {
    data object Loading : ExploreContentState
    data class Success(val items: List<CameraWithWeather>) : ExploreContentState
    data class Error(val messageAr: String) : ExploreContentState
}

data class CameraDetailState(
    val isLoading: Boolean = true,
    val cameraWithWeather: CameraWithWeather? = null,
    val errorMessageAr: String? = null
)

class WorldLensViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorldCameraRepository.getInstance(application)

    val imageLoader: ImageLoader = ImageLoader.Builder(application)
        .okHttpClient(repository.okHttpClient)
        .crossfade(true)
        .build()

    private val _rawCameras = MutableStateFlow<List<CameraWithWeather>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedRegion = MutableStateFlow(CameraRegion.ALL)
    private val _selectedWeatherFilter = MutableStateFlow(WeatherCategory.ALL)
    private val _liveTick = MutableStateFlow(System.currentTimeMillis())
    private val _isScanningAlerts = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _detailState = MutableStateFlow(CameraDetailState())

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val selectedRegion: StateFlow<CameraRegion> = _selectedRegion.asStateFlow()
    val selectedWeatherFilter: StateFlow<WeatherCategory> = _selectedWeatherFilter.asStateFlow()
    val liveTick: StateFlow<Long> = _liveTick.asStateFlow()
    val isScanningAlerts: StateFlow<Boolean> = _isScanningAlerts.asStateFlow()
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()
    val detailState: StateFlow<CameraDetailState> = _detailState.asStateFlow()
    val isRefreshing: StateFlow<Boolean> = _isLoading.asStateFlow()

    val preferences: StateFlow<AlertPreferences> = repository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AlertPreferences()
    )

    val alerts: StateFlow<List<WeatherAlertRecord>> = repository.alertsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unreadAlertCount: StateFlow<Int> = repository.unreadAlertCountFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val allCamerasWithWeather: StateFlow<List<CameraWithWeather>> = combine(
        _rawCameras,
        repository.favoriteIdsFlow
    ) { cameras, favs ->
        cameras.map { it.copy(isFavorite = it.camera.id in favs) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val exploreState: StateFlow<ExploreContentState> = combine(
        allCamerasWithWeather,
        _isLoading,
        _errorMessage,
        _searchQuery,
        _selectedRegion,
        _selectedWeatherFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cameras = values[0] as List<CameraWithWeather>
        val loading = values[1] as Boolean
        val error = values[2] as String?
        val query = values[3] as String
        val region = values[4] as CameraRegion
        val weatherCat = values[5] as WeatherCategory

        if (loading && cameras.isEmpty()) {
            ExploreContentState.Loading
        } else if (error != null && cameras.isEmpty()) {
            ExploreContentState.Error(error)
        } else {
            val filtered = cameras.filter { item ->
                val matchesRegion = when (region) {
                    CameraRegion.ALL -> true
                    CameraRegion.FAVORITES -> item.isFavorite
                    else -> item.camera.region == region
                }
                val matchesWeather = if (weatherCat == WeatherCategory.ALL) {
                    true
                } else {
                    item.weather?.let { WeatherCodeMapper.categoryFor(it.weatherCode) == weatherCat } ?: false
                }
                val trimmed = query.trim()
                val matchesQuery = if (trimmed.isEmpty()) {
                    true
                } else {
                    item.camera.titleAr.contains(trimmed, ignoreCase = true) ||
                        item.camera.subtitleEn.contains(trimmed, ignoreCase = true) ||
                        item.camera.cityAr.contains(trimmed, ignoreCase = true) ||
                        item.camera.countryAr.contains(trimmed, ignoreCase = true)
                }
                matchesRegion && matchesWeather && matchesQuery
            }
            ExploreContentState.Success(filtered)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExploreContentState.Loading
    )

    init {
        refreshAll(forceCameras = true)
        startLiveSnapshotTicker()
    }

    private fun startLiveSnapshotTicker() {
        viewModelScope.launch {
            while (isActive) {
                val intervalSec = preferences.value.cameraRefreshSeconds.coerceIn(10, 120)
                delay(intervalSec * 1000L)
                _liveTick.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshAll(forceCameras: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val data = repository.loadCamerasWithWeather(forceRefreshCameras = forceCameras)
                _rawCameras.value = data
                _liveTick.value = System.currentTimeMillis()
                if (data.isEmpty()) {
                    _errorMessage.value = "تعذر الاتصال بخوادم الكاميرات. يرجى التحقق من الإنترنت."
                }
            } catch (e: Exception) {
                if (_rawCameras.value.isEmpty()) {
                    _errorMessage.value = "حدث خطأ أثناء تحميل الكاميرات والطقس. حاول مرة أخرى."
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshCameraFrameNow() {
        _liveTick.value = System.currentTimeMillis()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectRegion(region: CameraRegion) {
        _selectedRegion.value = region
    }

    fun selectWeatherFilter(category: WeatherCategory) {
        _selectedWeatherFilter.value = category
    }

    fun toggleFavorite(cameraId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(cameraId)
            val currentDetail = _detailState.value.cameraWithWeather
            if (currentDetail != null && currentDetail.camera.id == cameraId) {
                _detailState.update {
                    it.copy(cameraWithWeather = currentDetail.copy(isFavorite = !currentDetail.isFavorite))
                }
            }
        }
    }

    fun loadCameraDetail(cameraId: String) {
        viewModelScope.launch {
            val existing = allCamerasWithWeather.value.firstOrNull { it.camera.id == cameraId }
            _detailState.value = CameraDetailState(
                isLoading = true,
                cameraWithWeather = existing
            )

            val camera = existing?.camera ?: repository.getCameraById(cameraId)
            if (camera == null) {
                _detailState.value = CameraDetailState(
                    isLoading = false,
                    errorMessageAr = "لم يتم العثور على الكاميرا المطلوبة"
                )
                return@launch
            }

            val detailedWeather = repository.fetchDetailedWeather(camera)
            val isFav = existing?.isFavorite ?: false
            val alert = alerts.value.firstOrNull { it.cameraId == cameraId }
            _detailState.value = CameraDetailState(
                isLoading = false,
                cameraWithWeather = CameraWithWeather(
                    camera = camera,
                    weather = detailedWeather ?: existing?.weather,
                    isFavorite = isFav,
                    activeAlert = alert
                )
            )
            _liveTick.value = System.currentTimeMillis()
        }
    }

    fun scanAlertsNow() {
        viewModelScope.launch {
            _isScanningAlerts.value = true
            try {
                val triggered = repository.scanWeatherAlerts(
                    prefs = preferences.value,
                    forceNotify = false
                )
                _statusBanner.value = if (triggered.isNotEmpty()) {
                    "تم رصد ${triggered.size} تنبيهات جوية جديدة وإرسال إشعار فوري!"
                } else {
                    "تم فحص جميع مواقع الكاميرات: لا توجد تغييرات جوية جديدة تتجاوز حدودك."
                }
            } catch (_: Exception) {
                _statusBanner.value = "تعذر إتمام الفحص الآن، تحقق من اتصال الشبكة."
            } finally {
                _isScanningAlerts.value = false
            }
        }
    }

    fun sendTestNotification() {
        WeatherNotificationHelper.sendTestNotification(getApplication())
        _statusBanner.value = "تم إرسال إشعار تجريبي فوري إلى شريط الإشعارات."
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun markAlertRead(alertId: Long) {
        viewModelScope.launch { repository.markAlertRead(alertId) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch { repository.markAllAlertsRead() }
    }

    fun clearAlerts() {
        viewModelScope.launch { repository.clearAllAlerts() }
    }

    fun updateAlertPreferences(transform: (AlertPreferences) -> AlertPreferences) {
        viewModelScope.launch {
            repository.preferencesRepository.updatePreferences(transform)
            val updated = repository.preferencesRepository.getCurrentPreferences()
            AlertScheduler.updateSchedule(
                context = getApplication(),
                enabled = updated.alertsEnabled,
                intervalMinutes = updated.checkIntervalMinutes
            )
        }
    }
}

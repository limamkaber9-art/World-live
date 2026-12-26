package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherInfo
import com.example.ui.CameraDetailState
import com.example.ui.components.LiveBadge
import com.example.ui.components.LiveCameraImage
import com.example.ui.components.formatTemperature
import com.example.ui.components.weatherIconFor
import com.example.ui.components.weatherTintFor
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraDetailScreen(
    state: CameraDetailState,
    useFahrenheit: Boolean,
    refreshSeconds: Int,
    liveTick: Long,
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    onRefreshFrame: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFullscreen by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.cameraWithWeather?.camera?.cityAr ?: "تفاصيل الكاميرا",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        state.cameraWithWeather?.camera?.countryAr?.let { country ->
                            Text(
                                text = country,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                },
                actions = {
                    state.cameraWithWeather?.let { item ->
                        IconButton(
                            onClick = onRefreshFrame,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث لقطة الكاميرا"
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(item.camera.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "إضافة للمفضلة",
                                tint = if (item.isFavorite) AlertCoral else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val item = state.cameraWithWeather
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator()
                } else {
                    Text(
                        text = state.errorMessageAr ?: "تعذر تحميل بيانات الكاميرا",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            return@Scaffold
        }

        val camera = item.camera
        val weather = item.weather

        if (showFullscreen) {
            Dialog(
                onDismissRequest = { showFullscreen = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    LiveCameraImage(
                        imageUrl = camera.imageUrl,
                        contentDescription = camera.titleAr,
                        liveTick = liveTick,
                        imageLoader = imageLoader,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveBadge()
                        IconButton(
                            onClick = { showFullscreen = false },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xAA07111F))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق ملء الشاشة",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Camera Viewport
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF07111F)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                        ) {
                            LiveCameraImage(
                                imageUrl = camera.imageUrl,
                                contentDescription = camera.titleAr,
                                liveTick = liveTick,
                                imageLoader = imageLoader,
                                modifier = Modifier.fillMaxSize()
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0x55000000),
                                                Color.Transparent,
                                                Color(0x9907111F)
                                            )
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiveBadge()
                                IconButton(
                                    onClick = { showFullscreen = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xAA07111F))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "عرض بملء الشاشة",
                                        tint = Color.White
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = camera.titleAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "تحديث كل $refreshSeconds ث",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkyCyan
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "المصدر: ${camera.sourceNetwork}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = String.format("%.2f°, %.2f°", camera.latitude, camera.longitude),
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyCyan
                            )
                        }
                    }
                }
            }

            // Active Alert Banner if present
            item.activeAlert?.let { alert ->
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = AlertCoral.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = AlertCoral,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = alert.headlineAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AlertCoral
                                )
                                Text(
                                    text = alert.detailsAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (weather != null) {
                // Current Weather Hero Telemetry
                item {
                    CurrentWeatherHeroCard(weather = weather, useFahrenheit = useFahrenheit)
                }

                // Telemetry Grid
                item {
                    TelemetryStatsGrid(weather = weather, useFahrenheit = useFahrenheit)
                }

                // 24-Hour Hourly Forecast
                if (weather.hourlyForecast.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "توقعات الـ 24 ساعة القادمة",
                                style = MaterialTheme.typography.titleLarge
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(weather.hourlyForecast.take(18)) { point ->
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = point.hourLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Icon(
                                                imageVector = weatherIconFor(point.weatherCode, true),
                                                contentDescription = null,
                                                tint = weatherTintFor(point.weatherCode),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = formatTemperature(point.temperatureC, useFahrenheit),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = SpaceGroteskFontFamily
                                                )
                                            )
                                            if (point.precipitationProb > 0) {
                                                Text(
                                                    text = "${point.precipitationProb}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SkyCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7-Day Forecast
                if (weather.dailyForecast.isNotEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "التوقعات الأسبوعية (7 أيام)",
                                    style = MaterialTheme.typography.titleLarge
                                )

                                weather.dailyForecast.forEachIndexed { idx, day ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = day.dayLabelAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.width(86.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = weatherIconFor(day.weatherCode, true),
                                                contentDescription = null,
                                                tint = weatherTintFor(day.weatherCode),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = WeatherCodeMapper.descriptionAr(day.weatherCode),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${formatTemperature(day.tempMinC, useFahrenheit)} / ${formatTemperature(day.tempMaxC, useFahrenheit)}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = SpaceGroteskFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (idx < weather.dailyForecast.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    }
                                }

                                weather.dailyForecast.firstOrNull()?.let { today ->
                                    if (today.sunriseIso != null && today.sunsetIso != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.WbTwilight,
                                                        contentDescription = null,
                                                        tint = SolarAmber,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "الشروق ${today.sunriseIso}",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                }
                                                Text(
                                                    text = "الغروب ${today.sunsetIso}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentWeatherHeroCard(
    weather: WeatherInfo,
    useFahrenheit: Boolean
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = formatTemperature(weather.temperatureC, useFahrenheit),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = WeatherCodeMapper.descriptionAr(weather.weatherCode),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "الشعور الحقيقي ${formatTemperature(weather.apparentTempC, useFahrenheit)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = weatherIconFor(weather.weatherCode, weather.isDay),
                    contentDescription = WeatherCodeMapper.descriptionAr(weather.weatherCode),
                    tint = weatherTintFor(weather.weatherCode),
                    modifier = Modifier.size(64.dp)
                )
                weather.aqiIndex?.let { aqi ->
                    val aqiColor = when {
                        aqi <= 50 -> EmeraldLive
                        aqi <= 100 -> SolarAmber
                        else -> AlertCoral
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = aqiColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "جودة الهواء AQI $aqi",
                            style = MaterialTheme.typography.labelMedium,
                            color = aqiColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatsGrid(
    weather: WeatherInfo,
    useFahrenheit: Boolean
) {
    val deltaPrefix = if (weather.nextThreeHourTempDeltaC >= 0) "+" else ""
    val deltaText = "$deltaPrefix${String.format("%.1f", weather.nextThreeHourTempDeltaC)}°"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TelemetryStatTile(
                icon = Icons.Filled.Air,
                label = "الرياح (${WeatherCodeMapper.windDirectionAr(weather.windDirectionDeg)})",
                value = "${weather.windSpeedKmh.toInt()} كم/س",
                modifier = Modifier.weight(1f)
            )
            TelemetryStatTile(
                icon = Icons.Filled.WaterDrop,
                label = "الرطوبة والهطول",
                value = "${weather.humidityPercent}% • ${String.format("%.1f", weather.precipitationMm)} ملم",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TelemetryStatTile(
                icon = Icons.Filled.Compress,
                label = "الضغط الجوي",
                value = "${weather.pressureHpa.toInt()} hPa",
                modifier = Modifier.weight(1f)
            )
            TelemetryStatTile(
                icon = Icons.Filled.Cloud,
                label = "الغيوم • تغير 3 ساعات",
                value = "${weather.cloudCoverPercent}% • $deltaText",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TelemetryStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SpaceGroteskFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

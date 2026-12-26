package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.model.AlertType
import com.example.model.CameraWithWeather
import com.example.model.WeatherCategory
import com.example.model.WeatherCodeMapper
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.RainBlue
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StormViolet

fun formatTemperature(tempC: Double, useFahrenheit: Boolean): String {
    return if (useFahrenheit) {
        "${(tempC * 9.0 / 5.0 + 32.0).toInt()}°F"
    } else {
        "${tempC.toInt()}°C"
    }
}

fun weatherIconFor(code: Int, isDay: Boolean = true): ImageVector {
    return when (WeatherCodeMapper.categoryFor(code)) {
        WeatherCategory.CLEAR -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
        WeatherCategory.CLOUDY -> Icons.Filled.Cloud
        WeatherCategory.RAIN -> Icons.Filled.WaterDrop
        WeatherCategory.STORM -> Icons.Filled.Thunderstorm
        WeatherCategory.SNOW -> Icons.Filled.AcUnit
        WeatherCategory.FOG -> Icons.Filled.Grain
        WeatherCategory.ALL -> Icons.Filled.WbSunny
    }
}

fun weatherTintFor(code: Int): Color {
    return when (WeatherCodeMapper.categoryFor(code)) {
        WeatherCategory.CLEAR -> SolarAmber
        WeatherCategory.CLOUDY -> SkyCyan
        WeatherCategory.RAIN -> RainBlue
        WeatherCategory.STORM -> StormViolet
        WeatherCategory.SNOW -> Color(0xFFE0F2FE)
        WeatherCategory.FOG -> Color(0xFF94A3B8)
        WeatherCategory.ALL -> SkyCyan
    }
}

fun alertTypeColor(type: AlertType): Color = when (type) {
    AlertType.STORM -> StormViolet
    AlertType.HEAVY_RAIN -> RainBlue
    AlertType.TEMP_CHANGE -> SolarAmber
    AlertType.HIGH_WIND -> SkyCyan
    AlertType.DENSE_FOG -> Color(0xFF94A3B8)
}

fun buildLiveImageUrl(baseUrl: String, liveTick: Long): String {
    val separator = if (baseUrl.contains("?")) "&" else "?"
    return "$baseUrl${separator}wl_t=$liveTick"
}

@Composable
fun LiveCameraImage(
    imageUrl: String,
    contentDescription: String,
    liveTick: Long,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val requestUrl = buildLiveImageUrl(imageUrl, liveTick)
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(requestUrl)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .crossfade(true)
            .build(),
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_camera_signal),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.45f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_camera_signal),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.7f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    )
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color(0xCC07111F)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(EmeraldLive.copy(alpha = alpha))
            )
            Text(
                text = "مباشر",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun WorldCameraCard(
    item: CameraWithWeather,
    useFahrenheit: Boolean,
    liveTick: Long,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weather = item.weather
    val hasAlert = item.activeAlert != null
    val borderColor by animateColorAsState(
        targetValue = if (hasAlert) AlertCoral.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        label = "card_border"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("camera_card_${item.camera.id}")
            .border(1.dp, borderColor, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                LiveCameraImage(
                    imageUrl = item.camera.imageUrl,
                    contentDescription = item.camera.titleAr,
                    liveTick = liveTick,
                    imageLoader = imageLoader,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x6607111F),
                                    Color.Transparent,
                                    Color(0xCC07111F)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveBadge()

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x9907111F))
                            .testTag("fav_btn_${item.camera.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "تبديل المفضلة",
                            tint = if (item.isFavorite) AlertCoral else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Bottom Overlay: Temperature + Condition
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.camera.cityAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.camera.countryAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (weather != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC0E1B2E)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = weatherIconFor(weather.weatherCode, weather.isDay),
                                    contentDescription = WeatherCodeMapper.descriptionAr(weather.weatherCode),
                                    tint = weatherTintFor(weather.weatherCode),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = formatTemperature(weather.temperatureC, useFahrenheit),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Card Telemetry Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.camera.titleAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (weather != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = WeatherCodeMapper.descriptionAr(weather.weatherCode),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Air,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${weather.windSpeedKmh.toInt()} كم/س",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "جاري جلب الطقس...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = item.camera.sourceNetwork,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (item.activeAlert != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AlertCoral.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = AlertCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = item.activeAlert.headlineAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = AlertCoral,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

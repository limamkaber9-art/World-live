package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.model.CameraWithWeather
import com.example.model.WeatherCodeMapper
import com.example.ui.components.LiveBadge
import com.example.ui.components.LiveCameraImage
import com.example.ui.components.formatTemperature
import com.example.ui.components.weatherIconFor
import com.example.ui.components.weatherTintFor
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.HorizonTeal
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.hypot

@Composable
fun WorldMapScreen(
    cameras: List<CameraWithWeather>,
    useFahrenheit: Boolean,
    liveTick: Long,
    imageLoader: ImageLoader,
    onOpenCameraDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSatelliteView by remember { mutableStateOf(false) }
    var selectedCamera by remember { mutableStateOf<CameraWithWeather?>(cameras.firstOrNull()) }
    var scale by remember { mutableFloatStateOf(1.1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Mode Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "خريطة الكاميرات والطقس",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${cameras.size} موقع مباشر حول العالم",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showSatelliteView,
                    onClick = { showSatelliteView = false },
                    label = { Text("الخريطة") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("map_mode_interactive")
                )
                FilterChip(
                    selected = showSatelliteView,
                    onClick = { showSatelliteView = true },
                    label = { Text("الأقمار") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.SatelliteAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("map_mode_satellite")
                )
            }
        }

        if (showSatelliteView) {
            LiveSatelliteEarthView(
                liveTick = liveTick,
                imageLoader = imageLoader,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF061121), Color(0xFF0B1F38), Color(0xFF071324))
                        )
                    )
            ) {
                InteractiveWorldCanvas(
                    cameras = cameras,
                    selectedCameraId = selectedCamera?.camera?.id,
                    scale = scale,
                    offsetX = offsetX,
                    offsetY = offsetY,
                    onTransform = { zoomChange, pan ->
                        scale = (scale * zoomChange).coerceIn(1f, 4.5f)
                        offsetX += pan.x
                        offsetY += pan.y
                    },
                    onSelectCamera = { selectedCamera = it },
                    modifier = Modifier.fillMaxSize()
                )

                // Zoom Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapControlButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "تكبير الخريطة",
                        onClick = { scale = (scale * 1.3f).coerceAtMost(4.5f) }
                    )
                    MapControlButton(
                        icon = Icons.Filled.Remove,
                        contentDescription = "تصغير الخريطة",
                        onClick = { scale = (scale / 1.3f).coerceAtLeast(1f) }
                    )
                    MapControlButton(
                        icon = Icons.Filled.MyLocation,
                        contentDescription = "إعادة ضبط الخريطة",
                        onClick = {
                            scale = 1.1f
                            offsetX = 0f
                            offsetY = 0f
                        }
                    )
                }

                // Legend
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xCC07111F)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = SkyCyan, label = "كاميرا")
                        LegendDot(color = SolarAmber, label = "دافئ")
                        LegendDot(color = AlertCoral, label = "تنبيه جوي")
                    }
                }

                // Floating Selected Camera Card
                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedCamera != null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    selectedCamera?.let { item ->
                        MapCameraPreviewCard(
                            item = item,
                            useFahrenheit = useFahrenheit,
                            liveTick = liveTick,
                            imageLoader = imageLoader,
                            onDismiss = { selectedCamera = null },
                            onOpenDetail = { onOpenCameraDetail(item.camera.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xCC0E1B2E),
        modifier = Modifier.size(44.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}

@Composable
private fun InteractiveWorldCanvas(
    cameras: List<CameraWithWeather>,
    selectedCameraId: String?,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    onTransform: (Float, Offset) -> Unit,
    onSelectCamera: (CameraWithWeather) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(zoom, pan)
                }
            }
            .pointerInput(cameras, scale, offsetX, offsetY) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    var closest: CameraWithWeather? = null
                    var minDist = 64f
                    for (item in cameras) {
                        val pos = projectToCanvas(
                            lat = item.camera.latitude,
                            lon = item.camera.longitude,
                            width = w,
                            height = h,
                            scale = scale,
                            offsetX = offsetX,
                            offsetY = offsetY
                        )
                        val dist = hypot(tapOffset.x - pos.x, tapOffset.y - pos.y)
                        if (dist < minDist) {
                            minDist = dist
                            closest = item
                        }
                    }
                    if (closest != null) {
                        onSelectCamera(closest)
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        fun proj(lat: Double, lon: Double): Offset =
            projectToCanvas(lat, lon, w, h, scale, offsetX, offsetY)

        // Graticule Grid Lines
        val gridColor = Color(0xFF1A3352)
        for (lat in -60..60 step 30) {
            val left = proj(lat.toDouble(), -180.0)
            val right = proj(lat.toDouble(), 180.0)
            drawLine(
                color = if (lat == 0) SkyCyan.copy(alpha = 0.25f) else gridColor,
                start = left,
                end = right,
                strokeWidth = if (lat == 0) 2f else 1f
            )
        }
        for (lon in -150..150 step 30) {
            val top = proj(80.0, lon.toDouble())
            val bottom = proj(-70.0, lon.toDouble())
            drawLine(
                color = gridColor,
                start = top,
                end = bottom,
                strokeWidth = 1f
            )
        }

        // Stylized Continental Outlines
        val landFill = Color(0xFF163250)
        val landStroke = Color(0xFF2D5982)
        val continents = listOf(
            // North America
            listOf(
                70.0 to -165.0, 71.0 to -130.0, 62.0 to -95.0, 50.0 to -60.0,
                25.0 to -80.0, 18.0 to -95.0, 15.0 to -85.0, 22.0 to -106.0,
                32.0 to -117.0, 49.0 to -125.0, 60.0 to -148.0
            ),
            // South America
            listOf(
                11.0 to -75.0, 5.0 to -52.0, -7.0 to -35.0, -23.0 to -42.0,
                -42.0 to -64.0, -54.0 to -69.0, -40.0 to -74.0, -18.0 to -71.0,
                -2.0 to -81.0
            ),
            // Europe
            listOf(
                36.0 to -9.0, 44.0 to -2.0, 50.0 to 2.0, 58.0 to 5.0,
                70.0 to 20.0, 68.0 to 40.0, 52.0 to 42.0, 44.0 to 38.0,
                38.0 to 24.0, 41.0 to 12.0, 36.0 to -5.0
            ),
            // Africa
            listOf(
                35.0 to -6.0, 37.0 to 10.0, 31.0 to 32.0, 12.0 to 44.0,
                11.0 to 51.0, -10.0 to 40.0, -34.0 to 25.0, -34.0 to 18.0,
                -15.0 to 12.0, 4.0 to 9.0, 5.0 to -8.0, 15.0 to -17.0
            ),
            // Asia
            listOf(
                42.0 to 30.0, 68.0 to 42.0, 73.0 to 105.0, 66.0 to 170.0,
                52.0 to 142.0, 35.0 to 140.0, 22.0 to 114.0, 10.0 to 106.0,
                1.0 to 104.0, 16.0 to 96.0, 8.0 to 77.0, 24.0 to 67.0,
                26.0 to 50.0, 33.0 to 35.0
            ),
            // Australia
            listOf(
                -12.0 to 130.0, -14.0 to 145.0, -28.0 to 153.0, -38.0 to 148.0,
                -35.0 to 116.0, -22.0 to 114.0
            )
        )

        continents.forEach { points ->
            val path = Path()
            points.forEachIndexed { idx, (lat, lon) ->
                val p = proj(lat, lon)
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path = path, color = landFill)
            drawPath(path = path, color = landStroke, style = Stroke(width = 1.6f))
        }

        // Camera Markers
        for (item in cameras) {
            val center = proj(item.camera.latitude, item.camera.longitude)
            val isSelected = item.camera.id == selectedCameraId
            val hasAlert = item.activeAlert != null
            val temp = item.weather?.temperatureC ?: 15.0
            val markerColor = when {
                hasAlert -> AlertCoral
                temp >= 25.0 -> SolarAmber
                temp <= 5.0 -> Color(0xFF93C5FD)
                else -> SkyCyan
            }

            if (hasAlert || isSelected) {
                drawCircle(
                    color = markerColor.copy(alpha = 0.28f),
                    radius = if (isSelected) 28f else 22f,
                    center = center
                )
            }
            drawCircle(
                color = MidnightNavy,
                radius = if (isSelected) 13f else 10f,
                center = center
            )
            drawCircle(
                color = markerColor,
                radius = if (isSelected) 10f else 7f,
                center = center
            )
        }
    }
}

private fun projectToCanvas(
    lat: Double,
    lon: Double,
    width: Float,
    height: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): Offset {
    val normX = ((lon + 180.0) / 360.0).toFloat()
    val normY = ((82.0 - lat) / 155.0).toFloat()
    val baseX = normX * width
    val baseY = normY * height
    val cx = width / 2f
    val cy = height / 2f
    return Offset(
        x = (baseX - cx) * scale + cx + offsetX,
        y = (baseY - cy) * scale + cy + offsetY
    )
}

@Composable
private fun MapCameraPreviewCard(
    item: CameraWithWeather,
    useFahrenheit: Boolean,
    liveTick: Long,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_preview_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 84.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                LiveCameraImage(
                    imageUrl = item.camera.imageUrl,
                    contentDescription = item.camera.titleAr,
                    liveTick = liveTick,
                    imageLoader = imageLoader,
                    modifier = Modifier.fillMaxSize()
                )
                LiveBadge(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.camera.cityAr,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "إغلاق المعاينة",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                item.weather?.let { w ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = weatherIconFor(w.weatherCode, w.isDay),
                            contentDescription = null,
                            tint = weatherTintFor(w.weatherCode),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = formatTemperature(w.temperatureC, useFahrenheit),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpaceGroteskFontFamily
                            )
                        )
                        Text(
                            text = "• ${WeatherCodeMapper.descriptionAr(w.weatherCode)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onOpenDetail,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 14.dp,
                        vertical = 6.dp
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("map_open_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("مشاهدة البث والطقس", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LiveSatelliteEarthView(
    liveTick: Long,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier
) {
    var selectedFeedIndex by remember { mutableStateOf(0) }
    val feeds = listOf(
        "أطلسي وأوروبا وأفريقيا (GOES-19)" to "https://cdn.star.nesdis.noaa.gov/GOES19/ABI/FD/GEOCOLOR/678x678.jpg",
        "أمريكا الشمالية (CONUS)" to "https://cdn.star.nesdis.noaa.gov/GOES19/ABI/CONUS/GEOCOLOR/625x375.jpg",
        "المحيط الهادئ وآسيا (GOES-18)" to "https://cdn.star.nesdis.noaa.gov/GOES18/ABI/FD/GEOCOLOR/678x678.jpg"
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            feeds.forEachIndexed { idx, (label, _) ->
                FilterChip(
                    selected = selectedFeedIndex == idx,
                    onClick = { selectedFeedIndex = idx },
                    label = {
                        Text(
                            text = label.substringBefore(" ("),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = Color(0xFF050C17)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                LiveCameraImage(
                    imageUrl = feeds[selectedFeedIndex].second,
                    contentDescription = feeds[selectedFeedIndex].first,
                    liveTick = liveTick,
                    imageLoader = imageLoader,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                LiveBadge(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(14.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xCC07111F)
                ) {
                    Text(
                        text = "${feeds[selectedFeedIndex].first} • بث مباشر من NOAA NESDIS",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

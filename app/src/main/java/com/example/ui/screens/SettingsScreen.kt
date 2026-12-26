package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationAdd
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AlertPreferences
import com.example.model.AlertType
import com.example.notifications.WeatherNotificationHelper
import com.example.ui.components.alertTypeColor
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun SettingsScreen(
    preferences: AlertPreferences,
    statusBanner: String?,
    onUpdatePreferences: ((AlertPreferences) -> AlertPreferences) -> Unit,
    onSendTestNotification: () -> Unit,
    onDismissStatusBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdatePreferences { it.copy(alertsEnabled = true) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "إعدادات التنبيهات والمراقبة",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "خصّص أنواع التقلبات الجوية التي تود تلقي إشعارات فورية عنها",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (statusBanner != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.TextButton(onClick = onDismissStatusBanner) {
                            Text("حسناً")
                        }
                    }
                }
            }
        }

        // Master Toggle
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "تفعيل التنبيهات الجوية الفورية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "إرسال إشعارات عند رصد تغييرات كبيرة حول الكاميرات",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = preferences.alertsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !WeatherNotificationHelper.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdatePreferences { it.copy(alertsEnabled = enabled) }
                        },
                        modifier = Modifier.testTag("master_alerts_switch")
                    )
                }
            }
        }

        // Customizable Alert Types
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
                        text = "أنواع التنبيهات المخصصة",
                        style = MaterialTheme.typography.titleLarge
                    )

                    AlertTypeToggleRow(
                        icon = Icons.Filled.Thunderstorm,
                        tint = alertTypeColor(AlertType.STORM),
                        title = AlertType.STORM.titleAr,
                        subtitle = AlertType.STORM.descriptionAr,
                        checked = preferences.stormEnabled,
                        enabled = preferences.alertsEnabled,
                        testTag = "switch_alert_storm",
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(stormEnabled = v) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    AlertTypeToggleRow(
                        icon = Icons.Filled.WaterDrop,
                        tint = alertTypeColor(AlertType.HEAVY_RAIN),
                        title = AlertType.HEAVY_RAIN.titleAr,
                        subtitle = AlertType.HEAVY_RAIN.descriptionAr,
                        checked = preferences.heavyRainEnabled,
                        enabled = preferences.alertsEnabled,
                        testTag = "switch_alert_rain",
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(heavyRainEnabled = v) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    AlertTypeToggleRow(
                        icon = Icons.Filled.Thermostat,
                        tint = alertTypeColor(AlertType.TEMP_CHANGE),
                        title = AlertType.TEMP_CHANGE.titleAr,
                        subtitle = AlertType.TEMP_CHANGE.descriptionAr,
                        checked = preferences.tempChangeEnabled,
                        enabled = preferences.alertsEnabled,
                        testTag = "switch_alert_temp",
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(tempChangeEnabled = v) } }
                    )

                    if (preferences.tempChangeEnabled) {
                        Column(modifier = Modifier.padding(start = 36.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "حساسية تغير درجة الحرارة",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "±${preferences.tempDeltaThresholdC.toInt()}°C",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = preferences.tempDeltaThresholdC,
                                onValueChange = { value ->
                                    onUpdatePreferences { it.copy(tempDeltaThresholdC = value) }
                                },
                                valueRange = 3f..12f,
                                steps = 8,
                                enabled = preferences.alertsEnabled,
                                modifier = Modifier.testTag("slider_temp_threshold")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    AlertTypeToggleRow(
                        icon = Icons.Filled.Air,
                        tint = alertTypeColor(AlertType.HIGH_WIND),
                        title = AlertType.HIGH_WIND.titleAr,
                        subtitle = AlertType.HIGH_WIND.descriptionAr,
                        checked = preferences.highWindEnabled,
                        enabled = preferences.alertsEnabled,
                        testTag = "switch_alert_wind",
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(highWindEnabled = v) } }
                    )

                    if (preferences.highWindEnabled) {
                        Column(modifier = Modifier.padding(start = 36.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "حد سرعة الرياح للتنبيه",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "${preferences.windThresholdKmh.toInt()} كم/س",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = preferences.windThresholdKmh,
                                onValueChange = { value ->
                                    onUpdatePreferences { it.copy(windThresholdKmh = value) }
                                },
                                valueRange = 30f..80f,
                                steps = 9,
                                enabled = preferences.alertsEnabled,
                                modifier = Modifier.testTag("slider_wind_threshold")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    AlertTypeToggleRow(
                        icon = Icons.Filled.Grain,
                        tint = alertTypeColor(AlertType.DENSE_FOG),
                        title = AlertType.DENSE_FOG.titleAr,
                        subtitle = AlertType.DENSE_FOG.descriptionAr,
                        checked = preferences.fogEnabled,
                        enabled = preferences.alertsEnabled,
                        testTag = "switch_alert_fog",
                        onCheckedChange = { v -> onUpdatePreferences { it.copy(fogEnabled = v) } }
                    )
                }
            }
        }

        // Monitoring Scope & Schedule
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
                        text = "نطاق وتكرار المراقبة",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "المواقع المشمولة بالتنبيهات",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !preferences.favoritesOnly,
                            onClick = { onUpdatePreferences { it.copy(favoritesOnly = false) } },
                            label = { Text("جميع الكاميرات المعروضة") },
                            modifier = Modifier.testTag("scope_all_cameras")
                        )
                        FilterChip(
                            selected = preferences.favoritesOnly,
                            onClick = { onUpdatePreferences { it.copy(favoritesOnly = true) } },
                            label = { Text("المفضلة فقط") },
                            modifier = Modifier.testTag("scope_favorites_only")
                        )
                    }

                    Text(
                        text = "دورية الفحص في الخلفية",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = preferences.checkIntervalMinutes == mins,
                                onClick = {
                                    onUpdatePreferences { it.copy(checkIntervalMinutes = mins) }
                                },
                                label = { Text("كل $mins د") }
                            )
                        }
                    }

                    Text(
                        text = "تحديث لقطة الكاميرا المباشرة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 20, 45).forEach { secs ->
                            FilterChip(
                                selected = preferences.cameraRefreshSeconds == secs,
                                onClick = {
                                    onUpdatePreferences { it.copy(cameraRefreshSeconds = secs) }
                                },
                                label = { Text("كل $secs ث") }
                            )
                        }
                    }

                    Text(
                        text = "وحدة درجة الحرارة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !preferences.useFahrenheit,
                            onClick = { onUpdatePreferences { it.copy(useFahrenheit = false) } },
                            label = { Text("مئوية (°C)") }
                        )
                        FilterChip(
                            selected = preferences.useFahrenheit,
                            onClick = { onUpdatePreferences { it.copy(useFahrenheit = true) } },
                            label = { Text("فهرنهايت (°F)") }
                        )
                    }
                }
            }
        }

        // Test Instant Notification Button
        item {
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !WeatherNotificationHelper.hasNotificationPermission(context)
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onSendTestNotification()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_notification_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationAdd,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("إرسال إشعار تجريبي فوري")
            }
        }
    }
}

@Composable
private fun AlertTypeToggleRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
    }
}

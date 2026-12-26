package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AlertSeverity
import com.example.model.AlertType
import com.example.model.WeatherAlertRecord

@Entity(tableName = "weather_snapshots")
data class WeatherSnapshotEntity(
    @PrimaryKey val cameraId: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val precipitationMm: Double,
    val recordedAtMillis: Long
)

@Entity(tableName = "weather_alerts")
data class WeatherAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cameraId: String,
    val cameraTitleAr: String,
    val cityAr: String,
    val alertTypeName: String,
    val severityName: String,
    val headlineAr: String,
    val detailsAr: String,
    val temperatureC: Double,
    val windSpeedKmh: Double,
    val createdAtMillis: Long,
    val isRead: Boolean = false
) {
    fun toDomain(): WeatherAlertRecord = WeatherAlertRecord(
        id = id,
        cameraId = cameraId,
        cameraTitleAr = cameraTitleAr,
        cityAr = cityAr,
        alertType = runCatching { AlertType.valueOf(alertTypeName) }.getOrDefault(AlertType.STORM),
        severity = runCatching { AlertSeverity.valueOf(severityName) }.getOrDefault(AlertSeverity.HIGH),
        headlineAr = headlineAr,
        detailsAr = detailsAr,
        temperatureC = temperatureC,
        windSpeedKmh = windSpeedKmh,
        createdAtMillis = createdAtMillis,
        isRead = isRead
    )
}

@Entity(tableName = "favorite_cameras")
data class FavoriteCameraEntity(
    @PrimaryKey val cameraId: String,
    val addedAtMillis: Long
)

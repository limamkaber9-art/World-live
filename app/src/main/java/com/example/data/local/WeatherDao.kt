package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {
    @Query("SELECT * FROM weather_snapshots")
    suspend fun getAllSnapshots(): List<WeatherSnapshotEntity>

    @Query("SELECT * FROM weather_snapshots WHERE cameraId = :cameraId LIMIT 1")
    suspend fun getSnapshot(cameraId: String): WeatherSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: WeatherSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(snapshots: List<WeatherSnapshotEntity>)

    @Query("SELECT * FROM weather_alerts ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeAlerts(): Flow<List<WeatherAlertEntity>>

    @Query("SELECT COUNT(*) FROM weather_alerts WHERE isRead = 0")
    fun observeUnreadAlertCount(): Flow<Int>

    @Query(
        "SELECT * FROM weather_alerts WHERE cameraId = :cameraId AND alertTypeName = :alertTypeName " +
            "ORDER BY createdAtMillis DESC LIMIT 1"
    )
    suspend fun getLatestAlertForCameraAndType(
        cameraId: String,
        alertTypeName: String
    ): WeatherAlertEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: WeatherAlertEntity): Long

    @Query("UPDATE weather_alerts SET isRead = 1 WHERE id = :alertId")
    suspend fun markAlertRead(alertId: Long)

    @Query("UPDATE weather_alerts SET isRead = 1")
    suspend fun markAllAlertsRead()

    @Query("DELETE FROM weather_alerts")
    suspend fun clearAllAlerts()

    @Query("SELECT cameraId FROM favorite_cameras")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT cameraId FROM favorite_cameras")
    suspend fun getFavoriteIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteCameraEntity)

    @Query("DELETE FROM favorite_cameras WHERE cameraId = :cameraId")
    suspend fun removeFavorite(cameraId: String)
}

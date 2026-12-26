package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AlertSeverity
import com.example.model.WeatherAlertRecord

object WeatherNotificationHelper {
    const val CHANNEL_ID = "weather_alerts_channel"
    const val EXTRA_CAMERA_ID = "extra_camera_id"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.alert_channel_description)
                enableVibration(true)
                enableLights(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showWeatherAlertNotification(context: Context, alert: WeatherAlertRecord) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CAMERA_ID, alert.cameraId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.cameraId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (alert.severity) {
            AlertSeverity.SEVERE -> NotificationCompat.PRIORITY_MAX
            AlertSeverity.HIGH -> NotificationCompat.PRIORITY_HIGH
            AlertSeverity.MODERATE -> NotificationCompat.PRIORITY_DEFAULT
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("${alert.alertType.titleAr} • ${alert.cityAr}")
            .setContentText(alert.headlineAr)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${alert.headlineAr}\n${alert.detailsAr}")
            )
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationId = (alert.cameraId + alert.alertType.name).hashCode()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun sendTestNotification(context: Context) {
        val sample = WeatherAlertRecord(
            cameraId = "test_camera",
            cameraTitleAr = "عدسة العالم • اختبار النظام",
            cityAr = "مراقبة الطقس المباشر",
            alertType = com.example.model.AlertType.STORM,
            severity = AlertSeverity.HIGH,
            headlineAr = "نظام التنبيهات الفورية يعمل بنجاح!",
            detailsAr = "سيتم إعلامك فور رصد عواصف أو أمطار غزيرة أو تغير مفاجئ في الحرارة في أي من مواقع الكاميرات.",
            temperatureC = 18.0,
            windSpeedKmh = 52.0,
            createdAtMillis = System.currentTimeMillis()
        )
        showWeatherAlertNotification(context, sample)
    }
}

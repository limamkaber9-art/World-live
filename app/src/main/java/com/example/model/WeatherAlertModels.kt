package com.example.model

enum class AlertType(
    val titleAr: String,
    val descriptionAr: String
) {
    STORM(
        titleAr = "عواصف ورعد",
        descriptionAr = "رصد عواصف رعدية أو اضطرابات جوية شديدة"
    ),
    HEAVY_RAIN(
        titleAr = "أمطار غزيرة وثلوج",
        descriptionAr = "هطول أمطار غزيرة أو تساقط ثلوج كثيف"
    ),
    TEMP_CHANGE(
        titleAr = "تغير مفاجئ في الحرارة",
        descriptionAr = "ارتفاع أو انخفاض سريع في درجة الحرارة"
    ),
    HIGH_WIND(
        titleAr = "رياح قوية",
        descriptionAr = "هبات رياح تتجاوز الحد الآمن"
    ),
    DENSE_FOG(
        titleAr = "ضباب كثيف",
        descriptionAr = "انخفاض حاد في مدى الرؤية الأفقية"
    )
}

enum class AlertSeverity(val labelAr: String) {
    MODERATE("تنبيه متوسط"),
    HIGH("تحذير هام"),
    SEVERE("خطر جوي شديد")
}

data class AlertPreferences(
    val alertsEnabled: Boolean = true,
    val stormEnabled: Boolean = true,
    val heavyRainEnabled: Boolean = true,
    val tempChangeEnabled: Boolean = true,
    val highWindEnabled: Boolean = true,
    val fogEnabled: Boolean = false,
    val tempDeltaThresholdC: Float = 5.0f,
    val windThresholdKmh: Float = 45.0f,
    val favoritesOnly: Boolean = false,
    val checkIntervalMinutes: Int = 30,
    val cameraRefreshSeconds: Int = 20,
    val useFahrenheit: Boolean = false
) {
    fun isTypeEnabled(type: AlertType): Boolean {
        if (!alertsEnabled) return false
        return when (type) {
            AlertType.STORM -> stormEnabled
            AlertType.HEAVY_RAIN -> heavyRainEnabled
            AlertType.TEMP_CHANGE -> tempChangeEnabled
            AlertType.HIGH_WIND -> highWindEnabled
            AlertType.DENSE_FOG -> fogEnabled
        }
    }
}

data class WeatherAlertRecord(
    val id: Long = 0L,
    val cameraId: String,
    val cameraTitleAr: String,
    val cityAr: String,
    val alertType: AlertType,
    val severity: AlertSeverity,
    val headlineAr: String,
    val detailsAr: String,
    val temperatureC: Double,
    val windSpeedKmh: Double,
    val createdAtMillis: Long,
    val isRead: Boolean = false
)

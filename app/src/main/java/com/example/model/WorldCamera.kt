package com.example.model

enum class CameraRegion(val labelAr: String) {
    ALL("الكل"),
    EUROPE("أوروبا"),
    NORTH_AMERICA("أمريكا"),
    ASIA("آسيا"),
    SPACE_SATELLITE("الأقمار والفضاء"),
    FAVORITES("المفضلة")
}

enum class WeatherCategory(val labelAr: String) {
    ALL("جميع الحالات"),
    CLEAR("صافي"),
    CLOUDY("غائم"),
    RAIN("مطر"),
    STORM("عواصف"),
    SNOW("ثلوج"),
    FOG("ضباب")
}

data class WorldCamera(
    val id: String,
    val titleAr: String,
    val subtitleEn: String,
    val cityAr: String,
    val countryAr: String,
    val region: CameraRegion,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String,
    val sourceNetwork: String,
    val isLiveStreamSnapshot: Boolean = true
)

data class HourlyForecastPoint(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val precipitationProb: Int
)

data class DailyForecastPoint(
    val dateIso: String,
    val dayLabelAr: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val uvIndexMax: Double,
    val sunriseIso: String?,
    val sunsetIso: String?
)

data class WeatherInfo(
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val precipitationMm: Double,
    val cloudCoverPercent: Int,
    val pressureHpa: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val nextThreeHourTempDeltaC: Double = 0.0,
    val aqiIndex: Int? = null,
    val hourlyForecast: List<HourlyForecastPoint> = emptyList(),
    val dailyForecast: List<DailyForecastPoint> = emptyList(),
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class CameraWithWeather(
    val camera: WorldCamera,
    val weather: WeatherInfo? = null,
    val isFavorite: Boolean = false,
    val activeAlert: WeatherAlertRecord? = null
)

object WeatherCodeMapper {
    fun categoryFor(code: Int): WeatherCategory = when (code) {
        0, 1 -> WeatherCategory.CLEAR
        2, 3 -> WeatherCategory.CLOUDY
        45, 48 -> WeatherCategory.FOG
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCategory.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCategory.SNOW
        95, 96, 99 -> WeatherCategory.STORM
        else -> WeatherCategory.CLOUDY
    }

    fun descriptionAr(code: Int): String = when (code) {
        0 -> "سماء صافية"
        1 -> "صافي غالباً"
        2 -> "غائم جزئياً"
        3 -> "غائم كلياً"
        45, 48 -> "ضباب كثيف"
        51, 53 -> "رذاذ خفيف"
        55 -> "رذاذ كثيف"
        56, 57 -> "رذاذ متجمد"
        61 -> "مطر خفيف"
        63 -> "مطر متوسط"
        65 -> "أمطار غزيرة"
        66, 67 -> "مطر متجمد"
        71 -> "ثلوج خفيفة"
        73 -> "ثلوج متوسطة"
        75, 77 -> "ثلوج كثيفة"
        80 -> "زخات مطر خفيفة"
        81 -> "زخات مطر متوسطة"
        82 -> "زخات مطر عنيفة"
        85, 86 -> "عواصف ثلجية"
        95 -> "عاصفة رعدية"
        96, 99 -> "عاصفة رعدية مع بَرَد"
        else -> "تقلبات جوية"
    }

    fun windDirectionAr(degrees: Int): String {
        val dirs = listOf("شمال", "شمال شرق", "شرق", "جنوب شرق", "جنوب", "جنوب غرب", "غرب", "شمال غرب")
        val index = (((degrees % 360) + 360) % 360 / 45.0 + 0.5).toInt() % 8
        return dirs[index]
    }
}

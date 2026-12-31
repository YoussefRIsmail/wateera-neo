package com.wateera.app.core.prayer

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.*

data class PrayerCity(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val tzId: String,
    val fajrAngle: Double = 19.5,
    val ishaAngle: Double = 17.5
)

data class DailyPrayerSchedule(
    val city: PrayerCity,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime
) {
    fun nextPrayer(now: LocalTime = LocalTime.now()): Pair<String, LocalTime> {
        val list = listOf(
            "FAJR" to fajr,
            "DHUHR" to dhuhr,
            "ASR" to asr,
            "MAGHRIB" to maghrib,
            "ISHA" to isha
        )
        return list.firstOrNull { it.second.isAfter(now) } ?: ("FAJR" to fajr)
    }

    fun formatMinutesUntil(now: LocalTime = LocalTime.now()): String {
        val (_, target) = nextPrayer(now)
        var mins = (target.toSecondOfDay() - now.toSecondOfDay()) / 60
        if (mins < 0) mins += 24 * 60
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}

/**
 * 100% offline astronomical prayer time calculator (zero network or billing required).
 */
object PrayerTimeCalculator {
    val cities: List<PrayerCity> = listOf(
        PrayerCity("CAIRO", "Cairo", "القاهرة", 30.0444, 31.2357, "Africa/Cairo", 19.5, 17.5),
        PrayerCity("ALEX", "Alexandria", "الإسكندرية", 31.2001, 29.9187, "Africa/Cairo", 19.5, 17.5),
        PrayerCity("GIZA", "Giza", "الجيزة", 30.0131, 31.2089, "Africa/Cairo", 19.5, 17.5),
        PrayerCity("RIYADH", "Riyadh", "الرياض", 24.7136, 46.6753, "Asia/Riyadh", 18.5, 18.0),
        PrayerCity("MAKKAH", "Makkah", "مكة المكرمة", 21.3891, 39.8579, "Asia/Riyadh", 18.5, 18.0),
        PrayerCity("MADINAH", "Madinah", "المدينة المنورة", 24.5247, 39.5692, "Asia/Riyadh", 18.5, 18.0),
        PrayerCity("DUBAI", "Dubai", "دبي", 25.2048, 55.2708, "Asia/Dubai", 18.2, 18.2),
        PrayerCity("AMMAN", "Amman", "عمّان", 31.9454, 35.9284, "Asia/Amman", 18.0, 18.0),
        PrayerCity("CASABLANCA", "Casablanca", "الدار البيضاء", 33.5731, -7.5898, "Africa/Casablanca", 19.0, 17.0),
        PrayerCity("ISTANBUL", "Istanbul", "إسطنبول", 41.0082, 28.9784, "Europe/Istanbul", 18.0, 17.0),
        PrayerCity("LONDON", "London", "لندن", 51.5072, -0.1276, "Europe/London", 18.0, 17.0),
        PrayerCity("NEW_YORK", "New York", "نيويورك", 40.7128, -74.0060, "America/New_York", 15.0, 15.0)
    )

    fun cityById(id: String): PrayerCity = cities.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: cities.first()

    fun calculate(date: LocalDate, city: PrayerCity): DailyPrayerSchedule {
        val zone = runCatching { ZoneId.of(city.tzId) }.getOrDefault(ZoneId.systemDefault())
        val tzOffsetHours = zone.rules.getOffset(date.atStartOfDay()).totalSeconds / 3600.0
        val jd = toJulianDay(date.year, date.monthValue, date.dayOfMonth)
        val d = jd - 2451545.0
        val g = Math.toRadians((357.529 + 0.98560028 * d) % 360.0)
        val q = (280.459 + 0.98564736 * d) % 360.0
        val l = Math.toRadians((q + 1.915 * sin(g) + 0.020 * sin(2 * g)) % 360.0)
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15.0
        val decl = asin(sin(e) * sin(l))
        val eqTime = q / 15.0 - fixHour(ra)

        val dhuhrHour = fixHour(12.0 + tzOffsetHours - city.longitude / 15.0 - eqTime)
        val latRad = Math.toRadians(city.latitude)

        fun hourAngle(angleDeg: Double): Double {
            val num = -sin(Math.toRadians(angleDeg)) - sin(latRad) * sin(decl)
            val den = cos(latRad) * cos(decl)
            val cosH = (num / den).coerceIn(-1.0, 1.0)
            return Math.toDegrees(acos(cosH)) / 15.0
        }

        val sunriseHour = dhuhrHour - hourAngle(0.833)
        val sunsetHour = dhuhrHour + hourAngle(0.833)
        val fajrHour = dhuhrHour - hourAngle(city.fajrAngle)
        val ishaHour = dhuhrHour + hourAngle(city.ishaAngle)
        val asrAngle = -Math.toDegrees(atan(1.0 / (1.0 + tan(abs(latRad - decl)))))
        val asrHour = dhuhrHour + hourAngle(asrAngle)

        return DailyPrayerSchedule(
            city = city,
            fajr = toLocalTime(fajrHour),
            sunrise = toLocalTime(sunriseHour),
            dhuhr = toLocalTime(dhuhrHour),
            asr = toLocalTime(asrHour),
            maghrib = toLocalTime(sunsetHour),
            isha = toLocalTime(ishaHour)
        )
    }

    private fun toJulianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun fixHour(a: Double): Double {
        var r = a - 24.0 * floor(a / 24.0)
        if (r < 0) r += 24.0
        return r
    }

    private fun toLocalTime(hours: Double): LocalTime {
        val h = fixHour(hours)
        val totalMin = (h * 60.0).roundToInt() % (24 * 60)
        return LocalTime.of(totalMin / 60, totalMin % 60)
    }
}

package com.wateera.app.core.prayer

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.*

@Immutable
data class PrayerAuthority(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaIntervalMinutes: Int = 0 // non-zero for Umm al-Qura (+90m after Maghrib)
)

@Immutable
data class PrayerCity(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val tzId: String,
    val defaultAuthorityId: String = "EGYPT"
)

@Immutable
data class DailyPrayerSchedule(
    val city: PrayerCity,
    val authority: PrayerAuthority,
    val hanafiAsr: Boolean,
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

    fun minutesUntilNext(now: LocalTime = LocalTime.now()): Int {
        val (_, target) = nextPrayer(now)
        var mins = (target.toSecondOfDay() - now.toSecondOfDay()) / 60
        if (mins < 0) mins += 24 * 60
        return mins
    }

    fun formatMinutesUntil(now: LocalTime = LocalTime.now(), isArabic: Boolean = false): String {
        val mins = minutesUntilNext(now)
        val h = mins / 60
        val m = mins % 60
        return if (isArabic) {
            if (h > 0) "${h} س ${m} د" else "${m} د"
        } else {
            if (h > 0) "${h}h ${m}m" else "${m}m"
        }
    }
}

/**
 * 100% offline astronomical prayer time calculator supporting 6 official calculation authorities
 * and Shafi'i (Standard) / Hanafi Asr jurisprudence (zero network or billing required).
 */
object PrayerTimeCalculator {
    val authorities: List<PrayerAuthority> = listOf(
        PrayerAuthority("EGYPT", "Egyptian General Authority", "الهيئة المصرية للمساحة", 19.5, 17.5),
        PrayerAuthority("UMM_AL_QURA", "Umm Al-Qura (Makkah)", "أم القرى (مكة المكرمة)", 18.5, 18.0, ishaIntervalMinutes = 90),
        PrayerAuthority("MWL", "Muslim World League", "رابطة العالم الإسلامي", 18.0, 17.0),
        PrayerAuthority("ISNA", "ISNA (North America)", "ISNA أمريكا الشمالية", 15.0, 15.0),
        PrayerAuthority("KARACHI", "Univ. of Karachi", "جامعة كراتشي", 18.0, 18.0),
        PrayerAuthority("DUBAI", "Dubai Authority", "هيئة دبي", 18.2, 18.2)
    )

    val cities: List<PrayerCity> = listOf(
        // All 27 Egyptian Governorates (Default: Egyptian General Authority of Survey)
        PrayerCity("CAIRO", "Cairo", "القاهرة", 30.0444, 31.2357, "Africa/Cairo", "EGYPT"),
        PrayerCity("GIZA", "Giza", "الجيزة", 30.0131, 31.2089, "Africa/Cairo", "EGYPT"),
        PrayerCity("ALEX", "Alexandria", "الإسكندرية", 31.2001, 29.9187, "Africa/Cairo", "EGYPT"),
        PrayerCity("DAKAHLIA", "Dakahlia (Mansoura)", "الدقهلية (المنصورة)", 31.0409, 31.3785, "Africa/Cairo", "EGYPT"),
        PrayerCity("RED_SEA", "Red Sea (Hurghada)", "البحر الأحمر (الغردقة)", 27.2579, 33.8116, "Africa/Cairo", "EGYPT"),
        PrayerCity("BEHEIRA", "Beheira (Damanhour)", "البحيرة (دمنهور)", 31.0341, 30.4682, "Africa/Cairo", "EGYPT"),
        PrayerCity("FAYOUM", "Fayoum", "الفيوم", 29.3084, 30.8428, "Africa/Cairo", "EGYPT"),
        PrayerCity("GHARBIA", "Gharbia (Tanta)", "الغربية (طنطا)", 30.7865, 31.0004, "Africa/Cairo", "EGYPT"),
        PrayerCity("ISMAILIA", "Ismailia", "الإسماعيلية", 30.5965, 32.2715, "Africa/Cairo", "EGYPT"),
        PrayerCity("MENOFIA", "Menofia (Shibin El Kom)", "المنوفية (شبين الكوم)", 30.5591, 31.0110, "Africa/Cairo", "EGYPT"),
        PrayerCity("MINYA", "Minya", "المنيا", 28.0871, 30.7618, "Africa/Cairo", "EGYPT"),
        PrayerCity("QALYUBIA", "Qalyubia (Banha)", "القليوبية (بنها)", 30.4660, 31.1848, "Africa/Cairo", "EGYPT"),
        PrayerCity("NEW_VALLEY", "New Valley (Kharga)", "الوادي الجديد (الخارجة)", 25.4390, 30.5586, "Africa/Cairo", "EGYPT"),
        PrayerCity("SUEZ", "Suez", "السويس", 29.9668, 32.5498, "Africa/Cairo", "EGYPT"),
        PrayerCity("ASWAN", "Aswan", "أسوان", 24.0889, 32.8998, "Africa/Cairo", "EGYPT"),
        PrayerCity("ASSIUT", "Assiut", "أسيوط", 27.1810, 31.1837, "Africa/Cairo", "EGYPT"),
        PrayerCity("BENI_SUEF", "Beni Suef", "بني سويف", 29.0661, 31.0994, "Africa/Cairo", "EGYPT"),
        PrayerCity("PORT_SAID", "Port Said", "بورسعيد", 31.2653, 32.3019, "Africa/Cairo", "EGYPT"),
        PrayerCity("DAMIETTA", "Damietta", "دمياط", 31.4175, 31.8144, "Africa/Cairo", "EGYPT"),
        PrayerCity("SHARQIA", "Sharqia (Zagazig)", "الشرقية (الزقازيق)", 30.5877, 31.5020, "Africa/Cairo", "EGYPT"),
        PrayerCity("SOUTH_SINAI", "South Sinai (Sharm)", "جنوب سيناء (شرم الشيخ)", 27.9158, 34.3299, "Africa/Cairo", "EGYPT"),
        PrayerCity("KAFR_EL_SHEIKH", "Kafr El Sheikh", "كفر الشيخ", 31.1107, 30.9388, "Africa/Cairo", "EGYPT"),
        PrayerCity("MATROUH", "Matrouh", "مطروح", 31.3543, 27.2373, "Africa/Cairo", "EGYPT"),
        PrayerCity("LUXOR", "Luxor", "الأقصر", 25.6872, 32.6396, "Africa/Cairo", "EGYPT"),
        PrayerCity("QENA", "Qena", "قنا", 26.1551, 32.7160, "Africa/Cairo", "EGYPT"),
        PrayerCity("NORTH_SINAI", "North Sinai (Arish)", "شمال سيناء (العريش)", 31.1321, 33.8033, "Africa/Cairo", "EGYPT"),
        PrayerCity("SOHAG", "Sohag", "سوهاج", 26.5569, 31.6948, "Africa/Cairo", "EGYPT"),
        // Major Arab & International Cities (mapped to official regional authorities)
        PrayerCity("MAKKAH", "Makkah", "مكة المكرمة", 21.3891, 39.8579, "Asia/Riyadh", "UMM_AL_QURA"),
        PrayerCity("MADINAH", "Madinah", "المدينة المنورة", 24.5247, 39.5692, "Asia/Riyadh", "UMM_AL_QURA"),
        PrayerCity("RIYADH", "Riyadh", "الرياض", 24.7136, 46.6753, "Asia/Riyadh", "UMM_AL_QURA"),
        PrayerCity("JEDDAH", "Jeddah", "جدة", 21.4858, 39.1925, "Asia/Riyadh", "UMM_AL_QURA"),
        PrayerCity("DUBAI", "Dubai", "دبي", 25.2048, 55.2708, "Asia/Dubai", "DUBAI"),
        PrayerCity("ABU_DHABI", "Abu Dhabi", "أبو ظبي", 24.4539, 54.3773, "Asia/Dubai", "DUBAI"),
        PrayerCity("KUWAIT", "Kuwait City", "الكويت", 29.3759, 47.9774, "Asia/Kuwait", "UMM_AL_QURA"),
        PrayerCity("DOHA", "Doha", "الدوحة", 25.2854, 51.5310, "Asia/Qatar", "UMM_AL_QURA"),
        PrayerCity("AMMAN", "Amman", "عمّان", 31.9454, 35.9284, "Asia/Amman", "MWL"),
        PrayerCity("JERUSALEM", "Jerusalem", "القدس", 31.7683, 35.2137, "Asia/Jerusalem", "MWL"),
        PrayerCity("BEIRUT", "Beirut", "بيروت", 33.8938, 35.5018, "Asia/Beirut", "MWL"),
        PrayerCity("BAGHDAD", "Baghdad", "بغداد", 33.3152, 44.3661, "Asia/Baghdad", "MWL"),
        PrayerCity("KHARTOUM", "Khartoum", "الخرطوم", 15.5007, 32.5599, "Africa/Khartoum", "EGYPT"),
        PrayerCity("TUNIS", "Tunis", "تونس", 36.8065, 10.1815, "Africa/Tunis", "MWL"),
        PrayerCity("ALGIERS", "Algiers", "الجزائر", 36.7538, 3.0588, "Africa/Algiers", "MWL"),
        PrayerCity("CASABLANCA", "Casablanca", "الدار البيضاء", 33.5731, -7.5898, "Africa/Casablanca", "MWL"),
        PrayerCity("ISTANBUL", "Istanbul", "إسطنبول", 41.0082, 28.9784, "Europe/Istanbul", "MWL"),
        PrayerCity("KARACHI", "Karachi", "كراتشي", 24.8607, 67.0011, "Asia/Karachi", "KARACHI"),
        PrayerCity("LONDON", "London", "لندن", 51.5072, -0.1276, "Europe/London", "MWL"),
        PrayerCity("PARIS", "Paris", "باريس", 48.8566, 2.3522, "Europe/Paris", "MWL"),
        PrayerCity("BERLIN", "Berlin", "برلين", 52.5200, 13.4050, "Europe/Berlin", "MWL"),
        PrayerCity("TORONTO", "Toronto", "تورونتو", 43.6532, -79.3832, "America/Toronto", "ISNA"),
        PrayerCity("NEW_YORK", "New York", "نيويورك", 40.7128, -74.0060, "America/New_York", "ISNA")
    )

    fun authorityById(id: String): PrayerAuthority = authorities.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: authorities.first()
    fun cityById(id: String): PrayerCity = cities.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: cities.first()

    fun calculate(
        date: LocalDate,
        city: PrayerCity,
        authority: PrayerAuthority = authorityById(city.defaultAuthorityId),
        hanafiAsr: Boolean = false
    ): DailyPrayerSchedule {
        val zone = runCatching { ZoneId.of(city.tzId) }.getOrDefault(ZoneId.systemDefault())
        val tzOffsetHours = date.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0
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
        val fajrHour = dhuhrHour - hourAngle(authority.fajrAngle)
        val ishaHour = if (authority.ishaIntervalMinutes > 0) {
            sunsetHour + authority.ishaIntervalMinutes / 60.0
        } else {
            dhuhrHour + hourAngle(authority.ishaAngle)
        }
        val shadowFactor = if (hanafiAsr) 2.0 else 1.0
        val asrAngle = -Math.toDegrees(atan(1.0 / (shadowFactor + tan(abs(latRad - decl)))))
        val asrHour = dhuhrHour + hourAngle(asrAngle)

        return DailyPrayerSchedule(
            city = city,
            authority = authority,
            hanafiAsr = hanafiAsr,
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

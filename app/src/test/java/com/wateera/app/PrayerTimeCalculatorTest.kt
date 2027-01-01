package com.wateera.app

import com.wateera.app.core.prayer.PrayerTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PrayerTimeCalculatorTest {

    @Test
    fun cairoPrayerSchedule_isStrictlyOrdered() {
        val city = PrayerTimeCalculator.cityById("CAIRO")
        val authority = PrayerTimeCalculator.authorityById(city.defaultAuthorityId)
        val date = LocalDate.of(2027, 1, 1)
        val schedule = PrayerTimeCalculator.calculate(date, city, authority, hanafiAsr = false)

        assertTrue("Fajr < Sunrise", schedule.fajr.isBefore(schedule.sunrise))
        assertTrue("Sunrise < Dhuhr", schedule.sunrise.isBefore(schedule.dhuhr))
        assertTrue("Dhuhr < Asr", schedule.dhuhr.isBefore(schedule.asr))
        assertTrue("Asr < Maghrib", schedule.asr.isBefore(schedule.maghrib))
        assertTrue("Maghrib < Isha", schedule.maghrib.isBefore(schedule.isha))
    }

    @Test
    fun hanafiAsr_isLaterThanStandardAsr() {
        val city = PrayerTimeCalculator.cityById("CAIRO")
        val authority = PrayerTimeCalculator.authorityById("EGYPT")
        val date = LocalDate.of(2027, 6, 15)
        val standard = PrayerTimeCalculator.calculate(date, city, authority, hanafiAsr = false)
        val hanafi = PrayerTimeCalculator.calculate(date, city, authority, hanafiAsr = true)

        assertTrue("Hanafi Asr should be later than Standard Asr", hanafi.asr.isAfter(standard.asr))
    }

    @Test
    fun nextPrayer_returnsFajrAfterIsha() {
        val city = PrayerTimeCalculator.cityById("ALEX")
        val authority = PrayerTimeCalculator.authorityById(city.defaultAuthorityId)
        val schedule = PrayerTimeCalculator.calculate(LocalDate.of(2027, 1, 1), city, authority, false)

        val (key, _) = schedule.nextPrayer(LocalTime.of(23, 55))
        assertEquals("FAJR", key)
    }

    @Test
    fun summerDstSchedule_shiftsReasonablyForCairo() {
        val city = PrayerTimeCalculator.cityById("CAIRO")
        val authority = PrayerTimeCalculator.authorityById("EGYPT")
        val winter = PrayerTimeCalculator.calculate(LocalDate.of(2027, 1, 15), city, authority, false)
        val summer = PrayerTimeCalculator.calculate(LocalDate.of(2027, 7, 15), city, authority, false)

        assertTrue("Summer Maghrib should be later than Winter Maghrib", summer.maghrib.isAfter(winter.maghrib))
    }
}

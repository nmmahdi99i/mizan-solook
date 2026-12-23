package com.solook.mizan.domain

import com.solook.mizan.domain.engine.HijriCalendarEngine
import com.solook.mizan.domain.engine.LogicalDayResolver
import com.solook.mizan.domain.engine.PrayerTimesEngine
import com.solook.mizan.domain.model.GoldenDayTier
import com.solook.mizan.domain.model.PrayerSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

/**
 * Verification suite for University of Tehran prayer times, virtuous windows,
 * offline Hijri/Jalali calendars, Golden Day multipliers, and Logical Day boundaries.
 */
class OfflineAstronomyEngineTest {

    @Test
    fun tehranPrayerTimesOn2025March21MatchReferenceWithin2Minutes() {
        val schedule = PrayerTimesEngine.calculate(
            date = LocalDate.of(2025, 3, 21),
            latitude = 35.6892,
            longitude = 51.3890,
            tzOffsetHours = 3.5
        )

        assertTimeClose(LocalTime.of(4, 43), schedule.fajr, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(6, 7), schedule.sunrise, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(12, 12), schedule.dhuhr, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(18, 17), schedule.sunset, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(18, 35), schedule.maghrib, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(19, 22), schedule.isha, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(23, 30), schedule.midnight, maxMinutesDiff = 2)

        // Verify all 5 virtuous windows are populated and ordered logically
        assertEquals(5, schedule.virtuousWindows.size)
        val (fajrStart, fajrEnd) = schedule.virtuousWindows.getValue(PrayerSlot.FAJR)
        assertEquals(schedule.fajr, fajrStart)
        assertTrue(fajrEnd.isAfter(fajrStart) && fajrEnd.isBefore(schedule.sunrise))

        val (dhuhrStart, dhuhrEnd) = schedule.virtuousWindows.getValue(PrayerSlot.DHUHR)
        assertEquals(schedule.dhuhr, dhuhrStart)
        assertEquals(schedule.shadow1, dhuhrEnd)
        assertTrue(schedule.shadow2.isAfter(schedule.shadow1))
    }

    @Test
    fun borujerdPrayerTimesOn2025March21MatchReferenceWithin2Minutes() {
        val schedule = PrayerTimesEngine.calculate(
            date = LocalDate.of(2025, 3, 21),
            latitude = 33.8973,
            longitude = 48.7516,
            tzOffsetHours = 3.5
        )

        assertTimeClose(LocalTime.of(4, 55), schedule.fajr, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(6, 17), schedule.sunrise, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(12, 22), schedule.dhuhr, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(18, 45), schedule.maghrib, maxMinutesDiff = 2)
        assertTimeClose(LocalTime.of(23, 41), schedule.midnight, maxMinutesDiff = 2)
    }

    @Test
    fun hijriConverterAndGoldenDaysMatchLockedReferences() {
        val ramadan1 = HijriCalendarEngine.gregorianToHijri(LocalDate.of(2025, 3, 1))
        assertEquals(1446, ramadan1.year)
        assertEquals(9, ramadan1.month)
        assertEquals(1, ramadan1.day)

        val ramadan21 = HijriCalendarEngine.gregorianToHijri(LocalDate.of(2025, 3, 21))
        assertEquals(1446, ramadan21.year)
        assertEquals(9, ramadan21.month)
        assertEquals(21, ramadan21.day)
        assertEquals(
            GoldenDayTier.LAYLATUL_QADR,
            HijriCalendarEngine.resolveGoldenDayTier(LocalDate.of(2025, 3, 21))
        )

        val muharram1 = HijriCalendarEngine.gregorianToHijri(LocalDate.of(2025, 6, 27))
        assertEquals(1447, muharram1.year)
        assertEquals(1, muharram1.month)
        assertEquals(1, muharram1.day)

        val ashura = HijriCalendarEngine.gregorianToHijri(LocalDate.of(2025, 7, 6))
        assertEquals(1447, ashura.year)
        assertEquals(1, ashura.month)
        assertEquals(10, ashura.day)
        assertEquals(
            GoldenDayTier.SACRED_SEASON,
            HijriCalendarEngine.resolveGoldenDayTier(LocalDate.of(2025, 7, 6))
        )

        // Offset +1 day shifts Ramadan 1 to Ramadan 2
        val shifted = HijriCalendarEngine.gregorianToHijri(LocalDate.of(2025, 3, 1), offsetDays = 1)
        assertEquals(2, shifted.day)

        // Jalali check: 2025-03-21 is 1 Farvardin 1404
        val jalali = HijriCalendarEngine.gregorianToJalali(LocalDate.of(2025, 3, 21))
        assertEquals(1404, jalali.year)
        assertEquals(1, jalali.month)
        assertEquals(1, jalali.day)
    }

    @Test
    fun logicalDayResolverProtectsLateNightLogsAndYesterdayWindow() {
        val boundary = LocalTime.of(4, 0)
        val lateNight = LocalDateTime.of(2025, 3, 22, 2, 30)
        val resolvedLateNight = LogicalDayResolver.resolveCurrentLogicalDate(lateNight, boundary)
        assertEquals(LocalDate.of(2025, 3, 21), resolvedLateNight)

        val morning = LocalDateTime.of(2025, 3, 22, 5, 15)
        val resolvedMorning = LogicalDayResolver.resolveCurrentLogicalDate(morning, boundary)
        assertEquals(LocalDate.of(2025, 3, 22), resolvedMorning)

        assertTrue(LogicalDayResolver.isEditableDate(LocalDate.of(2025, 3, 22), resolvedMorning))
        assertTrue(LogicalDayResolver.isEditableDate(LocalDate.of(2025, 3, 21), resolvedMorning))
        assertFalse(LogicalDayResolver.isEditableDate(LocalDate.of(2025, 3, 20), resolvedMorning))
    }

    private fun assertTimeClose(expected: LocalTime, actual: LocalTime, maxMinutesDiff: Int) {
        val expMin = expected.hour * 60 + expected.minute
        val actMin = actual.hour * 60 + actual.minute
        val rawDiff = abs(expMin - actMin)
        val circularDiff = minOf(rawDiff, 1440 - rawDiff)
        assertTrue(
            "Expected $expected (±$maxMinutesDiff min), but got $actual (diff = $circularDiff min)",
            circularDiff <= maxMinutesDiff
        )
    }
}

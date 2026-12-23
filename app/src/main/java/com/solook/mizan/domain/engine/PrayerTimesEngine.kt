package com.solook.mizan.domain.engine

import com.solook.mizan.domain.model.PrayerSlot
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Full daily Shia prayer times and virtuous windows (وقت فضیلت)
 * calculated using the Institute of Geophysics, University of Tehran method.
 */
data class DailyPrayerSchedule(
    val date: LocalDate,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val shadow1: LocalTime,
    val shadow2: LocalTime,
    val sunset: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime,
    val midnight: LocalTime,
    val virtuousWindows: Map<PrayerSlot, Pair<LocalTime, LocalTime>>
) {
    fun adhanTimeFor(slot: PrayerSlot): LocalTime = when (slot) {
        PrayerSlot.FAJR -> fajr
        PrayerSlot.DHUHR -> dhuhr
        PrayerSlot.ASR -> shadow1
        PrayerSlot.MAGHRIB -> maghrib
        PrayerSlot.ISHA -> isha
    }
}

/**
 * Snapshot of the currently active virtuous window or next upcoming Adhan for the dashboard timer.
 */
data class PrayerCountdownStatus(
    val activeVirtuousSlot: PrayerSlot?,
    val activeVirtuousTitleFa: String?,
    val countdownTextFa: String,
    val nextAdhanLabelFa: String
)

/**
 * 100% offline pure-Kotlin astronomical prayer time calculator.
 * Institute of Geophysics, University of Tehran parameters (SPEC.md Section 5.1):
 * - Fajr angle:    17.7 deg
 * - Sunrise/Set:   0.833 deg
 * - Maghrib angle: 4.5 deg
 * - Isha angle:    14.0 deg
 * - Midnight:      Exact midpoint from Sunset to next Fajr (Shia Jafari convention)
 */
object PrayerTimesEngine {

    private const val FAJR_ANGLE = 17.7
    private const val SUNRISE_ANGLE = 0.833
    private const val MAGHRIB_ANGLE = 4.5
    private const val ISHA_ANGLE = 14.0

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        tzOffsetHours: Double
    ): DailyPrayerSchedule {
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        // Initial fractional-day guesses: fajr, sunrise, dhuhr, shadow1, shadow2, sunset, maghrib, isha
        var fajrT = 5.0 / 24.0
        var sunriseT = 6.0 / 24.0
        var dhuhrT = 12.0 / 24.0
        var shadow1T = 13.0 / 24.0
        var shadow2T = 15.0 / 24.0
        var sunsetT = 18.0 / 24.0
        var maghribT = 18.0 / 24.0
        var ishaT = 18.0 / 24.0

        var fajrH = 0.0
        var sunriseH = 0.0
        var dhuhrH = 0.0
        var shadow1H = 0.0
        var shadow2H = 0.0
        var sunsetH = 0.0
        var maghribH = 0.0
        var ishaH = 0.0

        // Two refinement iterations per NOAA / PrayTimes spec
        repeat(2) {
            fajrH = sunAngleTime(jd, FAJR_ANGLE, fajrT, latitude, ccw = true)
            sunriseH = sunAngleTime(jd, SUNRISE_ANGLE, sunriseT, latitude, ccw = true)
            dhuhrH = midDay(jd, dhuhrT)
            shadow1H = asrTime(jd, 1.0, shadow1T, latitude)
            shadow2H = asrTime(jd, 2.0, shadow2T, latitude)
            sunsetH = sunAngleTime(jd, SUNRISE_ANGLE, sunsetT, latitude, ccw = false)
            maghribH = sunAngleTime(jd, MAGHRIB_ANGLE, maghribT, latitude, ccw = false)
            ishaH = sunAngleTime(jd, ISHA_ANGLE, ishaT, latitude, ccw = false)

            fajrT = fajrH / 24.0
            sunriseT = sunriseH / 24.0
            dhuhrT = dhuhrH / 24.0
            shadow1T = shadow1H / 24.0
            shadow2T = shadow2H / 24.0
            sunsetT = sunsetH / 24.0
            maghribT = maghribH / 24.0
            ishaT = ishaH / 24.0
        }

        val shift = tzOffsetHours - longitude / 15.0
        val fajrLocal = fixHour(fajrH + shift)
        val sunriseLocal = fixHour(sunriseH + shift)
        val dhuhrLocal = fixHour(dhuhrH + shift)
        val shadow1Local = fixHour(shadow1H + shift)
        val shadow2Local = fixHour(shadow2H + shift)
        val sunsetLocal = fixHour(sunsetH + shift)
        val maghribLocal = fixHour(maghribH + shift)
        val ishaLocal = fixHour(ishaH + shift)

        // Shia midnight: midpoint between sunset and next fajr
        val nightDurationHours = fixHour(fajrLocal - sunsetLocal)
        val midnightLocal = fixHour(sunsetLocal + nightDurationHours / 2.0)

        val fajrTime = hoursToLocalTime(fajrLocal)
        val sunriseTime = hoursToLocalTime(sunriseLocal)
        val dhuhrTime = hoursToLocalTime(dhuhrLocal)
        val shadow1Time = hoursToLocalTime(shadow1Local)
        val shadow2Time = hoursToLocalTime(shadow2Local)
        val sunsetTime = hoursToLocalTime(sunsetLocal)
        val maghribTime = hoursToLocalTime(maghribLocal)
        val ishaTime = hoursToLocalTime(ishaLocal)
        val midnightTime = hoursToLocalTime(midnightLocal)

        // Shia virtuous windows (SPEC.md Section 5.2)
        val fajrSpanMin = minutesBetweenCircular(fajrTime, sunriseTime)
        val fajrVirtuousEnd = fajrTime.plusMinutes((0.45 * fajrSpanMin).roundToInt().toLong())

        val nightFromMaghribMin = minutesBetweenCircular(maghribTime, fajrTime)
        val ishaVirtuousEnd = maghribTime.plusMinutes((nightFromMaghribMin / 3.0).roundToInt().toLong())

        val virtuousWindows = mapOf(
            PrayerSlot.FAJR to (fajrTime to fajrVirtuousEnd),
            PrayerSlot.DHUHR to (dhuhrTime to shadow1Time),
            PrayerSlot.ASR to (shadow1Time to shadow2Time),
            PrayerSlot.MAGHRIB to (maghribTime to ishaTime),
            PrayerSlot.ISHA to (ishaTime to ishaVirtuousEnd)
        )

        return DailyPrayerSchedule(
            date = date,
            fajr = fajrTime,
            sunrise = sunriseTime,
            dhuhr = dhuhrTime,
            shadow1 = shadow1Time,
            shadow2 = shadow2Time,
            sunset = sunsetTime,
            maghrib = maghribTime,
            isha = ishaTime,
            midnight = midnightTime,
            virtuousWindows = virtuousWindows
        )
    }

    /**
     * Resolves the live countdown banner for the Today dashboard at [now].
     */
    fun resolveCountdownStatus(
        schedule: DailyPrayerSchedule,
        now: LocalTime
    ): PrayerCountdownStatus {
        val nextAdhan = resolveNextAdhanLabel(schedule, now)

        // 1. Check the 5 obligatory virtuous windows
        for (slot in PrayerSlot.entries) {
            val (start, end) = schedule.virtuousWindows.getValue(slot)
            if (isTimeInsideWindow(now, start, end)) {
                val remaining = secondsUntilCircular(now, end)
                val formatted = formatDurationHms(remaining).toPersianDigits()
                return PrayerCountdownStatus(
                    activeVirtuousSlot = slot,
                    activeVirtuousTitleFa = slot.titleFa,
                    countdownTextFa = "$formatted تا پایان وقت فضیلت ${slot.titleFa}",
                    nextAdhanLabelFa = nextAdhan
                )
            }
        }

        // 2. Check Namaz-e Shab (Sahar) window: midnight -> fajr
        if (isTimeInsideWindow(now, schedule.midnight, schedule.fajr)) {
            val remaining = secondsUntilCircular(now, schedule.fajr)
            val formatted = formatDurationHms(remaining).toPersianDigits()
            return PrayerCountdownStatus(
                activeVirtuousSlot = null,
                activeVirtuousTitleFa = "نماز شب (سحر)",
                countdownTextFa = "$formatted تا اذان صبح (وقت نماز شب)",
                nextAdhanLabelFa = nextAdhan
            )
        }

        // 3. Otherwise show countdown to next upcoming obligatory prayer Adhan
        val upcomingEvents = listOf(
            "اذان صبح" to schedule.fajr,
            "اذان ظهر" to schedule.dhuhr,
            "وقت فضیلت عصر" to schedule.shadow1,
            "اذان مغرب" to schedule.maghrib,
            "وقت عشاء" to schedule.isha
        )
        val nextEvent = upcomingEvents.firstOrNull { (_, t) -> t.isAfter(now) }
            ?: ("اذان صبح فردا" to schedule.fajr)
        val remaining = secondsUntilCircular(now, nextEvent.second)
        val formatted = formatDurationHms(remaining).toPersianDigits()

        return PrayerCountdownStatus(
            activeVirtuousSlot = null,
            activeVirtuousTitleFa = null,
            countdownTextFa = "$formatted تا ${nextEvent.first}",
            nextAdhanLabelFa = nextAdhan
        )
    }

    fun formatLocalTimeFa(time: LocalTime): String {
        return String.format(Locale.US, "%02d:%02d", time.hour, time.minute).toPersianDigits()
    }

    private fun resolveNextAdhanLabel(schedule: DailyPrayerSchedule, now: LocalTime): String {
        val events = listOf(
            "اذان صبح" to schedule.fajr,
            "طلوع آفتاب" to schedule.sunrise,
            "اذان ظهر" to schedule.dhuhr,
            "اذان مغرب" to schedule.maghrib,
            "نیمه‌شب شرعی" to schedule.midnight
        )
        val next = events.firstOrNull { (_, t) -> t.isAfter(now) }
            ?: ("اذان صبح" to schedule.fajr)
        return "وقت بعدی: ${next.first} ${formatLocalTimeFa(next.second)}"
    }

    private fun isTimeInsideWindow(now: LocalTime, start: LocalTime, end: LocalTime): Boolean {
        return if (!end.isBefore(start)) {
            !now.isBefore(start) && now.isBefore(end)
        } else {
            // Window crosses midnight (e.g., 23:30 -> 04:43)
            !now.isBefore(start) || now.isBefore(end)
        }
    }

    private fun minutesBetweenCircular(start: LocalTime, end: LocalTime): Int {
        val startMin = start.hour * 60 + start.minute
        val endMin = end.hour * 60 + end.minute
        return if (endMin >= startMin) endMin - startMin else (1440 - startMin) + endMin
    }

    private fun secondsUntilCircular(now: LocalTime, target: LocalTime): Long {
        val nowSec = now.toSecondOfDay().toLong()
        val targetSec = target.toSecondOfDay().toLong()
        return if (targetSec >= nowSec) {
            targetSec - nowSec
        } else {
            (86_400L - nowSec) + targetSec
        }
    }

    private fun formatDurationHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val d = Duration.ofSeconds(safe)
        val hours = d.toHours()
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private data class SunPosition(val declinationDeg: Double, val equationOfTimeHours: Double)

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) +
            floor(30.6001 * (m + 1)) +
            day + b - 1524.5
    }

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2.0 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        val eqt = normalizeEqt(q / 15.0 - ra)
        return SunPosition(declinationDeg = decl, equationOfTimeHours = eqt)
    }

    private fun midDay(jd: Double, tFraction: Double): Double {
        val eqt = sunPosition(jd + tFraction).equationOfTimeHours
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(
        jd: Double,
        angleDeg: Double,
        tFraction: Double,
        latitude: Double,
        ccw: Boolean
    ): Double {
        val decl = sunPosition(jd + tFraction).declinationDeg
        val noon = midDay(jd, tFraction)
        val numerator = -sin(rad(angleDeg)) - sin(rad(decl)) * sin(rad(latitude))
        val denominator = cos(rad(decl)) * cos(rad(latitude))
        val cosT = if (abs(denominator) < 1e-9) 0.0 else (numerator / denominator).coerceIn(-1.0, 1.0)
        val hourAngle = deg(acos(cosT)) / 15.0
        return if (ccw) noon - hourAngle else noon + hourAngle
    }

    private fun asrTime(
        jd: Double,
        shadowFactor: Double,
        tFraction: Double,
        latitude: Double
    ): Double {
        val decl = sunPosition(jd + tFraction).declinationDeg
        val angle = -deg(atan(1.0 / (shadowFactor + tan(rad(abs(latitude - decl))))))
        return sunAngleTime(jd, angle, tFraction, latitude, ccw = false)
    }

    private fun hoursToLocalTime(hours: Double): LocalTime {
        val totalMinutes = (fixHour(hours) * 60.0).roundToInt() % 1440
        val safeMin = if (totalMinutes < 0) totalMinutes + 1440 else totalMinutes
        return LocalTime.of(safeMin / 60, safeMin % 60)
    }

    private fun rad(degVal: Double): Double = degVal * PI / 180.0
    private fun deg(radVal: Double): Double = radVal * 180.0 / PI

    private fun fixAngle(angle: Double): Double {
        val a = angle % 360.0
        return if (a < 0.0) a + 360.0 else a
    }

    private fun fixHour(hour: Double): Double {
        val h = hour % 24.0
        return if (h < 0.0) h + 24.0 else h
    }

    private fun normalizeEqt(rawEqt: Double): Double {
        var eqt = rawEqt
        while (eqt > 12.0) eqt -= 24.0
        while (eqt < -12.0) eqt += 24.0
        return eqt
    }
}

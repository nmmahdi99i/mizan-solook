package com.solook.mizan.domain.engine

import com.solook.mizan.domain.model.GoldenDayTier
import java.time.DayOfWeek
import java.time.LocalDate

data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    val monthNameFa: String
        get() = HIJRI_MONTHS_FA.getOrElse(month - 1) { "" }

    fun formatFa(): String = "${day.toString().toPersianDigits()} $monthNameFa ${year.toString().toPersianDigits()}"

    companion object {
        private val HIJRI_MONTHS_FA = listOf(
            "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی",
            "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان",
            "رمضان", "شوال", "ذیقعده", "ذیحجه"
        )
    }
}

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    val monthNameFa: String
        get() = JALALI_MONTHS_FA.getOrElse(month - 1) { "" }

    fun formatFa(): String = "${day.toString().toPersianDigits()} $monthNameFa ${year.toString().toPersianDigits()}"

    fun formatShortFa(): String = "${day.toString().toPersianDigits()} $monthNameFa"

    companion object {
        private val JALALI_MONTHS_FA = listOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر",
            "مرداد", "شهریور", "مهر", "آبان",
            "آذر", "دی", "بهمن", "اسفند"
        )
    }
}

/**
 * 100% offline Gregorian-to-Hijri converter (with +/-1 day user offset),
 * Golden Day multiplier resolver, Jalali (Solar Hijri) converter, and Persian digit formatter.
 */
object HijriCalendarEngine {

    /**
     * Converts a Gregorian [LocalDate] to tabular/Kuwaiti Hijri date with optional [offsetDays] in -1..+1.
     * Exact algorithm locked by SPEC.md Section 5.3.
     */
    fun gregorianToHijri(date: LocalDate, offsetDays: Int = 0): HijriDate {
        val shifted = date.plusDays(offsetDays.coerceIn(-1, 1).toLong())
        val y = shifted.year
        val m = shifted.monthValue
        val d = shifted.dayOfMonth

        val a = (14 - m) / 12
        val yAdj = y + 4800 - a
        val mAdj = m + 12 * a - 3
        val jdn = d + (153 * mAdj + 2) / 5 + 365 * yAdj + yAdj / 4 - yAdj / 100 + yAdj / 400 - 32045

        var l = jdn - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hMonth = (24 * l) / 709
        val hDay = l - (709 * hMonth) / 24
        val hYear = 30 * n + j - 30

        return HijriDate(year = hYear, month = hMonth, day = hDay)
    }

    /**
     * Resolves the highest applicable Golden Day multiplier tier for [logicalDate].
     * Priority: Laylatul Qadr (1.40x) > Sacred Season (1.20x) > Shab-e Jumuah (1.15x) > None (1.00x).
     */
    fun resolveGoldenDayTier(logicalDate: LocalDate, hijriOffsetDays: Int = 0): GoldenDayTier {
        val hijri = gregorianToHijri(logicalDate, hijriOffsetDays)
        return when {
            hijri.month == 9 && hijri.day in listOf(19, 21, 23) -> GoldenDayTier.LAYLATUL_QADR
            hijri.month in listOf(7, 8, 9) || (hijri.month == 1 && hijri.day in 1..10) ->
                GoldenDayTier.SACRED_SEASON
            logicalDate.dayOfWeek == DayOfWeek.THURSDAY -> GoldenDayTier.SHAB_JUMUAH
            else -> GoldenDayTier.NONE
        }
    }

    /**
     * Accurate pure-Kotlin Gregorian to Iranian Jalali (Solar Hijri) converter.
     */
    fun gregorianToJalali(date: LocalDate): JalaliDate {
        val gy = date.year
        val gm = date.monthValue
        val gd = date.dayOfMonth

        val gMonthDays = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gMonthDays[gm - 1]

        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
        val jd = 1 + if (days < 186) days % 31 else (days - 186) % 30

        return JalaliDate(year = jy, month = jm, day = jd)
    }

    fun dayOfWeekNameFa(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یک‌شنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنج‌شنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    fun formatJalaliHeaderFa(date: LocalDate): String {
        val dow = dayOfWeekNameFa(date.dayOfWeek)
        val jalali = gregorianToJalali(date).formatFa()
        return "$dow $jalali"
    }
}

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(PERSIAN_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun Double.formatOneDecimalFa(): String {
    return String.format(java.util.Locale.US, "%.1f", this).toPersianDigits()
}

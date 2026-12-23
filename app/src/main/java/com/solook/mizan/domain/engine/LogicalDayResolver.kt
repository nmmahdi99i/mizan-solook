package com.solook.mizan.domain.engine

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Resolves the logical/Sharia day boundary (default 04:00 AM or Fajr) so late-night
 * Isha or Namaz-e Shab logs still belong to the proper day without breaking streaks.
 */
object LogicalDayResolver {

    fun resolveCurrentLogicalDate(
        now: LocalDateTime,
        boundaryTime: LocalTime
    ): LocalDate {
        return if (now.toLocalTime().isBefore(boundaryTime)) {
            now.toLocalDate().minusDays(1)
        } else {
            now.toLocalDate()
        }
    }

    fun isEditableDate(targetDate: LocalDate, currentLogicalDate: LocalDate): Boolean {
        return targetDate == currentLogicalDate || targetDate == currentLogicalDate.minusDays(1)
    }

    /**
     * Formats a LocalDate into ISO week key "YYYY-Www" (e.g., "2025-W12") for weekly habits.
     */
    fun toIsoWeekKey(date: LocalDate): String {
        val wf = WeekFields.ISO
        val weekYear = date.get(wf.weekBasedYear())
        val weekNum = date.get(wf.weekOfWeekBasedYear())
        return String.format(Locale.US, "%04d-W%02d", weekYear, weekNum)
    }
}

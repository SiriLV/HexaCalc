package com.hexacalc.app.ui.tools.dates

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

data class DateDiffResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingDaysAfterWeeks: Long,
    val weekdays: Long,
)

data class AgeResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val daysUntilNextBirthday: Long,
    val nextBirthdayDayOfWeek: DayOfWeek,
)

object DateMath {
    fun difference(a: LocalDate, b: LocalDate): DateDiffResult {
        val start = if (a <= b) a else b
        val end = if (a <= b) b else a
        val period = Period.between(start, end)
        val totalDays = ChronoUnit.DAYS.between(start, end)
        val weekdays = countWeekdays(start, end)
        return DateDiffResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            remainingDaysAfterWeeks = totalDays % 7L,
            weekdays = weekdays,
        )
    }

    fun countWeekdays(start: LocalDate, endExclusive: LocalDate): Long {
        if (!start.isBefore(endExclusive)) return 0L
        val totalDays = ChronoUnit.DAYS.between(start, endExclusive)
        val fullWeeks = totalDays / 7L
        val remainder = (totalDays % 7L).toInt()
        var count = fullWeeks * 5L
        var cursor = start.plusDays(fullWeeks * 7L)
        repeat(remainder) {
            val dow = cursor.dayOfWeek
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) count++
            cursor = cursor.plusDays(1)
        }
        return count
    }

    fun shiftDate(base: LocalDate, years: Int, months: Int, weeks: Int, days: Int, subtract: Boolean): LocalDate {
        val sign = if (subtract) -1L else 1L
        return base
            .plusYears(years * sign)
            .plusMonths(months * sign)
            .plusWeeks(weeks * sign)
            .plusDays(days * sign)
    }

    fun ageSummary(birth: LocalDate, today: LocalDate): AgeResult? {
        if (birth.isAfter(today)) return null
        val period = Period.between(birth, today)
        val totalDays = ChronoUnit.DAYS.between(birth, today)
        var next = birthdayInYear(birth, today.year)
        if (!next.isAfter(today)) {
            next = birthdayInYear(birth, today.year + 1)
        }
        return AgeResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            daysUntilNextBirthday = ChronoUnit.DAYS.between(today, next),
            nextBirthdayDayOfWeek = next.dayOfWeek,
        )
    }

    private fun birthdayInYear(birth: LocalDate, year: Int): LocalDate =
        if (birth.monthValue == 2 && birth.dayOfMonth == 29 && !LocalDate.of(year, 1, 1).isLeapYear) {
            LocalDate.of(year, 2, 28)
        } else {
            LocalDate.of(year, birth.monthValue, birth.dayOfMonth)
        }
}

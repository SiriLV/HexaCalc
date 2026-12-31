package com.hexacalc.app.ui.tools.dates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class DateMathTest {
    @Test
    fun differenceAcrossYearBoundaryAndWeekdays() {
        val a = LocalDate.of(2026, 12, 28) // Monday
        val b = LocalDate.of(2027, 1, 4)   // Monday
        val diff = DateMath.difference(a, b)
        assertEquals(7L, diff.totalDays)
        assertEquals(5L, diff.weekdays)
        assertEquals(1L, diff.totalWeeks)
        assertEquals(0L, diff.remainingDaysAfterWeeks)
    }

    @Test
    fun leapDayBirthdayOnNonLeapYear() {
        val birth = LocalDate.of(2000, 2, 29)
        val today = LocalDate.of(2026, 2, 27)
        val age = DateMath.ageSummary(birth, today)
        assertNotNull(age)
        assertEquals(1L, age!!.daysUntilNextBirthday)
    }

    @Test
    fun shiftDateAddsAndSubtracts() {
        val base = LocalDate.of(2026, 12, 31)
        assertEquals(LocalDate.of(2027, 1, 14), DateMath.shiftDate(base, 0, 0, 2, 0, subtract = false))
        assertEquals(LocalDate.of(2026, 12, 1), DateMath.shiftDate(base, 0, 0, 0, 30, subtract = true))
    }
}

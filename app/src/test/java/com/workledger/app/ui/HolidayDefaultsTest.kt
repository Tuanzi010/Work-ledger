package com.workledger.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HolidayDefaultsTest {
    @Test
    fun defaultOverrideDate_keepsSelectedYearAndTodayMonthDay() {
        assertEquals(
            LocalDate.of(2027, 10, 30),
            defaultOverrideDate(
                today = LocalDate.of(2026, 10, 30),
                selectedYear = 2027,
            ),
        )
    }

    @Test
    fun defaultOverrideDate_clampsShortMonthAndLeapDay() {
        assertEquals(
            LocalDate.of(2027, 2, 28),
            defaultOverrideDate(
                today = LocalDate.of(2028, 2, 29),
                selectedYear = 2027,
            ),
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            defaultOverrideDate(
                today = LocalDate.of(2028, 2, 29),
                selectedYear = 2028,
            ),
        )
    }
}

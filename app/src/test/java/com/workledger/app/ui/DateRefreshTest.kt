package com.workledger.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicReference

class DateRefreshTest {
    @Test
    fun followingToday_movesToNewDateAcrossYearBoundary() {
        val previousToday = LocalDate.of(2026, 12, 31)

        val selected = synchronizeSelectionAfterTodayChange(
            previousToday = previousToday,
            currentToday = LocalDate.of(2027, 1, 1),
            selectedMonth = YearMonth.of(2026, 12),
            selectedDate = previousToday,
        )

        assertEquals(YearMonth.of(2027, 1), selected.month)
        assertEquals(LocalDate.of(2027, 1, 1), selected.date)
    }

    @Test
    fun viewingCurrentMonth_followsMonthAndClampsSelectedDay() {
        val previousToday = LocalDate.of(2026, 1, 31)

        val selected = synchronizeSelectionAfterTodayChange(
            previousToday = previousToday,
            currentToday = LocalDate.of(2026, 2, 1),
            selectedMonth = YearMonth.of(2026, 1),
            selectedDate = LocalDate.of(2026, 1, 15),
        )

        assertEquals(YearMonth.of(2026, 2), selected.month)
        assertEquals(LocalDate.of(2026, 2, 15), selected.date)
    }

    @Test
    fun leapDayRefresh_clampsMonthEndSelectionAcrossLeapYear() {
        val previousToday = LocalDate.of(2028, 2, 29)

        val selected = synchronizeSelectionAfterTodayChange(
            previousToday = previousToday,
            currentToday = LocalDate.of(2028, 3, 1),
            selectedMonth = YearMonth.of(2028, 2),
            selectedDate = previousToday,
        )

        assertEquals(YearMonth.of(2028, 3), selected.month)
        assertEquals(LocalDate.of(2028, 3, 1), selected.date)
    }

    @Test
    fun viewingAnotherMonth_keepsHistoricalSelection() {
        val selected = synchronizeSelectionAfterTodayChange(
            previousToday = LocalDate.of(2026, 10, 29),
            currentToday = LocalDate.of(2026, 10, 30),
            selectedMonth = YearMonth.of(2026, 9),
            selectedDate = LocalDate.of(2026, 9, 18),
        )

        assertEquals(YearMonth.of(2026, 9), selected.month)
        assertEquals(LocalDate.of(2026, 9, 18), selected.date)
    }

    @Test
    fun refreshWithoutDateChange_keepsSelectionStable() {
        val today = LocalDate.of(2026, 10, 29)

        val selected = synchronizeSelectionAfterTodayChange(
            previousToday = today,
            currentToday = today,
            selectedMonth = YearMonth.of(2026, 10),
            selectedDate = today,
        )

        assertEquals(YearMonth.of(2026, 10), selected.month)
        assertEquals(today, selected.date)
    }

    @Test
    fun followingSystemClock_usesLatestZoneWhenAppResumesAfterTimezoneChange() {
        val zone = AtomicReference(ZoneId.of("UTC"))
        val clock = FollowingSystemClock(
            instantProvider = { Instant.parse("2026-12-31T16:30:00Z") },
            zoneProvider = { zone.get() },
        )

        assertEquals(LocalDate.of(2026, 12, 31), LocalDate.now(clock))

        zone.set(ZoneId.of("Asia/Shanghai"))

        assertEquals(LocalDate.of(2027, 1, 1), LocalDate.now(clock))
    }
}

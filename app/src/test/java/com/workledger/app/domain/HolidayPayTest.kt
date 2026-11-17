package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class HolidayPayTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    @Test
    fun selectedHoliday_usesUserMultiplierForAllRecordedMinutes() {
        val date = LocalDate.of(2026, 10, 4)
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 3_000,
            workdays = weekdays,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 350,
                dates = setOf(date),
            ),
        )
        val day = WorkDay(
            date = date,
            status = DayStatus.WORKING,
            shift = ShiftType.DAY,
            totalMinutes = 480,
            regularMinutes = null,
            overtimeMinutes = null,
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(day),
            settings = settings,
            cycle = settings.payCycleFor(YearMonth.from(date)),
        )

        assertTrue(income.holidayOvertimeMinutes == 480)
        assertEquals(84_000L, income.holidayOvertimePayCents)
        assertEquals(84_000L, income.overtimePayCents)
        assertEquals(0, income.workdayOvertimeMinutes)
        assertEquals(0, income.offdayOvertimeMinutes)
        assertEquals(0L, income.regularPayCents)
    }

    @Test
    fun holidayPay_doesNotApplyWhenDisabledOrDateIsNotSelected() {
        val selected = LocalDate.of(2026, 10, 4)
        val other = LocalDate.of(2026, 10, 5)
        val settings = UserSettings(
            hourlyRateCents = 3_000,
            workdays = weekdays,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(selected),
            ),
        )
        val otherIncome = WorkLedgerMath.calculateDayIncomeForSettings(
            day = workingDay(other),
            settings = settings,
        )
        assertFalse(otherIncome.holidayPay)

        val disabled = settings.copy(
            holidayPay = settings.holidayPay.copy(enabled = false),
        )
        val disabledIncome = WorkLedgerMath.calculateDayIncomeForSettings(
            day = workingDay(selected),
            settings = disabled,
        )
        assertFalse(disabledIncome.holidayPay)
    }

    @Test
    fun customMakeupWorkday_suppressesHolidayPay() {
        val date = LocalDate.of(2026, 10, 4)
        val settings = UserSettings(
            hourlyRateCents = 3_000,
            workdays = weekdays,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(date),
            ),
        )
        val override = CalendarOverride(
            date = date,
            type = CalendarOverrideType.MAKEUP_WORK,
        )

        val multipliers = settings.holidayPayMultipliers(mapOf(date to override))
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            day = workingDay(date),
            settings = settings,
            holidayPayMultiplierBp = multipliers[date],
        )

        assertTrue(multipliers.isEmpty())
        assertFalse(income.holidayPay)
    }

    @Test
    fun holidayMultiplierParser_supportsTenTimesButNormalParserDoesNot() {
        assertEquals(1000, WorkLedgerMath.parseHolidayMultiplierToBasisPoints("10"))
        assertNull(WorkLedgerMath.parseHolidayMultiplierToBasisPoints("10.01"))
        assertNull(WorkLedgerMath.parseMultiplierToBasisPoints("5.01"))
    }

    @Test
    fun monthlySalary_usesPayCycleDerivedRateForHolidayPay() {
        val date = LocalDate.of(2026, 2, 1)
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 480_000,
            workdays = weekdays,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(date),
            ),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(workingDay(date)),
            settings = settings,
            cycle = settings.payCycleFor(YearMonth.of(2026, 2)),
        )

        assertEquals(480, income.holidayOvertimeMinutes)
        assertEquals(72_000L, income.holidayOvertimePayCents)
    }

    @Test
    fun holidayRule_takesPrecedenceOverFixedOvertimeRate() {
        val date = LocalDate.of(2026, 10, 1)
        val settings = UserSettings(
            hourlyRateCents = 3_000,
            workdays = weekdays,
            workdayOvertimeHourlyRateCents = 2_500,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 400,
                dates = setOf(date),
            ),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(workingDay(date)),
            settings = settings,
            cycle = settings.payCycleFor(YearMonth.of(2026, 10)),
        )

        assertTrue(income.holidayOvertimeMinutes == 480)
        assertEquals(96_000L, income.holidayOvertimePayCents)
        assertEquals(0L, income.workdayOvertimePayCents)
    }

    @Test
    fun holidayDates_areScopedAcrossMonthYearAndLeapBoundary() {
        val leapDay = LocalDate.of(2024, 2, 29)
        val yearEnd = LocalDate.of(2024, 12, 31)
        val nextYear = LocalDate.of(2025, 1, 1)
        val settings = UserSettings(
            hourlyRateCents = 3_000,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(leapDay, yearEnd, nextYear),
            ),
        )
        val days = listOf(
            workingDay(leapDay),
            workingDay(yearEnd),
            workingDay(nextYear),
        )

        val february = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = settings.payCycleFor(YearMonth.of(2024, 2)),
        )
        val december = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = settings.payCycleFor(YearMonth.of(2024, 12)),
        )
        val january = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = settings.payCycleFor(YearMonth.of(2025, 1)),
        )

        assertEquals(480, february.holidayOvertimeMinutes)
        assertEquals(480, december.holidayOvertimeMinutes)
        assertEquals(480, january.holidayOvertimeMinutes)
        assertEquals(72_000L, february.holidayOvertimePayCents)
        assertEquals(72_000L, december.holidayOvertimePayCents)
        assertEquals(72_000L, january.holidayOvertimePayCents)
    }

    @Test
    fun extraWorkAndMakeupWorkOverrides_suppressHolidayPay() {
        val date = LocalDate.of(2026, 9, 25)
        val settings = UserSettings(
            hourlyRateCents = 3_000,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(date),
            ),
        )
        CalendarOverrideType.values()
            .filter(CalendarOverrideType::forcesWorkday)
            .forEach { type ->
                val override = CalendarOverride(date = date, type = type)
                assertNull(
                    settings.holidayPayMultipliers(mapOf(date to override))[date],
                )
            }
    }

    private fun workingDay(date: LocalDate): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = null,
        overtimeMinutes = null,
    )
}

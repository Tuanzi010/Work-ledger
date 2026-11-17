package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertTrue

class WeeklyPayScheduleTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    private val cycle = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
        .cycleContaining(LocalDate.of(2026, 2, 23))
    private val settings = UserSettings(
        incomeMode = IncomeMode.MONTHLY,
        monthlySalaryCents = 1,
        standardMinutes = 480,
        workdays = weekdays,
        fixedAllowanceCents = 12_000,
        mealAllowanceCents = 2_000,
    )

    @Test
    fun weeklyRates_useFixedWeeklySalaryAndPlannedWorkdays() {
        val config = WeeklyPayConfig(weeklySalaryCents = 500_000)

        assertEquals(100_000L, WorkLedgerMath.weeklyDailyRateCents(config, 5))
        assertEquals(12_500, WorkLedgerMath.weeklyDerivedHourlyRateCents(config, 5, 480))
        assertEquals(0L, WorkLedgerMath.weeklyDailyRateCents(config, 0))
        assertEquals(0, WorkLedgerMath.weeklyDerivedHourlyRateCents(config, 0, 480))
    }

    @Test
    fun weeklyIncome_paysFiveStandardWorkdaysAndCycleAllowances() {
        val days = (23..27).map { day -> workday(LocalDate.of(2026, 2, day), 480) }
        val result = WorkLedgerMath.calculateWeeklyPay(
            days = days,
            settings = settings,
            cycle = cycle,
            config = WeeklyPayConfig(800_000),
        )

        assertEquals(5, result.plannedWorkdays)
        assertEquals(160_000L, result.dailyRateCents)
        assertEquals(20_000, result.derivedHourlyRateCents)
        assertEquals(800_000L, result.income.regularPayCents)
        assertEquals(12_000L, result.income.fixedAllowanceCents)
        assertEquals(10_000L, result.income.mealAllowanceCents)
        assertEquals(822_000L, result.income.expectedPayCents)
    }

    @Test
    fun weeklyIncome_includesHalfPaidLeaveWithoutLosingOtherDays() {
        val days = listOf(
            workday(LocalDate.of(2026, 2, 23), 480),
            workday(LocalDate.of(2026, 2, 24), 480),
            leave(LocalDate.of(2026, 2, 25), LeavePortion.MORNING),
            workday(LocalDate.of(2026, 2, 26), 480),
            workday(LocalDate.of(2026, 2, 27), 480),
        )
        val result = WorkLedgerMath.calculateWeeklyPay(
            days = days,
            settings = settings,
            cycle = cycle,
            config = WeeklyPayConfig(800_000),
        )

        assertEquals(640_000L, result.income.regularPayCents)
        assertEquals(80_000L, result.income.leavePayCents)
        assertEquals(240, result.income.paidLeaveMinutes)
        assertEquals(740_000L, result.income.expectedPayCents)
    }

    @Test
    fun weeklyIncome_holidayMultiplierReplacesRegularPayForThatDay() {
        val days = (23..27).map { day -> workday(LocalDate.of(2026, 2, day), 480) }
        val result = WorkLedgerMath.calculateWeeklyPay(
            days = days,
            settings = settings,
            cycle = cycle,
            config = WeeklyPayConfig(800_000),
            holidayPayMultipliers = mapOf(LocalDate.of(2026, 2, 24) to 300),
        )

        assertEquals(640_000L, result.income.regularPayCents)
        assertEquals(480_000L, result.income.holidayOvertimePayCents)
        assertEquals(1_142_000L, result.income.expectedPayCents)
    }

    @Test
    fun customMakeupWorkdayCountsAsRegularWorkAndChangesDailyRate() {
        val days = listOf(
            workday(LocalDate.of(2026, 2, 23), 480),
            workday(LocalDate.of(2026, 2, 24), 480),
            workday(LocalDate.of(2026, 2, 25), 480),
            workday(LocalDate.of(2026, 2, 26), 480),
            workday(LocalDate.of(2026, 2, 27), 480),
            workday(LocalDate.of(2026, 2, 28), 480),
        )
        val result = WorkLedgerMath.calculateWeeklyPay(
            days = days,
            settings = settings,
            cycle = cycle,
            config = WeeklyPayConfig(600_000),
            scheduledWorkdayOverrides = mapOf(LocalDate.of(2026, 2, 28) to true),
        )

        assertEquals(6, result.plannedWorkdays)
        assertEquals(100_000L, result.dailyRateCents)
        assertEquals(600_000L, result.income.regularPayCents)
        assertEquals(0L, result.income.offdayOvertimePayCents)
    }

    @Test
    fun publicWeeklyModeMatchesInternalWeeklyGold() {
        val days = (23..27).map { day -> workday(LocalDate.of(2026, 2, day), 480) }
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 800_000,
            weekStartsOn = DayOfWeek.MONDAY,
        )

        val direct = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = weeklySettings,
            cycle = cycle,
        )
        val internal = WorkLedgerMath.calculateWeeklyPay(
            days = days,
            settings = weeklySettings,
            cycle = cycle,
            config = WeeklyPayConfig(800_000),
        )

        assertEquals(internal.income.regularPayCents, direct.regularPayCents)
        assertEquals(internal.income.fixedAllowanceCents, direct.fixedAllowanceCents)
        assertEquals(internal.income.mealAllowanceCents, direct.mealAllowanceCents)
        assertEquals(internal.income.expectedPayCents, direct.expectedPayCents)
    }

    @Test
    fun naturalMonthSplitDoesNotDuplicateWeeklyPayOrCycleAllowance() {
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 800_000,
            weekStartsOn = DayOfWeek.MONDAY,
        )
        val days = listOf(
            workday(LocalDate.of(2026, 6, 29), 480),
            workday(LocalDate.of(2026, 6, 30), 480),
            workday(LocalDate.of(2026, 7, 1), 480),
            workday(LocalDate.of(2026, 7, 2), 480),
            workday(LocalDate.of(2026, 7, 3), 480),
        )
        val june = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 6),
            start = LocalDate.of(2026, 6, 1),
            end = LocalDate.of(2026, 6, 30),
        )
        val july = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 7),
            start = LocalDate.of(2026, 7, 1),
            end = LocalDate.of(2026, 7, 31),
        )

        val juneIncome = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = weeklySettings,
            cycle = june,
        )
        val julyIncome = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = weeklySettings,
            cycle = july,
        )

        assertEquals(320_000L, juneIncome.regularPayCents)
        assertEquals(480_000L, julyIncome.regularPayCents)
        assertEquals(800_000L, juneIncome.regularPayCents + julyIncome.regularPayCents)
        assertEquals(3_429L, juneIncome.fixedAllowanceCents)
        assertEquals(8_571L, julyIncome.fixedAllowanceCents)
        assertEquals(12_000L, juneIncome.fixedAllowanceCents + julyIncome.fixedAllowanceCents)
        assertEquals(4_000L, juneIncome.mealAllowanceCents)
        assertEquals(6_000L, julyIncome.mealAllowanceCents)
    }

    @Test
    fun naturalMonthInsightAggregatesEveryWeeklyCycleTouchingTheMonth() {
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 800_000,
            weekStartsOn = DayOfWeek.MONDAY,
        )
        val days = (1..30)
            .map { LocalDate.of(2026, 6, it) }
            .filter { it.dayOfWeek in weekdays }
            .map { day -> workday(day, 480) }

        val insight = WorkLedgerMath.buildMonthlyInsight(
            month = YearMonth.of(2026, 6),
            days = days,
            settings = weeklySettings,
        )

        assertEquals(22, insight.summary.workingDays)
        assertEquals(3_520_000L, insight.income.regularPayCents)
        assertEquals(22 * 480, insight.summary.totalMinutes)
    }

    @Test
    fun weeklyFixedOffdayOvertimeRateDoesNotUseTheDailySalary() {
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 800_000,
            weekStartsOn = DayOfWeek.MONDAY,
            offdayOvertimeHourlyRateCents = 3_000,
        )
        val days = (23..27).map { day -> workday(LocalDate.of(2026, 2, day), 480) } +
            workday(LocalDate.of(2026, 2, 28), 480).copy(overtimeMinutes = null)

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = weeklySettings,
            cycle = cycle,
        )

        assertEquals(800_000L, income.regularPayCents)
        assertEquals(24_000L, income.offdayOvertimePayCents)
        assertEquals(848_000L, income.expectedPayCents)
    }

    @Test
    fun weeklyModeWithNoPlannedWorkdaysProducesNoSalary() {
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 800_000,
            workdays = emptySet(),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = emptyList(),
            settings = weeklySettings,
            cycle = cycle,
        )

        assertEquals(0L, income.expectedPayCents)
    }

    @Test
    fun weeklyScheduleStaysContiguousForTwentyFourMonthsWithOneHundredRecords() {
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 800_000,
            weekStartsOn = DayOfWeek.SUNDAY,
        )
        val schedule = WeeklyPayCycleSchedule(DayOfWeek.SUNDAY)
        var cycle = schedule.cycleContaining(LocalDate.of(2025, 1, 1))
        var cycleCount = 0
        while (cycle.start.isBefore(LocalDate.of(2027, 1, 1))) {
            assertEquals(
                7L,
                ChronoUnit.DAYS.between(cycle.start, cycle.end) + 1,
            )
            val next = schedule.cycleContaining(cycle.end.plusDays(1))
            assertEquals(cycle.end.plusDays(1), next.start)
            cycle = next
            cycleCount += 1
        }
        assertTrue(cycleCount >= 104)

        val records = (0 until 100).map { index ->
            workday(LocalDate.of(2025, 1, 1).plusDays(index * 7L), 480)
        }
        val insight = WorkLedgerMath.buildMonthlyInsight(
            month = YearMonth.of(2026, 12),
            days = records,
            settings = weeklySettings,
        )
        assertTrue(insight.income.expectedPayCents >= 0L)
        assertTrue(insight.summary.totalMinutes >= 0)
    }

    private fun workday(date: LocalDate, minutes: Int): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = minutes,
        overtimeMinutes = 0,
    )

    private fun leave(date: LocalDate, portion: LeavePortion): WorkDay = WorkDay(
        date = date,
        status = DayStatus.LEAVE,
        shift = ShiftType.DAY,
        totalMinutes = 0,
        regularMinutes = 0,
        overtimeMinutes = 0,
        leavePaid = true,
        leavePortion = portion,
    )
}

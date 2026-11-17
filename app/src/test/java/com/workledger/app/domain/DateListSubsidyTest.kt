package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 指定日期补贴/扣款的规则守门测试。
 * 对应 docs/plans/2026-11-17-v1.2.1-v1.2.2-date-subsidy-daily-pay.md 第 2 节。
 */
class DateListSubsidyTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    private val november = YearMonth.of(2026, 11)
    private val monthlyCycle = MonthlyPayCycleSchedule(1, 31).cycleForMonth(november)

    private fun rule(
        dates: List<LocalDate>,
        amountCents: Int = 3_000,
        repeatMonthly: Boolean = false,
        type: IncomeAdjustmentType = IncomeAdjustmentType.ALLOWANCE,
    ) = CustomIncomeRule(
        id = "r1",
        name = "夜班补贴",
        type = type,
        amountCents = amountCents,
        cadence = CustomIncomeCadence.DATE_LIST,
        dates = dates,
        repeatMonthly = repeatMonthly,
    )

    private fun day(date: LocalDate, minutes: Int = 480) = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = minutes,
        overtimeMinutes = 0,
    )

    // ---- 2.1 金额语义：每天一份 ----

    @Test
    fun amountIsPerDayNotTotal() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 11, 9),
        )
        val amount = WorkLedgerMath.customIncomeRuleAmount(
            rule = rule(dates, amountCents = 3_000),
            cycle = monthlyCycle,
            workingDays = 20,
            asOf = LocalDate.of(2026, 11, 30),
        )
        assertEquals(9_000L, amount)
    }

    // ---- 2.4 到达才计入 ----

    @Test
    fun onlyArrivedDatesCount() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 11, 9),
        )
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(dates),
            cycle = monthlyCycle,
            asOf = LocalDate.of(2026, 11, 5),
        )
        assertEquals(1, match.arrivedDays)
        assertEquals(2, match.pendingDays)
        assertEquals(3, match.matchedDays)
    }

    @Test
    fun todayCountsAsArrived() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 9),
        )
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(dates),
            cycle = monthlyCycle,
            asOf = LocalDate.of(2026, 11, 9),
        )
        assertEquals(2, match.arrivedDays)
        assertEquals(0, match.pendingDays)
    }

    @Test
    fun nullAsOfCountsEverything() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 11, 9),
        )
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(dates),
            cycle = monthlyCycle,
            asOf = null,
        )
        assertEquals(3, match.arrivedDays)
        assertEquals(0, match.pendingDays)
    }

    @Test
    fun beforeCycleStartNothingArrived() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
        )
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(dates),
            cycle = monthlyCycle,
            asOf = LocalDate.of(2026, 10, 31),
        )
        assertEquals(0, match.arrivedDays)
        assertEquals(2, match.pendingDays)
    }

    // ---- 2.2 不检查出勤 ----

    @Test
    fun noAttendanceStillPays() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 11, 9),
        )
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 5_000,
            workdays = weekdays,
            customIncomeRules = listOf(rule(dates, amountCents = 3_000)),
        )
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = emptyList(),
            settings = settings,
            cycle = monthlyCycle,
            asOf = LocalDate.of(2026, 11, 30),
        )
        assertEquals(9_000L, income.customAllowanceCents)
    }

    // ---- 2.3 补贴与扣款对称 ----

    @Test
    fun deductionUsesSameDateRule() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
        )
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 5_000,
            workdays = weekdays,
            customIncomeRules = listOf(
                rule(dates, amountCents = 1_000, type = IncomeAdjustmentType.DEDUCTION),
            ),
        )
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(day(LocalDate.of(2026, 11, 2))),
            settings = settings,
            cycle = monthlyCycle,
            asOf = LocalDate.of(2026, 11, 30),
        )
        assertEquals(2_000L, income.customDeductionCents)
    }

    // ---- 2.6 每月重复 ----

    @Test
    fun repeatMonthlyMatchesDayOfMonth() {
        val seed = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 7),
            LocalDate.of(2026, 11, 9),
        )
        val december = YearMonth.of(2026, 12)
        val decemberCycle = MonthlyPayCycleSchedule(1, 31).cycleForMonth(december)
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(seed, repeatMonthly = true),
            cycle = decemberCycle,
            asOf = null,
        )
        assertEquals(3, match.arrivedDays)
    }

    @Test
    fun repeatMonthlySkipsMissingDayInFebruary() {
        val seed = listOf(LocalDate.of(2026, 1, 31))
        val february = MonthlyPayCycleSchedule(1, 31).cycleForMonth(YearMonth.of(2026, 2))
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(seed, repeatMonthly = true),
            cycle = february,
            asOf = null,
        )
        assertEquals(0, match.arrivedDays)
        assertEquals(0, match.pendingDays)
    }

    @Test
    fun repeatMonthlyWithThirtyAndThirtyOneBothSkipFebruary() {
        val seed = listOf(
            LocalDate.of(2026, 1, 30),
            LocalDate.of(2026, 1, 31),
        )
        val february = MonthlyPayCycleSchedule(1, 31).cycleForMonth(YearMonth.of(2026, 2))
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(seed, repeatMonthly = true),
            cycle = february,
            asOf = null,
        )
        assertEquals(0, match.arrivedDays)
    }

    // ---- 2.5 周期归属 ----

    @Test
    fun datesOutsideCycleAreNotCounted() {
        val dates = listOf(
            LocalDate.of(2026, 10, 25),
            LocalDate.of(2026, 11, 5),
        )
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(dates),
            cycle = monthlyCycle,
            asOf = null,
        )
        assertEquals(1, match.arrivedDays)
        assertEquals(1, match.outOfCycleDays)
    }

    @Test
    fun crossMonthCycleKeepsOnlyInCycleDates() {
        val cycle = MonthlyPayCycleSchedule(26, 25)
            .cycleForMonth(YearMonth.of(2026, 10))
        val inCycle = listOf(LocalDate.of(2026, 10, 28), LocalDate.of(2026, 11, 5))
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(inCycle),
            cycle = cycle,
            asOf = null,
        )
        assertEquals(2, match.arrivedDays)
        assertEquals(0, match.outOfCycleDays)
    }

    @Test
    fun weeklyCycleOnlyCountsItsOwnWeek() {
        val week = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
            .cycleContaining(LocalDate.of(2026, 11, 18))
        val dates = listOf(
            LocalDate.of(2026, 11, 16),
            LocalDate.of(2026, 11, 18),
            LocalDate.of(2026, 11, 25),
        )
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(dates),
            cycle = week,
            asOf = null,
        )
        assertEquals(2, match.arrivedDays)
        assertEquals(1, match.outOfCycleDays)
    }

    // ---- 非 DATE_LIST 规则不受影响 ----

    @Test
    fun nonDateListRuleReturnsZeroMatch() {
        val other = CustomIncomeRule(
            id = "r2",
            name = "餐补",
            type = IncomeAdjustmentType.ALLOWANCE,
            amountCents = 1_000,
            cadence = CustomIncomeCadence.WORKDAY,
        )
        val match = WorkLedgerMath.dateListRuleMatch(other, monthlyCycle, null)
        assertEquals(0, match.arrivedDays)
        assertEquals(0, match.pendingDays)
    }

    @Test
    fun emptyDatesProduceNothing() {
        val match = WorkLedgerMath.dateListRuleMatch(
            rule = rule(emptyList()),
            cycle = monthlyCycle,
            asOf = null,
        )
        assertEquals(0, match.arrivedDays)
    }

    // ---- 统计字段 ----

    @Test
    fun pendingAmountIsExposedButNotCounted() {
        val dates = listOf(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 20),
        )
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 5_000,
            workdays = weekdays,
            customIncomeRules = listOf(rule(dates, amountCents = 3_000)),
        )
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(day(LocalDate.of(2026, 11, 2))),
            settings = settings,
            cycle = monthlyCycle,
            asOf = LocalDate.of(2026, 11, 10),
        )
        val item = income.customIncomeAmounts.single()
        assertEquals(3_000L, item.amountCents)
        assertEquals(1, item.matchedDays)
        assertEquals(1, item.pendingDays)
        assertEquals(3_000L, item.pendingAmountCents)
        assertEquals(3_000L, income.customAllowanceCents)
    }

    // ---- 性能 ----

    @Test
    fun fiftyRulesOverTwentyFourMonthsStayFast() {
        val rules = (0 until 50).map { index ->
            CustomIncomeRule(
                id = "r$index",
                name = "补贴$index",
                type = IncomeAdjustmentType.ALLOWANCE,
                amountCents = 1_000,
                cadence = CustomIncomeCadence.DATE_LIST,
                dates = (1..12).map { day -> LocalDate.of(2026, 1, day) },
                repeatMonthly = true,
            )
        }
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 5_000,
            workdays = weekdays,
            customIncomeRules = rules,
        )
        val started = System.nanoTime()
        repeat(24) { offset ->
            val month = YearMonth.of(2026, 1).plusMonths(offset.toLong())
            val cycle = MonthlyPayCycleSchedule(1, 31).cycleForMonth(month)
            WorkLedgerMath.calculateIncomeForSettings(
                days = emptyList(),
                settings = settings,
                cycle = cycle,
                asOf = month.atDay(1),
            )
        }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue("24 months x 50 rules took ${elapsedMs}ms", elapsedMs < 3_000)
    }
}

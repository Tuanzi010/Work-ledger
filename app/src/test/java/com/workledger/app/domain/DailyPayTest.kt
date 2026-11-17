package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 日薪模式守门测试。
 * 对应 docs/plans/2026-11-17-v1.2.1-v1.2.2-date-subsidy-daily-pay.md 第 12 节。
 */
class DailyPayTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    private fun settings(
        dailySalaryCents: Int = 30_000,
        standardMinutes: Int = 480,
    ) = UserSettings(
        incomeMode = IncomeMode.DAILY,
        dailySalaryCents = dailySalaryCents,
        hourlyRateCents = 9_999,
        monthlySalaryCents = 999_999,
        weeklySalaryCents = 888_888,
        standardMinutes = standardMinutes,
        workdays = weekdays,
    )

    private fun working(
        date: LocalDate,
        minutes: Int,
        overtime: Int? = null,
    ) = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = null,
        overtimeMinutes = overtime,
    )

    private fun leave(date: LocalDate, portion: LeavePortion, paid: Boolean) = WorkDay(
        date = date,
        status = DayStatus.LEAVE,
        shift = ShiftType.DAY,
        totalMinutes = 0,
        regularMinutes = null,
        overtimeMinutes = null,
        leaveType = LeaveType.ANNUAL,
        leavePortion = portion,
        leavePaid = paid,
    )

    private val october = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)

    // ---- 收入模式与配置 ----

    @Test
    fun dailyModeUsesItsOwnFlagAndKeepsOtherConfigs() {
        val settings = settings()
        assertTrue(settings.hasIncomeConfigured)
        assertEquals(9_999, settings.hourlyRateCents)
        assertEquals(999_999, settings.monthlySalaryCents)
        assertEquals(888_888, settings.weeklySalaryCents)

        assertFalse(settings.copy(dailySalaryCents = 0).hasIncomeConfigured)
    }

    @Test
    fun dailyModeKeepsMonthlyPayCycle() {
        val settings = settings().copy(payCycleStartDay = 26, payCycleEndDay = 25)
        val cycle = settings.payCycleContaining(LocalDate.of(2026, 11, 3))
        assertEquals(LocalDate.of(2026, 10, 26), cycle.start)
        assertEquals(LocalDate.of(2026, 11, 25), cycle.end)
    }

    // ---- 折算 ----

    @Test
    fun derivedHourlyRateIsDailyOverStandardMinutes() {
        // 300 元 / 8 小时 = 37.5 元/小时
        assertEquals(3_750, WorkLedgerMath.derivedHourlyRateCents(settings(), 22))
        // 日薪不随计划工作日数量变化
        assertEquals(3_750, WorkLedgerMath.derivedHourlyRateCents(settings(), 5))
    }

    @Test
    fun derivedHourlyRateHandlesZeroAndMissingConfig() {
        assertEquals(3_750, WorkLedgerMath.derivedHourlyRateCents(settings(), 22))
        assertEquals(
            0,
            WorkLedgerMath.derivedHourlyRateCents(settings(dailySalaryCents = 0), 22),
        )
        assertEquals(
            0,
            WorkLedgerMath.derivedHourlyRateCents(
                settings().copy(standardMinutes = 0),
                22,
            ),
        )
    }

    // ---- 单日 ----

    @Test
    fun fullScheduledDayPaysExactlyOneDailyRate() {
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            working(LocalDate.of(2026, 10, 29), 480),
            settings(),
        )
        assertEquals(480, income.regularMinutes)
        assertEquals(0, income.overtimeMinutes)
        assertEquals(30_000L, income.regularPayCents)
        assertEquals(0L, income.overtimePayCents)
    }

    @Test
    fun halfScheduledDayPaysProportionallyWithoutExceedingDailyRate() {
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            working(LocalDate.of(2026, 10, 29), 240),
            settings(),
        )
        assertEquals(15_000L, income.regularPayCents)
        assertTrue(income.regularPayCents <= 30_000L)
    }

    @Test
    fun overtimeOnWorkdayUsesDerivedHourlyRateTimesWorkdayMultiplier() {
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            working(LocalDate.of(2026, 10, 29), 540),
            settings(),
        )
        assertEquals(480, income.regularMinutes)
        assertEquals(60, income.overtimeMinutes)
        assertEquals(30_000L, income.regularPayCents)
        // 60 分钟 × 37.5 元/小时 × 1.5 倍 = 56.25 元
        assertEquals(5_625L, income.overtimePayCents)
    }

    @Test
    fun offdayWorkIsFullyOvertimeAtOffdayMultiplier() {
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            working(LocalDate.of(2026, 11, 1), 480),
            settings(),
        )
        assertEquals(0, income.regularMinutes)
        assertEquals(480, income.overtimeMinutes)
        assertEquals(0L, income.regularPayCents)
        // 480 分钟 × 37.5 元/小时 × 2 倍 = 600 元
        assertEquals(60_000L, income.overtimePayCents)
    }

    @Test
    fun holidayMultiplierOverridesDailyRateForAllMinutes() {
        val date = LocalDate.of(2026, 10, 4)
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            working(date, 480),
            settings().copy(
                holidayPay = HolidayPaySettings(
                    enabled = true,
                    multiplierBp = 300,
                    dates = setOf(date),
                ),
            ),
        )
        assertTrue(income.holidayPay)
        assertEquals(0L, income.regularPayCents)
        // 480 分钟 × 37.5 元/小时 × 3 倍 = 900 元
        assertEquals(90_000L, income.overtimePayCents)
    }

    @Test
    fun fixedOvertimeRateWinsOverMultiplier() {
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            working(LocalDate.of(2026, 10, 29), 540),
            settings().copy(workdayOvertimeHourlyRateCents = 5_000),
        )
        assertEquals(100, income.overtimeMultiplierBp)
        assertEquals(5_000, income.overtimeHourlyRateCents)
        assertEquals(5_000L, income.overtimePayCents)
    }

    @Test
    fun paidLeaveUsesDailyRateFraction() {
        val full = WorkLedgerMath.calculateDayIncomeForSettings(
            leave(LocalDate.of(2026, 10, 29), LeavePortion.FULL, paid = true),
            settings(),
        )
        val half = WorkLedgerMath.calculateDayIncomeForSettings(
            leave(LocalDate.of(2026, 10, 30), LeavePortion.MORNING, paid = true),
            settings(),
        )
        val unpaid = WorkLedgerMath.calculateDayIncomeForSettings(
            leave(LocalDate.of(2026, 11, 2), LeavePortion.FULL, paid = false),
            settings(),
        )

        assertEquals(480, full.paidLeaveMinutes)
        assertEquals(30_000L, full.leavePayCents)
        assertEquals(240, half.paidLeaveMinutes)
        assertEquals(15_000L, half.leavePayCents)
        assertEquals(0, unpaid.paidLeaveMinutes)
        assertEquals(0L, unpaid.leavePayCents)
    }

    @Test
    fun restDayPaysNothing() {
        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            WorkDay(
                date = LocalDate.of(2026, 10, 31),
                status = DayStatus.REST,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = null,
                overtimeMinutes = null,
            ),
            settings(),
        )
        assertEquals(0L, income.regularPayCents)
        assertEquals(0L, income.overtimePayCents)
        assertEquals(0L, income.leavePayCents)
    }

    // ---- 整周期 ----

    @Test
    fun cycleIncomeSumsDailyRatesWithoutFictitiousFullMonth() {
        val days = listOf(
            working(LocalDate.of(2026, 10, 1), 480),
            working(LocalDate.of(2026, 10, 2), 480),
            working(LocalDate.of(2026, 10, 5), 480),
        )
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days,
            settings(),
            october,
        )
        assertEquals(1_440, income.regularMinutes)
        assertEquals(90_000L, income.regularPayCents)
        // 未记录的日期不补发工资
        assertEquals(90_000L, income.expectedPayCents)
    }

    @Test
    fun cycleIncomeWithAllowancesAndDeductionsMatchesManualSum() {
        val days = listOf(working(LocalDate.of(2026, 10, 1), 480))
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days,
            settings().copy(
                fixedAllowanceCents = 10_000,
                mealAllowanceCents = 1_500,
                deductionCents = 2_000,
            ),
            october,
        )
        // 300 + 100 + 15 - 20 = 395 元
        assertEquals(39_500L, income.expectedPayCents)
    }

    @Test
    fun cycleWithoutAttendancePaysNoFixedAllowance() {
        val income = WorkLedgerMath.calculateIncomeForSettings(
            emptyList(),
            settings().copy(fixedAllowanceCents = 10_000, deductionCents = 2_000),
            october,
        )
        assertEquals(0L, income.expectedPayCents)
    }

    @Test
    fun dateListSubsidyStillWorksInDailyMode() {
        val rule = CustomIncomeRule(
            id = "night",
            name = "夜班补贴",
            type = IncomeAdjustmentType.ALLOWANCE,
            amountCents = 3_000,
            cadence = CustomIncomeCadence.DATE_LIST,
            dates = listOf(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2)),
        )
        val income = WorkLedgerMath.calculateIncomeForSettings(
            listOf(working(LocalDate.of(2026, 10, 1), 480)),
            settings().copy(customIncomeRules = listOf(rule)),
            october,
            asOf = LocalDate.of(2026, 10, 31),
        )
        // 300 元日薪 + 2 天 × 30 元指定日期补贴
        assertEquals(36_000L, income.expectedPayCents)
    }
}

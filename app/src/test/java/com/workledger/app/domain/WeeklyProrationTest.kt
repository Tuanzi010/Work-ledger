package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 跨月周的津贴分摊口径。
 *
 * 周薪的津贴是「每周一笔」，当统计范围被自然月切断时按天数分摊；
 * 完整周期必须是全额，跨月周两段之和也必须等于全额。
 */
class WeeklyProrationTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    private val settings = UserSettings(
        incomeMode = IncomeMode.WEEKLY,
        weeklySalaryCents = 700_000,
        weekStartsOn = DayOfWeek.MONDAY,
        standardMinutes = 480,
        workdays = weekdays,
        fixedAllowanceCents = 70_000,
        deductionCents = 7_000,
    )

    @Test
    fun fullWeekPaysFullAllowanceWithoutProration() {
        val cycle = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
            .cycleContaining(LocalDate.of(2026, 11, 16))
        val days = (16..20).map { day ->
            workday(LocalDate.of(2026, 11, day))
        }

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = cycle,
        )

        assertEquals(70_000L, income.fixedAllowanceCents)
        assertEquals(7_000L, income.deductionCents)
    }

    @Test
    fun crossMonthWeekSplitsAllowanceAndSumsBackToFullAmount() {
        // 2026-10-26（周一）–2026-11-01（周日）：4 天在 10 月，3 天在 11 月。
        val schedule = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
        val cycle = schedule.cycleContaining(LocalDate.of(2026, 10, 26))
        assertEquals(LocalDate.of(2026, 10, 26), cycle.start)
        assertEquals(LocalDate.of(2026, 11, 1), cycle.end)

        val days = listOf(
            workday(LocalDate.of(2026, 10, 26)),
            workday(LocalDate.of(2026, 10, 27)),
            workday(LocalDate.of(2026, 10, 28)),
            workday(LocalDate.of(2026, 11, 1)),
        )

        val octoberRange = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 10),
            start = LocalDate.of(2026, 10, 26),
            end = LocalDate.of(2026, 10, 31),
        )
        val novemberRange = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 11),
            start = LocalDate.of(2026, 11, 1),
            end = LocalDate.of(2026, 11, 1),
        )

        val october = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = octoberRange,
        )
        val november = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = novemberRange,
        )

        // 10 月段 6 天（10/26–10/31）、11 月段 1 天（11/1），两段相加等于全额。
        assertEquals(60_000L, october.fixedAllowanceCents)
        assertEquals(10_000L, november.fixedAllowanceCents)
        assertEquals(70_000L, october.fixedAllowanceCents + november.fixedAllowanceCents)
    }

    @Test
    fun attendanceBonusUsesWholeWeekLeaveNotSegmentLeave() {
        // 跨月周里，请假发生在 11 月那一段；10 月那一段同样不发全勤奖。
        val settingsWithBonus = settings.copy(attendanceBonusCents = 70_000)
        val days = listOf(
            workday(LocalDate.of(2026, 10, 26)),
            workday(LocalDate.of(2026, 10, 27)),
            leaveDay(LocalDate.of(2026, 11, 1)),
        )
        val octoberRange = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 10),
            start = LocalDate.of(2026, 10, 26),
            end = LocalDate.of(2026, 10, 31),
        )

        val october = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settingsWithBonus,
            cycle = octoberRange,
        )

        assertEquals(0L, october.attendanceBonusCents)
    }

    @Test
    fun attendanceBonusPaidWhenWholeWeekHasNoLeave() {
        val settingsWithBonus = settings.copy(attendanceBonusCents = 70_000)
        val days = listOf(
            workday(LocalDate.of(2026, 10, 26)),
            workday(LocalDate.of(2026, 10, 27)),
        )
        val octoberRange = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 10),
            start = LocalDate.of(2026, 10, 26),
            end = LocalDate.of(2026, 10, 31),
        )

        val october = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settingsWithBonus,
            cycle = octoberRange,
        )

        assertEquals(60_000L, october.attendanceBonusCents)
    }

    @Test
    fun prorationNeverExceedsFullAmount() {
        val days = (26..31).map { day ->
            workday(LocalDate.of(2026, 10, day))
        }
        val range = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 10),
            start = LocalDate.of(2026, 10, 26),
            end = LocalDate.of(2026, 10, 31),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = range,
        )

        assertTrue(income.fixedAllowanceCents <= settings.fixedAllowanceCents)
        assertTrue(income.deductionCents <= settings.deductionCents)
    }

    private fun workday(date: LocalDate): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
    )

    private fun leaveDay(date: LocalDate): WorkDay = WorkDay(
        date = date,
        status = DayStatus.LEAVE,
        shift = ShiftType.DAY,
        totalMinutes = 0,
        regularMinutes = 0,
        overtimeMinutes = 0,
        leaveType = LeaveType.PERSONAL,
        leavePortion = LeavePortion.FULL,
    )
}

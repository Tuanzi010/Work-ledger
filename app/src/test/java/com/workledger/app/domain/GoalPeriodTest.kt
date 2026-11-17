package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class GoalPeriodTest {
    @Test
    fun naturalMonthIsDefaultAndIgnoresCustomPayCycleBoundaries() {
        val settings = UserSettings(
            payCycleStartDay = 26,
            payCycleEndDay = 25,
            monthlyTargetMinutes = 1_200,
        )
        val result = WorkLedgerMath.buildGoalInsight(
            month = YearMonth.of(2026, 11),
            days = listOf(
                day(2026, 10, 26, 60),
                day(2026, 11, 2, 120),
                day(2026, 11, 30, 180),
                day(2026, 12, 1, 240),
            ),
            settings = settings,
        )

        assertEquals(GoalPeriodMode.NATURAL_MONTH, result.goalRange.mode)
        assertEquals(LocalDate.of(2026, 11, 1), result.goalRange.startDate)
        assertEquals(LocalDate.of(2026, 11, 30), result.goalRange.endDate)
        assertEquals(300, result.summary.totalMinutes)
        assertEquals("本月目标", result.goalRange.title)
    }

    @Test
    fun payCycleModeUsesTheSameCrossMonthCycleAsIncome() {
        val settings = UserSettings(
            goalPeriodMode = GoalPeriodMode.PAY_CYCLE,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
            monthlyTargetMinutes = 320,
        )
        val result = WorkLedgerMath.buildGoalInsight(
            month = YearMonth.of(2026, 11),
            days = listOf(
                day(2026, 11, 25, 30),
                day(2026, 11, 26, 120),
                day(2026, 12, 2, 180),
                day(2026, 12, 25, 240),
                day(2026, 12, 26, 300),
            ),
            settings = settings,
        )

        assertEquals(GoalPeriodMode.PAY_CYCLE, result.goalRange.mode)
        assertEquals(LocalDate.of(2026, 11, 26), result.goalRange.startDate)
        assertEquals(LocalDate.of(2026, 12, 25), result.goalRange.endDate)
        assertEquals(540, result.summary.totalMinutes)
        assertEquals(169, WorkLedgerMath.completionPercentage(540, 320))
        assertEquals("本工资周期目标", result.goalRange.title)
    }

    @Test
    fun thirtyFirstPayDayCollapsesToShortMonthWithoutDoubleCounting() {
        val range = UserSettings(
            goalPeriodMode = GoalPeriodMode.PAY_CYCLE,
            payCycleStartDay = 31,
            payCycleEndDay = 30,
        ).goalRangeFor(YearMonth.of(2028, 1))

        assertEquals(LocalDate.of(2028, 1, 31), range.startDate)
        assertEquals(LocalDate.of(2028, 2, 28), range.endDate)
        assertFalse(range.contains(LocalDate.of(2028, 2, 29)))
        assertTrue(range.contains(LocalDate.of(2028, 2, 28)))
    }

    @Test
    fun naturalMonthCoversLeapDayAndEndOfMonth() {
        val leap = GoalRange.naturalMonth(YearMonth.of(2028, 2))
        val common = GoalRange.naturalMonth(YearMonth.of(2026, 2))

        assertEquals(LocalDate.of(2028, 2, 29), leap.endDate)
        assertTrue(leap.contains(LocalDate.of(2028, 2, 29)))
        assertEquals(LocalDate.of(2026, 2, 28), common.endDate)
        assertFalse(common.contains(LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun overTargetAndZeroTargetRemainExplicit() {
        assertEquals(150, WorkLedgerMath.completionPercentage(300, 200))
        assertEquals(0, WorkLedgerMath.completionPercentage(300, 0))
    }

    @Test
    fun twelveMonthMatrixUsesTheSelectedGoalRangeWithoutRoundingDrift() {
        val records = buildList {
            for (monthNumber in 1..12) {
                val month = YearMonth.of(2026, monthNumber)
                add(day(month.atDay(10), 60))
                add(day(month.atDay(26), 120))
                add(day(month.plusMonths(1).atDay(2), 180))
            }
        }
        val naturalSettings = UserSettings(payCycleStartDay = 26, payCycleEndDay = 25)
        val cycleSettings = naturalSettings.copy(goalPeriodMode = GoalPeriodMode.PAY_CYCLE)

        for (monthNumber in 1..12) {
            val month = YearMonth.of(2026, monthNumber)
            val natural = WorkLedgerMath.buildGoalInsight(
                month = month,
                days = records,
                settings = naturalSettings,
            )
            val cycle = WorkLedgerMath.buildGoalInsight(
                month = month,
                days = records,
                settings = cycleSettings,
            )
            fun expectedMinutes(range: GoalRange): Int = records
                .filter { it.status == DayStatus.WORKING && range.contains(it.date) }
                .sumOf(WorkDay::totalMinutes)

            assertEquals(GoalPeriodMode.NATURAL_MONTH, natural.goalRange.mode)
            assertEquals(
                expectedMinutes(GoalRange.naturalMonth(month)),
                natural.summary.totalMinutes,
            )
            assertEquals(GoalPeriodMode.PAY_CYCLE, cycle.goalRange.mode)
            assertEquals(
                expectedMinutes(GoalRange.payCycle(cycleSettings.payCycleFor(month))),
                cycle.summary.totalMinutes,
            )
            assertEquals(month.atDay(26), cycle.goalRange.startDate)
            assertEquals(month.plusMonths(1).atDay(25), cycle.goalRange.endDate)
        }
    }

    @Test
    fun unknownStoredModeFallsBackToNaturalMonth() {
        assertEquals(
            GoalPeriodMode.NATURAL_MONTH,
            GoalPeriodMode.fromStored("future-mode"),
        )
        assertEquals(
            GoalPeriodMode.PAY_CYCLE,
            GoalPeriodMode.fromStored("PAY_CYCLE"),
        )
    }

    private fun day(year: Int, month: Int, day: Int, minutes: Int): WorkDay = WorkDay(
        date = LocalDate.of(year, month, day),
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = minutes,
        overtimeMinutes = 0,
    )

    private fun day(date: LocalDate, minutes: Int): WorkDay =
        day(date.year, date.monthValue, date.dayOfMonth, minutes)
}

package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class IncomeAuditTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    private val settings = UserSettings(
        incomeMode = IncomeMode.HOURLY,
        hourlyRateCents = 3_000,
        standardMinutes = 8 * 60,
        workdays = weekdays,
        fixedAllowanceCents = 1_000,
        attendanceBonusCents = 2_000,
        mealAllowanceCents = 300,
        transportAllowanceCents = 200,
        deductionCents = 100,
        monthlyIncomeTargetCents = 500_000,
        monthlyTargetMinutes = 160 * 60,
    )

    @Test
    fun twelveMonthMatrix_keepsRecordsAndAdjustmentsInTheirOwnCycle() {
        val year = 2026
        val records = (1..12).map { month ->
            workingDay(
                date = firstWeekday(YearMonth.of(year, month)),
                totalMinutes = 9 * 60,
            )
        }
        val adjustments = (1..12).map { month ->
            IncomeAdjustment(
                cycleStart = LocalDate.of(year, month, 1),
                cycleEnd = YearMonth.of(year, month).atEndOfMonth(),
                type = IncomeAdjustmentType.BONUS,
                amountCents = 100_000L + month,
                createdAt = month.toLong(),
                updatedAt = month.toLong(),
            )
        }

        (1..12).forEach { month ->
            val insight = WorkLedgerMath.buildCycleInsight(
                month = YearMonth.of(year, month),
                anchorDate = LocalDate.of(year, month, 1),
                days = records,
                settings = settings,
                adjustments = adjustments,
            )
            val income = insight.income
            val gross = income.regularPayCents +
                income.overtimePayCents +
                income.leavePayCents +
                income.allowancePayCents +
                income.oneTimeIncomeCents
            val net = (
                gross -
                    income.deductionCents -
                    income.customDeductionCents -
                    income.oneTimeDeductionCents
                ).coerceAtLeast(0)

            assertEquals(1, insight.summary.workingDays)
            assertEquals(1, income.oneTimeAdjustmentCount)
            assertEquals(100_000L + month, income.oneTimeBonusCents)
            assertEquals(net, income.expectedPayCents)
            assertTrue(income.expectedPayCents > income.oneTimeBonusCents)
        }
    }

    @Test
    fun crossYearCycle_separatesDecemberAndJanuaryCycleTotals() {
        val cycleSettings = settings.copy(
            payCycleStartDay = 26,
            payCycleEndDay = 25,
            fixedAllowanceCents = 0,
            attendanceBonusCents = 0,
            mealAllowanceCents = 0,
            transportAllowanceCents = 0,
            deductionCents = 0,
        )
        val decemberCycleDays = listOf(
            workingDay(LocalDate.of(2026, 12, 31), 8 * 60),
            workingDay(LocalDate.of(2027, 1, 10), 6 * 60),
        )
        val januaryCycleDay = workingDay(LocalDate.of(2027, 1, 31), 7 * 60)

        val december = WorkLedgerMath.buildCycleInsight(
            month = YearMonth.of(2026, 12),
            anchorDate = LocalDate.of(2026, 12, 1),
            days = decemberCycleDays + januaryCycleDay,
            settings = cycleSettings,
        )
        val january = WorkLedgerMath.buildCycleInsight(
            month = YearMonth.of(2027, 1),
            anchorDate = LocalDate.of(2027, 1, 1),
            days = decemberCycleDays + januaryCycleDay,
            settings = cycleSettings,
        )

        assertEquals(LocalDate.of(2026, 12, 26), december.cycle?.start)
        assertEquals(LocalDate.of(2027, 1, 25), december.cycle?.end)
        assertEquals(2, december.summary.workingDays)
        assertEquals(14 * 60, december.summary.totalMinutes)

        assertEquals(LocalDate.of(2027, 1, 26), january.cycle?.start)
        assertEquals(LocalDate.of(2027, 2, 25), january.cycle?.end)
        assertEquals(1, january.summary.workingDays)
        assertEquals(7 * 60, january.summary.totalMinutes)
    }

    @Test
    fun expectedPay_reconcilesCompositionAndAdjustmentDeductions() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val day = workingDay(LocalDate.of(2026, 10, 29), 9 * 60)
        val adjustments = listOf(
            IncomeAdjustment(
                cycleStart = cycle.start,
                cycleEnd = cycle.end,
                type = IncomeAdjustmentType.BONUS,
                amountCents = 50_000,
                createdAt = 1,
                updatedAt = 1,
            ),
            IncomeAdjustment(
                cycleStart = cycle.start,
                cycleEnd = cycle.end,
                type = IncomeAdjustmentType.DEDUCTION,
                amountCents = 7_000,
                createdAt = 2,
                updatedAt = 2,
            ),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(day),
            settings = settings,
            cycle = cycle,
            adjustments = adjustments,
        )
        val gross = income.totalPayCents +
            income.allowancePayCents +
            income.oneTimeIncomeCents
        val deductions = income.deductionCents +
            income.customDeductionCents +
            income.oneTimeDeductionCents

        assertEquals(gross - deductions, income.expectedPayCents)
        assertEquals(7_100L, deductions)
        assertTrue(income.oneTimeAdjustmentCount == 2)
    }

    private fun firstWeekday(month: YearMonth): LocalDate =
        (1..month.lengthOfMonth())
            .asSequence()
            .map(month::atDay)
            .first { it.dayOfWeek in weekdays }

    private fun workingDay(date: LocalDate, totalMinutes: Int): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = null,
    )
}

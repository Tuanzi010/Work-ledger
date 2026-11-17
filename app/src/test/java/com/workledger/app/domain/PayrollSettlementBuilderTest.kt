package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PayrollSettlementBuilderTest {
    private val cycle = PayCycle.forMonth(
        month = YearMonth.of(2026, 11),
        startDay = 1,
        endDay = 30,
    )

    @Test
    fun builderFreezesRegularOvertimeAllowanceCustomAndOneTimeLines() {
        val income = IncomeSummary(
            regularMinutes = 480,
            workdayOvertimeMinutes = 60,
            offdayOvertimeMinutes = 120,
            regularPayCents = 80_000,
            workdayOvertimePayCents = 7_500,
            offdayOvertimePayCents = 20_000,
            fixedAllowanceCents = 10_000,
            mealAllowanceCents = 2_000,
            customAllowanceCents = 3_000,
            customDeductionCents = 1_000,
            customIncomeAmounts = listOf(
                CustomIncomeAmount(
                    ruleId = "night",
                    name = "夜班补贴",
                    type = IncomeAdjustmentType.ALLOWANCE,
                    cadence = CustomIncomeCadence.WORKDAY,
                    amountCents = 3_000,
                ),
                CustomIncomeAmount(
                    ruleId = "locker",
                    name = "储物柜",
                    type = IncomeAdjustmentType.DEDUCTION,
                    cadence = CustomIncomeCadence.PAY_CYCLE,
                    amountCents = 1_000,
                ),
            ),
            deductionCents = 2_000,
            oneTimeBonusCents = 5_000,
            oneTimeAdjustmentCount = 1,
        )
        val adjustment = IncomeAdjustment(
            id = 1,
            cycleStart = cycle.start,
            cycleEnd = cycle.end,
            type = IncomeAdjustmentType.BONUS,
            amountCents = 5_000,
            note = "季度奖",
            createdAt = 100,
            updatedAt = 100,
        )

        val settlement = PayrollSettlementBuilder.fromIncome(
            cycle = cycle,
            income = income,
            adjustments = listOf(adjustment),
            settledAt = 123_456L,
        )

        assertEquals(cycle.start, settlement.cycleStart)
        assertEquals(cycle.end, settlement.cycleEnd)
        assertEquals(income.expectedPayCents, settlement.expectedPayCents)
        assertEquals(123_456L, settlement.settledAt)
        assertNull(settlement.actualPayCents)
        assertTrue(settlement.lines.any { it.label == "夜班补贴" })
        assertTrue(settlement.lines.any { it.label == "储物柜" })
        assertTrue(settlement.lines.any { it.label.startsWith("奖金") })
        assertTrue(
            settlement.lines.any {
                it.category == PayrollSettlementLineCategory.DEDUCTION
            },
        )
    }

    @Test
    fun weeklySettlementFreezesSevenDayCycleAndExpectedAmount() {
        val weeklyCycle = WeeklyPayCycleSchedule(java.time.DayOfWeek.MONDAY)
            .cycleContaining(LocalDate.of(2026, 11, 4))
        val income = IncomeSummary(
            regularMinutes = 3 * 480,
            regularPayCents = 150_000,
            fixedAllowanceCents = 7_000,
        )

        val settlement = PayrollSettlementBuilder.fromIncome(
            cycle = weeklyCycle,
            income = income,
            adjustments = emptyList(),
            settledAt = 999L,
        )

        assertEquals(LocalDate.of(2026, 11, 2), settlement.cycleStart)
        assertEquals(LocalDate.of(2026, 11, 8), settlement.cycleEnd)
        assertEquals(7L, java.time.temporal.ChronoUnit.DAYS.between(
            settlement.cycleStart,
            settlement.cycleEnd,
        ) + 1)
        assertEquals(157_000L, settlement.expectedPayCents)
        assertEquals(income.expectedPayCents, settlement.expectedPayCents)
    }
    @Test
    fun actualPayDifferenceUsesTheFrozenExpectedAmount() {
        val settlement = PayrollSettlement(
            cycleStart = cycle.start,
            cycleEnd = cycle.end,
            expectedPayCents = 100_000,
            actualPayCents = 98_500,
            paidDate = LocalDate.of(2026, 12, 5),
        )

        assertEquals(-1_500L, settlement.differenceCents)
        assertTrue(settlement.isActuallyPaid)
    }

    @Test
    fun historyFiltersByYearAndSummarizesPaidAndPending() {
        val paid = PayrollSettlement(
            cycleStart = LocalDate.of(2026, 10, 1),
            cycleEnd = LocalDate.of(2026, 10, 31),
            expectedPayCents = 100_000,
            actualPayCents = 99_000,
            paidDate = LocalDate.of(2026, 11, 5),
        )
        val pending = PayrollSettlement(
            cycleStart = LocalDate.of(2026, 11, 1),
            cycleEnd = LocalDate.of(2026, 11, 30),
            expectedPayCents = 120_000,
        )
        val previousYear = PayrollSettlement(
            cycleStart = LocalDate.of(2025, 12, 1),
            cycleEnd = LocalDate.of(2025, 12, 31),
            expectedPayCents = 90_000,
        )
        val all = listOf(paid, pending, previousYear)

        assertEquals(
            listOf(pending, paid),
            PayrollSettlementHistory.forYear(all, 2026),
        )
        val summary = PayrollSettlementHistory.summarize(all, 2026)
        assertEquals(2, summary.totalCount)
        assertEquals(1, summary.paidCount)
        assertEquals(1, summary.pendingCount)
        assertEquals(220_000L, summary.expectedTotalCents)
        assertEquals(99_000L, summary.actualPaidTotalCents)
        assertEquals(-1_000L, summary.differenceCents)
        assertTrue(summary.hasRecords)
    }
}

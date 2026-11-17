package com.workledger.app.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 指定日期规则在结算明细里的呈现与金额。
 *
 * 结算冻结整周期，[WorkLedgerMath.calculateIncomeForSettings] 以 asOf = null
 * 调用，因此未到期日期也必须计入应发。
 */
class DateListSettlementTest {
    private val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
    private val today = LocalDate.of(2026, 11, 17)

    private fun rule(
        id: String = "night",
        amountCents: Int = 3_000,
        type: IncomeAdjustmentType = IncomeAdjustmentType.ALLOWANCE,
        dates: List<LocalDate>,
        repeatMonthly: Boolean = false,
    ) = CustomIncomeRule(
        id = id,
        name = if (type.isDeduction) "夜班扣款" else "夜班补贴",
        type = type,
        amountCents = amountCents,
        cadence = CustomIncomeCadence.DATE_LIST,
        dates = dates,
        repeatMonthly = repeatMonthly,
    )

    private fun settlementOf(
        settings: UserSettings,
        asOf: LocalDate?,
    ): PayrollSettlement {
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = emptyList(),
            settings = settings,
            cycle = cycle,
            asOf = asOf,
        )
        return PayrollSettlementBuilder.fromIncome(
            cycle = cycle,
            income = income,
            adjustments = emptyList(),
            settledAt = 0L,
        )
    }

    @Test
    fun settlementDetailReportsMatchedDays() {
        val settings = UserSettings(
            hourlyRateCents = 0,
            customIncomeRules = listOf(
                rule(
                    dates = listOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 7),
                        LocalDate.of(2026, 11, 9),
                    ),
                ),
            ),
        )

        val line = settlementOf(settings, asOf = null).lines.single {
            it.label == "夜班补贴"
        }

        assertEquals("指定日期 3 天", line.detail)
        assertEquals(9_000L, line.amountCents)
    }

    @Test
    fun settlementIncludesNotYetArrivedDates() {
        val settings = UserSettings(
            hourlyRateCents = 0,
            customIncomeRules = listOf(
                rule(
                    dates = listOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 25),
                    ),
                ),
            ),
        )

        val settlement = settlementOf(settings, asOf = null)

        // 结算冻结整周期，11/25 虽未到也必须计入。
        assertEquals(6_000L, settlement.expectedPayCents)
        assertTrue(settlement.lines.any { it.detail == "指定日期 2 天" })
    }

    @Test
    fun statisticsAsOfExcludesPendingDatesFromExpectedPay() {
        val settings = UserSettings(
            hourlyRateCents = 0,
            customIncomeRules = listOf(
                rule(
                    dates = listOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 25),
                    ),
                ),
            ),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = emptyList(),
            settings = settings,
            cycle = cycle,
            asOf = today,
        )
        val amount = income.customIncomeAmounts.single()

        assertEquals(3_000L, income.expectedPayCents)
        assertEquals(1, amount.matchedDays)
        assertEquals(1, amount.pendingDays)
        assertEquals(3_000L, amount.pendingAmountCents)
    }

    @Test
    fun deductionRuleUsesTheSameDateLogic() {
        val settings = UserSettings(
            hourlyRateCents = 0,
            customIncomeRules = listOf(
                rule(
                    type = IncomeAdjustmentType.DEDUCTION,
                    dates = listOf(LocalDate.of(2026, 11, 1)),
                ),
            ),
        )

        val line = settlementOf(settings, asOf = null).lines.single()

        assertEquals(PayrollSettlementLineCategory.DEDUCTION, line.category)
        assertEquals("指定日期 1 天", line.detail)
        assertEquals(3_000L, line.amountCents)
    }

    @Test
    fun repeatMonthlyDetailStillReportsMatchedDays() {
        val settings = UserSettings(
            hourlyRateCents = 0,
            customIncomeRules = listOf(
                rule(
                    dates = listOf(
                        LocalDate.of(2026, 1, 1),
                        LocalDate.of(2026, 1, 7),
                    ),
                    repeatMonthly = true,
                ),
            ),
        )

        val line = settlementOf(settings, asOf = null).lines.single()

        assertEquals("指定日期 2 天", line.detail)
        assertEquals(6_000L, line.amountCents)
    }
}

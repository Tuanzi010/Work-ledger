package com.workledger.app

import com.workledger.app.domain.IncomeSummary
import com.workledger.app.ui.IncomeCompositionKind
import com.workledger.app.ui.incomeComposition
import org.junit.Assert.assertEquals
import org.junit.Test

class IncomeCompositionTest {
    @Test
    fun groupsIncomeIntoFourStableSegments() {
        val composition = incomeComposition(
            IncomeSummary(
                regularPayCents = 1_000,
                workdayOvertimePayCents = 200,
                offdayOvertimePayCents = 300,
                fixedAllowanceCents = 100,
                attendanceBonusCents = 50,
                mealAllowanceCents = 20,
                transportAllowanceCents = 30,
                oneTimeBonusCents = 400,
                oneTimeAllowanceCents = 50,
                backPayCents = 60,
                deductionCents = 70,
                oneTimeDeductionCents = 80,
            ),
        )

        assertEquals(
            listOf(
                IncomeCompositionKind.REGULAR,
                IncomeCompositionKind.OVERTIME,
                IncomeCompositionKind.ALLOWANCE,
                IncomeCompositionKind.ONE_TIME,
            ),
            composition.segments.map { it.kind },
        )
        assertEquals(
            listOf(1_000L, 500L, 200L, 510L),
            composition.segments.map { it.amountCents },
        )
        assertEquals(2_210L, composition.grossCents)
        assertEquals(150L, composition.deductionCents)
    }

    @Test
    fun leavesOutEmptyGroupsAndNeverReturnsNegativeDeductions() {
        val composition = incomeComposition(
            IncomeSummary(
                regularPayCents = 0,
                deductionCents = -100,
                oneTimeDeductionCents = -20,
            ),
        )

        assertEquals(0, composition.segments.size)
        assertEquals(0L, composition.grossCents)
        assertEquals(0L, composition.deductionCents)
    }
}

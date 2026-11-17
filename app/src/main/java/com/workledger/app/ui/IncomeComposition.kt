package com.workledger.app.ui

import com.workledger.app.domain.IncomeSummary

/** 收入构成条使用的粗粒度分组，避免在窄屏上堆太多颜色和小字。 */
enum class IncomeCompositionKind {
    REGULAR,
    OVERTIME,
    ALLOWANCE,
    ONE_TIME,
}

data class IncomeCompositionSegment(
    val kind: IncomeCompositionKind,
    val amountCents: Long,
)

data class IncomeComposition(
    val segments: List<IncomeCompositionSegment>,
    val deductionCents: Long,
) {
    val grossCents: Long = segments.sumOf { it.amountCents }
}

/**
 * 把 IncomeSummary 归并为“基本工资 / 加班 / 津贴 / 一次性”四段。
 * 只返回正数分组；扣款单独返回，用于在构成条下方显示，不把负数塞进堆叠条。
 */
fun incomeComposition(income: IncomeSummary): IncomeComposition {
    val regular = (
        income.regularPayCents +
            income.leavePayCents
        ).coerceAtLeast(0L)
    val overtime = (
        income.workdayOvertimePayCents +
            income.offdayOvertimePayCents +
            income.holidayOvertimePayCents
        ).coerceAtLeast(0L)
    val allowance = (
        income.fixedAllowanceCents +
            income.attendanceBonusCents +
            income.mealAllowanceCents +
            income.transportAllowanceCents +
            income.customAllowanceCents
        ).coerceAtLeast(0L)
    val oneTime = (
        income.oneTimeBonusCents +
            income.oneTimeAllowanceCents +
            income.backPayCents
        ).coerceAtLeast(0L)
    val segments = listOf(
        IncomeCompositionSegment(IncomeCompositionKind.REGULAR, regular),
        IncomeCompositionSegment(IncomeCompositionKind.OVERTIME, overtime),
        IncomeCompositionSegment(IncomeCompositionKind.ALLOWANCE, allowance),
        IncomeCompositionSegment(IncomeCompositionKind.ONE_TIME, oneTime),
    ).filter { it.amountCents > 0 }
    val deductions = (
        income.deductionCents +
            income.customDeductionCents +
            income.oneTimeDeductionCents
        ).coerceAtLeast(0L)
    return IncomeComposition(segments = segments, deductionCents = deductions)
}

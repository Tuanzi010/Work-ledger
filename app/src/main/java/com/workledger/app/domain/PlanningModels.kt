package com.workledger.app.domain

import java.time.LocalDate

enum class PayrollSettlementLineCategory {
    REGULAR,
    OVERTIME,
    LEAVE,
    ALLOWANCE,
    ONE_TIME,
    DEDUCTION,
}

/** 一条被冻结在工资结算快照里的收入或扣款。 */
data class PayrollSettlementLine(
    val label: String,
    val amountCents: Long,
    val detail: String = "",
    val category: PayrollSettlementLineCategory,
)

/**
 * 工资周期结算快照。工资设置、记录或自定义规则之后发生变化时，
 * 已结算周期仍以这里冻结的金额和名称为准。
 */
data class PayrollSettlement(
    val cycleStart: LocalDate,
    val cycleEnd: LocalDate,
    val expectedPayCents: Long,
    val actualPayCents: Long? = null,
    val paidDate: LocalDate? = null,
    val note: String = "",
    val settledAt: Long = 0,
    val lines: List<PayrollSettlementLine> = emptyList(),
) {
    val isActuallyPaid: Boolean
        get() = actualPayCents != null

    val differenceCents: Long?
        get() = actualPayCents?.minus(expectedPayCents)
}

data class PayrollSettlementHistorySummary(
    val year: Int,
    val totalCount: Int = 0,
    val paidCount: Int = 0,
    val pendingCount: Int = 0,
    val expectedTotalCents: Long = 0,
    val actualPaidTotalCents: Long = 0,
    val paidExpectedTotalCents: Long = 0,
) {
    val differenceCents: Long
        get() = actualPaidTotalCents - paidExpectedTotalCents

    val hasRecords: Boolean
        get() = totalCount > 0
}

object PayrollSettlementHistory {
    fun forYear(
        settlements: List<PayrollSettlement>,
        year: Int,
    ): List<PayrollSettlement> = settlements
        .filter { it.cycleEnd.year == year || it.paidDate?.year == year }
        .distinctBy { it.cycleStart to it.cycleEnd }
        .sortedByDescending { it.cycleStart }

    fun summarize(
        settlements: List<PayrollSettlement>,
        year: Int,
    ): PayrollSettlementHistorySummary {
        val rows = forYear(settlements, year)
        val paid = rows.filter(PayrollSettlement::isActuallyPaid)
        return PayrollSettlementHistorySummary(
            year = year,
            totalCount = rows.size,
            paidCount = paid.size,
            pendingCount = rows.size - paid.size,
            expectedTotalCents = rows.sumOf(PayrollSettlement::expectedPayCents),
            actualPaidTotalCents = paid.sumOf { it.actualPayCents ?: 0L },
            paidExpectedTotalCents = paid.sumOf(PayrollSettlement::expectedPayCents),
        )
    }
}

object PayrollSettlementBuilder {
    fun fromIncome(
        cycle: PayCycle,
        income: IncomeSummary,
        adjustments: List<IncomeAdjustment>,
        settledAt: Long,
    ): PayrollSettlement {
        val lines = buildList {
            addIfPositive(
                label = "基本工资",
                amountCents = income.regularPayCents,
                detail = WorkLedgerMath.formatHoursWithUnit(income.regularMinutes),
                category = PayrollSettlementLineCategory.REGULAR,
            )
            addIfPositive(
                label = "工作日加班",
                amountCents = income.workdayOvertimePayCents,
                detail = WorkLedgerMath.formatHoursWithUnit(
                    income.workdayOvertimeMinutes,
                ),
                category = PayrollSettlementLineCategory.OVERTIME,
            )
            addIfPositive(
                label = "休息日加班",
                amountCents = income.offdayOvertimePayCents,
                detail = WorkLedgerMath.formatHoursWithUnit(
                    income.offdayOvertimeMinutes,
                ),
                category = PayrollSettlementLineCategory.OVERTIME,
            )
            addIfPositive(
                label = "法定节假日",
                amountCents = income.holidayOvertimePayCents,
                detail = WorkLedgerMath.formatHoursWithUnit(
                    income.holidayOvertimeMinutes,
                ),
                category = PayrollSettlementLineCategory.OVERTIME,
            )
            addIfPositive(
                label = "计薪请假",
                amountCents = income.leavePayCents,
                detail = WorkLedgerMath.formatHoursWithUnit(income.paidLeaveMinutes),
                category = PayrollSettlementLineCategory.LEAVE,
            )
            addIfPositive(
                label = "固定津贴",
                amountCents = income.fixedAllowanceCents,
                detail = "每个工资周期",
                category = PayrollSettlementLineCategory.ALLOWANCE,
            )
            addIfPositive(
                label = "全勤奖",
                amountCents = income.attendanceBonusCents,
                detail = income.attendanceBonusStatus.label,
                category = PayrollSettlementLineCategory.ALLOWANCE,
            )
            addIfPositive(
                label = "餐补",
                amountCents = income.mealAllowanceCents,
                detail = "按出勤天数",
                category = PayrollSettlementLineCategory.ALLOWANCE,
            )
            addIfPositive(
                label = "交通补贴",
                amountCents = income.transportAllowanceCents,
                detail = "按出勤天数",
                category = PayrollSettlementLineCategory.ALLOWANCE,
            )
            income.customIncomeAmounts.forEach { item ->
                addIfPositive(
                    label = item.name,
                    amountCents = item.amountCents,
                    detail = customIncomeDetail(item),
                    category = if (item.type.isDeduction) {
                        PayrollSettlementLineCategory.DEDUCTION
                    } else {
                        PayrollSettlementLineCategory.ALLOWANCE
                    },
                )
            }
            adjustments
                .filter { adjustment ->
                    adjustment.cycleStart == cycle.start &&
                        adjustment.cycleEnd == cycle.end
                }
                .sortedWith(
                    compareBy<IncomeAdjustment> { it.type.ordinal }
                        .thenBy { it.createdAt },
                )
                .forEach { adjustment ->
                    addIfPositive(
                        label = adjustment.type.label +
                            adjustment.note.takeIf(String::isNotBlank)
                                ?.let { note -> " · $note" }
                                .orEmpty(),
                        amountCents = adjustment.amountCents,
                        detail = "一次性收入",
                        category = if (adjustment.type.isDeduction) {
                            PayrollSettlementLineCategory.DEDUCTION
                        } else {
                            PayrollSettlementLineCategory.ONE_TIME
                        },
                    )
                }
            addIfPositive(
                label = "固定扣款",
                amountCents = income.deductionCents,
                detail = "每个工资周期",
                category = PayrollSettlementLineCategory.DEDUCTION,
            )
        }

        return PayrollSettlement(
            cycleStart = cycle.start,
            cycleEnd = cycle.end,
            expectedPayCents = income.expectedPayCents,
            settledAt = settledAt,
            lines = lines,
        )
    }

    private fun MutableList<PayrollSettlementLine>.addIfPositive(
        label: String,
        amountCents: Long,
        detail: String,
        category: PayrollSettlementLineCategory,
    ) {
        if (amountCents <= 0L) return
        add(
            PayrollSettlementLine(
                label = label,
                amountCents = amountCents,
                detail = detail,
                category = category,
            ),
        )
    }

    /**
     * 结算明细里的计入方式说明。
     * 指定日期规则写明天数，结算时 asOf 为 null，全部计入，不会出现待到账。
     */
    private fun customIncomeDetail(item: CustomIncomeAmount): String {
        if (item.cadence != CustomIncomeCadence.DATE_LIST) return item.cadence.label
        val days = item.matchedDays
        return if (days > 0) "指定日期 $days 天" else item.cadence.label
    }
}

/**
 * 可在记一笔面板中直接复用的完整记录模板，不依赖班次模板。
 */
data class RecordTemplate(
    val id: String = "",
    val name: String,
    val enabled: Boolean = true,
    val status: DayStatus = DayStatus.WORKING,
    val shift: ShiftType = ShiftType.DAY,
    val totalMinutes: Int = 0,
    val startMinuteOfDay: Int? = null,
    val endMinuteOfDay: Int? = null,
    val breakMinutes: Int? = null,
    val timeRoundingMinutes: Int? = null,
    val shiftTemplateId: String? = null,
    val leaveType: LeaveType? = null,
    val leavePortion: LeavePortion = LeavePortion.FULL,
    val leavePaid: Boolean = false,
    val overtimeMinutes: Int? = null,
    val note: String = "",
)

/**
 * 记录模板的纯列表操作。保存顺序就是管理页与记一笔快捷选择器中的显示顺序，
 * 停用模板只影响可选择性，不删除已有模板内容。
 */
object RecordTemplateManagement {
    const val MAX_TEMPLATES = 30

    fun active(templates: List<RecordTemplate>): List<RecordTemplate> =
        templates.filter(RecordTemplate::enabled)

    fun setEnabled(
        templates: List<RecordTemplate>,
        templateId: String,
        enabled: Boolean,
    ): List<RecordTemplate> = templates.map { template ->
        if (template.id == templateId) template.copy(enabled = enabled) else template
    }

    fun move(
        templates: List<RecordTemplate>,
        templateId: String,
        offset: Int,
    ): List<RecordTemplate> {
        val from = templates.indexOfFirst { it.id == templateId }
        if (from < 0 || offset == 0) return templates
        val to = (from + offset).coerceIn(0, templates.lastIndex)
        if (to == from) return templates
        return templates.toMutableList().apply {
            add(to, removeAt(from))
        }
    }

    fun duplicate(
        templates: List<RecordTemplate>,
        templateId: String,
        newId: String,
    ): List<RecordTemplate>? {
        if (templates.size >= MAX_TEMPLATES) return null
        val source = templates.firstOrNull { it.id == templateId } ?: return null
        val name = duplicateName(source.name, templates.map(RecordTemplate::name))
        return templates + source.copy(
            id = newId,
            name = name,
            enabled = true,
        )
    }

    internal fun duplicateName(
        source: String,
        existingNames: List<String>,
    ): String {
        val suffixBase = " 副本"
        val existing = existingNames.map(String::lowercase).toSet()
        for (index in 1..999) {
            val suffix = if (index == 1) suffixBase else "$suffixBase $index"
            val base = source.take((20 - suffix.length).coerceAtLeast(1)).trim()
            val candidate = "$base$suffix"
            if (candidate.lowercase() !in existing) return candidate
        }
        return source.take(16).trim() + " 副本 999"
    }
}

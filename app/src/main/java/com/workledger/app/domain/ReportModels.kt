package com.workledger.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.math.BigDecimal
import java.math.RoundingMode

data class ReportDayRow(
    val date: LocalDate,
    val status: DayStatus,
    val shift: ShiftType,
    val totalMinutes: Int,
    val overtimeMinutes: Int,
    val incomeCents: Long,
    val leaveType: LeaveType?,
    val leavePortion: LeavePortion,
    val shiftLabel: String,
    val startMinuteOfDay: Int?,
    val endMinuteOfDay: Int?,
    val note: String,
) {
    val statusLabel: String
        get() = when (status) {
            DayStatus.WORKING -> "上班"
            DayStatus.REST -> "休息"
            DayStatus.LEAVE -> leaveType?.label ?: "请假"
        }
}

data class ReportMonthRow(
    val month: YearMonth,
    val totalMinutes: Int,
    val workingDays: Int,
    val leaveDays: Int,
    val estimatedIncomeCents: Long,
)

data class WorkReport(
    val start: LocalDate,
    val end: LocalDate,
    val generatedOn: LocalDate,
    val totalMinutes: Int,
    val regularMinutes: Int,
    val overtimeMinutes: Int,
    val workingDays: Int,
    val restDays: Int,
    val leaveDays: Int,
    val halfLeaveDays: Int,
    val dayIncomeCents: Long,
    val allowanceCents: Long,
    val oneTimeIncomeCents: Long,
    val fixedDeductionCents: Long,
    val oneTimeDeductionCents: Long,
    val expectedPayCents: Long,
    val fullCycleCount: Int,
    val dailyRows: List<ReportDayRow>,
    val monthlyRows: List<ReportMonthRow>,
) {
    val dayCount: Long
        get() = ChronoUnit.DAYS.between(start, end) + 1
}

data class ReportPeriod(
    val start: LocalDate,
    val end: LocalDate,
) {
    val dayCount: Long
        get() = ChronoUnit.DAYS.between(start, end) + 1
}

data class ReportComparison(
    val previousStart: LocalDate,
    val previousEnd: LocalDate,
    val previousTotalMinutes: Int,
    val previousDayIncomeCents: Long,
    val minutesDelta: Int,
    val workingDaysDelta: Int,
    val dayIncomeDeltaCents: Long,
    val minutesPercent: Int?,
    val dayIncomePercent: Int?,
) {
    val hasPreviousData: Boolean
        get() = previousTotalMinutes > 0 || previousDayIncomeCents > 0L
}

object ReportMath {
    /**
     * 区间报表默认对比紧邻的等长上一周期。年度模式由界面直接传入上一年，
     * 避免闰年导致“上一年”被截成 365 天。
     */
    fun previousPeriod(start: LocalDate, end: LocalDate): ReportPeriod {
        val safeStart = minOf(start, end)
        val safeEnd = maxOf(start, end)
        val days = ChronoUnit.DAYS.between(safeStart, safeEnd) + 1
        val previousEnd = safeStart.minusDays(1)
        return ReportPeriod(
            start = previousEnd.minusDays(days - 1),
            end = previousEnd,
        )
    }

    fun compare(current: WorkReport, previous: WorkReport): ReportComparison {
        val minutesDelta = current.totalMinutes - previous.totalMinutes
        val workingDaysDelta = current.workingDays - previous.workingDays
        val dayIncomeDelta = current.dayIncomeCents - previous.dayIncomeCents
        return ReportComparison(
            previousStart = previous.start,
            previousEnd = previous.end,
            previousTotalMinutes = previous.totalMinutes,
            previousDayIncomeCents = previous.dayIncomeCents,
            minutesDelta = minutesDelta,
            workingDaysDelta = workingDaysDelta,
            dayIncomeDeltaCents = dayIncomeDelta,
            minutesPercent = percentDelta(
                current = current.totalMinutes.toLong(),
                previous = previous.totalMinutes.toLong(),
            ),
            dayIncomePercent = percentDelta(
                current = current.dayIncomeCents,
                previous = previous.dayIncomeCents,
            ),
        )
    }

    fun percentDelta(current: Long, previous: Long): Int? {
        if (previous == 0L) return null
        return ((current - previous) * 100.0 / kotlin.math.abs(previous))
            .toInt()
    }

    fun build(
        records: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: Collection<IncomeAdjustment>,
        start: LocalDate,
        end: LocalDate,
        generatedOn: LocalDate = LocalDate.now(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
    ): WorkReport {
        val safeStart = if (end.isBefore(start)) end else start
        val safeEnd = if (end.isBefore(start)) start else end
        val recordsInRange = records
            .filter { !it.date.isBefore(safeStart) && !it.date.isAfter(safeEnd) }
            .sortedBy(WorkDay::date)
        // 阈值档下「某天的加班」取决于整周期分配，分配必须基于整周期记录，
        // 不能只用落在查询范围内的片段，否则跨月周期两侧会各算一份池子。
        val allocationsByCycle = WorkLedgerMath.overtimeAllocationIndex(
            days = records,
            settings = settings,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = generatedOn,
        )
        fun allocationFor(date: LocalDate): OvertimeAllocation? =
            allocationsByCycle[settings.payCycleContaining(date).start]
        val summary = WorkLedgerMath.summarize(
            days = recordsInRange,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
            allocation = WorkLedgerMath.mergedOvertimeAllocation(allocationsByCycle),
        )

        var dayIncome = 0L
        val dailyRows = recordsInRange.map { day ->
            val cycle = settings.payCycleContaining(day.date)
            val scheduledWorkday = scheduledWorkdayOverrides[day.date]
                ?: (day.date.dayOfWeek in settings.workdays)
            val plannedDayCount = WorkLedgerMath.plannedDays(
                start = cycle.start,
                end = cycle.end,
                workdays = settings.workdays,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            )
            val allocation = allocationFor(day.date)
            val income = WorkLedgerMath.calculateDayIncomeForSettings(
                day = day,
                settings = settings,
                plannedDayCount = plannedDayCount,
                holidayPayMultiplierBp = holidayPayMultipliers[day.date],
                isScheduledWorkday = scheduledWorkday,
                allocation = allocation?.forDate(day.date),
                overtimeThresholdMinutes = allocation?.thresholdMinutes ?: 0,
            )
            dayIncome += income.totalPayCents
            ReportDayRow(
                date = day.date,
                status = day.status,
                shift = day.shift,
                totalMinutes = day.totalMinutes,
                overtimeMinutes = WorkLedgerMath.effectiveOvertimeMinutes(
                    day = day,
                    standardMinutes = settings.standardMinutes,
                    workdays = settings.workdays,
                    isScheduledWorkday = scheduledWorkday,
                    allocation = allocation?.forDate(day.date),
                ),
                incomeCents = income.totalPayCents,
                leaveType = day.leaveType,
                leavePortion = day.leavePortion,
                shiftLabel = day.shiftTemplateName?.takeIf(String::isNotBlank)
                    ?: day.shift.label,
                startMinuteOfDay = day.startMinuteOfDay,
                endMinuteOfDay = day.endMinuteOfDay,
                note = day.note,
            )
        }

        var allowance = 0L
        var oneTimeIncome = 0L
        var fixedDeduction = 0L
        var oneTimeDeduction = 0L
        var fullCycleCount = 0

        var cursor = safeStart
        while (!cursor.isAfter(safeEnd)) {
            val cycle = settings.payCycleContaining(cursor)
            val cycleIsFullyCovered =
                !cycle.start.isBefore(safeStart) && !cycle.end.isAfter(safeEnd)
            if (cycleIsFullyCovered) {
                val cycleIncome = WorkLedgerMath.calculateIncomeForSettings(
                    days = records,
                    settings = settings,
                    cycle = cycle,
                    adjustments = adjustments.toList(),
                    holidayPayMultipliers = holidayPayMultipliers,
                    scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                    // 报告按生成日截断，未到期的指定日期补贴不计入。
                    asOf = generatedOn,
                )
                allowance += cycleIncome.allowancePayCents
                oneTimeIncome += cycleIncome.oneTimeIncomeCents
                fixedDeduction += cycleIncome.deductionCents
                oneTimeDeduction += cycleIncome.oneTimeDeductionCents
                fullCycleCount += 1
            }
            cursor = cycle.end.plusDays(1)
        }

        val monthlyRows = buildMonthlyRows(
            records = records,
            settings = settings,
            adjustments = adjustments,
            start = safeStart,
            end = safeEnd,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = generatedOn,
        )
        val expectedPay = (
            dayIncome +
                allowance +
                oneTimeIncome -
                fixedDeduction -
                oneTimeDeduction
            ).coerceAtLeast(0L)

        return WorkReport(
            start = safeStart,
            end = safeEnd,
            generatedOn = generatedOn,
            totalMinutes = summary.totalMinutes,
            regularMinutes = summary.regularMinutes,
            overtimeMinutes = summary.overtimeMinutes,
            workingDays = summary.workingDays,
            restDays = summary.restDays,
            leaveDays = summary.leaveDays,
            halfLeaveDays = summary.halfLeaveDays,
            dayIncomeCents = dayIncome,
            allowanceCents = allowance,
            oneTimeIncomeCents = oneTimeIncome,
            fixedDeductionCents = fixedDeduction,
            oneTimeDeductionCents = oneTimeDeduction,
            expectedPayCents = expectedPay,
            fullCycleCount = fullCycleCount,
            dailyRows = dailyRows,
            monthlyRows = monthlyRows,
        )
    }

    private fun buildMonthlyRows(
        records: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: Collection<IncomeAdjustment>,
        start: LocalDate,
        end: LocalDate,
        holidayPayMultipliers: Map<LocalDate, Int>,
        scheduledWorkdayOverrides: Map<LocalDate, Boolean>,
        asOf: LocalDate,
    ): List<ReportMonthRow> {
        // 与报告总计同口径：只有完整落在查询范围内的工资周期才计入津贴与扣款。
        val coveredCycles = mutableListOf<Pair<PayCycle, IncomeSummary>>()
        var cycleCursor = start
        while (!cycleCursor.isAfter(end)) {
            val cycle = settings.payCycleContaining(cycleCursor)
            if (!cycle.start.isBefore(start) && !cycle.end.isAfter(end)) {
                coveredCycles += cycle to WorkLedgerMath.calculateIncomeForSettings(
                    days = records,
                    settings = settings,
                    cycle = cycle,
                    adjustments = adjustments.toList(),
                    holidayPayMultipliers = holidayPayMultipliers,
                    scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                    asOf = asOf,
                )
            }
            cycleCursor = cycle.end.plusDays(1)
        }

        val rows = mutableListOf<ReportMonthRow>()
        // 阈值档下月汇总必须用整周期分配表，不能只用落在该月的片段。
        val allocationsByCycle = WorkLedgerMath.overtimeAllocationIndex(
            days = records,
            settings = settings,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
        val monthAllocation = WorkLedgerMath.mergedOvertimeAllocation(allocationsByCycle)
        var month = YearMonth.from(start)
        val lastMonth = YearMonth.from(end)
        while (!month.isAfter(lastMonth)) {
            val monthStart = maxOf(start, month.atDay(1))
            val monthEnd = minOf(end, month.atEndOfMonth())
            val monthDays = records.filter {
                !it.date.isBefore(monthStart) && !it.date.isAfter(monthEnd)
            }
            val monthSummary = WorkLedgerMath.summarize(
                days = monthDays,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
                allocation = monthAllocation,
            )
            val dayIncome = monthDays.sumOf { day ->
                val cycle = settings.payCycleContaining(day.date)
                val plannedDayCount = WorkLedgerMath.plannedDays(
                    start = cycle.start,
                    end = cycle.end,
                    workdays = settings.workdays,
                    scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                )
                val scheduledWorkday = scheduledWorkdayOverrides[day.date]
                    ?: (day.date.dayOfWeek in settings.workdays)
                val allocation = allocationsByCycle[cycle.start]
                WorkLedgerMath.calculateDayIncomeForSettings(
                    day = day,
                    settings = settings,
                    plannedDayCount = plannedDayCount,
                    holidayPayMultiplierBp = holidayPayMultipliers[day.date],
                    isScheduledWorkday = scheduledWorkday,
                    allocation = allocation?.forDate(day.date),
                    overtimeThresholdMinutes = allocation?.thresholdMinutes ?: 0,
                ).totalPayCents
            }
            val cycleExtras = coveredCycles.sumOf { (cycle, income) ->
                val overlapStart = maxOf(cycle.start, monthStart)
                val overlapEnd = minOf(cycle.end, monthEnd)
                if (overlapEnd.isBefore(overlapStart)) return@sumOf 0L
                val overlapDays = ChronoUnit.DAYS.between(
                    overlapStart,
                    overlapEnd,
                ).toInt() + 1
                val cycleDays = ChronoUnit.DAYS.between(
                    cycle.start,
                    cycle.end,
                ).toInt() + 1
                val allowance = prorateByDays(
                    income.allowancePayCents,
                    overlapDays,
                    cycleDays,
                )
                val deduction = prorateByDays(
                    income.deductionCents + income.customDeductionCents,
                    overlapDays,
                    cycleDays,
                )
                val oneTimeDeduction = prorateByDays(
                    income.oneTimeDeductionCents,
                    overlapDays,
                    cycleDays,
                )
                // 一次性收入按周期起始日归属月份，不随天数拆分。
                val oneTimeIncome = if (YearMonth.from(cycle.start) == month) {
                    income.oneTimeIncomeCents
                } else {
                    0L
                }
                allowance + oneTimeIncome - deduction - oneTimeDeduction
            }
            val monthIncome = (dayIncome + cycleExtras).coerceAtLeast(0L)
            rows += ReportMonthRow(
                month = month,
                totalMinutes = monthSummary.totalMinutes,
                workingDays = monthSummary.workingDays,
                leaveDays = monthSummary.leaveDays,
                estimatedIncomeCents = monthIncome,
            )
            month = month.plusMonths(1)
        }
        return rows
    }

    /** 按落在当前月份的天数分摊周期级金额，四舍五入到分。 */
    private fun prorateByDays(amountCents: Long, partDays: Int, wholeDays: Int): Long {
        if (amountCents <= 0L || partDays <= 0 || wholeDays <= 0) return 0L
        if (partDays >= wholeDays) return amountCents
        return BigDecimal.valueOf(amountCents)
            .multiply(BigDecimal.valueOf(partDays.toLong()))
            .divide(BigDecimal.valueOf(wholeDays.toLong()), 0, RoundingMode.HALF_UP)
            .toLong()
    }
}

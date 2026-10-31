package com.workledger.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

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

object ReportMath {
    fun build(
        records: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: Collection<IncomeAdjustment>,
        start: LocalDate,
        end: LocalDate,
        generatedOn: LocalDate = LocalDate.now(),
    ): WorkReport {
        val safeStart = if (end.isBefore(start)) end else start
        val safeEnd = if (end.isBefore(start)) start else end
        val recordsInRange = records
            .filter { !it.date.isBefore(safeStart) && !it.date.isAfter(safeEnd) }
            .sortedBy(WorkDay::date)
        val summary = WorkLedgerMath.summarize(
            days = recordsInRange,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
        )

        var dayIncome = 0L
        val dailyRows = recordsInRange.map { day ->
            val cycle = settings.payCycleContaining(day.date)
            val plannedDayCount = WorkLedgerMath.plannedDays(
                start = cycle.start,
                end = cycle.end,
                workdays = settings.workdays,
            )
            val income = WorkLedgerMath.calculateDayIncomeForSettings(
                day = day,
                settings = settings,
                plannedDayCount = plannedDayCount,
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
            records = recordsInRange,
            settings = settings,
            start = safeStart,
            end = safeEnd,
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
        start: LocalDate,
        end: LocalDate,
    ): List<ReportMonthRow> {
        val rows = mutableListOf<ReportMonthRow>()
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
            )
            val monthIncome = monthDays.sumOf { day ->
                val cycle = settings.payCycleContaining(day.date)
                val plannedDayCount = WorkLedgerMath.plannedDays(
                    start = cycle.start,
                    end = cycle.end,
                    workdays = settings.workdays,
                )
                WorkLedgerMath.calculateDayIncomeForSettings(
                    day = day,
                    settings = settings,
                    plannedDayCount = plannedDayCount,
                ).totalPayCents
            }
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
}

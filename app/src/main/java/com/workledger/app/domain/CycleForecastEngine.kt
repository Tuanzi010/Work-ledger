package com.workledger.app.domain

import java.time.LocalDate

object CycleForecastEngine {
    fun forecast(context: PlanningContext): CycleForecast {
        val cycle = context.cycle
        val actual = context.cycleRecords
        val holidayPayMultipliers =
            context.settings.holidayPayMultipliers(context.calendarOverrides)
        val workdayOverrides = context.incomeWorkdayOverrides
        val actualIncome = WorkLedgerMath.calculateIncomeForSettings(
            days = actual,
            settings = context.settings,
            cycle = cycle,
            adjustments = context.adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = workdayOverrides,
            // 已记部分只把今天之前（含今天）到期的指定日期补贴计入。
            asOf = context.today,
        )
        if (!context.settings.hasIncomeConfigured) {
            return CycleForecast(
                cycle = cycle,
                hasIncome = false,
                recordedPayCents = 0,
                projectedPayCents = null,
                recordedMinutes = actual.sumOf(WorkDay::totalMinutes),
                remainingPlannedDays = 0,
                remainingPlannedMinutes = 0,
                assumptions = listOf("配置收入后显示预测"),
            )
        }

        val remaining = mutableListOf<WorkDay>()
        var remainingDays = 0
        var remainingMinutes = 0
        var date = maxOf(context.today, cycle.start)
        while (!date.isAfter(cycle.end)) {
            if (!context.recordsByDate.containsKey(date)) {
                val resolved = CycleScheduleResolver.resolve(context, date)
                if (resolved.isPlannedWorkday) {
                    remainingDays += 1
                    remainingMinutes += resolved.plannedMinutes
                    remaining += WorkDay(
                        profileId = context.profile.id,
                        date = date,
                        status = DayStatus.WORKING,
                        shift = context.settings.defaultShift,
                        totalMinutes = resolved.plannedMinutes,
                        regularMinutes = resolved.plannedMinutes,
                        overtimeMinutes = 0,
                        shiftTemplateId = resolved.templateId,
                        createdAt = Long.MAX_VALUE,
                        updatedAt = Long.MAX_VALUE,
                    )
                } else if (resolved.status == DayStatus.LEAVE) {
                    remaining += WorkDay(
                        profileId = context.profile.id,
                        date = date,
                        status = DayStatus.LEAVE,
                        shift = context.settings.defaultShift,
                        totalMinutes = 0,
                        regularMinutes = 0,
                        overtimeMinutes = 0,
                        leaveType = resolved.leaveType,
                        leavePortion = resolved.leavePortion,
                        leavePaid = false,
                        createdAt = Long.MAX_VALUE,
                        updatedAt = Long.MAX_VALUE,
                    )
                }
            }
            date = date.plusDays(1)
        }

        val projected = WorkLedgerMath.calculateIncomeForSettings(
            days = actual + remaining.filter { it.date !in context.recordsByDate },
            settings = context.settings,
            cycle = cycle,
            adjustments = context.adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = workdayOverrides,
            // 预测按整个周期都结束来算，未到期的指定日期补贴一并计入。
            asOf = cycle.end,
        )
        return CycleForecast(
            cycle = cycle,
            hasIncome = true,
            recordedPayCents = actualIncome.expectedPayCents,
            projectedPayCents = projected.expectedPayCents,
            recordedMinutes = actual.sumOf(WorkDay::totalMinutes),
            remainingPlannedDays = remainingDays,
            remainingPlannedMinutes = remainingMinutes,
            assumptions = listOf(
                "按当前排班与收入设置推算",
                "不含个税社保",
            ),
        )
    }
}

package com.workledger.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * 桌面小组件的纯文本快照。实际 RemoteViews 和 Compose 预览共用同一套口径，
 * 避免两处各算一遍导致数字不一致。
 */
data class WidgetSnapshot(
    val profileName: String,
    val todayStatus: String,
    val weekSummary: String,
    val hint: String,
    val targetLabel: String? = null,
    val targetProgress: Int = 0,
) {
    companion object {
        /**
         * 应用锁启用时桌面小组件只显示这个快照。
         *
         * FLAG_SECURE 只作用于 App 窗口，桌面小组件和锁屏小组件都不受它保护，
         * 所以开启应用锁后仍然直接显示工时、出勤和目标进度等于把锁旁路掉。
         * 这里不返回任何工时或收入数字，点击仍可进入 App 走正常解锁流程。
         */
        fun locked(profileName: String): WidgetSnapshot = WidgetSnapshot(
            profileName = profileName,
            todayStatus = "已锁定",
            weekSummary = "解锁后查看工时",
            hint = "轻触解锁",
            targetLabel = null,
            targetProgress = 0,
        )

        fun build(
            today: LocalDate,
            records: List<WorkDay>,
            settings: UserSettings,
            profileName: String,
            onboardingComplete: Boolean = true,
            monthRecords: List<WorkDay> = emptyList(),
            /** 工资周期内的全部记录；阈值档算额度对照必须靠它。 */
            cycleRecords: List<WorkDay> = emptyList(),
        ): WidgetSnapshot {
            if (!onboardingComplete) {
                return WidgetSnapshot(
                    profileName = profileName,
                    todayStatus = "打开记一笔完成设置",
                    weekSummary = "本地记录 · 无需账号",
                    hint = "轻触打开",
                )
            }

            val weekStart = if (settings.incomeMode == IncomeMode.WEEKLY) {
                settings.payCycleContaining(today).start
            } else {
                today.minusDays(
                    (today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong(),
                )
            }
            val weekRecords = records.filter { record ->
                !record.date.isBefore(weekStart) && !record.date.isAfter(today)
            }
            val todayRecord = weekRecords.firstOrNull { it.date == today }
            val weekMinutes = weekRecords
                .filter { it.status == DayStatus.WORKING }
                .sumOf(WorkDay::totalMinutes)
            val workingDays = weekRecords.count {
                it.status == DayStatus.WORKING && it.totalMinutes > 0
            }
            val goalRange = settings.goalRangeContaining(today)
            val goalMinutes = monthRecords
                .filter { record ->
                    record.status == DayStatus.WORKING &&
                        goalRange.contains(record.date) &&
                        !record.date.isAfter(today)
                }
                .sumOf(WorkDay::totalMinutes)
            val targetMinutes = settings.monthlyTargetMinutes
            val targetProgress = if (targetMinutes > 0) {
                WorkLedgerMath.completionPercentage(
                    completed = goalMinutes.toLong(),
                    target = targetMinutes.toLong(),
                ).coerceIn(0, 100)
            } else {
                0
            }
            val targetLabel = if (targetMinutes > 0) {
                val prefix = when (settings.goalPeriodMode) {
                    GoalPeriodMode.NATURAL_MONTH -> "本月"
                    GoalPeriodMode.PAY_CYCLE -> "本周期"
                }
                "$prefix ${WorkLedgerMath.formatHoursWithUnit(goalMinutes)} / " +
                    "${WorkLedgerMath.formatHoursWithUnit(targetMinutes)} · " +
                    "$targetProgress%"
            } else {
                null
            }

            val todayText = when {
                todayRecord == null -> {
                    if (today.dayOfWeek in settings.workdays) {
                        "今天还没有记录"
                    } else {
                        "今天休息，未记录"
                    }
                }

                todayRecord.status == DayStatus.WORKING ->
                    "今天 ${WorkLedgerMath.formatHoursWithUnit(todayRecord.totalMinutes)}"

                todayRecord.status == DayStatus.REST -> "今天休息"
                else -> "今天${todayRecord.leaveType?.label ?: "请假"}"
            }
            val hint = if (todayRecord == null) {
                "点“记一笔”补上今天的工时"
            } else {
                "已记录，轻触查看或修改"
            }
            // 阈值档下「本周工时」是总工时，但用户真正关心的是还剩多少额度，
            // 桌面与 App 内数字必须对得上，所以这里补一行额度对照。
            val thresholdNote = if (
                settings.overtimeMode == OvertimeMode.CYCLE_THRESHOLD
            ) {
                val cycle = settings.payCycleContaining(today)
                val allocation = WorkLedgerMath.cycleOvertimeAllocation(
                    days = cycleRecords.ifEmpty { records },
                    settings = settings,
                    cycle = cycle,
                    asOf = today,
                )
                allocation?.takeIf { it.thresholdMinutes > 0 }?.let { resolved ->
                    "额度 ${WorkLedgerMath.formatHoursWithUnit(
                        resolved.poolConsumedMinutes,
                    )} / ${WorkLedgerMath.formatHoursWithUnit(resolved.thresholdMinutes)}"
                }
            } else {
                null
            }
            return WidgetSnapshot(
                profileName = profileName,
                todayStatus = todayText,
                weekSummary = buildString {
                    append("本周 ")
                    append(WorkLedgerMath.formatHoursWithUnit(weekMinutes))
                    append(" · 出勤 ")
                    append(workingDays)
                    append(" 天")
                    if (thresholdNote != null) {
                        append(" · ")
                        append(thresholdNote)
                    }
                },
                hint = hint,
                targetLabel = targetLabel,
                targetProgress = targetProgress,
            )
        }
    }
}

fun latestQuickRecordSource(
    records: List<WorkDay>,
    today: LocalDate,
): WorkDay? = records
    .asSequence()
    .filter { record ->
        record.status == DayStatus.WORKING &&
            record.totalMinutes > 0 &&
            !record.date.isAfter(today)
    }
    .maxByOrNull(WorkDay::date)

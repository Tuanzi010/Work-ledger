package com.workledger.app.domain

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * 桌面小组件的纯文本快照。实际 RemoteViews 和 Compose 预览共用同一套口径，
 * 避免两处各算一遍导致数字不一致。
 */
data class WidgetSnapshot(
    val profileName: String,
    val todayStatus: String,
    val weekSummary: String,
    val hint: String,
) {
    companion object {
        fun build(
            today: LocalDate,
            records: List<WorkDay>,
            settings: UserSettings,
            profileName: String,
            onboardingComplete: Boolean = true,
        ): WidgetSnapshot {
            if (!onboardingComplete) {
                return WidgetSnapshot(
                    profileName = profileName,
                    todayStatus = "打开记一笔完成设置",
                    weekSummary = "本地记录 · 无需账号",
                    hint = "轻触打开",
                )
            }

            val weekStart = today.minusDays(
                (today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong(),
            )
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
            return WidgetSnapshot(
                profileName = profileName,
                todayStatus = todayText,
                weekSummary = "本周 ${
                    WorkLedgerMath.formatHoursWithUnit(weekMinutes)
                } · 出勤 $workingDays 天",
                hint = hint,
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

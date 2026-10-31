package com.workledger.app.domain

import java.time.LocalDate

object WorkDayValidator {
    fun validate(
        draft: DayDraft,
        today: LocalDate,
        allowFuture: Boolean = false,
    ): String? {
        if (draft.date.isAfter(today) && !allowFuture) {
            return "未来日期还不能记录"
        }
        if (draft.totalMinutes !in 0..WorkLedgerMath.MAX_DAY_MINUTES) {
            return "单日工时必须在 0 到 24 小时之间"
        }
        if (draft.status == DayStatus.WORKING && draft.totalMinutes <= 0) {
            return "工作时长需大于 0；休息请切换状态"
        }
        val hasStart = draft.startMinuteOfDay != null
        val hasEnd = draft.endMinuteOfDay != null
        if (hasStart != hasEnd) {
            return "开始和结束时间需要同时填写"
        }
        if (hasStart) {
            if (draft.status != DayStatus.WORKING) {
                return "休息或请假不需要填写起止时间"
            }
            val timed = WorkLedgerMath.calculateTimedWork(
                startMinuteOfDay = draft.startMinuteOfDay ?: return "开始时间无效",
                endMinuteOfDay = draft.endMinuteOfDay ?: return "结束时间无效",
                breakMinutes = draft.breakMinutes ?: 0,
                timeRoundingMinutes = draft.timeRoundingMinutes ?: 1,
            ) ?: return "起止时间无效，休息时长需小于在岗时长"
            if (timed.roundedMinutes != draft.totalMinutes) {
                return "起止时间与总工时不一致，请重新计算"
            }
        }
        val overtime = draft.overtimeMinutes
        if (overtime != null && overtime !in 0..draft.totalMinutes) {
            return "加班时长不能超过总工时"
        }
        if (draft.note.length > 200) {
            return "备注最多 200 个字"
        }
        return null
    }
}

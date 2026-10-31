package com.workledger.app.ui

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import java.time.YearMonth

/**
 * 根页面顶栏只回答“现在看的是什么范围/状态”，不重复页面名。
 * 文案集中在这里，便于覆盖“今天有记录、跨月查看、未配置收入”等分支。
 */
internal object RootTopBarCopy {
    fun record(
        selectedMonth: YearMonth,
        today: YearMonth,
        todayRecord: WorkDay?,
    ): String {
        if (selectedMonth != today) {
            val todayPart = when (todayRecord?.status) {
                DayStatus.WORKING -> "今天已记 ${
                    WorkLedgerMath.formatHoursWithUnit(todayRecord.totalMinutes)
                }"

                DayStatus.REST -> "今天休息"
                DayStatus.LEAVE -> "今天请假"
                null -> "今天未记"
            }
            return "正在查看 ${selectedMonth.monthValue} 月 · $todayPart"
        }
        return when (todayRecord?.status) {
            DayStatus.WORKING -> "今天已记 ${
                WorkLedgerMath.formatHoursWithUnit(todayRecord.totalMinutes)
            } · ${todayRecord.shift.label}"

            DayStatus.REST -> "今天休息 · 已经记下"
            DayStatus.LEAVE -> "今天请假 · 已经记下"
            null -> "下班记一笔，月底自然有数"
        }
    }

    fun statistics(
        cycleLabel: String,
        modeLabel: String,
        hasIncome: Boolean,
    ): String = if (hasIncome) {
        "$cycleLabel · $modeLabel"
    } else {
        "还没有收入配置 · 去收入设置补充"
    }

    fun profile(profileCount: Int, profileName: String): String = if (profileCount > 1) {
        "$profileCount 份工作档案 · $profileName"
    } else {
        "当前工作：$profileName"
    }
}

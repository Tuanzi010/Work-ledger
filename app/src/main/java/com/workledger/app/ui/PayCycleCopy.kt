package com.workledger.app.ui

import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.PayCycle
import java.time.LocalDate
import java.time.YearMonth

/**
 * 工资周期文案的唯一出处。
 *
 * 周薪与其它模式的「周期」尺度不同：周薪是 7 天，其它是自然月或自定义月周期。
 * 同一屏里混用两套尺度会让用户误以为算错，所以范围文字集中在这里，
 * 由调用方按需选择「本周」还是「本周期」。
 */
internal object PayCycleCopy {
    /** 周期范围的短写法：同一年省略年份，跨年补年份。 */
    fun shortRange(cycle: PayCycle): String =
        if (cycle.start.year == cycle.end.year) {
            "${cycle.start.monthValue}/${cycle.start.dayOfMonth}" +
                "–${cycle.end.monthValue}/${cycle.end.dayOfMonth}"
        } else {
            "${cycle.start.year}/${cycle.start.monthValue}/${cycle.start.dayOfMonth}" +
                "–${cycle.end.year}/${cycle.end.monthValue}/${cycle.end.dayOfMonth}"
        }

    /**
     * 结算卡金额的标签。
     *
     * 周薪需要写出具体 7 天，否则用户无法从「本周期」推断范围；
     * 其它模式保持原文案，避免既有页面文字变动。
     */
    fun expectedPayLabel(mode: IncomeMode, cycle: PayCycle): String =
        if (mode == IncomeMode.WEEKLY) {
            "本周 ${shortRange(cycle)} 预计应发"
        } else {
            "本周期预计应发"
        }

    /**
     * 统计页顶部标签。
     *
     * 周薪同时给出「本周」和「本月覆盖多少个周期」，把两个尺度明确分开；
     * 其它模式保持工资周期的月标签。
     */
    fun statisticsLabel(
        mode: IncomeMode,
        month: YearMonth,
        currentCycle: PayCycle,
        cyclesInMonth: Int,
    ): String = if (mode == IncomeMode.WEEKLY) {
        "本周 ${shortRange(currentCycle)} · ${month.monthValue} 月共 $cyclesInMonth 个周期"
    } else {
        currentCycle.label
    }

    /**
     * 月份切换器下面那行。
     *
     * 周薪时顶栏已经写了「本周 …」，这里只补本月覆盖多少个周期，避免两行字一模一样；
     * 其它模式沿用工资周期标签。
     */
    fun monthSwitcherLabel(
        mode: IncomeMode,
        month: YearMonth,
        currentCycle: PayCycle,
        cyclesInMonth: Int,
    ): String = if (mode == IncomeMode.WEEKLY) {
        "${month.monthValue} 月共 $cyclesInMonth 个周期"
    } else {
        "工资周期 ${currentCycle.label}"
    }

    /** 自然月视图里，跨月周会被切段分摊，需要一句解释。 */
    fun crossMonthProrationHint(mode: IncomeMode): String? =
        if (mode == IncomeMode.WEEKLY) {
            "本月口径含跨月周分摊，与上方本周金额不同"
        } else {
            null
        }

    /** 目标卡副标题里的口径说明。 */
    fun goalScopeLabel(mode: IncomeMode, isNaturalMonth: Boolean): String? =
        if (mode == IncomeMode.WEEKLY && isNaturalMonth) "自然月口径" else null

    /**
     * 目标卡副标题。
     *
     * 周薪 + 自然月时，卡片标题已经是「本月目标」、月份切换器也已经写了月份，
     * 再叠「11月1日–11月30日 · 自然月口径」会把单行撑爆并截断，
     * 所以这里只保留「自然月 + 计划日 + 计划工时」三段。
     */
    fun goalSubtitle(
        mode: IncomeMode,
        isNaturalMonth: Boolean,
        periodLabel: String,
        plannedDays: Int,
        plannedHours: String,
    ): String = if (goalScopeLabel(mode, isNaturalMonth) != null) {
        "自然月 · $plannedDays 个计划日 · $plannedHours 计划"
    } else {
        "$periodLabel · $plannedDays 个计划日 · $plannedHours 计划"
    }

    /** 报表月汇总的分摊标注，仅周薪出现。 */
    fun prorationTag(mode: IncomeMode): String? =
        if (mode == IncomeMode.WEEKLY) "含跨月周分摊" else null

    /** 一次性收入、结算历史里用的周期标题。 */
    fun cycleTitle(mode: IncomeMode, cycle: PayCycle, weeklyIndex: Int? = null): String {
        if (mode != IncomeMode.WEEKLY) {
            return "${cycle.startMonth.year}年${cycle.startMonth.monthValue}月工资周期"
        }
        val indexPart = weeklyIndex?.let { "第 $it 周 · " }.orEmpty()
        return "$indexPart${shortRange(cycle)}"
    }

    /** 把任意日期夹到目标月份内，避免跨月查看时锚点跑到别的月。 */
    fun anchorInMonth(month: YearMonth, date: LocalDate): LocalDate =
        month.atDay(date.dayOfMonth.coerceAtMost(month.lengthOfMonth()))

    /**
     * 收入设置里金额字段的单位后缀。
     *
     * 周薪下「周期」就是 7 天，写「/ 周期」用户看不出是一周；
     * 其它模式保持原后缀，避免既有页面文字变动。
     */
    fun cycleUnitSuffix(mode: IncomeMode): String =
        if (mode == IncomeMode.WEEKLY) "/ 周" else "/ 周期"

    /** 工时目标的单位后缀，与金额后缀保持同一口径。 */
    fun cycleHoursSuffix(mode: IncomeMode): String =
        if (mode == IncomeMode.WEEKLY) "小时 / 周" else "小时 / 周期"

    /** 固定津贴的副标题，周薪下点明按周计算。 */
    fun fixedAllowanceSubtitle(mode: IncomeMode): String =
        if (mode == IncomeMode.WEEKLY) "每周固定计入，需有出勤" else "每周期固定计入，需有出勤"

    /** 全勤奖的副标题，周薪下点明以整周判定。 */
    fun attendanceBonusSubtitle(mode: IncomeMode): String =
        if (mode == IncomeMode.WEEKLY) {
            "整周全勤且无请假时计入"
        } else {
            "周期内全勤且无请假时计入"
        }

    /** 固定扣款的副标题。 */
    fun deductionSubtitle(mode: IncomeMode): String =
        if (mode == IncomeMode.WEEKLY) "每周固定扣除，需有出勤" else "每周期固定扣除，需有出勤"
}

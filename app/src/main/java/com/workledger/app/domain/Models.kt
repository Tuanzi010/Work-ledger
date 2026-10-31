package com.workledger.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class DayStatus(val label: String) {
    WORKING("上班"),
    REST("休息"),
    LEAVE("请假"),
}

enum class LeaveType(val label: String) {
    ANNUAL("年假"),
    SICK("病假"),
    PERSONAL("事假"),
    COMP_TIME("调休"),
}

enum class LeavePortion(
    val label: String,
    val fractionBasisPoints: Int,
) {
    FULL("全天", 10_000),
    MORNING("上午半天", 5_000),
    AFTERNOON("下午半天", 5_000),
}

enum class ShiftType(val label: String) {
    DAY("白班"),
    NIGHT("夜班"),
}

enum class TimeEntryMode(val label: String) {
    DURATION("总时长"),
    CLOCK("起止时间"),
}

enum class DayEditorPresentation(val label: String) {
    HALF("半屏"),
    FULL("全屏"),
}

enum class IncomeMode(val label: String) {
    HOURLY("时薪"),
    MONTHLY("月薪"),
}

enum class IncomeAdjustmentType(
    val label: String,
    val isDeduction: Boolean,
) {
    BONUS("奖金", false),
    ALLOWANCE("补贴", false),
    BACK_PAY("补发", false),
    DEDUCTION("扣款", true),
}

/** 仅归入一个工资周期的一次性收入或扣款。 */
data class IncomeAdjustment(
    val id: Long = 0,
    val profileId: String = DEFAULT_PROFILE_ID,
    val cycleStart: LocalDate,
    val cycleEnd: LocalDate,
    val type: IncomeAdjustmentType,
    val amountCents: Long,
    val note: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

/**
 * 全勤奖是否命中。即使奖金金额为 0，也保留原因，统计页可以解释为什么没有计入。
 */
enum class AttendanceBonusStatus(val label: String) {
    HIT("已计入"),
    NO_ATTENDANCE("本周期没有出勤"),
    LEAVE_PRESENT("本周期有请假，未计入"),
    NOT_CONFIGURED("未设置全勤奖"),
}

const val DEFAULT_PROFILE_ID = "default"

/**
 * 一份独立的工作档案。收入、工资周期、目标、班次模板和工时记录都按档案隔离。
 */
data class WorkProfile(
    val id: String = DEFAULT_PROFILE_ID,
    val name: String = "我的工作",
    val colorKey: ShiftColorKey = ShiftColorKey.BLUE,
    val sortOrder: Int = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

data class PayCycle(
    val startMonth: YearMonth,
    val start: LocalDate,
    val end: LocalDate,
) {
    val label: String
        get() = "${start.monthValue}月${start.dayOfMonth}日 – " +
            "${end.monthValue}月${end.dayOfMonth}日"

    fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(end)

    companion object {
        const val MIN_DAY = 1
        const val MAX_DAY = 31

        fun forMonth(
            month: YearMonth,
            startDay: Int,
            endDay: Int,
        ): PayCycle {
            val safeStartDay = startDay.coerceIn(MIN_DAY, MAX_DAY)
            val safeEndDay = endDay.coerceIn(MIN_DAY, MAX_DAY)
            val start = month.atDay(safeStartDay.coerceAtMost(month.lengthOfMonth()))
            val crossesMonth = safeEndDay < safeStartDay
            val endMonth = if (crossesMonth) month.plusMonths(1) else month
            val configuredEnd = endMonth.atDay(
                safeEndDay.coerceAtMost(endMonth.lengthOfMonth()),
            )
            val nextStartCandidate = month.plusMonths(1)
            val nextStart = nextStartCandidate.atDay(
                safeStartDay.coerceAtMost(nextStartCandidate.lengthOfMonth()),
            )
            // A day such as the 31st collapses to month-end in short months.
            // End the previous cycle one day earlier to avoid counting it twice.
            val end = if (crossesMonth && !nextStart.isAfter(configuredEnd)) {
                nextStart.minusDays(1)
            } else {
                configuredEnd
            }
            return PayCycle(startMonth = month, start = start, end = end)
        }

        fun containing(
            date: LocalDate,
            startDay: Int,
            endDay: Int,
        ): PayCycle {
            val month = YearMonth.from(date)
            val candidates = listOf(month, month.minusMonths(1), month.plusMonths(1))
                .map { candidate -> forMonth(candidate, startDay, endDay) }
            return candidates.firstOrNull { it.contains(date) }
                ?: forMonth(month, startDay, endDay)
        }
    }
}

data class WorkDay(
    val id: Long = 0,
    val profileId: String = DEFAULT_PROFILE_ID,
    val date: LocalDate,
    val status: DayStatus,
    val shift: ShiftType,
    val totalMinutes: Int,
    val regularMinutes: Int?,
    val overtimeMinutes: Int?,
    val startMinuteOfDay: Int? = null,
    val endMinuteOfDay: Int? = null,
    val breakMinutes: Int? = null,
    val timeRoundingMinutes: Int? = null,
    val shiftTemplateId: String? = null,
    val shiftTemplateName: String? = null,
    val shiftShortLabel: String? = null,
    val shiftColorKey: ShiftColorKey? = null,
    val leaveType: LeaveType? = null,
    val leavePortion: LeavePortion = LeavePortion.FULL,
    val leavePaid: Boolean = false,
    val note: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
) {
    val hasClockTimes: Boolean
        get() = startMinuteOfDay != null && endMinuteOfDay != null

    val timeEntryMode: TimeEntryMode
        get() = if (hasClockTimes) TimeEntryMode.CLOCK else TimeEntryMode.DURATION
}

data class DayDraft(
    val date: LocalDate,
    val status: DayStatus,
    val shift: ShiftType,
    val totalMinutes: Int,
    val overtimeMinutes: Int?,
    val note: String,
    val startMinuteOfDay: Int? = null,
    val endMinuteOfDay: Int? = null,
    val breakMinutes: Int? = null,
    val timeRoundingMinutes: Int? = null,
    val shiftTemplateId: String? = null,
    val shiftTemplateName: String? = null,
    val shiftShortLabel: String? = null,
    val shiftColorKey: ShiftColorKey? = null,
    val leaveType: LeaveType? = null,
    val leavePortion: LeavePortion = LeavePortion.FULL,
    val leavePaid: Boolean = false,
)

data class MonthSummary(
    val totalMinutes: Int = 0,
    val regularMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val workingDays: Int = 0,
    val restDays: Int = 0,
    val leaveDays: Int = 0,
    val halfLeaveDays: Int = 0,
)

data class MonthInsight(
    val month: YearMonth,
    val summary: MonthSummary,
    val income: IncomeSummary,
    val longestDay: WorkDay?,
    val scheduledMinutes: Int,
    val unscheduledMinutes: Int,
    val plannedDays: Int,
    val plannedMinutes: Int,
    val cycle: PayCycle? = null,
    val targetIncomeCents: Long = 0,
    val targetMinutes: Int = 0,
)

data class IncomeSummary(
    val regularMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val workdayOvertimeMinutes: Int = 0,
    val offdayOvertimeMinutes: Int = 0,
    val regularPayCents: Long = 0,
    val overtimePayCents: Long = 0,
    val workdayOvertimePayCents: Long = 0,
    val offdayOvertimePayCents: Long = 0,
    val fixedAllowanceCents: Long = 0,
    val attendanceBonusCents: Long = 0,
    val mealAllowanceCents: Long = 0,
    val transportAllowanceCents: Long = 0,
    val deductionCents: Long = 0,
    val paidLeaveMinutes: Int = 0,
    val leavePayCents: Long = 0,
    val oneTimeBonusCents: Long = 0,
    val oneTimeAllowanceCents: Long = 0,
    val backPayCents: Long = 0,
    val oneTimeDeductionCents: Long = 0,
    val oneTimeAdjustmentCount: Int = 0,
    val attendanceBonusStatus: AttendanceBonusStatus =
        AttendanceBonusStatus.NOT_CONFIGURED,
) {
    val totalPayCents: Long = regularPayCents + overtimePayCents + leavePayCents
    val allowancePayCents: Long =
        fixedAllowanceCents + attendanceBonusCents +
            mealAllowanceCents + transportAllowanceCents
    val oneTimeIncomeCents: Long =
        oneTimeBonusCents + oneTimeAllowanceCents + backPayCents
    val expectedPayCents: Long =
        (
            totalPayCents +
                allowancePayCents +
                oneTimeIncomeCents -
                deductionCents -
                oneTimeDeductionCents
            ).coerceAtLeast(0)
}

data class DayIncome(
    val regularMinutes: Int,
    val overtimeMinutes: Int,
    val overtimeMultiplierBp: Int,
    val regularPayCents: Long,
    val overtimePayCents: Long,
    val paidLeaveMinutes: Int = 0,
    val leavePayCents: Long = 0,
) {
    val totalPayCents: Long = regularPayCents + overtimePayCents + leavePayCents
}

data class TimedWorkCalculation(
    val spanMinutes: Int,
    val breakMinutes: Int,
    val netMinutes: Int,
    val roundedMinutes: Int,
    val crossesMidnight: Boolean,
) {
    val roundingDifferenceMinutes: Int
        get() = roundedMinutes - netMinutes
}

data class PreviousWorkDay(
    val requestedDate: LocalDate,
    val workDay: WorkDay?,
)

data class UserSettings(
    val onboardingComplete: Boolean = false,
    val standardMinutes: Int = 8 * 60,
    val workdays: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    ),
    val defaultShift: ShiftType = ShiftType.DAY,
    val incomeMode: IncomeMode = IncomeMode.HOURLY,
    val hourlyRateCents: Int = 0,
    val monthlySalaryCents: Int = 0,
    val workdayOvertimeMultiplierBp: Int = 150,
    val offdayOvertimeMultiplierBp: Int = 200,
    val fixedAllowanceCents: Int = 0,
    val attendanceBonusCents: Int = 0,
    val mealAllowanceCents: Int = 0,
    val transportAllowanceCents: Int = 0,
    val deductionCents: Int = 0,
    val monthlyIncomeTargetCents: Int = 0,
    val monthlyTargetMinutes: Int = 0,
    val payCycleStartDay: Int = 1,
    val payCycleEndDay: Int = 31,
    val defaultTimeEntryMode: TimeEntryMode = TimeEntryMode.DURATION,
    val timeRoundingMinutes: Int = 5,
    val dayEditorPresentation: DayEditorPresentation = DayEditorPresentation.HALF,
    val reduceMotion: Boolean = false,
    val liquidGlassEnabled: Boolean = false,
    val topBarBackgroundOpacityPercent: Int =
        SurfaceOpacity.DEFAULT_TOP_PERCENT,
    val bottomBarBackgroundOpacityPercent: Int =
        SurfaceOpacity.DEFAULT_BOTTOM_PERCENT,
    val sheetBackgroundOpacityPercent: Int =
        SurfaceOpacity.DEFAULT_SHEET_PERCENT,
    val liquidGlassIntensityPercent: Int =
        LiquidGlassIntensity.DEFAULT_PERCENT,
    val miuixExperimentalEnabled: Boolean = false,
    val endOfDayReminderEnabled: Boolean = false,
    val endOfDayReminderMinuteOfDay: Int = 18 * 60,
    val reminderWorkdaysOnly: Boolean = true,
    val monthEndReminderEnabled: Boolean = false,
    val backupReminderEnabled: Boolean = false,
    val backupReminderIntervalDays: Int = 30,
    val backupReminderAnchorEpochDay: Long? = null,
    val rotationSequence: List<String> = emptyList(),
    val rotationAnchorDate: LocalDate? = null,
) {
    val hasIncomeConfigured: Boolean
        get() = when (incomeMode) {
            IncomeMode.HOURLY -> hourlyRateCents > 0
            IncomeMode.MONTHLY -> monthlySalaryCents > 0
        }

    fun payCycleFor(month: YearMonth): PayCycle =
        PayCycle.forMonth(month, payCycleStartDay, payCycleEndDay)

    fun payCycleContaining(date: LocalDate): PayCycle =
        PayCycle.containing(date, payCycleStartDay, payCycleEndDay)
}

/** Controls the real base surface alpha of the top and bottom bars. */
object SurfaceOpacity {
    const val MIN_PERCENT = 0
    const val MAX_PERCENT = 100
    const val DEFAULT_TOP_PERCENT = 82
    const val DEFAULT_BOTTOM_PERCENT = 94
    const val DEFAULT_SHEET_PERCENT = 92

    fun normalize(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)
}

/**
 * Controls only the decorative cold tint, highlight, border and selection
 * overlay. It never changes the base bar surface alpha.
 */
object LiquidGlassIntensity {
    const val MIN_PERCENT = 0
    const val MAX_PERCENT = 100
    const val DEFAULT_PERCENT = 82

    fun normalize(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)
}

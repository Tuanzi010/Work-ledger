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
    DAILY("日薪"),
    MONTHLY("月薪"),
    WEEKLY("周薪"),
}

enum class GoalPeriodMode(val label: String) {
    NATURAL_MONTH("自然月"),
    PAY_CYCLE("工资周期");

    companion object {
        fun fromStored(value: String?): GoalPeriodMode =
            values().firstOrNull { it.name == value } ?: NATURAL_MONTH
    }
}

/**
 * 加班口径：决定「哪些工时算加班」。
 *
 * v1.2.6 只新增入口与设置，阈值档与手动档先只保存、不参与计算，
 * 计算仍走 [WorkLedgerMath.effectiveOvertimeMinutes] 的现有逻辑。
 */
enum class OvertimeMode(val label: String) {
    FOLLOW_STANDARD("跟随工时"),
    CYCLE_THRESHOLD("周期阈值"),
    MANUAL("纯手动");

    companion object {
        fun fromStored(value: String?): OvertimeMode =
            values().firstOrNull { it.name == value } ?: FOLLOW_STANDARD
    }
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

enum class CustomIncomeCadence(val label: String) {
    PAY_CYCLE("每个工资周期"),
    WORKDAY("每个出勤日"),
    ONE_TIME("仅一次"),
    DATE_LIST("指定日期"),
}

/** 收入设置中的周期型或一次性自定义津贴、扣款。 */
data class CustomIncomeRule(
    val id: String,
    val name: String,
    val type: IncomeAdjustmentType,
    val amountCents: Int,
    val cadence: CustomIncomeCadence,
    val targetCycleStart: LocalDate? = null,
    val enabled: Boolean = true,
    /** 仅 [CustomIncomeCadence.DATE_LIST] 使用；按日期升序、已去重。 */
    val dates: List<LocalDate> = emptyList(),
    /** 为 true 时按「几号」每月重复，年份不参与匹配。 */
    val repeatMonthly: Boolean = false,
)

/** 当前工资周期实际计入的一条自定义津贴或扣款。 */
data class CustomIncomeAmount(
    val ruleId: String,
    val name: String,
    val type: IncomeAdjustmentType,
    val cadence: CustomIncomeCadence,
    val amountCents: Long,
    /** 已到账天数，仅 [CustomIncomeCadence.DATE_LIST] 有意义。 */
    val matchedDays: Int = 0,
    /** 待到账天数，不计入 [amountCents]。 */
    val pendingDays: Int = 0,
    /** 待到账金额，不计入 [amountCents]。 */
    val pendingAmountCents: Long = 0L,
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
        get() = if (start.year == end.year) {
            "${start.monthValue}月${start.dayOfMonth}日 – " +
                "${end.monthValue}月${end.dayOfMonth}日"
        } else {
            "${start.year}年${start.monthValue}月${start.dayOfMonth}日 – " +
                "${end.year}年${end.monthValue}月${end.dayOfMonth}日"
        }

    fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(end)

    companion object {
        const val MIN_DAY = 1
        const val MAX_DAY = 31

        fun forMonth(
            month: YearMonth,
            startDay: Int,
            endDay: Int,
        ): PayCycle = MonthlyPayCycleSchedule(startDay, endDay)
            .cycleForMonth(month)

        fun containing(
            date: LocalDate,
            startDay: Int,
            endDay: Int,
        ): PayCycle = MonthlyPayCycleSchedule(startDay, endDay)
            .cycleContaining(date)

        fun explicitRange(
            startMonth: YearMonth,
            start: LocalDate,
            end: LocalDate,
        ): PayCycle = PayCycle(
            startMonth = startMonth,
            start = start,
            end = end,
        )
    }
}

/** Explicit date range used by income and work-hour target progress. */
data class GoalRange(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val mode: GoalPeriodMode,
) {
    val title: String
        get() = when (mode) {
            GoalPeriodMode.NATURAL_MONTH -> "本月目标"
            GoalPeriodMode.PAY_CYCLE -> "本工资周期目标"
        }

    val performanceTitle: String
        get() = when (mode) {
            GoalPeriodMode.NATURAL_MONTH -> "本月表现"
            GoalPeriodMode.PAY_CYCLE -> "本工资周期表现"
        }

    val periodLabel: String
        get() = if (startDate.year == endDate.year) {
            "${startDate.monthValue}月${startDate.dayOfMonth}日–" +
                "${endDate.monthValue}月${endDate.dayOfMonth}日"
        } else {
            "${startDate.year}年${startDate.monthValue}月${startDate.dayOfMonth}日–" +
                "${endDate.year}年${endDate.monthValue}月${endDate.dayOfMonth}日"
        }

    fun contains(date: LocalDate): Boolean =
        !date.isBefore(startDate) && !date.isAfter(endDate)

    companion object {
        fun naturalMonth(month: YearMonth): GoalRange = GoalRange(
            startDate = month.atDay(1),
            endDate = month.atEndOfMonth(),
            mode = GoalPeriodMode.NATURAL_MONTH,
        )

        fun payCycle(cycle: PayCycle): GoalRange = GoalRange(
            startDate = cycle.start,
            endDate = cycle.end,
            mode = GoalPeriodMode.PAY_CYCLE,
        )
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

/**
 * 周期级加班分配结果（v1.2.7）。
 *
 * [days] 是每条记录的 `(regularMinutes, overtimeMinutes)`；不在表里的日期
 * 表示它不参与池子（节假日、默认不进池的休息日、尚未发生的未来记录），
 * 由调用方按现有单日逻辑处理。
 *
 * [thresholdMinutes] 是分配时用的阈值，0 表示不涉及阈值（手动档）。
 * 金额计算用同一个阈值推算时薪，避免「池子」和「单价」出现两套口径。
 */
data class OvertimeAllocation(
    val thresholdMinutes: Int,
    val days: Map<LocalDate, Pair<Int, Int>>,
    /** 真正从池子里拿走的 regular 合计；手填加班的记录不计入。 */
    val poolConsumedMinutes: Int = 0,
) {
    fun forDate(date: LocalDate): Pair<Int, Int>? = days[date]

    /** 池子剩余额度，编辑页用它估算草稿当天能拿多少 regular。 */
    val poolRemainingMinutes: Int
        get() = (thresholdMinutes - poolConsumedMinutes).coerceAtLeast(0)
}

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
    val goalRange: GoalRange = GoalRange.naturalMonth(month),
)

data class IncomeSummary(
    val regularMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val workdayOvertimeMinutes: Int = 0,
    val offdayOvertimeMinutes: Int = 0,
    val holidayOvertimeMinutes: Int = 0,
    val regularPayCents: Long = 0,
    val overtimePayCents: Long = 0,
    val workdayOvertimePayCents: Long = 0,
    val offdayOvertimePayCents: Long = 0,
    val holidayOvertimePayCents: Long = 0,
    val fixedAllowanceCents: Long = 0,
    val attendanceBonusCents: Long = 0,
    val mealAllowanceCents: Long = 0,
    val transportAllowanceCents: Long = 0,
    val deductionCents: Long = 0,
    val customAllowanceCents: Long = 0,
    val customDeductionCents: Long = 0,
    val customIncomeAmounts: List<CustomIncomeAmount> = emptyList(),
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
            mealAllowanceCents + transportAllowanceCents + customAllowanceCents
    val oneTimeIncomeCents: Long =
        oneTimeBonusCents + oneTimeAllowanceCents + backPayCents
    val expectedPayCents: Long =
        (
            totalPayCents +
                allowancePayCents +
                oneTimeIncomeCents -
                deductionCents -
                customDeductionCents -
                oneTimeDeductionCents
            ).coerceAtLeast(0)
}

data class DayIncome(
    val regularMinutes: Int,
    val overtimeMinutes: Int,
    val overtimeMultiplierBp: Int,
    val regularPayCents: Long,
    val overtimePayCents: Long,
    val overtimeHourlyRateCents: Int? = null,
    val paidLeaveMinutes: Int = 0,
    val leavePayCents: Long = 0,
    val holidayPay: Boolean = false,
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

/**
 * User-selected holiday pay dates. Holiday dates are deliberately explicit:
 * the official catalog describes holiday ranges, not which day is statutory.
 */
data class HolidayPaySettings(
    val enabled: Boolean = false,
    val multiplierBp: Int = DEFAULT_MULTIPLIER_BP,
    val dates: Set<LocalDate> = emptySet(),
) {
    fun effectiveMultiplier(
        date: LocalDate,
        override: CalendarOverride? = null,
    ): Int? {
        if (!enabled || date !in dates) return null
        // A custom "make-up work" mark explicitly turns the day back into a
        // normal workday and wins over the holiday pay selection.
        if (override?.type?.forcesWorkday == true) return null
        return multiplierBp.coerceIn(MIN_MULTIPLIER_BP, MAX_MULTIPLIER_BP)
    }

    companion object {
        const val DEFAULT_MULTIPLIER_BP = 300
        const val MIN_MULTIPLIER_BP = 100
        const val MAX_MULTIPLIER_BP = 1000
        const val MAX_DATES = 750
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromStored(value: String?): ThemeMode =
            values().firstOrNull { it.name == value } ?: SYSTEM
    }
}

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
    val dailySalaryCents: Int = 0,
    val monthlySalaryCents: Int = 0,
    val weeklySalaryCents: Int = 0,
    val weekStartsOn: DayOfWeek = DayOfWeek.MONDAY,
    val workdayOvertimeMultiplierBp: Int = 150,
    val offdayOvertimeMultiplierBp: Int = 200,
    val workdayOvertimeHourlyRateCents: Int = 0,
    val offdayOvertimeHourlyRateCents: Int = 0,
    /**
     * 分班次工价总开关（v1.2.8）。关闭时班次工价一律不参与计算。
     * 仅在 [IncomeMode.HOURLY] 下有意义。
     */
    val splitShiftRatesEnabled: Boolean = false,
    /** 白班时薪（分）；0 或留空表示沿用 [hourlyRateCents]。 */
    val dayShiftHourlyRateCents: Int = 0,
    /** 夜班时薪（分）；0 或留空表示沿用 [hourlyRateCents]。 */
    val nightShiftHourlyRateCents: Int = 0,
    /**
     * 加班口径。v1.2.6 只保存用户的选择，金额计算仍按「跟随工时」执行。
     */
    val overtimeMode: OvertimeMode = OvertimeMode.FOLLOW_STANDARD,
    /**
     * 周期阈值分钟数；0 表示按「计划工作日 × 标准工时」自动推算。
     * 仅在 [OvertimeMode.CYCLE_THRESHOLD] 下有意义。
     */
    val overtimeCycleThresholdMinutes: Int = 0,
    /** 周期阈值口径下，休息日工时是否计入阈值池。 */
    val overtimeRestDaysCountTowardThreshold: Boolean = false,
    val holidayPay: HolidayPaySettings = HolidayPaySettings(),
    val fixedAllowanceCents: Int = 0,
    val attendanceBonusCents: Int = 0,
    val mealAllowanceCents: Int = 0,
    val transportAllowanceCents: Int = 0,
    val deductionCents: Int = 0,
    val customIncomeRules: List<CustomIncomeRule> = emptyList(),
    val monthlyIncomeTargetCents: Int = 0,
    val monthlyTargetMinutes: Int = 0,
    val goalPeriodMode: GoalPeriodMode = GoalPeriodMode.NATURAL_MONTH,
    val payCycleStartDay: Int = 1,
    val payCycleEndDay: Int = 31,
    val defaultTimeEntryMode: TimeEntryMode = TimeEntryMode.DURATION,
    val timeRoundingMinutes: Int = 5,
    val dayEditorPresentation: DayEditorPresentation = DayEditorPresentation.HALF,
    val reduceMotion: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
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
    val recordTemplatesEnabled: Boolean = false,
    val shiftTemplateApplyEnabled: Boolean = false,
    val endOfDayReminderEnabled: Boolean = false,
    val endOfDayReminderMinuteOfDay: Int = 18 * 60,
    val reminderWorkdaysOnly: Boolean = true,
    val monthEndReminderEnabled: Boolean = false,
    val backupReminderEnabled: Boolean = false,
    val backupReminderIntervalDays: Int = 30,
    val backupReminderAnchorEpochDay: Long? = null,
    val rotationSequence: List<String> = emptyList(),
    val rotationAnchorDate: LocalDate? = null,
    val payrollSettlements: List<PayrollSettlement> = emptyList(),
    val recordTemplates: List<RecordTemplate> = emptyList(),
    val autoBackupEnabled: Boolean = false,
    val autoBackupDirectoryUri: String = "",
    val autoBackupIntervalDays: Int = 7,
    val autoBackupRetentionCount: Int = 7,
    val autoBackupLastSuccessEpochMillis: Long? = null,
    val autoBackupLastError: String = "",
) {
    val hasIncomeConfigured: Boolean
        get() = when (incomeMode) {
            IncomeMode.HOURLY -> hourlyRateCents > 0
            IncomeMode.DAILY -> dailySalaryCents > 0
            IncomeMode.MONTHLY -> monthlySalaryCents > 0
            IncomeMode.WEEKLY -> weeklySalaryCents > 0
        }

    /** Returns the one payroll schedule used by all calculations. */
    fun payCycleSchedule(): PayCycleSchedule = when (incomeMode) {
        IncomeMode.WEEKLY -> WeeklyPayCycleSchedule(weekStartsOn)
        IncomeMode.HOURLY,
        IncomeMode.DAILY,
        IncomeMode.MONTHLY,
        -> MonthlyPayCycleSchedule(
            startDay = payCycleStartDay,
            endDay = payCycleEndDay,
        )
    }

    fun weeklyPayConfig(): WeeklyPayConfig = WeeklyPayConfig(
        weeklySalaryCents = weeklySalaryCents,
        weekStartsOn = weekStartsOn,
    )

    fun payCycleFor(month: YearMonth): PayCycle =
        payCycleSchedule().cycleForMonth(month)

    fun payCycleContaining(date: LocalDate): PayCycle =
        payCycleSchedule().cycleContaining(date)

    fun goalRangeFor(month: YearMonth): GoalRange = when (goalPeriodMode) {
        GoalPeriodMode.NATURAL_MONTH -> GoalRange.naturalMonth(month)
        GoalPeriodMode.PAY_CYCLE -> GoalRange.payCycle(payCycleFor(month))
    }

    fun goalRangeContaining(date: LocalDate): GoalRange = when (goalPeriodMode) {
        GoalPeriodMode.NATURAL_MONTH -> GoalRange.naturalMonth(YearMonth.from(date))
        GoalPeriodMode.PAY_CYCLE -> GoalRange.payCycle(payCycleContaining(date))
    }

    /** Resolve explicit holiday pay dates after applying custom calendar marks. */
    fun holidayPayMultipliers(
        overrides: Map<LocalDate, CalendarOverride> = emptyMap(),
    ): Map<LocalDate, Int> = holidayPay.dates.mapNotNull { date ->
        holidayPay.effectiveMultiplier(date, overrides[date])?.let { multiplier ->
            date to multiplier
        }
    }.toMap()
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

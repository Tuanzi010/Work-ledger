package com.workledger.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

object WorkLedgerMath {
    const val MINUTES_PER_HOUR = 60
    const val HALF_HOUR = 30
    const val MAX_DAY_MINUTES = 24 * MINUTES_PER_HOUR
    const val MAX_HOURLY_RATE_CENTS = 999_999
    const val MAX_MONEY_CENTS = 99_999_999
    const val MAX_TARGET_MINUTES = 31 * MAX_DAY_MINUTES
    const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
    val supportedTimeRounding = listOf(1, 5, 15, 30)

    fun snapToHalfHour(minutes: Int): Int {
        val snapped = ((minutes + HALF_HOUR / 2) / HALF_HOUR) * HALF_HOUR
        return snapped.coerceIn(0, MAX_DAY_MINUTES)
    }

    fun parseHoursToMinutes(input: String): Int? {
        val normalized = input.trim().replace(',', '.')
        if (normalized.isBlank()) return null
        val hours = normalized.toBigDecimalOrNull() ?: return null
        if (hours < BigDecimal.ZERO) return null
        val rawMinutes = hours
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
        if (rawMinutes > MAX_DAY_MINUTES) return null
        return snapToHalfHour(rawMinutes)
    }

    fun formatHours(minutes: Int): String {
        return BigDecimal(minutes)
            .divide(BigDecimal(MINUTES_PER_HOUR), 2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun formatHoursWithUnit(minutes: Int): String = "${formatHours(minutes)}h"

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val normalized = minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
        return String.format(
            Locale.ROOT,
            "%02d:%02d",
            normalized / MINUTES_PER_HOUR,
            normalized % MINUTES_PER_HOUR,
        )
    }

    fun minuteOfDay(hour: Int, minute: Int): Int? {
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * MINUTES_PER_HOUR + minute
    }

    fun roundDuration(minutes: Int, stepMinutes: Int): Int {
        val step = stepMinutes.coerceIn(1, MAX_DAY_MINUTES)
        if (step == 1) return minutes.coerceIn(0, MAX_DAY_MINUTES)
        val rounded = ((minutes + step / 2) / step) * step
        return rounded.coerceIn(0, MAX_DAY_MINUTES)
    }

    fun calculateTimedWork(
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        breakMinutes: Int,
        timeRoundingMinutes: Int,
    ): TimedWorkCalculation? {
        if (startMinuteOfDay !in 0 until MINUTES_PER_DAY) return null
        if (endMinuteOfDay !in 0 until MINUTES_PER_DAY) return null
        if (startMinuteOfDay == endMinuteOfDay) return null
        if (breakMinutes !in 0..MAX_DAY_MINUTES) return null
        if (timeRoundingMinutes !in supportedTimeRounding) return null

        val crossesMidnight = endMinuteOfDay < startMinuteOfDay
        val spanMinutes = if (crossesMidnight) {
            MINUTES_PER_DAY - startMinuteOfDay + endMinuteOfDay
        } else {
            endMinuteOfDay - startMinuteOfDay
        }
        val netMinutes = spanMinutes - breakMinutes
        if (netMinutes <= 0) return null

        return TimedWorkCalculation(
            spanMinutes = spanMinutes,
            breakMinutes = breakMinutes,
            netMinutes = netMinutes,
            roundedMinutes = roundDuration(netMinutes, timeRoundingMinutes),
            crossesMidnight = crossesMidnight,
        )
    }

    fun calculateTimedWork(day: WorkDay): TimedWorkCalculation? {
        val start = day.startMinuteOfDay ?: return null
        val end = day.endMinuteOfDay ?: return null
        return calculateTimedWork(
            startMinuteOfDay = start,
            endMinuteOfDay = end,
            breakMinutes = (day.breakMinutes ?: 0).coerceIn(0, MAX_DAY_MINUTES),
            timeRoundingMinutes = (day.timeRoundingMinutes ?: 1)
                .takeIf { it in supportedTimeRounding }
                ?: 1,
        )
    }

    fun parseMoneyToCents(
        input: String,
        maxCents: Int = MAX_MONEY_CENTS,
    ): Int? {
        val normalized = input
            .trim()
            .removePrefix("¥")
            .replace("，", "")
            .replace(",", "")
        if (normalized.isBlank()) return null
        val amount = normalized.toBigDecimalOrNull() ?: return null
        if (amount < BigDecimal.ZERO) return null
        val cents = amount
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
        if (cents > BigDecimal.valueOf(maxCents.toLong())) return null
        return cents.toInt()
    }

    fun parseYuanToCents(input: String): Int? =
        parseMoneyToCents(input, MAX_HOURLY_RATE_CENTS)

    fun parseTargetHoursToMinutes(input: String): Int? {
        val normalized = input.trim().replace(',', '.')
        if (normalized.isBlank()) return null
        val hours = normalized.toBigDecimalOrNull() ?: return null
        if (hours < BigDecimal.ZERO) return null
        val minutes = hours
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .setScale(0, RoundingMode.HALF_UP)
        if (minutes > BigDecimal.valueOf(MAX_TARGET_MINUTES.toLong())) return null
        return minutes.toInt()
    }

    fun formatHourlyRate(cents: Int): String {
        return BigDecimal.valueOf(cents.toLong(), 2)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun formatMoney(cents: Long): String {
        val formatter = DecimalFormat(
            "#,##0.00",
            DecimalFormatSymbols.getInstance(Locale.CHINA),
        )
        return "¥${formatter.format(BigDecimal.valueOf(cents, 2))}"
    }

    fun formatMultiplier(basisPoints: Int): String {
        return "${BigDecimal.valueOf(basisPoints.toLong(), 2)
            .stripTrailingZeros()
            .toPlainString()}×"
    }

    fun effectiveOvertimeMinutes(
        day: WorkDay,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>? = null,
    ): Int {
        if (day.status != DayStatus.WORKING) return 0
        val automaticOvertime = if (workdays != null && day.date.dayOfWeek !in workdays) {
            day.totalMinutes
        } else {
            maxOf(0, day.totalMinutes - standardMinutes)
        }
        return (day.overtimeMinutes ?: automaticOvertime)
            .coerceIn(0, day.totalMinutes)
    }

    fun summarize(
        days: Collection<WorkDay>,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>? = null,
    ): MonthSummary {
        var total = 0
        var regular = 0
        var overtime = 0
        var working = 0
        var rest = 0
        var leave = 0
        var halfLeave = 0

        days.forEach { day ->
            when (day.status) {
                DayStatus.WORKING -> {
                    working += 1
                    total += day.totalMinutes
                    val dayOvertime = effectiveOvertimeMinutes(day, standardMinutes, workdays)
                    overtime += dayOvertime
                    regular += (day.totalMinutes - dayOvertime).coerceAtLeast(0)
                }

                DayStatus.REST -> rest += 1
                DayStatus.LEAVE -> {
                    leave += 1
                    if (day.leavePortion != LeavePortion.FULL) {
                        halfLeave += 1
                    }
                }
            }
        }

        return MonthSummary(
            totalMinutes = total,
            regularMinutes = regular,
            overtimeMinutes = overtime,
            workingDays = working,
            restDays = rest,
            leaveDays = leave,
            halfLeaveDays = halfLeave,
        )
    }

    fun averageMinutesPerWorkingDay(summary: MonthSummary): Int {
        if (summary.workingDays == 0) return 0
        return (summary.totalMinutes.toDouble() / summary.workingDays).roundToInt()
    }

    fun overtimePercentage(summary: MonthSummary): Int {
        if (summary.totalMinutes == 0) return 0
        return (summary.overtimeMinutes * 100.0 / summary.totalMinutes).roundToInt()
    }

    fun completionPercentage(completedMinutes: Int, plannedMinutes: Int): Int {
        if (plannedMinutes <= 0 || completedMinutes <= 0) return 0
        return (completedMinutes * 100.0 / plannedMinutes).roundToInt()
    }

    fun completionPercentage(completed: Long, target: Long): Int {
        if (target <= 0 || completed <= 0) return 0
        return (completed.toDouble() * 100.0 / target).roundToInt()
    }

    fun plannedDays(
        start: LocalDate,
        end: LocalDate,
        workdays: Set<DayOfWeek>,
    ): Int {
        if (end.isBefore(start)) return 0
        var date = start
        var count = 0
        while (!date.isAfter(end)) {
            if (date.dayOfWeek in workdays) count += 1
            date = date.plusDays(1)
        }
        return count
    }

    fun derivedHourlyRateCents(
        settings: UserSettings,
        plannedDays: Int,
    ): Int {
        if (settings.incomeMode != IncomeMode.MONTHLY) {
            return settings.hourlyRateCents.coerceAtLeast(0)
        }
        if (plannedDays <= 0 || settings.standardMinutes <= 0) return 0
        return BigDecimal.valueOf(settings.monthlySalaryCents.toLong())
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .divide(
                BigDecimal.valueOf(plannedDays.toLong())
                    .multiply(BigDecimal.valueOf(settings.standardMinutes.toLong())),
                0,
                RoundingMode.HALF_UP,
            )
            .toLong()
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
    }

    fun monthlyDailyRateCents(
        settings: UserSettings,
        plannedDays: Int,
    ): Long {
        if (plannedDays <= 0) return 0
        return BigDecimal.valueOf(settings.monthlySalaryCents.toLong())
            .divide(BigDecimal.valueOf(plannedDays.toLong()), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    fun calculateDayIncome(
        day: WorkDay,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        hourlyRateCents: Int,
        workdayOvertimeMultiplierBp: Int,
        offdayOvertimeMultiplierBp: Int,
    ): DayIncome {
        if (day.status == DayStatus.LEAVE) {
            val paidMinutes = paidLeaveMinutes(
                day = day,
                standardMinutes = standardMinutes,
                workdays = workdays,
            )
            return DayIncome(
                regularMinutes = 0,
                overtimeMinutes = 0,
                overtimeMultiplierBp = 100,
                regularPayCents = 0,
                overtimePayCents = 0,
                paidLeaveMinutes = paidMinutes,
                leavePayCents = payForMinutes(
                    paidMinutes,
                    hourlyRateCents.coerceAtLeast(0),
                    100,
                ),
            )
        }
        if (day.status != DayStatus.WORKING) {
            return DayIncome(
                regularMinutes = 0,
                overtimeMinutes = 0,
                overtimeMultiplierBp = 100,
                regularPayCents = 0,
                overtimePayCents = 0,
            )
        }
        val overtime = effectiveOvertimeMinutes(day, standardMinutes, workdays)
        val regular = (day.totalMinutes - overtime).coerceAtLeast(0)
        val multiplier = if (day.date.dayOfWeek in workdays) {
            workdayOvertimeMultiplierBp
        } else {
            offdayOvertimeMultiplierBp
        }.coerceAtLeast(0)
        val rate = hourlyRateCents.coerceAtLeast(0)

        return DayIncome(
            regularMinutes = regular,
            overtimeMinutes = overtime,
            overtimeMultiplierBp = multiplier,
            regularPayCents = payForMinutes(regular, rate, 100),
            overtimePayCents = payForMinutes(overtime, rate, multiplier),
        )
    }

    fun calculateDayIncomeForSettings(
        day: WorkDay,
        settings: UserSettings,
        plannedDayCount: Int? = null,
    ): DayIncome {
        if (settings.incomeMode == IncomeMode.HOURLY) {
            return calculateDayIncome(
                day = day,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
                hourlyRateCents = settings.hourlyRateCents,
                workdayOvertimeMultiplierBp = settings.workdayOvertimeMultiplierBp,
                offdayOvertimeMultiplierBp = settings.offdayOvertimeMultiplierBp,
            )
        }
        if (day.status == DayStatus.LEAVE) {
            val cycle = settings.payCycleContaining(day.date)
            val cyclePlannedDays = plannedDayCount
                ?: plannedDays(cycle.start, cycle.end, settings.workdays)
            val paidMinutes = paidLeaveMinutes(
                day = day,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
            )
            val dailyRate = monthlyDailyRateCents(settings, cyclePlannedDays)
            val leavePay = if (paidMinutes > 0) {
                BigDecimal.valueOf(dailyRate)
                    .multiply(
                        BigDecimal.valueOf(
                            day.leavePortion.fractionBasisPoints.toLong(),
                        ),
                    )
                    .divide(BigDecimal.valueOf(10_000L), 0, RoundingMode.HALF_UP)
                    .toLong()
            } else {
                0L
            }
            return DayIncome(
                regularMinutes = 0,
                overtimeMinutes = 0,
                overtimeMultiplierBp = 100,
                regularPayCents = 0,
                overtimePayCents = 0,
                paidLeaveMinutes = paidMinutes,
                leavePayCents = leavePay,
            )
        }
        if (day.status != DayStatus.WORKING) {
            return DayIncome(
                regularMinutes = 0,
                overtimeMinutes = 0,
                overtimeMultiplierBp = 100,
                regularPayCents = 0,
                overtimePayCents = 0,
            )
        }

        val cycle = settings.payCycleContaining(day.date)
        val cyclePlannedDays = plannedDayCount
            ?: plannedDays(cycle.start, cycle.end, settings.workdays)
        val hourlyRate = derivedHourlyRateCents(settings, cyclePlannedDays)
        val overtime = effectiveOvertimeMinutes(
            day = day,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
        )
        val regular = (day.totalMinutes - overtime).coerceAtLeast(0)
        val multiplier = if (day.date.dayOfWeek in settings.workdays) {
            settings.workdayOvertimeMultiplierBp
        } else {
            settings.offdayOvertimeMultiplierBp
        }.coerceAtLeast(0)
        val dailyRate = monthlyDailyRateCents(settings, cyclePlannedDays)
        val basePay = if (
            day.date.dayOfWeek in settings.workdays &&
            settings.standardMinutes > 0
        ) {
            BigDecimal.valueOf(dailyRate)
                .multiply(BigDecimal.valueOf(regular.toLong()))
                .divide(
                    BigDecimal.valueOf(settings.standardMinutes.toLong()),
                    0,
                    RoundingMode.HALF_UP,
                )
                .toLong()
                .coerceAtMost(dailyRate)
        } else {
            0L
        }

        return DayIncome(
            regularMinutes = regular,
            overtimeMinutes = overtime,
            overtimeMultiplierBp = multiplier,
            regularPayCents = basePay,
            overtimePayCents = payForMinutes(overtime, hourlyRate, multiplier),
        )
    }

    fun calculateIncome(
        days: Collection<WorkDay>,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        hourlyRateCents: Int,
        workdayOvertimeMultiplierBp: Int,
        offdayOvertimeMultiplierBp: Int,
    ): IncomeSummary {
        var regularMinutes = 0
        var overtimeMinutes = 0
        var workdayOvertimeMinutes = 0
        var offdayOvertimeMinutes = 0
        var regularPayCents = 0L
        var overtimePayCents = 0L
        var workdayOvertimePayCents = 0L
        var offdayOvertimePayCents = 0L
        var paidLeaveMinutes = 0
        var leavePayCents = 0L

        days.forEach { day ->
            val income = calculateDayIncome(
                day = day,
                standardMinutes = standardMinutes,
                workdays = workdays,
                hourlyRateCents = hourlyRateCents,
                workdayOvertimeMultiplierBp = workdayOvertimeMultiplierBp,
                offdayOvertimeMultiplierBp = offdayOvertimeMultiplierBp,
            )
            if (day.status == DayStatus.LEAVE) {
                paidLeaveMinutes += income.paidLeaveMinutes
                leavePayCents += income.leavePayCents
                return@forEach
            }
            if (day.status != DayStatus.WORKING) return@forEach
            regularMinutes += income.regularMinutes
            overtimeMinutes += income.overtimeMinutes
            regularPayCents += income.regularPayCents
            overtimePayCents += income.overtimePayCents
            if (day.date.dayOfWeek in workdays) {
                workdayOvertimeMinutes += income.overtimeMinutes
                workdayOvertimePayCents += income.overtimePayCents
            } else {
                offdayOvertimeMinutes += income.overtimeMinutes
                offdayOvertimePayCents += income.overtimePayCents
            }
        }

        return IncomeSummary(
            regularMinutes = regularMinutes,
            overtimeMinutes = overtimeMinutes,
            workdayOvertimeMinutes = workdayOvertimeMinutes,
            offdayOvertimeMinutes = offdayOvertimeMinutes,
            regularPayCents = regularPayCents,
            overtimePayCents = overtimePayCents,
            workdayOvertimePayCents = workdayOvertimePayCents,
            offdayOvertimePayCents = offdayOvertimePayCents,
            paidLeaveMinutes = paidLeaveMinutes,
            leavePayCents = leavePayCents,
        )
    }

    fun calculateIncomeForSettings(
        days: Collection<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle,
        adjustments: List<IncomeAdjustment> = emptyList(),
    ): IncomeSummary {
        val periodDays = days.filter { cycle.contains(it.date) }
        val summary = summarize(
            days = periodDays,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
        )
        val cyclePlannedDays = plannedDays(
            start = cycle.start,
            end = cycle.end,
            workdays = settings.workdays,
        )
        var regularMinutes = 0
        var overtimeMinutes = 0
        var workdayOvertimeMinutes = 0
        var offdayOvertimeMinutes = 0
        var regularPayCents = 0L
        var overtimePayCents = 0L
        var workdayOvertimePayCents = 0L
        var offdayOvertimePayCents = 0L
        var paidLeaveMinutes = 0
        var leavePayCents = 0L

        periodDays.forEach { day ->
            val income = calculateDayIncomeForSettings(
                day = day,
                settings = settings,
                plannedDayCount = cyclePlannedDays,
            )
            if (day.status == DayStatus.LEAVE) {
                paidLeaveMinutes += income.paidLeaveMinutes
                leavePayCents += income.leavePayCents
                return@forEach
            }
            if (day.status != DayStatus.WORKING) return@forEach
            regularMinutes += income.regularMinutes
            overtimeMinutes += income.overtimeMinutes
            regularPayCents += income.regularPayCents
            overtimePayCents += income.overtimePayCents
            if (day.date.dayOfWeek in settings.workdays) {
                workdayOvertimeMinutes += income.overtimeMinutes
                workdayOvertimePayCents += income.overtimePayCents
            } else {
                offdayOvertimeMinutes += income.overtimeMinutes
                offdayOvertimePayCents += income.overtimePayCents
            }
        }

        val hasAttendance = summary.workingDays > 0
        val fixedAllowance = if (hasAttendance) {
            settings.fixedAllowanceCents.toLong().coerceAtLeast(0)
        } else {
            0L
        }
        val configuredAttendanceBonus =
            settings.attendanceBonusCents.toLong().coerceAtLeast(0)
        val attendanceBonusStatus = when {
            configuredAttendanceBonus <= 0 ->
                AttendanceBonusStatus.NOT_CONFIGURED
            !hasAttendance -> AttendanceBonusStatus.NO_ATTENDANCE
            summary.leaveDays > 0 -> AttendanceBonusStatus.LEAVE_PRESENT
            else -> AttendanceBonusStatus.HIT
        }
        val attendanceBonus = if (attendanceBonusStatus == AttendanceBonusStatus.HIT) {
            configuredAttendanceBonus
        } else {
            0L
        }
        val mealAllowance = if (hasAttendance) {
            settings.mealAllowanceCents.toLong().coerceAtLeast(0) *
                summary.workingDays
        } else {
            0L
        }
        val transportAllowance = if (hasAttendance) {
            settings.transportAllowanceCents.toLong().coerceAtLeast(0) *
                summary.workingDays
        } else {
            0L
        }
        val deduction = if (hasAttendance) {
            settings.deductionCents.toLong().coerceAtLeast(0)
        } else {
            0L
        }
        val periodAdjustments = adjustments.filter { adjustment ->
            adjustment.cycleStart == cycle.start &&
                adjustment.cycleEnd == cycle.end
        }
        fun adjustmentTotal(type: IncomeAdjustmentType): Long =
            periodAdjustments
                .filter { it.type == type }
                .sumOf { it.amountCents.coerceAtLeast(0L) }

        return IncomeSummary(
            regularMinutes = regularMinutes,
            overtimeMinutes = overtimeMinutes,
            workdayOvertimeMinutes = workdayOvertimeMinutes,
            offdayOvertimeMinutes = offdayOvertimeMinutes,
            regularPayCents = regularPayCents,
            overtimePayCents = overtimePayCents,
            workdayOvertimePayCents = workdayOvertimePayCents,
            offdayOvertimePayCents = offdayOvertimePayCents,
            fixedAllowanceCents = fixedAllowance,
            attendanceBonusCents = attendanceBonus,
            mealAllowanceCents = mealAllowance,
            transportAllowanceCents = transportAllowance,
            deductionCents = deduction,
            paidLeaveMinutes = paidLeaveMinutes,
            leavePayCents = leavePayCents,
            oneTimeBonusCents = adjustmentTotal(IncomeAdjustmentType.BONUS),
            oneTimeAllowanceCents =
                adjustmentTotal(IncomeAdjustmentType.ALLOWANCE),
            backPayCents = adjustmentTotal(IncomeAdjustmentType.BACK_PAY),
            oneTimeDeductionCents =
                adjustmentTotal(IncomeAdjustmentType.DEDUCTION),
            oneTimeAdjustmentCount = periodAdjustments.size,
            attendanceBonusStatus = attendanceBonusStatus,
        )
    }

    /**
     * 计薪请假只按计划工作日、请假比例和当日标准工时计入；非计划工作日请假不计薪。
     */
    fun paidLeaveMinutes(
        day: WorkDay,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
    ): Int {
        if (day.status != DayStatus.LEAVE || !day.leavePaid) return 0
        if (day.date.dayOfWeek !in workdays) return 0
        val safeStandardMinutes = standardMinutes.coerceIn(0, MAX_DAY_MINUTES)
        if (safeStandardMinutes <= 0) return 0
        val scaled = safeStandardMinutes.toLong() *
            day.leavePortion.fractionBasisPoints.toLong()
        return ((scaled + 5_000L) / 10_000L)
            .coerceIn(0L, MAX_DAY_MINUTES.toLong())
            .toInt()
    }

    private fun payForMinutes(
        minutes: Int,
        hourlyRateCents: Int,
        multiplierBp: Int,
    ): Long {
        if (minutes <= 0 || hourlyRateCents <= 0 || multiplierBp <= 0) return 0
        return BigDecimal.valueOf(minutes.toLong())
            .multiply(BigDecimal.valueOf(hourlyRateCents.toLong()))
            .multiply(BigDecimal.valueOf(multiplierBp.toLong()))
            .divide(BigDecimal.valueOf(6_000L), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    fun buildInsight(
        month: YearMonth,
        days: Collection<WorkDay>,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        hourlyRateCents: Int = 0,
        workdayOvertimeMultiplierBp: Int = 150,
        offdayOvertimeMultiplierBp: Int = 200,
        adjustments: List<IncomeAdjustment> = emptyList(),
    ): MonthInsight {
        return buildPeriodInsight(
            month = month,
            start = month.atDay(1),
            end = month.atEndOfMonth(),
            days = days,
            settings = UserSettings(
                standardMinutes = standardMinutes,
                workdays = workdays,
                hourlyRateCents = hourlyRateCents,
                workdayOvertimeMultiplierBp = workdayOvertimeMultiplierBp,
                offdayOvertimeMultiplierBp = offdayOvertimeMultiplierBp,
            ),
            adjustments = adjustments,
        )
    }

    fun buildInsight(
        month: YearMonth,
        days: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
    ): MonthInsight {
        val cycle = settings.payCycleFor(month)
        return buildPeriodInsight(
            month = month,
            start = cycle.start,
            end = cycle.end,
            days = days,
            settings = settings,
            cycle = cycle,
            adjustments = adjustments,
        )
    }

    fun buildMonthlyInsight(
        month: YearMonth,
        days: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
    ): MonthInsight {
        return buildPeriodInsight(
            month = month,
            start = month.atDay(1),
            end = month.atEndOfMonth(),
            days = days,
            settings = settings,
            adjustments = adjustments,
        )
    }

    fun buildPeriodInsight(
        month: YearMonth,
        start: LocalDate,
        end: LocalDate,
        days: Collection<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle? = null,
        adjustments: List<IncomeAdjustment> = emptyList(),
    ): MonthInsight {
        val periodDays = days.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
        val workingDays = periodDays.filter { it.status == DayStatus.WORKING }
        val plannedDays = plannedDays(
            start = start,
            end = end,
            workdays = settings.workdays,
        )
        val scheduledMinutes = workingDays
            .filter { it.date.dayOfWeek in settings.workdays }
            .sumOf(WorkDay::totalMinutes)
        val unscheduledMinutes = workingDays
            .filter { it.date.dayOfWeek !in settings.workdays }
            .sumOf(WorkDay::totalMinutes)
        val longestDay = workingDays.maxWithOrNull(
            compareBy<WorkDay> { it.totalMinutes }.thenBy { it.date },
        )
        val effectiveCycle = cycle
            ?: PayCycle(startMonth = month, start = start, end = end)

        return MonthInsight(
            month = month,
            summary = summarize(
                days = periodDays,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
            ),
            income = calculateIncomeForSettings(
                days = periodDays,
                settings = settings,
                cycle = effectiveCycle,
                adjustments = adjustments,
            ),
            longestDay = longestDay,
            scheduledMinutes = scheduledMinutes,
            unscheduledMinutes = unscheduledMinutes,
            plannedDays = plannedDays,
            plannedMinutes = plannedDays * settings.standardMinutes,
            cycle = effectiveCycle,
            targetIncomeCents = settings.monthlyIncomeTargetCents.toLong(),
            targetMinutes = settings.monthlyTargetMinutes,
        )
    }

    fun formatMonth(month: java.time.YearMonth): String {
        return String.format(Locale.CHINA, "%d年%d月", month.year, month.monthValue)
    }
}

package com.workledger.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.temporal.ChronoUnit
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

    /** Parses a duration without snapping to 30-minute increments. */
    fun parseDurationHoursToMinutes(input: String): Int? {
        val normalized = input.trim().replace(',', '.')
        if (normalized.isBlank()) return null
        val hours = normalized.toBigDecimalOrNull() ?: return null
        if (hours < BigDecimal.ZERO) return null
        val minutes = hours
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .setScale(0, RoundingMode.HALF_UP)
        if (minutes > BigDecimal.valueOf(MAX_DAY_MINUTES.toLong())) return null
        return minutes.toInt()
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

    fun parseMultiplierToBasisPoints(input: String): Int? {
        return parseMultiplierToBasisPoints(input, maxBasisPoints = 500)
    }

    /** Holiday multipliers may be configured above the normal 5x overtime cap. */
    fun parseHolidayMultiplierToBasisPoints(input: String): Int? {
        return parseMultiplierToBasisPoints(
            input = input,
            maxBasisPoints = HolidayPaySettings.MAX_MULTIPLIER_BP,
        )
    }

    private fun parseMultiplierToBasisPoints(
        input: String,
        maxBasisPoints: Int,
    ): Int? {
        val normalized = input
            .trim()
            .removeSuffix("×")
            .removeSuffix("x")
            .replace(',', '.')
        if (normalized.isBlank()) return null
        val multiplier = normalized.toBigDecimalOrNull() ?: return null
        val basisPoints = multiplier
            .movePointRight(2)
            .setScale(0, RoundingMode.HALF_UP)
        if (basisPoints < BigDecimal.valueOf(
                HolidayPaySettings.MIN_MULTIPLIER_BP.toLong(),
            )
        ) {
            return null
        }
        if (basisPoints > BigDecimal.valueOf(maxBasisPoints.toLong())) return null
        return basisPoints.toInt()
    }

    fun effectiveOvertimeMinutes(
        day: WorkDay,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>? = null,
        isScheduledWorkday: Boolean? = null,
    ): Int {
        if (day.status != DayStatus.WORKING) return 0
        val scheduled = isScheduledWorkday
            ?: workdays?.contains(day.date.dayOfWeek)
            ?: true
        val automaticOvertime = if (!scheduled) {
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
    ): Int = plannedDaysWithOverrides(
        start = start,
        end = end,
        workdays = workdays,
        scheduledWorkdayOverrides = emptyMap(),
    )

    fun plannedDays(
        start: LocalDate,
        end: LocalDate,
        workdays: Set<DayOfWeek>,
        scheduledWorkdayOverrides: Map<LocalDate, Boolean>,
    ): Int = plannedDaysWithOverrides(
        start = start,
        end = end,
        workdays = workdays,
        scheduledWorkdayOverrides = scheduledWorkdayOverrides,
    )

    private fun plannedDaysWithOverrides(
        start: LocalDate,
        end: LocalDate,
        workdays: Set<DayOfWeek>,
        scheduledWorkdayOverrides: Map<LocalDate, Boolean>,
    ): Int {
        if (end.isBefore(start)) return 0
        var date = start
        var count = 0
        while (!date.isAfter(end)) {
            val scheduled = scheduledWorkdayOverrides[date]
                ?: (date.dayOfWeek in workdays)
            if (scheduled) count += 1
            date = date.plusDays(1)
        }
        return count
    }

    fun derivedHourlyRateCents(
        settings: UserSettings,
        plannedDays: Int,
    ): Int = when (settings.incomeMode) {
        IncomeMode.HOURLY -> settings.hourlyRateCents.coerceAtLeast(0)
        IncomeMode.DAILY -> dailyDerivedHourlyRateCents(
            settings = settings,
        )
        IncomeMode.MONTHLY -> monthlyDerivedHourlyRateCents(settings, plannedDays)
        IncomeMode.WEEKLY -> weeklyDerivedHourlyRateCents(
            config = settings.weeklyPayConfig(),
            plannedDays = plannedDays,
            standardMinutes = settings.standardMinutes,
        )
    }

    /**
     * 日薪折算时薪：日薪 × 60 / 标准工时分钟。
     *
     * 日薪不随周期计划工作日数量变化，上满一天即为一天日薪。
     */
    fun dailyDerivedHourlyRateCents(settings: UserSettings): Int {
        if (settings.standardMinutes <= 0) return 0
        return BigDecimal.valueOf(settings.dailySalaryCents.coerceAtLeast(0).toLong())
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .divide(
                BigDecimal.valueOf(settings.standardMinutes.toLong()),
                0,
                RoundingMode.HALF_UP,
            )
            .toLong()
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
    }

    private fun monthlyDerivedHourlyRateCents(
        settings: UserSettings,
        plannedDays: Int,
    ): Int {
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
    ): Long = salaryDailyRateCents(
        salaryCents = settings.monthlySalaryCents,
        plannedDays = plannedDays,
    )

    private fun salaryDailyRateCents(
        settings: UserSettings,
        plannedDays: Int,
    ): Long = when (settings.incomeMode) {
        IncomeMode.DAILY -> settings.dailySalaryCents.coerceAtLeast(0).toLong()
        IncomeMode.MONTHLY -> monthlyDailyRateCents(settings, plannedDays)
        IncomeMode.WEEKLY -> weeklyDailyRateCents(
            settings.weeklyPayConfig(),
            plannedDays,
        )
        IncomeMode.HOURLY -> 0L
    }

    fun weeklyDailyRateCents(
        config: WeeklyPayConfig,
        plannedDays: Int,
    ): Long = salaryDailyRateCents(
        salaryCents = config.normalizedWeeklySalaryCents,
        plannedDays = plannedDays,
    )

    fun weeklyDerivedHourlyRateCents(
        config: WeeklyPayConfig,
        plannedDays: Int,
        standardMinutes: Int,
    ): Int {
        if (plannedDays <= 0 || standardMinutes <= 0) return 0
        return BigDecimal.valueOf(config.normalizedWeeklySalaryCents.toLong())
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .divide(
                BigDecimal.valueOf(plannedDays.toLong())
                    .multiply(BigDecimal.valueOf(standardMinutes.toLong())),
                0,
                RoundingMode.HALF_UP,
            )
            .toLong()
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
    }

    private fun salaryDailyRateCents(
        salaryCents: Int,
        plannedDays: Int,
    ): Long {
        if (plannedDays <= 0) return 0
        return BigDecimal.valueOf(salaryCents.coerceAtLeast(0).toLong())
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
        workdayOvertimeHourlyRateCents: Int = 0,
        offdayOvertimeHourlyRateCents: Int = 0,
        holidayPayMultiplierBp: Int? = null,
        isScheduledWorkday: Boolean = day.date.dayOfWeek in workdays,
    ): DayIncome {
        if (day.status == DayStatus.LEAVE) {
            val paidMinutes = paidLeaveMinutes(
                day = day,
                standardMinutes = standardMinutes,
                workdays = workdays,
                isScheduledWorkday = isScheduledWorkday,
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
        holidayPayMultiplierBp?.coerceIn(
            HolidayPaySettings.MIN_MULTIPLIER_BP,
            HolidayPaySettings.MAX_MULTIPLIER_BP,
        )?.let { holidayMultiplier ->
            val holidayMinutes = day.totalMinutes.coerceIn(0, MAX_DAY_MINUTES)
            return DayIncome(
                regularMinutes = 0,
                overtimeMinutes = holidayMinutes,
                overtimeMultiplierBp = holidayMultiplier,
                regularPayCents = 0,
                overtimePayCents = payForMinutes(
                    minutes = holidayMinutes,
                    hourlyRateCents = hourlyRateCents.coerceAtLeast(0),
                    multiplierBp = holidayMultiplier,
                ),
                holidayPay = true,
            )
        }
        val overtime = effectiveOvertimeMinutes(
            day = day,
            standardMinutes = standardMinutes,
            workdays = workdays,
            isScheduledWorkday = isScheduledWorkday,
        )
        val regular = (day.totalMinutes - overtime).coerceAtLeast(0)
        val isWorkday = isScheduledWorkday
        val multiplier = if (isWorkday) {
            workdayOvertimeMultiplierBp
        } else {
            offdayOvertimeMultiplierBp
        }.coerceAtLeast(0)
        val fixedOvertimeRate = if (isWorkday) {
            workdayOvertimeHourlyRateCents
        } else {
            offdayOvertimeHourlyRateCents
        }.coerceAtLeast(0)
        val rate = hourlyRateCents.coerceAtLeast(0)

        return DayIncome(
            regularMinutes = regular,
            overtimeMinutes = overtime,
            overtimeMultiplierBp = if (fixedOvertimeRate > 0) 100 else multiplier,
            regularPayCents = payForMinutes(regular, rate, 100),
            overtimePayCents = if (fixedOvertimeRate > 0) {
                payForMinutes(overtime, fixedOvertimeRate, 100)
            } else {
                payForMinutes(overtime, rate, multiplier)
            },
            overtimeHourlyRateCents =
                fixedOvertimeRate.takeIf { it > 0 },
        )
    }

    fun calculateDayIncomeForSettings(
        day: WorkDay,
        settings: UserSettings,
        plannedDayCount: Int? = null,
        holidayPayMultiplierBp: Int? =
            settings.holidayPay.effectiveMultiplier(day.date),
        isScheduledWorkday: Boolean? = null,
    ): DayIncome {
        val scheduled = isScheduledWorkday
            ?: (day.date.dayOfWeek in settings.workdays)
        if (settings.incomeMode == IncomeMode.HOURLY) {
            return calculateDayIncome(
                day = day,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
                hourlyRateCents = settings.hourlyRateCents,
                workdayOvertimeMultiplierBp = settings.workdayOvertimeMultiplierBp,
                offdayOvertimeMultiplierBp = settings.offdayOvertimeMultiplierBp,
                workdayOvertimeHourlyRateCents =
                    settings.workdayOvertimeHourlyRateCents,
                offdayOvertimeHourlyRateCents =
                    settings.offdayOvertimeHourlyRateCents,
                holidayPayMultiplierBp = holidayPayMultiplierBp,
                isScheduledWorkday = scheduled,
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
                isScheduledWorkday = scheduled,
            )
            val dailyRate = salaryDailyRateCents(settings, cyclePlannedDays)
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
        holidayPayMultiplierBp?.coerceIn(
            HolidayPaySettings.MIN_MULTIPLIER_BP,
            HolidayPaySettings.MAX_MULTIPLIER_BP,
        )?.let { holidayMultiplier ->
            val holidayMinutes = day.totalMinutes.coerceIn(0, MAX_DAY_MINUTES)
            return DayIncome(
                regularMinutes = 0,
                overtimeMinutes = holidayMinutes,
                overtimeMultiplierBp = holidayMultiplier,
                regularPayCents = 0,
                overtimePayCents = payForMinutes(
                    minutes = holidayMinutes,
                    hourlyRateCents = hourlyRate,
                    multiplierBp = holidayMultiplier,
                ),
                holidayPay = true,
            )
        }
        val overtime = effectiveOvertimeMinutes(
            day = day,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
            isScheduledWorkday = scheduled,
        )
        val regular = (day.totalMinutes - overtime).coerceAtLeast(0)
        val isWorkday = scheduled
        val multiplier = if (isWorkday) {
            settings.workdayOvertimeMultiplierBp
        } else {
            settings.offdayOvertimeMultiplierBp
        }.coerceAtLeast(0)
        val fixedOvertimeRate = if (isWorkday) {
            settings.workdayOvertimeHourlyRateCents
        } else {
            settings.offdayOvertimeHourlyRateCents
        }.coerceAtLeast(0)
        val dailyRate = salaryDailyRateCents(settings, cyclePlannedDays)
        val basePay = if (scheduled && settings.standardMinutes > 0) {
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
            overtimeMultiplierBp = if (fixedOvertimeRate > 0) 100 else multiplier,
            regularPayCents = basePay,
            overtimePayCents = if (fixedOvertimeRate > 0) {
                payForMinutes(overtime, fixedOvertimeRate, 100)
            } else {
                payForMinutes(overtime, hourlyRate, multiplier)
            },
            overtimeHourlyRateCents =
                fixedOvertimeRate.takeIf { it > 0 },
        )
    }

    /**
     * Weekly-pay evaluator shared by income settings, statistics, forecasts,
     * reports and closeouts. v1.2.0 exposes it as a first-class income mode.
     */
    fun calculateWeeklyPay(
        days: Collection<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle,
        config: WeeklyPayConfig,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): WeeklyPayCalculation {
        val plannedWorkdays = plannedDaysWithOverrides(
            start = cycle.start,
            end = cycle.end,
            workdays = settings.workdays,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
        val dailyRate = weeklyDailyRateCents(config, plannedWorkdays)
        val derivedHourlyRate = weeklyDerivedHourlyRateCents(
            config = config,
            plannedDays = plannedWorkdays,
            standardMinutes = settings.standardMinutes,
        )
        val salarySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = config.normalizedWeeklySalaryCents,
            weekStartsOn = config.weekStartsOn,
        )
        val income = calculateIncomeForSettings(
            days = days,
            settings = salarySettings,
            cycle = cycle,
            adjustments = adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
        return WeeklyPayCalculation(
            cycle = cycle,
            weeklySalaryCents = config.normalizedWeeklySalaryCents,
            plannedWorkdays = plannedWorkdays,
            dailyRateCents = dailyRate,
            derivedHourlyRateCents = derivedHourlyRate,
            income = income,
        )
    }
    fun calculateIncome(
        days: Collection<WorkDay>,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        hourlyRateCents: Int,
        workdayOvertimeMultiplierBp: Int,
        offdayOvertimeMultiplierBp: Int,
        holidayPayMultipliers: Map<LocalDate, Int> = emptyMap(),
    ): IncomeSummary {
        var regularMinutes = 0
        var overtimeMinutes = 0
        var workdayOvertimeMinutes = 0
        var offdayOvertimeMinutes = 0
        var holidayOvertimeMinutes = 0
        var regularPayCents = 0L
        var overtimePayCents = 0L
        var workdayOvertimePayCents = 0L
        var offdayOvertimePayCents = 0L
        var holidayOvertimePayCents = 0L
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
                holidayPayMultiplierBp = holidayPayMultipliers[day.date],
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
            if (income.holidayPay) {
                holidayOvertimeMinutes += income.overtimeMinutes
                holidayOvertimePayCents += income.overtimePayCents
            } else if (day.date.dayOfWeek in workdays) {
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
            holidayOvertimeMinutes = holidayOvertimeMinutes,
            regularPayCents = regularPayCents,
            overtimePayCents = overtimePayCents,
            workdayOvertimePayCents = workdayOvertimePayCents,
            offdayOvertimePayCents = offdayOvertimePayCents,
            holidayOvertimePayCents = holidayOvertimePayCents,
            paidLeaveMinutes = paidLeaveMinutes,
            leavePayCents = leavePayCents,
        )
    }

    fun calculateIncomeForSettings(
        days: Collection<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): IncomeSummary {
        if (settings.incomeMode == IncomeMode.WEEKLY) {
            return calculateWeeklyModeIncomeForRange(
                days = days,
                settings = settings,
                period = cycle,
                adjustments = adjustments,
                holidayPayMultipliers = holidayPayMultipliers,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                asOf = asOf,
            )
        }
        val periodDays = days.filter { cycle.contains(it.date) }
        val summary = summarize(
            days = periodDays,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
        )
        val cyclePlannedDays = plannedDaysWithOverrides(
            start = cycle.start,
            end = cycle.end,
            workdays = settings.workdays,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
        var regularMinutes = 0
        var overtimeMinutes = 0
        var workdayOvertimeMinutes = 0
        var offdayOvertimeMinutes = 0
        var holidayOvertimeMinutes = 0
        var regularPayCents = 0L
        var overtimePayCents = 0L
        var workdayOvertimePayCents = 0L
        var offdayOvertimePayCents = 0L
        var holidayOvertimePayCents = 0L
        var paidLeaveMinutes = 0
        var leavePayCents = 0L

        periodDays.forEach { day ->
            val scheduledWorkday = scheduledWorkdayOverrides[day.date]
                ?: (day.date.dayOfWeek in settings.workdays)
            val income = calculateDayIncomeForSettings(
                day = day,
                settings = settings,
                plannedDayCount = cyclePlannedDays,
                holidayPayMultiplierBp = holidayPayMultipliers[day.date],
                isScheduledWorkday = scheduledWorkday,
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
            if (income.holidayPay) {
                holidayOvertimeMinutes += income.overtimeMinutes
                holidayOvertimePayCents += income.overtimePayCents
            } else if (
                scheduledWorkdayOverrides[day.date]
                    ?: (day.date.dayOfWeek in settings.workdays)
            ) {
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
        val customIncomeAmounts = settings.customIncomeRules.mapNotNull { rule ->
            val match = dateListRuleMatch(rule, cycle, asOf)
            val amount = customIncomeRuleAmount(
                rule = rule,
                cycle = cycle,
                workingDays = summary.workingDays,
                asOf = asOf,
            )
            val pendingAmount = if (rule.cadence == CustomIncomeCadence.DATE_LIST) {
                rule.amountCents.toLong() * match.pendingDays
            } else {
                0L
            }
            if (amount <= 0 && pendingAmount <= 0) return@mapNotNull null
            run {
                CustomIncomeAmount(
                    ruleId = rule.id,
                    name = rule.name,
                    type = rule.type,
                    cadence = rule.cadence,
                    amountCents = amount,
                    matchedDays = match.arrivedDays,
                    pendingDays = match.pendingDays,
                    pendingAmountCents = pendingAmount,
                )
            }
        }
        val customAllowance = customIncomeAmounts
            .filterNot { it.type.isDeduction }
            .sumOf(CustomIncomeAmount::amountCents)
        val customDeduction = customIncomeAmounts
            .filter { it.type.isDeduction }
            .sumOf(CustomIncomeAmount::amountCents)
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
            holidayOvertimeMinutes = holidayOvertimeMinutes,
            regularPayCents = regularPayCents,
            overtimePayCents = overtimePayCents,
            workdayOvertimePayCents = workdayOvertimePayCents,
            offdayOvertimePayCents = offdayOvertimePayCents,
            holidayOvertimePayCents = holidayOvertimePayCents,
            fixedAllowanceCents = fixedAllowance,
            attendanceBonusCents = attendanceBonus,
            mealAllowanceCents = mealAllowance,
            transportAllowanceCents = transportAllowance,
            deductionCents = deduction,
            customAllowanceCents = customAllowance,
            customDeductionCents = customDeduction,
            customIncomeAmounts = customIncomeAmounts,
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
     * Aggregates weekly payroll without inventing a full week when the selected
     * range only contains part of it. Base pay is evaluated per recorded date;
     * cycle-level allowances are prorated across the seven calendar days so a
     * natural-month report and adjacent months add up without duplication.
     */
    private fun calculateWeeklyModeIncomeForRange(
        days: Collection<WorkDay>,
        settings: UserSettings,
        period: PayCycle,
        adjustments: List<IncomeAdjustment>,
        holidayPayMultipliers: Map<LocalDate, Int>,
        scheduledWorkdayOverrides: Map<LocalDate, Boolean>,
        asOf: LocalDate? = null,
    ): IncomeSummary {
        val periodDays = days.filter { period.contains(it.date) }
        val weeklySchedule = WeeklyPayCycleSchedule(settings.weekStartsOn)
        val weeks = weeklySchedule.cyclesOverlapping(period.start, period.end)
        var regularMinutes = 0
        var overtimeMinutes = 0
        var workdayOvertimeMinutes = 0
        var offdayOvertimeMinutes = 0
        var holidayOvertimeMinutes = 0
        var regularPayCents = 0L
        var overtimePayCents = 0L
        var workdayOvertimePayCents = 0L
        var offdayOvertimePayCents = 0L
        var holidayOvertimePayCents = 0L
        var paidLeaveMinutes = 0
        var leavePayCents = 0L
        var fixedAllowanceCents = 0L
        var attendanceBonusCents = 0L
        var mealAllowanceCents = 0L
        var transportAllowanceCents = 0L
        var deductionCents = 0L
        var oneTimeBonusCents = 0L
        var oneTimeAllowanceCents = 0L
        var backPayCents = 0L
        var oneTimeDeductionCents = 0L
        var oneTimeAdjustmentCount = 0
        var anyAttendance = false
        var anyLeave = false
        val customAmounts = mutableListOf<CustomIncomeAmount>()

        weeks.forEach weekLoop@ { week ->
            val weekRecords = days.filter { week.contains(it.date) }
            val segmentRecords = periodDays.filter { week.contains(it.date) }
            if (segmentRecords.isEmpty()) return@weekLoop
            val weekSummary = summarize(
                days = weekRecords,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
            )
            val segmentWorkingDays = segmentRecords.count {
                it.status == DayStatus.WORKING
            }
            val weekHasAttendance = weekSummary.workingDays > 0
            anyAttendance = anyAttendance || segmentWorkingDays > 0
            anyLeave = anyLeave || weekSummary.leaveDays > 0
            val plannedDays = plannedDaysWithOverrides(
                start = week.start,
                end = week.end,
                workdays = settings.workdays,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            )

            segmentRecords.forEach dayLoop@ { day ->
                val scheduledWorkday = scheduledWorkdayOverrides[day.date]
                    ?: (day.date.dayOfWeek in settings.workdays)
                val dayIncome = calculateDayIncomeForSettings(
                    day = day,
                    settings = settings,
                    plannedDayCount = plannedDays,
                    holidayPayMultiplierBp = holidayPayMultipliers[day.date],
                    isScheduledWorkday = scheduledWorkday,
                )
                if (day.status == DayStatus.LEAVE) {
                    paidLeaveMinutes += dayIncome.paidLeaveMinutes
                    leavePayCents += dayIncome.leavePayCents
                    return@dayLoop
                }
                if (day.status != DayStatus.WORKING) return@dayLoop
                regularMinutes += dayIncome.regularMinutes
                overtimeMinutes += dayIncome.overtimeMinutes
                regularPayCents += dayIncome.regularPayCents
                overtimePayCents += dayIncome.overtimePayCents
                when {
                    dayIncome.holidayPay -> {
                        holidayOvertimeMinutes += dayIncome.overtimeMinutes
                        holidayOvertimePayCents += dayIncome.overtimePayCents
                    }
                    scheduledWorkday -> {
                        workdayOvertimeMinutes += dayIncome.overtimeMinutes
                        workdayOvertimePayCents += dayIncome.overtimePayCents
                    }
                    else -> {
                        offdayOvertimeMinutes += dayIncome.overtimeMinutes
                        offdayOvertimePayCents += dayIncome.overtimePayCents
                    }
                }
            }

            val segmentStart = maxOf(week.start, period.start)
            val segmentEnd = minOf(week.end, period.end)
            val cycleShareDays = ChronoUnit.DAYS.between(
                segmentStart,
                segmentEnd,
            ).toInt() + 1
            if (weekHasAttendance) {
                fixedAllowanceCents += prorateCycleAmount(
                    amountCents = settings.fixedAllowanceCents.toLong()
                        .coerceAtLeast(0),
                    includedDays = cycleShareDays,
                )
                deductionCents += prorateCycleAmount(
                    amountCents = settings.deductionCents.toLong()
                        .coerceAtLeast(0),
                    includedDays = cycleShareDays,
                )
                if (
                    settings.attendanceBonusCents > 0 &&
                    weekSummary.leaveDays == 0
                ) {
                    attendanceBonusCents += prorateCycleAmount(
                        amountCents = settings.attendanceBonusCents.toLong(),
                        includedDays = cycleShareDays,
                    )
                }
            }
            mealAllowanceCents += settings.mealAllowanceCents.toLong()
                .coerceAtLeast(0) * segmentWorkingDays
            transportAllowanceCents += settings.transportAllowanceCents.toLong()
                .coerceAtLeast(0) * segmentWorkingDays

            settings.customIncomeRules.forEach ruleLoop@ { rule ->
                if (!rule.enabled || rule.amountCents <= 0) return@ruleLoop
                val match = dateListRuleMatch(rule, week, asOf)
                val amount = when (rule.cadence) {
                    CustomIncomeCadence.WORKDAY -> rule.amountCents.toLong() *
                        segmentWorkingDays
                    CustomIncomeCadence.PAY_CYCLE -> if (weekHasAttendance) {
                        prorateCycleAmount(
                            amountCents = rule.amountCents.toLong(),
                            includedDays = cycleShareDays,
                        )
                    } else {
                        0L
                    }
                    CustomIncomeCadence.ONE_TIME -> {
                        if (
                            rule.targetCycleStart == week.start &&
                            period.contains(week.start)
                        ) {
                            rule.amountCents.toLong()
                        } else {
                            0L
                        }
                    }
                    CustomIncomeCadence.DATE_LIST ->
                        rule.amountCents.toLong() * match.arrivedDays
                }
                val pendingAmount = if (
                    rule.cadence == CustomIncomeCadence.DATE_LIST
                ) {
                    rule.amountCents.toLong() * match.pendingDays
                } else {
                    0L
                }
                if (amount > 0 || pendingAmount > 0) {
                    customAmounts += CustomIncomeAmount(
                        ruleId = rule.id,
                        name = rule.name,
                        type = rule.type,
                        cadence = rule.cadence,
                        amountCents = amount,
                        matchedDays = match.arrivedDays,
                        pendingDays = match.pendingDays,
                        pendingAmountCents = pendingAmount,
                    )
                }
            }

            val weekAdjustments = adjustments.filter { adjustment ->
                adjustment.cycleStart == week.start &&
                    adjustment.cycleEnd == week.end &&
                    period.contains(week.start)
            }
            fun adjustmentTotal(type: IncomeAdjustmentType): Long =
                weekAdjustments
                    .filter { it.type == type }
                    .sumOf { it.amountCents.coerceAtLeast(0L) }
            oneTimeBonusCents += adjustmentTotal(IncomeAdjustmentType.BONUS)
            oneTimeAllowanceCents += adjustmentTotal(
                IncomeAdjustmentType.ALLOWANCE,
            )
            backPayCents += adjustmentTotal(IncomeAdjustmentType.BACK_PAY)
            oneTimeDeductionCents += adjustmentTotal(
                IncomeAdjustmentType.DEDUCTION,
            )
            oneTimeAdjustmentCount += weekAdjustments.size
        }

        val mergedCustomAmounts = customAmounts
            .groupBy { Triple(it.ruleId, it.type, it.cadence) }
            .values
            .map { linkedAmounts ->
                linkedAmounts.first().copy(
                    amountCents = linkedAmounts.sumOf(CustomIncomeAmount::amountCents),
                    matchedDays = linkedAmounts.sumOf(CustomIncomeAmount::matchedDays),
                    pendingDays = linkedAmounts.sumOf(CustomIncomeAmount::pendingDays),
                    pendingAmountCents =
                        linkedAmounts.sumOf(CustomIncomeAmount::pendingAmountCents),
                )
            }
        val customAllowanceCents = mergedCustomAmounts
            .filterNot { it.type.isDeduction }
            .sumOf(CustomIncomeAmount::amountCents)
        val customDeductionCents = mergedCustomAmounts
            .filter { it.type.isDeduction }
            .sumOf(CustomIncomeAmount::amountCents)
        val attendanceBonusStatus = when {
            settings.attendanceBonusCents <= 0 ->
                AttendanceBonusStatus.NOT_CONFIGURED
            attendanceBonusCents > 0 -> AttendanceBonusStatus.HIT
            !anyAttendance -> AttendanceBonusStatus.NO_ATTENDANCE
            anyLeave -> AttendanceBonusStatus.LEAVE_PRESENT
            else -> AttendanceBonusStatus.HIT
        }
        return IncomeSummary(
            regularMinutes = regularMinutes,
            overtimeMinutes = overtimeMinutes,
            workdayOvertimeMinutes = workdayOvertimeMinutes,
            offdayOvertimeMinutes = offdayOvertimeMinutes,
            holidayOvertimeMinutes = holidayOvertimeMinutes,
            regularPayCents = regularPayCents,
            overtimePayCents = overtimePayCents,
            workdayOvertimePayCents = workdayOvertimePayCents,
            offdayOvertimePayCents = offdayOvertimePayCents,
            holidayOvertimePayCents = holidayOvertimePayCents,
            fixedAllowanceCents = fixedAllowanceCents,
            attendanceBonusCents = attendanceBonusCents,
            mealAllowanceCents = mealAllowanceCents,
            transportAllowanceCents = transportAllowanceCents,
            deductionCents = deductionCents,
            customAllowanceCents = customAllowanceCents,
            customDeductionCents = customDeductionCents,
            customIncomeAmounts = mergedCustomAmounts,
            paidLeaveMinutes = paidLeaveMinutes,
            leavePayCents = leavePayCents,
            oneTimeBonusCents = oneTimeBonusCents,
            oneTimeAllowanceCents = oneTimeAllowanceCents,
            backPayCents = backPayCents,
            oneTimeDeductionCents = oneTimeDeductionCents,
            oneTimeAdjustmentCount = oneTimeAdjustmentCount,
            attendanceBonusStatus = attendanceBonusStatus,
        )
    }

    private fun prorateCycleAmount(
        amountCents: Long,
        includedDays: Int,
    ): Long {
        if (amountCents <= 0 || includedDays <= 0) return 0L
        return BigDecimal.valueOf(amountCents)
            .multiply(BigDecimal.valueOf(includedDays.toLong()))
            .divide(BigDecimal(7), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    fun customIncomeRuleAmount(
        rule: CustomIncomeRule,
        cycle: PayCycle,
        workingDays: Int,
        asOf: LocalDate? = null,
    ): Long {
        if (!rule.enabled || rule.amountCents <= 0) return 0
        val amount = rule.amountCents.toLong()
        return when (rule.cadence) {
            CustomIncomeCadence.PAY_CYCLE ->
                if (workingDays > 0) amount else 0
            CustomIncomeCadence.WORKDAY ->
                if (workingDays > 0) amount * workingDays else 0
            CustomIncomeCadence.ONE_TIME ->
                if (rule.targetCycleStart == cycle.start) amount else 0
            CustomIncomeCadence.DATE_LIST ->
                amount * dateListRuleMatch(rule, cycle, asOf).arrivedDays
        }
    }

    /** 指定日期规则在一个工资周期内的命中情况。 */
    data class DateListRuleMatch(
        val arrivedDays: Int,
        val pendingDays: Int,
        val outOfCycleDays: Int,
    ) {
        val matchedDays: Int
            get() = arrivedDays + pendingDays
    }

    /**
     * 计算 [CustomIncomeRule.dates] 在 [cycle] 内的命中天数。
     *
     * [asOf] 为 null 表示不限到达时间（已结算周期、结算预览）；
     * 否则只把 date <= asOf 的日期算作已到账，其余计入待到账。
     *
     * 每月重复时按「几号」匹配，小月缺日不收敛到月末。
     */
    fun dateListRuleMatch(
        rule: CustomIncomeRule,
        cycle: PayCycle,
        asOf: LocalDate? = null,
    ): DateListRuleMatch {
        if (rule.cadence != CustomIncomeCadence.DATE_LIST) {
            return DateListRuleMatch(0, 0, 0)
        }
        if (rule.dates.isEmpty()) return DateListRuleMatch(0, 0, 0)
        if (rule.repeatMonthly) {
            val daysOfMonth = rule.dates.mapTo(HashSet()) { it.dayOfMonth }
            var arrived = 0
            var pending = 0
            var date = cycle.start
            while (!date.isAfter(cycle.end)) {
                if (date.dayOfMonth in daysOfMonth) {
                    if (asOf == null || !date.isAfter(asOf)) {
                        arrived += 1
                    } else {
                        pending += 1
                    }
                }
                date = date.plusDays(1)
            }
            return DateListRuleMatch(arrived, pending, 0)
        }
        var arrived = 0
        var pending = 0
        var outOfCycle = 0
        rule.dates.forEach { date ->
            if (!cycle.contains(date)) {
                outOfCycle += 1
                return@forEach
            }
            if (asOf == null || !date.isAfter(asOf)) {
                arrived += 1
            } else {
                pending += 1
            }
        }
        return DateListRuleMatch(arrived, pending, outOfCycle)
    }

    /**
     * 计薪请假只按计划工作日、请假比例和当日标准工时计入；非计划工作日请假不计薪。
     */
    fun paidLeaveMinutes(
        day: WorkDay,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>,
        isScheduledWorkday: Boolean = day.date.dayOfWeek in workdays,
    ): Int {
        if (day.status != DayStatus.LEAVE || !day.leavePaid) return 0
        if (!isScheduledWorkday) return 0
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
        holidayPayMultipliers: Map<LocalDate, Int> = emptyMap(),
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
            goalRange = GoalRange.naturalMonth(month),
            adjustments = adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
        )
    }

    fun buildInsight(
        month: YearMonth,
        days: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): MonthInsight {
        val cycle = settings.payCycleFor(month)
        return buildPeriodInsight(
            month = month,
            start = cycle.start,
            end = cycle.end,
            days = days,
            settings = settings,
            cycle = cycle,
            goalRange = GoalRange.payCycle(cycle),
            adjustments = adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
    }

    fun buildMonthlyInsight(
        month: YearMonth,
        days: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): MonthInsight {
        return buildPeriodInsight(
            month = month,
            start = month.atDay(1),
            end = month.atEndOfMonth(),
            days = days,
            settings = settings,
            goalRange = GoalRange.naturalMonth(month),
            adjustments = adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
    }

    fun buildGoalInsight(
        month: YearMonth,
        days: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): MonthInsight = when (settings.goalPeriodMode) {
        GoalPeriodMode.NATURAL_MONTH -> buildMonthlyInsight(
            month = month,
            days = days,
            settings = settings,
            adjustments = adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )

        GoalPeriodMode.PAY_CYCLE -> buildInsight(
            month = month,
            days = days,
            settings = settings,
            adjustments = adjustments,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
    }

    fun buildPeriodInsight(
        month: YearMonth,
        start: LocalDate,
        end: LocalDate,
        days: Collection<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle? = null,
        goalRange: GoalRange,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): MonthInsight {
        val periodDays = days.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
        val workingDays = periodDays.filter { it.status == DayStatus.WORKING }
        val plannedDays = plannedDays(
            start = start,
            end = end,
            workdays = settings.workdays,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
        val scheduledMinutes = workingDays
            .filter { day ->
                scheduledWorkdayOverrides[day.date]
                    ?: (day.date.dayOfWeek in settings.workdays)
            }
            .sumOf(WorkDay::totalMinutes)
        val unscheduledMinutes = workingDays
            .filter { day ->
                !(scheduledWorkdayOverrides[day.date]
                    ?: (day.date.dayOfWeek in settings.workdays))
            }
            .sumOf(WorkDay::totalMinutes)
        val longestDay = workingDays.maxWithOrNull(
            compareBy<WorkDay> { it.totalMinutes }.thenBy { it.date },
        )
        val effectiveCycle = cycle
            ?: PayCycle.explicitRange(startMonth = month, start = start, end = end)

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
                holidayPayMultipliers = holidayPayMultipliers,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                asOf = asOf,
            ),
            longestDay = longestDay,
            scheduledMinutes = scheduledMinutes,
            unscheduledMinutes = unscheduledMinutes,
            plannedDays = plannedDays,
            plannedMinutes = plannedDays * settings.standardMinutes,
            cycle = effectiveCycle,
            targetIncomeCents = settings.monthlyIncomeTargetCents.toLong(),
            targetMinutes = settings.monthlyTargetMinutes,
            goalRange = goalRange,
        )
    }

    fun formatMonth(month: java.time.YearMonth): String {
        return String.format(Locale.CHINA, "%d年%d月", month.year, month.monthValue)
    }
}

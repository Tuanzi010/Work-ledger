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

    /**
     * 周期阈值档的池子容量（分钟）。
     *
     * [UserSettings.overtimeCycleThresholdMinutes] 为 0 时按
     * 「计划工作日 × 标准工时」推算，与现有收入计算口径一致。
     */
    fun overtimeThresholdMinutes(
        settings: UserSettings,
        plannedDayCount: Int,
    ): Int {
        if (settings.overtimeMode != OvertimeMode.CYCLE_THRESHOLD) return 0
        val manual = settings.overtimeCycleThresholdMinutes
        if (manual > 0) return manual
        return (plannedDayCount.coerceAtLeast(0) * settings.standardMinutes)
            .coerceAtLeast(0)
    }

    /**
     * 周期级加班分配（v1.2.7）。
     *
     * 阈值档按日期升序 FIFO 消耗池子：每天先拿
     * `min(当日总工时, 池子剩余)` 记为 regular，其余记为加班。
     *
     * - 手填加班的记录固定取值，**不进池也不耗池**。
     * - 法定节假日不参与，返回表里不含这些日期，由调用方按现有节假日短路处理。
     * - 休息日默认不参与；[restDaysCountTowardThreshold] 为 true 时参与耗池。
     * - [asOf] 之后（尚未发生）的记录不参与，池子只分配给已发生的工时。
     *
     * 手动档不建池：只认手填，未手填的日子加班记 0。
     *
     * 默认档（[OvertimeMode.FOLLOW_STANDARD]）返回 `null`，
     * 调用方据此完全走 v1.2.6 的既有逻辑。
     */
    fun allocateCycleOvertime(
        days: Collection<WorkDay>,
        settings: UserSettings,
        thresholdMinutes: Int,
        holidayDates: Set<LocalDate> = emptySet(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): OvertimeAllocation? {
        when (settings.overtimeMode) {
            OvertimeMode.FOLLOW_STANDARD -> return null
            OvertimeMode.MANUAL -> {
                val allocation = mutableMapOf<LocalDate, Pair<Int, Int>>()
                days.forEach { day ->
                    if (day.status != DayStatus.WORKING) return@forEach
                    if (day.date in holidayDates) return@forEach
                    // 手动档没有池子，不受「已发生」影响：未手填一律按 0 加班。
                    // 若在这里按 asOf 过滤，未来记录会退回自动推算，与「只认手填」相悖。
                    val total = day.totalMinutes.coerceAtLeast(0)
                    val overtime = (day.overtimeMinutes ?: 0).coerceIn(0, total)
                    allocation[day.date] = (total - overtime) to overtime
                }
                return OvertimeAllocation(thresholdMinutes = 0, days = allocation)
            }

            OvertimeMode.CYCLE_THRESHOLD -> Unit
        }
        val allocation = mutableMapOf<LocalDate, Pair<Int, Int>>()
        var pool = thresholdMinutes.coerceAtLeast(0)
        var consumed = 0
        days.sortedBy(WorkDay::date).forEach { day ->
            if (day.status != DayStatus.WORKING) return@forEach
            if (asOf != null && day.date.isAfter(asOf)) return@forEach
            if (day.date in holidayDates) return@forEach
            val total = day.totalMinutes.coerceAtLeast(0)
            val manualOvertime = day.overtimeMinutes
            if (manualOvertime != null) {
                val overtime = manualOvertime.coerceIn(0, total)
                allocation[day.date] = (total - overtime) to overtime
                return@forEach
            }
            val scheduled = scheduledWorkdayOverrides[day.date]
                ?: (day.date.dayOfWeek in settings.workdays)
            if (!scheduled && !settings.overtimeRestDaysCountTowardThreshold) {
                return@forEach
            }
            val regular = minOf(total, pool)
            pool -= regular
            consumed += regular
            allocation[day.date] = regular to (total - regular)
        }
        return OvertimeAllocation(
            thresholdMinutes = thresholdMinutes,
            days = allocation,
            poolConsumedMinutes = consumed,
        )
    }

    /**
     * 某个工资周期（周薪下即某一周）的加班分配。
     *
     * 单日视角、报表与小组件都必须走这里，避免各处自己拼池子导致口径分叉。
     * 默认档返回 `null`，调用方据此完全走 v1.2.6 的既有逻辑。
     */
    fun cycleOvertimeAllocation(
        days: Collection<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle,
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): OvertimeAllocation? {
        if (settings.overtimeMode == OvertimeMode.FOLLOW_STANDARD) return null
        val cycleDays = days.filter { cycle.contains(it.date) }
        val plannedDays = plannedDaysWithOverrides(
            start = cycle.start,
            end = cycle.end,
            workdays = settings.workdays,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
        return allocateCycleOvertime(
            days = cycleDays,
            settings = settings,
            thresholdMinutes = overtimeThresholdMinutes(settings, plannedDays),
            holidayDates = holidayPayMultipliers.keys,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
    }

    /**
     * 按工资周期建立分配表索引，键是周期起始日（v1.2.7）。
     *
     * 报表、统计与搜索都必须基于**整周期**记录建池；只用查询范围内的片段时，
     * 跨月周期两侧会各算一份池子。默认档返回空表，调用方据此完全走既有逻辑。
     */
    fun overtimeAllocationIndex(
        days: Collection<WorkDay>,
        settings: UserSettings,
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): Map<LocalDate, OvertimeAllocation> {
        if (settings.overtimeMode == OvertimeMode.FOLLOW_STANDARD) return emptyMap()
        return days.groupBy { settings.payCycleContaining(it.date).start }
            .mapNotNull { (cycleStart, cycleRecords) ->
                cycleOvertimeAllocation(
                    days = cycleRecords,
                    settings = settings,
                    cycle = settings.payCycleContaining(cycleStart),
                    holidayPayMultipliers = holidayPayMultipliers,
                    scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                    asOf = asOf,
                )?.let { cycleStart to it }
            }
            .toMap()
    }

    /**
     * 把多个周期的分配表并成一张按日期查的表，用于跨周期汇总。
     *
     * 合并表的 [OvertimeAllocation.thresholdMinutes] 为 0：它只用于取每日拆分，
     * 金额计算必须用各周期自己的阈值。
     */
    fun mergedOvertimeAllocation(
        index: Map<LocalDate, OvertimeAllocation>,
    ): OvertimeAllocation? {
        if (index.isEmpty()) return null
        return OvertimeAllocation(
            thresholdMinutes = 0,
            days = index.values
                .flatMap { allocation -> allocation.days.map { it.key to it.value } }
                .toMap(),
        )
    }

    fun effectiveOvertimeMinutes(
        day: WorkDay,
        standardMinutes: Int,
        workdays: Set<DayOfWeek>? = null,
        isScheduledWorkday: Boolean? = null,
        allocation: Pair<Int, Int>? = null,
    ): Int {
        if (day.status != DayStatus.WORKING) return 0
        if (allocation != null) {
            return allocation.second.coerceIn(0, day.totalMinutes.coerceAtLeast(0))
        }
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
        allocation: OvertimeAllocation? = null,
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
                    val dayOvertime = effectiveOvertimeMinutes(
                        day = day,
                        standardMinutes = standardMinutes,
                        workdays = workdays,
                        allocation = allocation?.forDate(day.date),
                    )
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

    /**
     * 时薪模式下按班次取时薪（v1.2.8）。
     *
     * 总开关关闭或班次工价未填（0）时一律返回原时薪，
     * 保证升级后与 v1.2.7 逐字节一致。
     */
    fun shiftHourlyRateCents(settings: UserSettings, shift: ShiftType): Int {
        if (!settings.splitShiftRatesEnabled) return settings.hourlyRateCents
        val specific = when (shift) {
            ShiftType.DAY -> settings.dayShiftHourlyRateCents
            ShiftType.NIGHT -> settings.nightShiftHourlyRateCents
        }
        return specific.takeIf { it > 0 } ?: settings.hourlyRateCents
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
     * 阈值档的时薪：分母是**阈值本身**，不是「计划工作日 × 标准工时」。
     *
     * 池子与单价必须同口径，否则阈值档下加班单价会随排班漂移，
     * 与「基本工资 = 月薪 × regular / 阈值」对不上。
     * 日薪不随周期变化，仍按标准工时折算。
     */
    fun thresholdDerivedHourlyRateCents(
        settings: UserSettings,
        thresholdMinutes: Int,
    ): Int {
        if (thresholdMinutes <= 0) return 0
        val salaryCents = when (settings.incomeMode) {
            IncomeMode.HOURLY -> return settings.hourlyRateCents.coerceAtLeast(0)
            IncomeMode.DAILY -> return dailyDerivedHourlyRateCents(settings)
            IncomeMode.MONTHLY -> settings.monthlySalaryCents.toLong()
            IncomeMode.WEEKLY ->
                settings.weeklyPayConfig().normalizedWeeklySalaryCents.toLong()
        }
        if (salaryCents <= 0) return 0
        return BigDecimal.valueOf(salaryCents)
            .multiply(BigDecimal(MINUTES_PER_HOUR))
            .divide(
                BigDecimal.valueOf(thresholdMinutes.toLong()),
                0,
                RoundingMode.HALF_UP,
            )
            .toLong()
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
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
        allocation: Pair<Int, Int>? = null,
        /**
         * 节假日分支用的时薪（v1.2.8）。
         *
         * 节假日不跟班次，[calculateDayIncomeForSettings] 传原时薪；
         * 不传时退化为 [hourlyRateCents]，保持旧调用点行为不变。
         */
        holidayHourlyRateCents: Int? = null,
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
                    hourlyRateCents = (holidayHourlyRateCents ?: hourlyRateCents)
                        .coerceAtLeast(0),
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
            allocation = allocation,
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
        allocation: Pair<Int, Int>? = null,
        overtimeThresholdMinutes: Int = 0,
    ): DayIncome {
        val scheduled = isScheduledWorkday
            ?: (day.date.dayOfWeek in settings.workdays)
        if (settings.incomeMode == IncomeMode.HOURLY) {
            return calculateDayIncome(
                day = day,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
                hourlyRateCents = shiftHourlyRateCents(settings, day.shift),
                workdayOvertimeMultiplierBp = settings.workdayOvertimeMultiplierBp,
                offdayOvertimeMultiplierBp = settings.offdayOvertimeMultiplierBp,
                workdayOvertimeHourlyRateCents =
                    settings.workdayOvertimeHourlyRateCents,
                offdayOvertimeHourlyRateCents =
                    settings.offdayOvertimeHourlyRateCents,
                holidayPayMultiplierBp = holidayPayMultiplierBp,
                isScheduledWorkday = scheduled,
                allocation = allocation,
                holidayHourlyRateCents = settings.hourlyRateCents,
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
        // 阈值档下池子与单价必须同口径：时薪分母用阈值本身，
        // 否则加班单价会随排班漂移，与基本工资对不上。
        val usesThresholdRate =
            settings.overtimeMode == OvertimeMode.CYCLE_THRESHOLD &&
                overtimeThresholdMinutes > 0
        val hourlyRate = if (usesThresholdRate) {
            thresholdDerivedHourlyRateCents(settings, overtimeThresholdMinutes)
        } else {
            derivedHourlyRateCents(settings, cyclePlannedDays)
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
            allocation = allocation,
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
        val basePay = if (usesThresholdRate) {
            // 阈值档按分钟结算、不做单日封顶：FIFO 会让靠前的日子拿到超过
            // 标准工时的 regular，逐日封顶会把这些分钟直接吞掉，
            // 周期合计就不再等于「月薪 × regular 累计 / 阈值」。
            payForMinutes(regular, hourlyRate, 100)
        } else if (scheduled && settings.standardMinutes > 0) {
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
        /**
         * 仅用于建立阈值池的记录来源（v1.2.7）。
         *
         * 跨月周期里，调用方常常只传入落在统计范围内的片段；池子必须按整周期建，
         * 否则两侧各算一份额度。默认档不使用它，传什么都不改变结果。
         */
        allocationDays: Collection<WorkDay>? = null,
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
                allocationDays = allocationDays,
            )
        }
        val periodDays = days.filter { cycle.contains(it.date) }
        val cyclePlannedDays = plannedDaysWithOverrides(
            start = cycle.start,
            end = cycle.end,
            workdays = settings.workdays,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
        )
        val overtimeThreshold = overtimeThresholdMinutes(settings, cyclePlannedDays)
        val allocation = allocateCycleOvertime(
            days = allocationDays?.filter { cycle.contains(it.date) } ?: periodDays,
            settings = settings,
            thresholdMinutes = overtimeThreshold,
            holidayDates = holidayPayMultipliers.keys,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )
        val summary = summarize(
            days = periodDays,
            standardMinutes = settings.standardMinutes,
            workdays = settings.workdays,
            allocation = allocation,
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
                allocation = allocation?.forDate(day.date),
                overtimeThresholdMinutes = overtimeThreshold,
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
        allocationDays: Collection<WorkDay>? = null,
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
            val plannedDays = plannedDaysWithOverrides(
                start = week.start,
                end = week.end,
                workdays = settings.workdays,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            )
            // 池子按**整周**建：切段各自建池会让跨月周把同一份额度算两次。
            val weekThreshold = overtimeThresholdMinutes(settings, plannedDays)
            val weekAllocation = allocateCycleOvertime(
                days = allocationDays?.filter { week.contains(it.date) } ?: weekRecords,
                settings = settings,
                thresholdMinutes = weekThreshold,
                holidayDates = holidayPayMultipliers.keys,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                asOf = asOf,
            )
            val weekSummary = summarize(
                days = weekRecords,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
                allocation = weekAllocation,
            )
            val segmentWorkingDays = segmentRecords.count {
                it.status == DayStatus.WORKING
            }
            val weekHasAttendance = weekSummary.workingDays > 0
            anyAttendance = anyAttendance || segmentWorkingDays > 0
            anyLeave = anyLeave || weekSummary.leaveDays > 0

            segmentRecords.forEach dayLoop@ { day ->
                val scheduledWorkday = scheduledWorkdayOverrides[day.date]
                    ?: (day.date.dayOfWeek in settings.workdays)
                val dayIncome = calculateDayIncomeForSettings(
                    day = day,
                    settings = settings,
                    plannedDayCount = plannedDays,
                    holidayPayMultiplierBp = holidayPayMultipliers[day.date],
                    isScheduledWorkday = scheduledWorkday,
                    allocation = weekAllocation?.forDate(day.date),
                    overtimeThresholdMinutes = weekThreshold,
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
            // 周薪的全勤奖以「整周」为判定单位：只要这一周有请假，整周的
            // 全勤奖都不发。金额再按落在当前范围内的天数分摊，所以跨月周
            // 会把同一笔全勤奖切成两段（例如 10/28–11/3 分成 4 天 + 3 天）。
            // 完整周期时 cycleShareDays = 7，分摊结果等于全额。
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

    /**
     * 工资周期选取的唯一权威。
     *
     * 周薪按 [anchorDate] 所在的 7 天周（用户可能正在看月中某一天）；
     * 其它模式按 [month] 的工资周期。生产代码与测试都必须经过这里，
     * 避免出现「月首所在周」与「所选日期所在周」两套口径。
     */
    fun buildCycleInsight(
        month: YearMonth,
        anchorDate: LocalDate,
        days: Collection<WorkDay>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
        holidayPayMultipliers: Map<LocalDate, Int> =
            settings.holidayPayMultipliers(),
        scheduledWorkdayOverrides: Map<LocalDate, Boolean> = emptyMap(),
        asOf: LocalDate? = null,
    ): MonthInsight {
        val cycle = if (settings.incomeMode == IncomeMode.WEEKLY) {
            settings.payCycleContaining(anchorDate)
        } else {
            settings.payCycleFor(month)
        }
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
        // 阈值档的池子必须按整周期建：这里只拿到范围内记录时，
        // 跨月周期另一侧的工时不在池子里，分配会失真。
        val allocationIndex = overtimeAllocationIndex(
            days = days,
            settings = settings,
            holidayPayMultipliers = holidayPayMultipliers,
            scheduledWorkdayOverrides = scheduledWorkdayOverrides,
            asOf = asOf,
        )

        return MonthInsight(
            month = month,
            summary = summarize(
                days = periodDays,
                standardMinutes = settings.standardMinutes,
                workdays = settings.workdays,
                allocation = mergedOvertimeAllocation(allocationIndex),
            ),
            income = calculateIncomeForSettings(
                days = periodDays,
                settings = settings,
                cycle = effectiveCycle,
                adjustments = adjustments,
                holidayPayMultipliers = holidayPayMultipliers,
                scheduledWorkdayOverrides = scheduledWorkdayOverrides,
                asOf = asOf,
                allocationDays = days,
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

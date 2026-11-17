package com.workledger.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * The single date-range authority for payroll cycles.
 *
 * Monthly schedules preserve the v1.1.x 1-31 day rules. Weekly schedules roll
 * on local calendar dates so DST and time-zone offsets can never add or remove
 * a day from a seven-day pay period.
 */
sealed interface PayCycleSchedule {
    fun cycleForMonth(month: YearMonth): PayCycle

    fun cycleContaining(date: LocalDate): PayCycle

    fun cycleContaining(instant: Instant, zoneId: ZoneId): PayCycle =
        cycleContaining(instant.atZone(zoneId).toLocalDate())

    fun cyclesOverlapping(start: LocalDate, end: LocalDate): List<PayCycle> {
        if (end.isBefore(start)) return emptyList()
        val result = mutableListOf<PayCycle>()
        var cycle = cycleContaining(start)
        while (!cycle.start.isAfter(end)) {
            result += cycle
            check(result.size < MAX_OVERLAPPING_CYCLES) {
                "Payroll cycle range is unexpectedly large"
            }
            cycle = cycleContaining(cycle.end.plusDays(1))
        }
        return result
    }

    companion object {
        private const val MAX_OVERLAPPING_CYCLES = 10_000
    }
}

data class MonthlyPayCycleSchedule(
    val startDay: Int,
    val endDay: Int,
) : PayCycleSchedule {
    private val safeStartDay = startDay.coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY)
    private val safeEndDay = endDay.coerceIn(PayCycle.MIN_DAY, PayCycle.MAX_DAY)

    override fun cycleForMonth(month: YearMonth): PayCycle {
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
        // A configured day such as the 31st collapses to month-end. Stop the
        // previous cycle one day earlier so short months cannot overlap.
        val end = if (crossesMonth && !nextStart.isAfter(configuredEnd)) {
            nextStart.minusDays(1)
        } else {
            configuredEnd
        }
        return PayCycle(startMonth = month, start = start, end = end)
    }

    override fun cycleContaining(date: LocalDate): PayCycle {
        val month = YearMonth.from(date)
        val candidates = listOf(month, month.minusMonths(1), month.plusMonths(1))
            .map(::cycleForMonth)
        return candidates.firstOrNull { it.contains(date) }
            ?: cycleForMonth(month)
    }
}

data class WeeklyPayCycleSchedule(
    val weekStartsOn: DayOfWeek = DayOfWeek.MONDAY,
) : PayCycleSchedule {
    override fun cycleForMonth(month: YearMonth): PayCycle =
        cycleContaining(month.atDay(1))

    override fun cycleContaining(date: LocalDate): PayCycle {
        val start = date.with(TemporalAdjusters.previousOrSame(weekStartsOn))
        return PayCycle(
            startMonth = YearMonth.from(start),
            start = start,
            end = start.plusDays(DAYS_PER_WEEK - 1L),
        )
    }

    private companion object {
        const val DAYS_PER_WEEK = 7
    }
}

data class WeeklyPayConfig(
    val weeklySalaryCents: Int,
    val weekStartsOn: DayOfWeek = DayOfWeek.MONDAY,
) {
    val normalizedWeeklySalaryCents: Int
        get() = weeklySalaryCents.coerceIn(0, WorkLedgerMath.MAX_MONEY_CENTS)

    val schedule: PayCycleSchedule
        get() = WeeklyPayCycleSchedule(weekStartsOn)
}

data class WeeklyPayCalculation(
    val cycle: PayCycle,
    val weeklySalaryCents: Int,
    val plannedWorkdays: Int,
    val dailyRateCents: Long,
    val derivedHourlyRateCents: Int,
    val income: IncomeSummary,
)

/**
 * 周薪周期在「起始日所在年份」内的序号，从 1 开始。
 *
 * 不套用 ISO 周：ISO 周固定以周一为首日，当用户把周起始日改成周日时，
 * 编号会和日历上看到的周错位。这里直接按 `weekStartsOn` 数该年第一个周期。
 * 跨年周（如 12/29–1/4）归入起始日所在年份。
 */
fun weeklyCycleIndex(cycle: PayCycle, weekStartsOn: DayOfWeek): Int {
    val schedule = WeeklyPayCycleSchedule(weekStartsOn)
    val year = cycle.start.year
    val firstCycleStart = firstCycleStartInYear(year, schedule)
    val weeks = ChronoUnit.WEEKS.between(firstCycleStart, cycle.start)
    return weeks.toInt() + 1
}

/** 该年第一个「起始日落在本年」的周期起点。 */
private fun firstCycleStartInYear(
    year: Int,
    schedule: WeeklyPayCycleSchedule,
): LocalDate {
    val newYear = LocalDate.of(year, 1, 1)
    val candidate = schedule.cycleContaining(newYear).start
    return if (candidate.isBefore(newYear)) candidate.plusWeeks(1) else candidate
}

/** 该年最后一个周薪周期的序号，用于校验连续性与总数展示。 */
fun weeklyCycleCountInYear(year: Int, weekStartsOn: DayOfWeek): Int {
    val schedule = WeeklyPayCycleSchedule(weekStartsOn)
    val endOfYear = LocalDate.of(year, 12, 31)
    val candidate = schedule.cycleContaining(endOfYear).start
    val lastCycleStart = if (candidate.year > year) {
        candidate.minusWeeks(1)
    } else {
        candidate
    }
    return weeklyCycleIndex(
        PayCycle(
            startMonth = YearMonth.from(lastCycleStart),
            start = lastCycleStart,
            end = lastCycleStart.plusDays(6),
        ),
        weekStartsOn,
    )
}

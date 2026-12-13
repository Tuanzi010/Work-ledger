package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * v1.2.7 加班口径对拍测试。
 *
 * 三档口径：
 * - [OvertimeMode.FOLLOW_STANDARD]：与 v1.2.6 完全一致，本文件用具体数字锁死
 * - [OvertimeMode.CYCLE_THRESHOLD]：按日期升序 FIFO 消耗周期阈值池
 * - [OvertimeMode.MANUAL]：只认手填加班，未手填的日子按 0 加班汇总
 *
 * 阶段 0 只写测试、不改实现，因此阈值档与手动档的断言此刻必须是红的；
 * 跟随工时档的断言此刻必须已经是绿的，用来证明默认档零回归。
 */
class OvertimeAllocationTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    private val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 31)
    private val today = LocalDate.of(2026, 11, 10)
    private val cycleEnd = LocalDate.of(2026, 11, 30)

    private fun hourlySettings(
        mode: OvertimeMode = OvertimeMode.FOLLOW_STANDARD,
        thresholdMinutes: Int = 0,
        restDaysCount: Boolean = false,
    ) = UserSettings(
        incomeMode = IncomeMode.HOURLY,
        hourlyRateCents = 3_000,
        standardMinutes = 480,
        workdays = weekdays,
        workdayOvertimeMultiplierBp = 150,
        offdayOvertimeMultiplierBp = 200,
        overtimeMode = mode,
        overtimeCycleThresholdMinutes = thresholdMinutes,
        overtimeRestDaysCountTowardThreshold = restDaysCount,
    )

    private fun work(
        date: LocalDate,
        totalMinutes: Int,
        overtimeMinutes: Int? = null,
    ) = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = overtimeMinutes,
    )

    private fun income(
        days: List<WorkDay>,
        settings: UserSettings,
        cycle: PayCycle = this.cycle,
        asOf: LocalDate? = today,
        holidayPayMultipliers: Map<LocalDate, Int> = emptyMap(),
    ) = WorkLedgerMath.calculateIncomeForSettings(
        days = days,
        settings = settings,
        cycle = cycle,
        holidayPayMultipliers = holidayPayMultipliers,
        asOf = asOf,
    )

    /**
     * 一个周期内的 8 条记录：休息日 1 天、手填加班 1 天，其余自动。
     * 2026-11-01 是周日（休息日），11-02 起是周一。
     */
    private val records = listOf(
        work(LocalDate.of(2026, 11, 1), 480),
        work(LocalDate.of(2026, 11, 2), 600),
        work(LocalDate.of(2026, 11, 3), 600),
        work(LocalDate.of(2026, 11, 4), 600, overtimeMinutes = 120),
        work(LocalDate.of(2026, 11, 5), 480),
        work(LocalDate.of(2026, 11, 6), 480),
        work(LocalDate.of(2026, 11, 9), 480),
        work(LocalDate.of(2026, 11, 10), 480),
    )

    @Test
    fun followStandardKeepsLegacySplitAndPay() {
        val income = income(records, hourlySettings())

        assertEquals(3_360, income.regularMinutes)
        assertEquals(840, income.overtimeMinutes)
        assertEquals(360, income.workdayOvertimeMinutes)
        assertEquals(480, income.offdayOvertimeMinutes)
        assertEquals(0, income.holidayOvertimeMinutes)
        assertEquals(168_000L, income.regularPayCents)
        assertEquals(75_000L, income.overtimePayCents)
        assertEquals(243_000L, income.totalPayCents)
    }

    @Test
    fun thresholdModeFillsThePoolInDateOrder() {
        val income = income(
            records,
            hourlySettings(OvertimeMode.CYCLE_THRESHOLD, thresholdMinutes = 1_800),
        )

        // 池子 1800：11-02 吃 600、11-03 吃 600、11-05 吃 480、11-06 只剩 120。
        // 手填的 11-04 固定 regular 480 + 加班 120，不占池子。
        assertEquals(2_280, income.regularMinutes)
        assertEquals(1_920, income.overtimeMinutes)
        assertEquals(1_440, income.workdayOvertimeMinutes)
        assertEquals(480, income.offdayOvertimeMinutes)
        assertEquals(records.sumOf(WorkDay::totalMinutes), income.regularMinutes + income.overtimeMinutes)
        assertEquals(114_000L, income.regularPayCents)
        assertEquals(156_000L, income.overtimePayCents)
        assertEquals(270_000L, income.totalPayCents)
    }

    @Test
    fun thresholdModeKeepsHandFilledDayOutOfThePool() {
        val settings = hourlySettings(
            OvertimeMode.CYCLE_THRESHOLD,
            thresholdMinutes = 1_800,
        )
        val withManualDay = income(records, settings)
        val withoutManualDay = income(
            records.filterNot { it.date == LocalDate.of(2026, 11, 4) },
            settings,
        )

        // 手填那天固定 regular 480，池子照常被其余天耗尽。
        assertEquals(1_800 + 480, withManualDay.regularMinutes)
        assertEquals(1_800, withoutManualDay.regularMinutes)
    }

    @Test
    fun manualModeCountsOnlyHandFilledOvertime() {
        val income = income(records, hourlySettings(OvertimeMode.MANUAL))

        assertEquals(4_080, income.regularMinutes)
        assertEquals(120, income.overtimeMinutes)
        assertEquals(120, income.workdayOvertimeMinutes)
        assertEquals(0, income.offdayOvertimeMinutes)
        assertEquals(204_000L, income.regularPayCents)
        assertEquals(9_000L, income.overtimePayCents)
        assertEquals(213_000L, income.totalPayCents)
    }

    @Test
    fun holidayDayKeepsHolidayPayAndStaysOutOfThePool() {
        val holiday = LocalDate.of(2026, 11, 2)
        val multipliers = mapOf(holiday to 300)
        val threshold = hourlySettings(
            OvertimeMode.CYCLE_THRESHOLD,
            thresholdMinutes = 1_800,
        )
        val withHoliday = income(
            records,
            threshold,
            holidayPayMultipliers = multipliers,
        )
        val withoutHolidayDay = income(
            records.filterNot { it.date == holiday },
            threshold,
            holidayPayMultipliers = multipliers,
        )
        val legacy = income(
            records,
            hourlySettings(),
            holidayPayMultipliers = multipliers,
        )

        assertEquals(600, withHoliday.holidayOvertimeMinutes)
        assertEquals(90_000L, withHoliday.holidayOvertimePayCents)
        assertEquals(legacy.holidayOvertimeMinutes, withHoliday.holidayOvertimeMinutes)
        assertEquals(legacy.holidayOvertimePayCents, withHoliday.holidayOvertimePayCents)
        // 节假日不耗池：拿掉这一天，其余天的分配完全不变。
        assertEquals(withoutHolidayDay.regularMinutes, withHoliday.regularMinutes)
        assertEquals(
            withoutHolidayDay.overtimeMinutes,
            withHoliday.overtimeMinutes - 600,
        )
    }

    @Test
    fun restDayStaysOutOfThePoolByDefaultAndJoinsWhenEnabled() {
        val off = income(
            records,
            hourlySettings(OvertimeMode.CYCLE_THRESHOLD, thresholdMinutes = 1_800),
        )
        val on = income(
            records,
            hourlySettings(
                OvertimeMode.CYCLE_THRESHOLD,
                thresholdMinutes = 1_800,
                restDaysCount = true,
            ),
        )

        // 默认：休息日全额按休息日倍率，不占池子。
        assertEquals(480, off.offdayOvertimeMinutes)
        assertEquals(48_000L, off.offdayOvertimePayCents)
        assertEquals(270_000L, off.totalPayCents)
        // 开关打开：休息日工时进池耗池，池子里的部分按基本工价结算。
        assertEquals(0, on.offdayOvertimeMinutes)
        assertEquals(0L, on.offdayOvertimePayCents)
        assertEquals(1_920, on.workdayOvertimeMinutes)
        assertEquals(258_000L, on.totalPayCents)
        // 两种情况下池子都被耗尽，regular 总量一致。
        assertEquals(off.regularMinutes, on.regularMinutes)
    }

    @Test
    fun futureRecordsStayOutOfThePool() {
        val future = work(LocalDate.of(2026, 11, 20), 480)
        val settings = hourlySettings(
            OvertimeMode.CYCLE_THRESHOLD,
            thresholdMinutes = 1_800,
        )
        val asOfToday = income(records + future, settings, asOf = today)
        val asOfCycleEnd = income(records + future, settings, asOf = cycleEnd)

        // 今天之后的那天不进池，仍按单日标准工时结算。
        assertEquals(2_760, asOfToday.regularMinutes)
        assertEquals(1_920, asOfToday.overtimeMinutes)
        // 周期整体结束后重排：池子已耗尽，这一天全部变成加班。
        assertEquals(2_280, asOfCycleEnd.regularMinutes)
        assertEquals(2_400, asOfCycleEnd.overtimeMinutes)
    }

    @Test
    fun weeklyModeBuildsThePoolPerWeek() {
        val settings = UserSettings(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 700_000,
            weekStartsOn = DayOfWeek.MONDAY,
            standardMinutes = 480,
            workdays = weekdays,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
            overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
        )
        val schedule = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
        val weekOne = schedule.cycleContaining(LocalDate.of(2026, 11, 2))
        val weekTwo = schedule.cycleContaining(LocalDate.of(2026, 11, 9))
        val both = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 11),
            start = LocalDate.of(2026, 11, 2),
            end = LocalDate.of(2026, 11, 15),
        )
        // 每天都 ≥ 480 时，「跟随工时」与「按周建池」总量相同，区分不出口径；
        // 这里放一个 240 的短日与一个 1200 的长日，两种口径才会分叉。
        val days = listOf(
            work(LocalDate.of(2026, 11, 2), 1_200),
            work(LocalDate.of(2026, 11, 3), 480),
            work(LocalDate.of(2026, 11, 4), 480),
            work(LocalDate.of(2026, 11, 5), 480),
            work(LocalDate.of(2026, 11, 6), 240),
        ) +
            (9..13).map { work(LocalDate.of(2026, 11, it), 480) }

        val first = income(days, settings, cycle = weekOne, asOf = cycleEnd)
        val second = income(days, settings, cycle = weekTwo, asOf = cycleEnd)
        val combined = income(days, settings, cycle = both, asOf = cycleEnd)

        // 第一周池子 2400：11-02 吃 1200、11-03~11-05 各吃 480、11-06 只剩 240。
        // 「跟随工时」档下第一周会是 regular 2160 / 加班 720，与此不同。
        assertEquals(2_400, first.regularMinutes)
        assertEquals(480, first.overtimeMinutes)
        // 上满阈值即拿满周薪：基本工资 = 周薪 × regular / 阈值 = 700000。
        assertEquals(700_000L, first.regularPayCents)
        assertEquals(210_000L, first.overtimePayCents)
        // 第二周自己的池子照满，不受第一周溢出影响。
        assertEquals(2_400, second.regularMinutes)
        assertEquals(0, second.overtimeMinutes)
        assertEquals(700_000L, second.regularPayCents)
        assertEquals(0L, second.overtimePayCents)
        assertEquals(4_800, combined.regularMinutes)
        assertEquals(480, combined.overtimeMinutes)
        assertEquals(1_400_000L, combined.regularPayCents)
    }

    @Test
    fun crossMonthWeekSegmentsAddUpToTheWholeWeek() {
        val settings = UserSettings(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 700_000,
            weekStartsOn = DayOfWeek.MONDAY,
            standardMinutes = 480,
            workdays = weekdays,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
            overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
        )
        // 2026-11-30（周一）–2026-12-06（周日），跨月周。
        // 池子在前 4 天耗尽，超出的部分落在 12 月那一段——
        // 如果切段各自建池，12 月段会把这 2040 分钟全算成 regular。
        val days = (30..30).map { work(LocalDate.of(2026, 11, it), 600) } +
            (1..3).map { work(LocalDate.of(2026, 12, it), 600) } +
            work(LocalDate.of(2026, 12, 4), 240)
        val wholeWeek = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 11),
            start = LocalDate.of(2026, 11, 30),
            end = LocalDate.of(2026, 12, 6),
        )
        val november = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 11),
            start = LocalDate.of(2026, 11, 30),
            end = LocalDate.of(2026, 11, 30),
        )
        val december = PayCycle.explicitRange(
            startMonth = YearMonth.of(2026, 12),
            start = LocalDate.of(2026, 12, 1),
            end = LocalDate.of(2026, 12, 6),
        )
        val weekAsOf = LocalDate.of(2026, 12, 6)

        val whole = income(days, settings, cycle = wholeWeek, asOf = weekAsOf)
        val novemberSegment = income(days, settings, cycle = november, asOf = weekAsOf)
        val decemberSegment = income(days, settings, cycle = december, asOf = weekAsOf)

        // 池子按整周建：11-30~12-03 吃满 2400，12-04 全天加班。
        assertEquals(2_400, whole.regularMinutes)
        assertEquals(240, whole.overtimeMinutes)
        assertEquals(700_000L, whole.regularPayCents)
        assertEquals(105_000L, whole.overtimePayCents)
        // 12 月段拿到的是整周分配后的结果，不是自己那份池子。
        assertEquals(1_800, decemberSegment.regularMinutes)
        assertEquals(240, decemberSegment.overtimeMinutes)
        assertEquals(525_000L, decemberSegment.regularPayCents)
        assertEquals(105_000L, decemberSegment.overtimePayCents)
        // 切段两侧都拿到同一份整周分配，之和等于整周。
        assertEquals(whole.regularMinutes, novemberSegment.regularMinutes + decemberSegment.regularMinutes)
        assertEquals(whole.overtimeMinutes, novemberSegment.overtimeMinutes + decemberSegment.overtimeMinutes)
        assertEquals(whole.regularPayCents, novemberSegment.regularPayCents + decemberSegment.regularPayCents)
        assertEquals(whole.overtimePayCents, novemberSegment.overtimePayCents + decemberSegment.overtimePayCents)
    }

    @Test
    fun monthlyBasePayFollowsTheCycleThreshold() {
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 1_000_000,
            standardMinutes = 480,
            workdays = weekdays,
            workdayOvertimeMultiplierBp = 150,
            overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
            overtimeCycleThresholdMinutes = 9_600,
        )
        val days = (2..6).map { work(LocalDate.of(2026, 11, it), 480) } +
            (9..13).map { work(LocalDate.of(2026, 11, it), 480) } +
            (16..20).map { work(LocalDate.of(2026, 11, it), 480) } +
            (23..27).map { work(LocalDate.of(2026, 11, it), 480) } +
            work(LocalDate.of(2026, 11, 30), 480)

        val tight = income(days, settings, asOf = cycleEnd)
        val roomy = income(
            days,
            settings.copy(overtimeCycleThresholdMinutes = 12_000),
            asOf = cycleEnd,
        )
        val legacy = income(
            days,
            settings.copy(overtimeMode = OvertimeMode.FOLLOW_STANDARD),
            asOf = cycleEnd,
        )

        // 阈值 9600：前 20 天吃满池子，11-30 全天加班；基本工资 = 月薪 × 9600/9600。
        assertEquals(9_600, tight.regularMinutes)
        assertEquals(480, tight.overtimeMinutes)
        assertEquals(1_000_000L, tight.regularPayCents)
        assertEquals(75_000L, tight.overtimePayCents)
        // 阈值 12000：全部进池，基本工资 = 月薪 × 10080/12000，不随排班漂移。
        assertEquals(10_080, roomy.regularMinutes)
        assertEquals(0, roomy.overtimeMinutes)
        assertEquals(840_000L, roomy.regularPayCents)
        // 跟随工时档保持 v1.2.6 口径。
        assertEquals(10_080, legacy.regularMinutes)
        assertEquals(0, legacy.overtimeMinutes)
        assertEquals(999_999L, legacy.regularPayCents)
    }
}

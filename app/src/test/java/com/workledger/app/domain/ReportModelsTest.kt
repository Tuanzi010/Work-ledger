package com.workledger.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportModelsTest {
    private val settings = UserSettings(
        standardMinutes = 480,
        workdays = setOf(
            java.time.DayOfWeek.MONDAY,
            java.time.DayOfWeek.TUESDAY,
            java.time.DayOfWeek.WEDNESDAY,
            java.time.DayOfWeek.THURSDAY,
            java.time.DayOfWeek.FRIDAY,
        ),
        incomeMode = IncomeMode.HOURLY,
        hourlyRateCents = 10_000,
        workdayOvertimeMultiplierBp = 150,
        offdayOvertimeMultiplierBp = 200,
        fixedAllowanceCents = 10_000,
        attendanceBonusCents = 20_000,
        mealAllowanceCents = 1_000,
        transportAllowanceCents = 500,
        deductionCents = 3_000,
        payCycleStartDay = 1,
        payCycleEndDay = 31,
    )

    @Test
    fun fullCycleIncludesDayIncomeAllowancesAndAdjustments() {
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 1), 540),
            WorkDay(
                date = LocalDate.of(2026, 10, 2),
                status = DayStatus.REST,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = null,
                overtimeMinutes = null,
            ),
            WorkDay(
                date = LocalDate.of(2026, 10, 3),
                status = DayStatus.LEAVE,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = null,
                overtimeMinutes = null,
                leaveType = LeaveType.ANNUAL,
                leavePortion = LeavePortion.FULL,
                leavePaid = true,
            ),
        )
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val adjustment = IncomeAdjustment(
            cycleStart = cycle.start,
            cycleEnd = cycle.end,
            type = IncomeAdjustmentType.BONUS,
            amountCents = 50_000,
        )

        val report = ReportMath.build(
            records = days,
            settings = settings,
            adjustments = listOf(adjustment),
            start = cycle.start,
            end = cycle.end,
            generatedOn = LocalDate.of(2026, 10, 30),
        )

        assertEquals(540, report.totalMinutes)
        assertEquals(1, report.workingDays)
        assertEquals(1, report.restDays)
        assertEquals(1, report.leaveDays)
        assertEquals(1, report.fullCycleCount)
        assertEquals(95_000L, report.dayIncomeCents)
        assertEquals(11_500L, report.allowanceCents)
        assertEquals(50_000L, report.oneTimeIncomeCents)
        assertEquals(3_000L, report.fixedDeductionCents)
        assertEquals(153_500L, report.expectedPayCents)
        assertEquals(1, report.monthlyRows.size)
        // 月汇总自 v1.2.3 起与总计同口径：含津贴、一次性收入与扣款。
        assertEquals(153_500L, report.monthlyRows.single().estimatedIncomeCents)
        assertEquals(
            report.expectedPayCents,
            report.monthlyRows.sumOf { it.estimatedIncomeCents },
        )
    }

    @Test
    fun partialCycleDoesNotIncludeCycleOnlyMoney() {
        val report = ReportMath.build(
            records = listOf(workDay(LocalDate.of(2026, 10, 1), 540)),
            settings = settings.copy(
                fixedAllowanceCents = 10_000,
                attendanceBonusCents = 20_000,
                mealAllowanceCents = 1_000,
                transportAllowanceCents = 500,
            ),
            adjustments = listOf(
                IncomeAdjustment(
                    cycleStart = LocalDate.of(2026, 10, 1),
                    cycleEnd = LocalDate.of(2026, 10, 31),
                    type = IncomeAdjustmentType.BONUS,
                    amountCents = 50_000,
                ),
            ),
            start = LocalDate.of(2026, 10, 1),
            end = LocalDate.of(2026, 10, 15),
        )

        assertEquals(0, report.fullCycleCount)
        assertEquals(95_000L, report.dayIncomeCents)
        assertEquals(0L, report.allowanceCents)
        assertEquals(0L, report.oneTimeIncomeCents)
        assertEquals(95_000L, report.expectedPayCents)
    }

    @Test
    fun reportUsesCalendarAdjustedHolidayPayMultipliers() {
        val date = LocalDate.of(2026, 10, 1)
        val holidaySettings = settings.copy(
            hourlyRateCents = 3_000,
            fixedAllowanceCents = 0,
            attendanceBonusCents = 0,
            mealAllowanceCents = 0,
            transportAllowanceCents = 0,
            deductionCents = 0,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(date),
            ),
        )
        val override = CalendarOverride(
            date = date,
            type = CalendarOverrideType.MAKEUP_WORK,
        )

        val report = ReportMath.build(
            records = listOf(workDay(date, 480)),
            settings = holidaySettings,
            adjustments = emptyList(),
            start = date,
            end = date,
            holidayPayMultipliers = holidaySettings.holidayPayMultipliers(
                mapOf(date to override),
            ),
        )

        assertEquals(24_000L, report.dayIncomeCents)
        assertEquals(24_000L, report.dailyRows.single().incomeCents)
        assertEquals(24_000L, report.monthlyRows.single().estimatedIncomeCents)
    }

    @Test
    fun weeklyReportUsesCustomMakeupWorkdayForDailyAndMonthlyIncome() {
        val saturday = LocalDate.of(2026, 10, 31)
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 500_000,
            weekStartsOn = java.time.DayOfWeek.MONDAY,
            fixedAllowanceCents = 0,
            attendanceBonusCents = 0,
            mealAllowanceCents = 0,
            transportAllowanceCents = 0,
            deductionCents = 0,
        )
        val overrides = mapOf(saturday to true)

        val report = ReportMath.build(
            records = listOf(workDay(saturday, 480)),
            settings = weeklySettings,
            adjustments = emptyList(),
            start = saturday,
            end = saturday,
            scheduledWorkdayOverrides = overrides,
        )

        // 2026-10-26..11-01 has five normal workdays plus this makeup Saturday.
        assertEquals(83_333L, report.dayIncomeCents)
        assertEquals(83_333L, report.dailyRows.single().incomeCents)
        assertEquals(83_333L, report.monthlyRows.single().estimatedIncomeCents)
        assertEquals(0L, report.dailyRows.single().overtimeMinutes.toLong())
    }

    @Test
    fun reversedRangeIsNormalizedAndAnnualRowsStayInOrder() {
        val report = ReportMath.build(
            records = listOf(workDay(LocalDate.of(2026, 1, 2), 480)),
            settings = settings,
            adjustments = emptyList(),
            start = LocalDate.of(2026, 12, 31),
            end = LocalDate.of(2026, 1, 1),
        )

        assertEquals(LocalDate.of(2026, 1, 1), report.start)
        assertEquals(LocalDate.of(2026, 12, 31), report.end)
        assertEquals(12, report.monthlyRows.size)
        assertEquals(1, report.monthlyRows.first().month.monthValue)
        assertEquals(12, report.monthlyRows.last().month.monthValue)
    }

    @Test
    fun previousPeriodCrossesYearAndKeepsEqualLength() {
        val period = ReportMath.previousPeriod(
            start = LocalDate.of(2026, 1, 1),
            end = LocalDate.of(2026, 1, 31),
        )

        assertEquals(LocalDate.of(2025, 12, 1), period.start)
        assertEquals(LocalDate.of(2025, 12, 31), period.end)
        assertEquals(31L, period.dayCount)
    }

    @Test
    fun comparisonHandlesPositiveNegativeAndZeroBaselines() {
        val current = ReportMath.build(
            records = listOf(workDay(LocalDate.of(2026, 2, 2), 600)),
            settings = settings,
            adjustments = emptyList(),
            start = LocalDate.of(2026, 2, 1),
            end = LocalDate.of(2026, 2, 28),
        )
        val previous = ReportMath.build(
            records = listOf(workDay(LocalDate.of(2026, 1, 5), 480)),
            settings = settings,
            adjustments = emptyList(),
            start = LocalDate.of(2026, 1, 1),
            end = LocalDate.of(2026, 1, 31),
        )
        val comparison = ReportMath.compare(current, previous)

        assertEquals(120, comparison.minutesDelta)
        assertEquals(25, comparison.minutesPercent)
        assertEquals(0, comparison.workingDaysDelta)
        assertTrue(comparison.dayIncomeDeltaCents > 0)
        assertTrue(comparison.hasPreviousData)
        assertNull(ReportMath.percentDelta(current = 10, previous = 0))
    }

    @Test
    fun plainTextKeepsEstimateDisclaimerAndMonthlyComparison() {
        val report = ReportMath.build(
            records = listOf(workDay(LocalDate.of(2026, 10, 1), 480)),
            settings = settings,
            adjustments = emptyList(),
            start = LocalDate.of(2026, 10, 1),
            end = LocalDate.of(2026, 10, 31),
        )
        val text = ReportExport.plainText(report, "我的工作")

        assertTrue(text.contains("2026-10"))
        assertTrue(text.contains("预计应发"))
        assertTrue(text.contains("【月度对比】"))
        assertTrue(text.contains("实际工资以单位结算为准"))
    }

    @Test
    fun icsEscapesTextAndExportsOneEventPerRecord() {
        val days = listOf(
            workDay(
                date = LocalDate.of(2026, 10, 1),
                totalMinutes = 480,
                note = "项目,复盘;加班",
            ),
            WorkDay(
                date = LocalDate.of(2026, 10, 2),
                status = DayStatus.LEAVE,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = null,
                overtimeMinutes = null,
                leaveType = LeaveType.SICK,
            ),
        )
        val report = ReportMath.build(
            records = days,
            settings = settings,
            adjustments = emptyList(),
            start = LocalDate.of(2026, 10, 1),
            end = LocalDate.of(2026, 10, 2),
        )
        val ics = ReportExport.toIcs(
            report = report,
            profileName = "测试,工作",
            stamp = Instant.parse("2026-10-30T00:00:00Z"),
        )

        assertEquals(2, Regex("BEGIN:VEVENT").findAll(ics).count())
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261001"))
        assertTrue(ics.contains("项目\\,复盘\\;加班"))
        assertTrue(ics.contains("测试\\,工作"))
        assertTrue(ics.contains("DTSTAMP:20261030T000000Z"))
    }

    @Test
    fun weeklyAnnualReportKeepsTwelveMonthRowsAndNoDuplicateDayPay() {
        val weeklySettings = settings.copy(
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 700_000,
            weekStartsOn = java.time.DayOfWeek.MONDAY,
            fixedAllowanceCents = 0,
            attendanceBonusCents = 0,
            mealAllowanceCents = 0,
            transportAllowanceCents = 0,
            deductionCents = 0,
        )
        val records = (0 until 365)
            .map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
            .filter { it.dayOfWeek.value in 1..5 }
            .map { workDay(it, 480) }

        val report = ReportMath.build(
            records = records,
            settings = weeklySettings,
            adjustments = emptyList(),
            start = LocalDate.of(2026, 1, 1),
            end = LocalDate.of(2026, 12, 31),
        )

        assertEquals(12, report.monthlyRows.size)
        assertEquals(261, report.workingDays)
        assertEquals(261, report.dailyRows.size)
        assertTrue(report.monthlyRows.all { it.estimatedIncomeCents > 0L })
        assertEquals(
            report.dailyRows.sumOf { it.incomeCents },
            report.monthlyRows.sumOf { it.estimatedIncomeCents },
        )
        assertEquals(36_540_000L, report.dayIncomeCents)
        assertEquals(report.dayIncomeCents, report.expectedPayCents)
    }

    @Test
    fun monthlyRowsSumMatchesTotalForAllIncomeModes() {
        val records = listOf(
            workDay(LocalDate.of(2026, 10, 5), 540),
            workDay(LocalDate.of(2026, 10, 6), 480),
            workDay(LocalDate.of(2026, 11, 3), 480),
            workDay(LocalDate.of(2026, 11, 4), 600),
            workDay(LocalDate.of(2026, 12, 1), 480),
        )
        val cycles = listOf(
            PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31),
            PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30),
            PayCycle.forMonth(YearMonth.of(2026, 12), 1, 31),
        )
        val adjustments = listOf(
            IncomeAdjustment(
                cycleStart = cycles[1].start,
                cycleEnd = cycles[1].end,
                type = IncomeAdjustmentType.BONUS,
                amountCents = 30_000,
            ),
        )
        val modes = listOf(
            IncomeMode.HOURLY,
            IncomeMode.DAILY,
            IncomeMode.MONTHLY,
            IncomeMode.WEEKLY,
        )

        modes.forEach { mode ->
            val report = ReportMath.build(
                records = records,
                settings = settings.copy(
                    incomeMode = mode,
                    dailySalaryCents = 40_000,
                    monthlySalaryCents = 800_000,
                    weeklySalaryCents = 200_000,
                    weekStartsOn = java.time.DayOfWeek.MONDAY,
                ),
                adjustments = adjustments,
                start = LocalDate.of(2026, 10, 1),
                end = LocalDate.of(2026, 12, 31),
                generatedOn = LocalDate.of(2026, 12, 31),
            )

            val monthSum = report.monthlyRows.sumOf { it.estimatedIncomeCents }
            val tolerance = 1L * report.monthlyRows.size
            assertTrue(
                "$mode 月汇总 $monthSum 与总计 ${report.expectedPayCents} 偏差超限",
                kotlin.math.abs(monthSum - report.expectedPayCents) <= tolerance,
            )
            assertTrue(
                "$mode 月汇总不应含 0 以外的负值",
                report.monthlyRows.all { it.estimatedIncomeCents >= 0L },
            )
        }
    }

    @Test
    fun oneTimeIncomeLandsInCycleStartMonthOnly() {
        val records = listOf(workDay(LocalDate.of(2026, 10, 5), 480))
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val report = ReportMath.build(
            records = records,
            settings = settings.copy(
                fixedAllowanceCents = 0,
                attendanceBonusCents = 0,
                mealAllowanceCents = 0,
                transportAllowanceCents = 0,
                deductionCents = 0,
            ),
            adjustments = listOf(
                IncomeAdjustment(
                    cycleStart = cycle.start,
                    cycleEnd = cycle.end,
                    type = IncomeAdjustmentType.BONUS,
                    amountCents = 50_000,
                ),
            ),
            start = LocalDate.of(2026, 10, 1),
            end = LocalDate.of(2026, 11, 30),
            generatedOn = LocalDate.of(2026, 11, 30),
        )

        val october = report.monthlyRows.first { it.month.monthValue == 10 }
        val november = report.monthlyRows.first { it.month.monthValue == 11 }
        assertEquals(50_000L + report.dailyRows.single().incomeCents, october.estimatedIncomeCents)
        assertEquals(0L, november.estimatedIncomeCents)
    }
    private fun workDay(
        date: LocalDate,
        totalMinutes: Int,
        note: String = "",
    ): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = null,
        note = note,
    )
}

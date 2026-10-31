package com.workledger.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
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
        assertEquals(95_000L, report.monthlyRows.single().estimatedIncomeCents)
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

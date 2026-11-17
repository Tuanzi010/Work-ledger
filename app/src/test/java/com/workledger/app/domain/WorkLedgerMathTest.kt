package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class WorkLedgerMathTest {
    @Test
    fun parseHours_acceptsHalfHourAndRoundsToNearestStep() {
        assertEquals(510, WorkLedgerMath.parseHoursToMinutes("8.5"))
        assertEquals(510, WorkLedgerMath.parseHoursToMinutes("8.3"))
        assertEquals(480, WorkLedgerMath.parseHoursToMinutes("8.2"))
        assertEquals(30, WorkLedgerMath.parseHoursToMinutes("0.5"))
        assertEquals(1440, WorkLedgerMath.parseHoursToMinutes("24"))
    }

    @Test
    fun parseHours_rejectsInvalidOrOutOfRangeInput() {
        assertNull(WorkLedgerMath.parseHoursToMinutes(""))
        assertNull(WorkLedgerMath.parseHoursToMinutes("abc"))
        assertNull(WorkLedgerMath.parseHoursToMinutes("-1"))
        assertNull(WorkLedgerMath.parseHoursToMinutes("24.5"))
    }

    @Test
    fun customOvertimeAndMultiplier_keepMinuteAndBasisPointPrecision() {
        assertEquals(75, WorkLedgerMath.parseDurationHoursToMinutes("1.25"))
        assertEquals(498, WorkLedgerMath.parseDurationHoursToMinutes("8.3"))
        assertEquals(0, WorkLedgerMath.parseDurationHoursToMinutes("0"))
        assertNull(WorkLedgerMath.parseDurationHoursToMinutes("-0.5"))

        assertEquals(130, WorkLedgerMath.parseMultiplierToBasisPoints("1.3"))
        assertEquals(125, WorkLedgerMath.parseMultiplierToBasisPoints("1.25×"))
        assertEquals(200, WorkLedgerMath.parseMultiplierToBasisPoints("2"))
        assertNull(WorkLedgerMath.parseMultiplierToBasisPoints("0.99"))
        assertNull(WorkLedgerMath.parseMultiplierToBasisPoints("5.01"))
    }

    @Test
    fun formatHours_usesHalfHourNotation() {
        assertEquals("8", WorkLedgerMath.formatHours(480))
        assertEquals("8.5", WorkLedgerMath.formatHours(510))
        assertEquals("0.5", WorkLedgerMath.formatHours(30))
        assertEquals("9.25", WorkLedgerMath.formatHours(555))
    }

    @Test
    fun timedWork_calculatesDayShiftBreakAndRounding() {
        val calculation = WorkLedgerMath.calculateTimedWork(
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 18 * 60 + 3,
            breakMinutes = 60,
            timeRoundingMinutes = 5,
        )

        assertEquals(543, calculation?.spanMinutes)
        assertEquals(60, calculation?.breakMinutes)
        assertEquals(483, calculation?.netMinutes)
        assertEquals(485, calculation?.roundedMinutes)
        assertEquals(false, calculation?.crossesMidnight)
        assertEquals(2, calculation?.roundingDifferenceMinutes)
        assertEquals("18:03", WorkLedgerMath.formatMinuteOfDay(18 * 60 + 3))
    }

    @Test
    fun timedWork_handlesOvernightShiftAndValidation() {
        val overnight = WorkLedgerMath.calculateTimedWork(
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 6 * 60 + 30,
            breakMinutes = 30,
            timeRoundingMinutes = 15,
        )

        assertEquals(510, overnight?.spanMinutes)
        assertEquals(480, overnight?.netMinutes)
        assertEquals(480, overnight?.roundedMinutes)
        assertEquals(true, overnight?.crossesMidnight)
        assertNull(
            WorkLedgerMath.calculateTimedWork(
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 9 * 60,
                breakMinutes = 0,
                timeRoundingMinutes = 5,
            ),
        )
        assertNull(
            WorkLedgerMath.calculateTimedWork(
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 10 * 60,
                breakMinutes = 60,
                timeRoundingMinutes = 5,
            ),
        )
    }

    @Test
    fun timedWork_roundsToSupportedNearestSteps() {
        assertEquals(5, WorkLedgerMath.roundDuration(7, 5))
        assertEquals(0, WorkLedgerMath.roundDuration(7, 15))
        assertEquals(15, WorkLedgerMath.roundDuration(8, 15))
        assertEquals(0, WorkLedgerMath.roundDuration(14, 30))
        assertEquals(30, WorkLedgerMath.roundDuration(16, 30))
        assertEquals(1440, WorkLedgerMath.roundDuration(1438, 5))
    }

    @Test
    fun parseMoney_acceptsYuanInputAndRejectsInvalidRates() {
        assertEquals(3000, WorkLedgerMath.parseYuanToCents("30"))
        assertEquals(3050, WorkLedgerMath.parseYuanToCents("30.5"))
        assertEquals(123450, WorkLedgerMath.parseYuanToCents("1,234.5"))
        assertEquals(123450, WorkLedgerMath.parseYuanToCents("1，234.5"))
        assertEquals(0, WorkLedgerMath.parseYuanToCents("0"))
        assertNull(WorkLedgerMath.parseYuanToCents(""))
        assertNull(WorkLedgerMath.parseYuanToCents("-1"))
        assertNull(WorkLedgerMath.parseYuanToCents("10000"))
        assertNull(WorkLedgerMath.parseMoneyToCents("999999999.99"))
        assertNull(WorkLedgerMath.parseYuanToCents("abc"))
    }

    @Test
    fun formatMoneyAndMultiplier_useChineseGroupingAndCompactRates() {
        assertEquals("30", WorkLedgerMath.formatHourlyRate(3000))
        assertEquals("30.5", WorkLedgerMath.formatHourlyRate(3050))
        assertEquals("¥285.00", WorkLedgerMath.formatMoney(28500))
        assertEquals("¥1,234.56", WorkLedgerMath.formatMoney(123456))
        assertEquals("1.5×", WorkLedgerMath.formatMultiplier(150))
        assertEquals("2×", WorkLedgerMath.formatMultiplier(200))
    }

    @Test
    fun summary_handlesHalfDayRestAndLeave() {
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 1), totalMinutes = 510),
            workDay(LocalDate.of(2026, 10, 2), totalMinutes = 600),
            workDay(LocalDate.of(2026, 10, 3), totalMinutes = 30),
            workDay(LocalDate.of(2026, 10, 4), status = DayStatus.REST, totalMinutes = 0),
            workDay(LocalDate.of(2026, 10, 5), status = DayStatus.LEAVE, totalMinutes = 0),
        )

        val summary = WorkLedgerMath.summarize(days, standardMinutes = 480)

        assertEquals(1140, summary.totalMinutes)
        assertEquals(990, summary.regularMinutes)
        assertEquals(150, summary.overtimeMinutes)
        assertEquals(3, summary.workingDays)
        assertEquals(1, summary.restDays)
        assertEquals(1, summary.leaveDays)
    }

    @Test
    fun summary_prefersExplicitOvertime() {
        val day = workDay(
            date = LocalDate.of(2026, 10, 6),
            totalMinutes = 600,
            overtimeMinutes = 0,
        )

        val summary = WorkLedgerMath.summarize(listOf(day), standardMinutes = 480)

        assertEquals(600, summary.totalMinutes)
        assertEquals(600, summary.regularMinutes)
        assertEquals(0, summary.overtimeMinutes)
    }

    @Test
    fun summaryInsights_handleAverageAndOvertimeShare() {
        val summary = MonthSummary(
            totalMinutes = 1830,
            regularMinutes = 1440,
            overtimeMinutes = 390,
            workingDays = 3,
        )

        assertEquals(610, WorkLedgerMath.averageMinutesPerWorkingDay(summary))
        assertEquals(21, WorkLedgerMath.overtimePercentage(summary))
        assertEquals(0, WorkLedgerMath.averageMinutesPerWorkingDay(MonthSummary()))
        assertEquals(0, WorkLedgerMath.overtimePercentage(MonthSummary()))
    }

    @Test
    fun monthInsight_splitsScheduleFindsLongestDayAndPlansHours() {
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 1), totalMinutes = 480),
            workDay(LocalDate.of(2026, 10, 2), totalMinutes = 600),
            workDay(LocalDate.of(2026, 10, 3), totalMinutes = 240),
            workDay(
                LocalDate.of(2026, 10, 5),
                status = DayStatus.LEAVE,
                totalMinutes = 0,
            ),
        )
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )

        val insight = WorkLedgerMath.buildMonthlyInsight(
            month = YearMonth.of(2026, 10),
            days = days,
            settings = UserSettings(
                standardMinutes = 480,
                workdays = weekdays,
            ),
        )

        assertEquals(1320, insight.summary.totalMinutes)
        assertEquals(1080, insight.scheduledMinutes)
        assertEquals(240, insight.unscheduledMinutes)
        assertEquals(LocalDate.of(2026, 10, 2), insight.longestDay?.date)
        assertEquals(22, insight.plannedDays)
        assertEquals(10560, insight.plannedMinutes)
        assertEquals(13, WorkLedgerMath.completionPercentage(1320, 10560))
    }

    @Test
    fun completionPercentage_handlesNoPlanAndOvershoot() {
        assertEquals(0, WorkLedgerMath.completionPercentage(480, 0))
        assertEquals(0, WorkLedgerMath.completionPercentage(0, 480))
        assertEquals(114, WorkLedgerMath.completionPercentage(12000, 10560))
    }

    @Test
    fun dayIncome_splitsWorkdayOvertimeAtConfiguredMultiplier() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )
        val day = workDay(LocalDate.of(2026, 10, 29), totalMinutes = 540)

        val income = WorkLedgerMath.calculateDayIncome(
            day = day,
            standardMinutes = 480,
            workdays = weekdays,
            hourlyRateCents = 3000,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
        )

        assertEquals(480, income.regularMinutes)
        assertEquals(60, income.overtimeMinutes)
        assertEquals(150, income.overtimeMultiplierBp)
        assertEquals(24000L, income.regularPayCents)
        assertEquals(4500L, income.overtimePayCents)
        assertEquals(28500L, income.totalPayCents)
    }

    @Test
    fun dayIncome_usesOffdayMultiplierForAllRecordedHours() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )
        val sunday = workDay(LocalDate.of(2026, 11, 1), totalMinutes = 540)

        val income = WorkLedgerMath.calculateDayIncome(
            day = sunday,
            standardMinutes = 480,
            workdays = weekdays,
            hourlyRateCents = 3000,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
        )

        assertEquals(0, income.regularMinutes)
        assertEquals(540, income.overtimeMinutes)
        assertEquals(200, income.overtimeMultiplierBp)
        assertEquals(0L, income.regularPayCents)
        assertEquals(54000L, income.overtimePayCents)
        assertEquals(54000L, income.totalPayCents)
    }

    @Test
    fun incomeSummary_separatesWorkdayAndOffdayOvertime() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 29), totalMinutes = 540),
            workDay(LocalDate.of(2026, 11, 1), totalMinutes = 540),
        )

        val income = WorkLedgerMath.calculateIncome(
            days = days,
            standardMinutes = 480,
            workdays = weekdays,
            hourlyRateCents = 3000,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
        )

        assertEquals(480, income.regularMinutes)
        assertEquals(600, income.overtimeMinutes)
        assertEquals(60, income.workdayOvertimeMinutes)
        assertEquals(540, income.offdayOvertimeMinutes)
        assertEquals(24000L, income.regularPayCents)
        assertEquals(4500L, income.workdayOvertimePayCents)
        assertEquals(54000L, income.offdayOvertimePayCents)
        assertEquals(82500L, income.totalPayCents)
    }

    @Test
    fun validator_blocksFutureZeroWorkAndBadOvertime() {
        val today = LocalDate.of(2026, 10, 29)

        val future = draft(date = today.plusDays(1), totalMinutes = 480)
        val zeroWork = draft(date = today, totalMinutes = 0)
        val tooMuchOvertime = draft(
            date = today,
            totalMinutes = 480,
            overtimeMinutes = 600,
        )

        assertEquals("未来日期还不能记录", WorkDayValidator.validate(future, today))
        assertEquals(
            "工作时长需大于 0；休息请切换状态",
            WorkDayValidator.validate(zeroWork, today),
        )
        assertEquals(
            "加班时长不能超过总工时",
            WorkDayValidator.validate(tooMuchOvertime, today),
        )
    }

    @Test
    fun validator_allowsRestAndLeaveWithoutHours() {
        val today = LocalDate.of(2026, 10, 29)
        val rest = draft(
            date = today,
            status = DayStatus.REST,
            totalMinutes = 0,
        )
        val leave = draft(
            date = today,
            status = DayStatus.LEAVE,
            totalMinutes = 0,
        )

        assertNull(WorkDayValidator.validate(rest, today))
        assertNull(WorkDayValidator.validate(leave, today))
    }

    @Test
    fun validator_acceptsTimedDraftAndRejectsMismatchedTotal() {
        val today = LocalDate.of(2026, 10, 29)
        val valid = draft(
            date = today,
            totalMinutes = 480,
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 18 * 60,
            breakMinutes = 60,
            timeRoundingMinutes = 5,
        )
        val mismatched = valid.copy(totalMinutes = 510)

        assertNull(WorkDayValidator.validate(valid, today))
        assertEquals(
            "起止时间与总工时不一致，请重新计算",
            WorkDayValidator.validate(mismatched, today),
        )
    }

    @Test
    fun validator_canExplicitlyAllowFutureForReadOnlyPlanValidation() {
        val today = LocalDate.of(2026, 10, 29)
        val future = draft(
            date = today.plusDays(3),
            totalMinutes = 480,
        )

        assertNull(WorkDayValidator.validate(future, today, allowFuture = true))
        assertEquals(
            "未来日期还不能记录",
            WorkDayValidator.validate(future, today, allowFuture = false),
        )
    }

    private fun draft(
        date: LocalDate,
        status: DayStatus = DayStatus.WORKING,
        totalMinutes: Int,
        overtimeMinutes: Int? = null,
        startMinuteOfDay: Int? = null,
        endMinuteOfDay: Int? = null,
        breakMinutes: Int? = null,
        timeRoundingMinutes: Int? = null,
    ): DayDraft {
        return DayDraft(
            date = date,
            status = status,
            shift = ShiftType.DAY,
            totalMinutes = totalMinutes,
            overtimeMinutes = overtimeMinutes,
            note = "",
            startMinuteOfDay = startMinuteOfDay,
            endMinuteOfDay = endMinuteOfDay,
            breakMinutes = breakMinutes,
            timeRoundingMinutes = timeRoundingMinutes,
        )
    }

    private fun workDay(
        date: LocalDate,
        status: DayStatus = DayStatus.WORKING,
        totalMinutes: Int,
        overtimeMinutes: Int? = null,
    ): WorkDay {
        return WorkDay(
            date = date,
            status = status,
            shift = ShiftType.DAY,
            totalMinutes = totalMinutes,
            regularMinutes = null,
            overtimeMinutes = overtimeMinutes,
        )
    }
}

package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class IncomeSettingsTest {
    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    @Test
    fun weeklyModeUsesItsOwnIncomeFlagAndSevenDaySchedule() {
        val settings = UserSettings(
            incomeMode = IncomeMode.WEEKLY,
            hourlyRateCents = 9_999,
            monthlySalaryCents = 999_999,
            weeklySalaryCents = 200_000,
            weekStartsOn = DayOfWeek.SUNDAY,
            goalPeriodMode = GoalPeriodMode.PAY_CYCLE,
        )

        assertTrue(settings.hasIncomeConfigured)
        assertEquals(
            WeeklyPayCycleSchedule(DayOfWeek.SUNDAY),
            settings.payCycleSchedule(),
        )
        val cycle = settings.payCycleContaining(LocalDate.of(2026, 12, 31))
        assertEquals(LocalDate.of(2026, 12, 27), cycle.start)
        assertEquals(LocalDate.of(2027, 1, 2), cycle.end)
        val goal = settings.goalRangeContaining(LocalDate.of(2026, 12, 31))
        assertEquals(cycle.start, goal.startDate)
        assertEquals(cycle.end, goal.endDate)
        assertEquals(GoalPeriodMode.PAY_CYCLE, goal.mode)

        val missingWeeklySalary = settings.copy(weeklySalaryCents = 0)
        assertFalse(missingWeeklySalary.hasIncomeConfigured)
    }

    @Test
    fun payCycle_handlesCrossMonthShortMonthAndContainingDate() {
        val october = PayCycle.forMonth(YearMonth.of(2026, 10), 26, 25)
        assertEquals(LocalDate.of(2026, 10, 26), october.start)
        assertEquals(LocalDate.of(2026, 11, 25), october.end)
        assertEquals("10月26日 – 11月25日", october.label)

        val february = PayCycle.forMonth(YearMonth.of(2026, 2), 31, 30)
        assertEquals(LocalDate.of(2026, 2, 28), february.start)
        assertEquals(LocalDate.of(2026, 3, 30), february.end)

        val containing = PayCycle.containing(LocalDate.of(2026, 1, 10), 26, 25)
        assertEquals(LocalDate.of(2025, 12, 26), containing.start)
        assertEquals(LocalDate.of(2026, 1, 25), containing.end)
        assertTrue(containing.contains(LocalDate.of(2026, 1, 10)))

        val wholeMonth = PayCycle.forMonth(YearMonth.of(2026, 2), 1, 31)
        assertEquals(LocalDate.of(2026, 2, 1), wholeMonth.start)
        assertEquals(LocalDate.of(2026, 2, 28), wholeMonth.end)
    }

    @Test
    fun payCycle_shortMonthBoundaryDoesNotOverlapNextCycle() {
        val january = PayCycle.forMonth(YearMonth.of(2026, 1), 31, 30)
        val february = PayCycle.forMonth(YearMonth.of(2026, 2), 31, 30)

        assertEquals(LocalDate.of(2026, 2, 27), january.end)
        assertEquals(LocalDate.of(2026, 2, 28), february.start)
        assertFalse(january.contains(february.start))
        assertTrue(february.contains(LocalDate.of(2026, 2, 28)))
    }

    @Test
    fun hourlyIncome_addsConfiguredAllowancesAndDeduction() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 3000,
            workdays = weekdays,
            fixedAllowanceCents = 30_000,
            attendanceBonusCents = 20_000,
            mealAllowanceCents = 1_500,
            transportAllowanceCents = 1_000,
            deductionCents = 5_000,
        )
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 29), totalMinutes = 540),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(days, settings, cycle)

        assertEquals(24_000L, income.regularPayCents)
        assertEquals(4_500L, income.overtimePayCents)
        assertEquals(30_000L, income.fixedAllowanceCents)
        assertEquals(20_000L, income.attendanceBonusCents)
        assertEquals(1_500L, income.mealAllowanceCents)
        assertEquals(1_000L, income.transportAllowanceCents)
        assertEquals(5_000L, income.deductionCents)
        assertEquals(76_000L, income.expectedPayCents)
    }

    @Test
    fun attendanceBonus_disappearsWhenCycleHasLeave() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            hourlyRateCents = 3000,
            workdays = weekdays,
            attendanceBonusCents = 20_000,
        )
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 29), totalMinutes = 480),
            workDay(
                LocalDate.of(2026, 10, 30),
                status = DayStatus.LEAVE,
                totalMinutes = 0,
            ),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(days, settings, cycle)

        assertEquals(0L, income.attendanceBonusCents)
        assertEquals(24_000L, income.expectedPayCents)
    }

    @Test
    fun monthlyIncome_proratesBaseAndUsesDerivedOvertimeRate() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 800_000,
            workdays = weekdays,
            standardMinutes = 480,
            fixedAllowanceCents = 30_000,
            attendanceBonusCents = 20_000,
            mealAllowanceCents = 1_500,
            transportAllowanceCents = 1_000,
            deductionCents = 5_000,
        )
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 29), totalMinutes = 540),
        )

        val plannedDays = WorkLedgerMath.plannedDays(
            cycle.start,
            cycle.end,
            weekdays,
        )
        val derivedRate = WorkLedgerMath.derivedHourlyRateCents(settings, plannedDays)
        val income = WorkLedgerMath.calculateIncomeForSettings(days, settings, cycle)

        assertEquals(22, plannedDays)
        assertEquals(4_545, derivedRate)
        assertEquals(36_364L, income.regularPayCents)
        assertEquals(6_818L, income.overtimePayCents)
        assertEquals(90_682L, income.expectedPayCents)
    }

    @Test
    fun monthlyIncome_treatsOffdayWorkAsFullyOvertime() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 800_000,
            workdays = weekdays,
            standardMinutes = 480,
        )
        val sunday = workDay(LocalDate.of(2026, 11, 1), totalMinutes = 480)

        val income = WorkLedgerMath.calculateIncomeForSettings(
            listOf(sunday),
            settings,
            cycle,
        )

        assertEquals(0, income.regularMinutes)
        assertEquals(480, income.overtimeMinutes)
        assertEquals(0L, income.regularPayCents)
        assertTrue(income.overtimePayCents > 0)
    }

    @Test
    fun paidLeave_hourlyFullAndHalfDayUseStandardMinutes() {
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
        )
        val full = leaveDay(
            LocalDate.of(2026, 10, 29),
            LeavePortion.FULL,
            paid = true,
        )
        val morning = leaveDay(
            LocalDate.of(2026, 10, 30),
            LeavePortion.MORNING,
            paid = true,
        )
        val unpaid = leaveDay(
            LocalDate.of(2026, 11, 2),
            LeavePortion.FULL,
            paid = false,
        )

        val fullIncome = WorkLedgerMath.calculateDayIncomeForSettings(full, settings)
        val morningIncome = WorkLedgerMath.calculateDayIncomeForSettings(
            morning,
            settings,
        )
        val unpaidIncome = WorkLedgerMath.calculateDayIncomeForSettings(
            unpaid,
            settings,
        )

        assertEquals(480, fullIncome.paidLeaveMinutes)
        assertEquals(24_000L, fullIncome.leavePayCents)
        assertEquals(240, morningIncome.paidLeaveMinutes)
        assertEquals(12_000L, morningIncome.leavePayCents)
        assertEquals(0, unpaidIncome.paidLeaveMinutes)
        assertEquals(0L, unpaidIncome.leavePayCents)
    }

    @Test
    fun paidLeave_onNonScheduledDayNeverPays() {
        val settings = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
        )
        val sundayLeave = leaveDay(
            LocalDate.of(2026, 11, 1),
            LeavePortion.FULL,
            paid = true,
        )

        val income = WorkLedgerMath.calculateDayIncomeForSettings(
            sundayLeave,
            settings,
        )

        assertEquals(0, income.paidLeaveMinutes)
        assertEquals(0L, income.leavePayCents)
    }

    @Test
    fun paidLeave_monthlyUsesCycleDailyRateForFullAndHalfDay() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 800_000,
            standardMinutes = 480,
            workdays = weekdays,
        )
        val full = leaveDay(
            LocalDate.of(2026, 10, 29),
            LeavePortion.FULL,
            paid = true,
        )
        val half = leaveDay(
            LocalDate.of(2026, 10, 30),
            LeavePortion.AFTERNOON,
            paid = true,
        )

        val fullIncome = WorkLedgerMath.calculateIncomeForSettings(
            listOf(full),
            settings,
            cycle,
        )
        val halfIncome = WorkLedgerMath.calculateIncomeForSettings(
            listOf(half),
            settings,
            cycle,
        )

        assertEquals(36_364L, fullIncome.leavePayCents)
        assertEquals(18_182L, halfIncome.leavePayCents)
        assertEquals(480, fullIncome.paidLeaveMinutes)
        assertEquals(240, halfIncome.paidLeaveMinutes)
    }

    @Test
    fun attendanceBonus_reportsEveryStatusAndHalfLeaveStillBreaksIt() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val base = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
            attendanceBonusCents = 20_000,
        )
        val working = workDay(LocalDate.of(2026, 10, 28), totalMinutes = 480)
        val halfLeave = leaveDay(
            LocalDate.of(2026, 10, 29),
            LeavePortion.MORNING,
            paid = true,
        )

        val noAttendance = WorkLedgerMath.calculateIncomeForSettings(
            emptyList(),
            base,
            cycle,
        )
        val leavePresent = WorkLedgerMath.calculateIncomeForSettings(
            listOf(working, halfLeave),
            base,
            cycle,
        )
        val hit = WorkLedgerMath.calculateIncomeForSettings(
            listOf(working),
            base,
            cycle,
        )
        val notConfigured = WorkLedgerMath.calculateIncomeForSettings(
            listOf(working),
            base.copy(attendanceBonusCents = 0),
            cycle,
        )

        assertEquals(
            AttendanceBonusStatus.NO_ATTENDANCE,
            noAttendance.attendanceBonusStatus,
        )
        assertEquals(
            AttendanceBonusStatus.LEAVE_PRESENT,
            leavePresent.attendanceBonusStatus,
        )
        assertEquals(0L, leavePresent.attendanceBonusCents)
        assertEquals(AttendanceBonusStatus.HIT, hit.attendanceBonusStatus)
        assertEquals(20_000L, hit.attendanceBonusCents)
        assertEquals(
            AttendanceBonusStatus.NOT_CONFIGURED,
            notConfigured.attendanceBonusStatus,
        )
    }

    @Test
    fun paidHalfLeave_doesNotChangeMealTransportOrAttendanceCount() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
            mealAllowanceCents = 1_500,
            transportAllowanceCents = 1_000,
        )
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 28), totalMinutes = 480),
            leaveDay(
                LocalDate.of(2026, 10, 29),
                LeavePortion.AFTERNOON,
                paid = true,
            ),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(days, settings, cycle)

        assertEquals(1, WorkLedgerMath.summarize(days, 480, weekdays).workingDays)
        assertEquals(1, WorkLedgerMath.summarize(days, 480, weekdays).halfLeaveDays)
        assertEquals(1_500L, income.mealAllowanceCents)
        assertEquals(1_000L, income.transportAllowanceCents)
        assertEquals(12_000L, income.leavePayCents)
    }

    @Test
    fun oneTimeAdjustments_onlyEnterTheExactCycleAndAreGroupedByType() {
        val october = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val september = PayCycle.forMonth(YearMonth.of(2026, 9), 1, 30)
        val settings = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
        )
        val days = listOf(workDay(LocalDate.of(2026, 10, 28), totalMinutes = 480))
        val adjustments = listOf(
            adjustment(october, IncomeAdjustmentType.BONUS, 50_000),
            adjustment(october, IncomeAdjustmentType.ALLOWANCE, 10_000),
            adjustment(october, IncomeAdjustmentType.BACK_PAY, 20_000),
            adjustment(october, IncomeAdjustmentType.DEDUCTION, 5_000),
            adjustment(september, IncomeAdjustmentType.BONUS, 99_000),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = days,
            settings = settings,
            cycle = october,
            adjustments = adjustments,
        )

        assertEquals(50_000L, income.oneTimeBonusCents)
        assertEquals(10_000L, income.oneTimeAllowanceCents)
        assertEquals(20_000L, income.backPayCents)
        assertEquals(5_000L, income.oneTimeDeductionCents)
        assertEquals(4, income.oneTimeAdjustmentCount)
        assertEquals(99_000L, income.expectedPayCents)
    }

    @Test
    fun customIncomeRules_supportCycleWorkdayAndOneTimeCadences() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
            customIncomeRules = listOf(
                CustomIncomeRule(
                    id = "cycle-allowance",
                    name = "周期补贴",
                    type = IncomeAdjustmentType.ALLOWANCE,
                    amountCents = 5_000,
                    cadence = CustomIncomeCadence.PAY_CYCLE,
                ),
                CustomIncomeRule(
                    id = "daily-allowance",
                    name = "每日补贴",
                    type = IncomeAdjustmentType.ALLOWANCE,
                    amountCents = 1_000,
                    cadence = CustomIncomeCadence.WORKDAY,
                ),
                CustomIncomeRule(
                    id = "one-time-allowance",
                    name = "本月一次性",
                    type = IncomeAdjustmentType.ALLOWANCE,
                    amountCents = 1_000,
                    cadence = CustomIncomeCadence.ONE_TIME,
                    targetCycleStart = cycle.start,
                ),
                CustomIncomeRule(
                    id = "other-cycle",
                    name = "其他周期",
                    type = IncomeAdjustmentType.ALLOWANCE,
                    amountCents = 99_000,
                    cadence = CustomIncomeCadence.ONE_TIME,
                    targetCycleStart = cycle.start.minusMonths(1),
                ),
                CustomIncomeRule(
                    id = "cycle-deduction",
                    name = "周期扣款",
                    type = IncomeAdjustmentType.DEDUCTION,
                    amountCents = 2_000,
                    cadence = CustomIncomeCadence.PAY_CYCLE,
                ),
            ),
        )
        val days = listOf(
            workDay(LocalDate.of(2026, 10, 27), totalMinutes = 480),
            workDay(LocalDate.of(2026, 10, 28), totalMinutes = 480),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(days, settings, cycle)

        assertEquals(8_000L, income.customAllowanceCents)
        assertEquals(2_000L, income.customDeductionCents)
        assertEquals(
            listOf("周期补贴", "每日补贴", "本月一次性", "周期扣款"),
            income.customIncomeAmounts.map(CustomIncomeAmount::name),
        )
        assertEquals(
            listOf(5_000L, 2_000L, 1_000L, 2_000L),
            income.customIncomeAmounts.map(CustomIncomeAmount::amountCents),
        )
        assertEquals(
            8_000L,
            income.allowancePayCents -
                income.fixedAllowanceCents -
                income.attendanceBonusCents -
                income.mealAllowanceCents -
                income.transportAllowanceCents,
        )
        assertEquals(54_000L, income.expectedPayCents)
    }

    @Test
    fun fixedOvertimeHourlyRate_overridesMultiplierForAutomaticOvertime() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
            workdayOvertimeMultiplierBp = 300,
            workdayOvertimeHourlyRateCents = 2500,
        )
        val day = workDay(LocalDate.of(2026, 10, 29), totalMinutes = 600)

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = listOf(day),
            settings = settings,
            cycle = cycle,
        )
        val dayIncome = WorkLedgerMath.calculateDayIncomeForSettings(day, settings)

        assertEquals(120, income.overtimeMinutes)
        assertEquals(24_000L, income.regularPayCents)
        assertEquals(5_000L, income.overtimePayCents)
        assertEquals(29_000L, income.expectedPayCents)
        assertEquals(2500, dayIncome.overtimeHourlyRateCents)
    }

    @Test
    fun expectedPay_neverDropsBelowZero() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 10), 1, 31)
        val settings = UserSettings(
            hourlyRateCents = 3000,
            standardMinutes = 480,
            workdays = weekdays,
            deductionCents = 50_000,
        )
        val days = listOf(workDay(LocalDate.of(2026, 10, 28), totalMinutes = 60))
        val adjustments = listOf(
            adjustment(cycle, IncomeAdjustmentType.DEDUCTION, 50_000),
        )

        val income = WorkLedgerMath.calculateIncomeForSettings(
            days,
            settings,
            cycle,
            adjustments,
        )

        assertEquals(0L, income.expectedPayCents)
    }

    @Test
    fun derivedHourlyRate_extremeMonthlySalaryStaysPositiveAndBounded() {
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = WorkLedgerMath.MAX_MONEY_CENTS,
            standardMinutes = 30,
        )

        val rate = WorkLedgerMath.derivedHourlyRateCents(
            settings = settings,
            plannedDays = 1,
        )

        assertTrue(rate > 0)
        assertEquals(199_999_998, rate)
    }

    @Test
    fun targets_reportCompletionAndMissingTargetsStayZero() {
        assertEquals(50, WorkLedgerMath.completionPercentage(4_000L, 8_000L))
        assertEquals(125, WorkLedgerMath.completionPercentage(10_000L, 8_000L))
        assertEquals(0, WorkLedgerMath.completionPercentage(4_000L, 0L))

        val settings = UserSettings(
            hourlyRateCents = 3000,
            workdays = weekdays,
            monthlyIncomeTargetCents = 800_000,
            monthlyTargetMinutes = 160 * 60,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )
        val insight = WorkLedgerMath.buildCycleInsight(
            month = YearMonth.of(2026, 10),
            anchorDate = LocalDate.of(2026, 10, 1),
            days = listOf(workDay(LocalDate.of(2026, 10, 29), totalMinutes = 480)),
            settings = settings,
        )

        assertEquals(PayCycle.forMonth(YearMonth.of(2026, 10), 26, 25), insight.cycle)
        assertEquals(800_000L, insight.targetIncomeCents)
        assertEquals(9_600, insight.targetMinutes)
        assertEquals(24_000L, insight.income.expectedPayCents)
        assertEquals(3, WorkLedgerMath.completionPercentage(
            insight.income.expectedPayCents,
            insight.targetIncomeCents,
        ))
        assertEquals(5, WorkLedgerMath.completionPercentage(
            insight.summary.totalMinutes,
            insight.targetMinutes,
        ))
    }

    @Test
    fun incomeSettings_keepSeparateHourlyAndMonthlyValues() {
        val settings = UserSettings(
            hourlyRateCents = 3000,
            monthlySalaryCents = 800_000,
            incomeMode = IncomeMode.MONTHLY,
        )

        assertTrue(settings.hasIncomeConfigured)
        assertEquals(3000, settings.copy(incomeMode = IncomeMode.HOURLY).hourlyRateCents)
        assertEquals(
            800_000,
            settings.copy(incomeMode = IncomeMode.HOURLY).monthlySalaryCents,
        )
        assertFalse(
            settings.copy(
                incomeMode = IncomeMode.MONTHLY,
                monthlySalaryCents = 0,
            ).hasIncomeConfigured,
        )
    }

    private fun workDay(
        date: LocalDate,
        status: DayStatus = DayStatus.WORKING,
        totalMinutes: Int,
    ): WorkDay = WorkDay(
        date = date,
        status = status,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = null,
    )

    private fun leaveDay(
        date: LocalDate,
        portion: LeavePortion,
        paid: Boolean,
    ): WorkDay = WorkDay(
        date = date,
        status = DayStatus.LEAVE,
        shift = ShiftType.DAY,
        totalMinutes = 0,
        regularMinutes = null,
        overtimeMinutes = null,
        leaveType = LeaveType.ANNUAL,
        leavePortion = portion,
        leavePaid = paid,
    )

    private fun adjustment(
        cycle: PayCycle,
        type: IncomeAdjustmentType,
        amountCents: Long,
    ): IncomeAdjustment = IncomeAdjustment(
        cycleStart = cycle.start,
        cycleEnd = cycle.end,
        type = type,
        amountCents = amountCents,
        createdAt = 1,
        updatedAt = 2,
    )
}

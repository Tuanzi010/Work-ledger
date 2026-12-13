package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WidgetModelsTest {
    private val monday = LocalDate.of(2026, 10, 26)

    @Test
    fun workingTodayAndWeekSummaryUseOnlyCurrentWeek() {
        val records = listOf(
            day(LocalDate.of(2026, 10, 25), DayStatus.WORKING, 600),
            day(monday, DayStatus.WORKING, 480),
            day(monday.plusDays(1), DayStatus.REST, 0),
            day(monday.plusDays(2), DayStatus.WORKING, 450),
        )

        val snapshot = WidgetSnapshot.build(
            today = monday.plusDays(2),
            records = records,
            settings = UserSettings(),
            profileName = "我的工作",
        )

        assertEquals("今天 7.5h", snapshot.todayStatus)
        assertEquals("本周 15.5h · 出勤 2 天", snapshot.weekSummary)
        assertEquals("已记录，轻触查看或修改", snapshot.hint)
    }

    @Test
    fun leaveAndMissingRecordsHaveReadableStatus() {
        val leave = day(monday, DayStatus.LEAVE, 0).copy(leaveType = LeaveType.ANNUAL)
        val leaveSnapshot = WidgetSnapshot.build(
            today = monday,
            records = listOf(leave),
            settings = UserSettings(),
            profileName = "兼职",
        )
        assertEquals("今天年假", leaveSnapshot.todayStatus)

        val missingSnapshot = WidgetSnapshot.build(
            today = monday.plusDays(5),
            records = emptyList(),
            settings = UserSettings(),
            profileName = "我的工作",
        )
        assertEquals("今天休息，未记录", missingSnapshot.todayStatus)
    }

    @Test
    fun setupIncompleteShowsOnboardingPrompt() {
        val snapshot = WidgetSnapshot.build(
            today = monday,
            records = emptyList(),
            settings = UserSettings(onboardingComplete = false),
            profileName = "我的工作",
            onboardingComplete = false,
        )

        assertEquals("打开记一笔完成设置", snapshot.todayStatus)
        assertEquals("本地记录 · 无需账号", snapshot.weekSummary)
    }

    @Test
    fun monthlyTargetProgressUsesOnlyCurrentMonthRecords() {
        val records = listOf(
            day(LocalDate.of(2026, 9, 30), DayStatus.WORKING, 600),
            day(LocalDate.of(2026, 10, 2), DayStatus.WORKING, 480),
            day(LocalDate.of(2026, 10, 20), DayStatus.WORKING, 240),
            day(LocalDate.of(2026, 10, 21), DayStatus.REST, 0),
        )

        val snapshot = WidgetSnapshot.build(
            today = LocalDate.of(2026, 10, 21),
            records = records,
            monthRecords = records,
            settings = UserSettings(monthlyTargetMinutes = 1_920),
            profileName = "我的工作",
        )

        assertEquals("本月 12h / 32h · 38%", snapshot.targetLabel)
        assertEquals(38, snapshot.targetProgress)
    }

    @Test
    fun payCycleTargetProgressUsesConfiguredCycleAndFutureDatesStayExcluded() {
        val records = listOf(
            day(LocalDate.of(2026, 11, 25), DayStatus.WORKING, 240),
            day(LocalDate.of(2026, 11, 26), DayStatus.WORKING, 120),
            day(LocalDate.of(2026, 11, 30), DayStatus.WORKING, 180),
            day(LocalDate.of(2026, 12, 2), DayStatus.WORKING, 300),
        )

        val snapshot = WidgetSnapshot.build(
            today = LocalDate.of(2026, 11, 30),
            records = records,
            monthRecords = records,
            settings = UserSettings(
                goalPeriodMode = GoalPeriodMode.PAY_CYCLE,
                payCycleStartDay = 26,
                payCycleEndDay = 25,
                monthlyTargetMinutes = 600,
            ),
            profileName = "我的工作",
        )

        assertEquals("本周期 5h / 10h · 50%", snapshot.targetLabel)
        assertEquals(50, snapshot.targetProgress)
    }

    @Test
    fun weeklyPayCycleTargetUsesConfiguredWeekStart() {
        val today = LocalDate.of(2026, 11, 4)
        val records = listOf(
            day(LocalDate.of(2026, 10, 31), DayStatus.WORKING, 60),
            day(LocalDate.of(2026, 11, 1), DayStatus.WORKING, 60),
            day(LocalDate.of(2026, 11, 2), DayStatus.WORKING, 120),
            day(today, DayStatus.WORKING, 180),
            day(LocalDate.of(2026, 11, 7), DayStatus.WORKING, 240),
        )

        val snapshot = WidgetSnapshot.build(
            today = today,
            records = records,
            monthRecords = records,
            settings = UserSettings(
                incomeMode = IncomeMode.WEEKLY,
                weeklySalaryCents = 500_000,
                weekStartsOn = java.time.DayOfWeek.SUNDAY,
                goalPeriodMode = GoalPeriodMode.PAY_CYCLE,
                monthlyTargetMinutes = 600,
            ),
            profileName = "我的工作",
        )

        assertEquals("本周期 6h / 10h · 60%", snapshot.targetLabel)
        assertEquals(60, snapshot.targetProgress)
        assertEquals("本周 6h · 出勤 3 天", snapshot.weekSummary)
    }

    @Test
    fun noMonthlyTargetKeepsWidgetHint() {
        val snapshot = WidgetSnapshot.build(
            today = monday,
            records = emptyList(),
            monthRecords = emptyList(),
            settings = UserSettings(),
            profileName = "我的工作",
        )

        assertEquals(null, snapshot.targetLabel)
        assertEquals(0, snapshot.targetProgress)
        assertEquals("点“记一笔”补上今天的工时", snapshot.hint)
    }

    @Test
    fun thresholdModeAppendsUsedAllowanceToWeekSummary() {
        val today = LocalDate.of(2026, 11, 4)
        val records = listOf(
            day(LocalDate.of(2026, 11, 2), DayStatus.WORKING, 600),
            day(LocalDate.of(2026, 11, 3), DayStatus.WORKING, 600),
            day(today, DayStatus.WORKING, 480),
        )

        val snapshot = WidgetSnapshot.build(
            today = today,
            records = records,
            monthRecords = records,
            cycleRecords = records,
            settings = UserSettings(
                overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
                overtimeCycleThresholdMinutes = 1_500,
            ),
            profileName = "我的工作",
        )

        // 池子 1500：前两天吃 1200，第三天只剩 300。已用额度（25h）与本周总工时
        // （28h）不同，说明桌面显示的是分配后的额度而不是总工时。
        assertEquals("本周 28h · 出勤 3 天 · 额度 25h / 25h", snapshot.weekSummary)
    }

    @Test
    fun followStandardModeKeepsWeekSummaryUnchanged() {
        val today = LocalDate.of(2026, 11, 4)
        val records = listOf(
            day(LocalDate.of(2026, 11, 2), DayStatus.WORKING, 600),
            day(LocalDate.of(2026, 11, 3), DayStatus.WORKING, 600),
            day(today, DayStatus.WORKING, 480),
        )

        val snapshot = WidgetSnapshot.build(
            today = today,
            records = records,
            monthRecords = records,
            cycleRecords = records,
            settings = UserSettings(overtimeMode = OvertimeMode.FOLLOW_STANDARD),
            profileName = "我的工作",
        )

        assertEquals("本周 28h · 出勤 3 天", snapshot.weekSummary)
    }

    @Test
    fun quickRecordSourcePicksLatestWorkingDayAndIgnoresFuture() {
        val records = listOf(
            day(monday, DayStatus.WORKING, 480),
            day(monday.plusDays(1), DayStatus.LEAVE, 0),
            day(monday.plusDays(2), DayStatus.WORKING, 450),
            day(monday.plusDays(3), DayStatus.WORKING, 500),
        )

        val source = latestQuickRecordSource(records, monday.plusDays(2))

        assertEquals(monday.plusDays(2), source?.date)
    }

    private fun day(
        date: LocalDate,
        status: DayStatus,
        minutes: Int,
    ): WorkDay = WorkDay(
        date = date,
        status = status,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = null,
        overtimeMinutes = null,
    )
}

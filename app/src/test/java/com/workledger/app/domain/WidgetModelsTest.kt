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

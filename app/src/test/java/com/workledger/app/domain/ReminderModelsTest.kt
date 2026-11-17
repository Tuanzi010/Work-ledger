package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.DayOfWeek

class ReminderModelsTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun endOfDayReminder_firesTodayWhenStillBeforeConfiguredTime() {
        val settings = UserSettings(
            endOfDayReminderEnabled = true,
            endOfDayReminderMinuteOfDay = 18 * 60,
        )
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 10, 30),
            LocalTime.of(17, 0),
            zone,
        )

        val next = ReminderPlanner.nextEndOfDay(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 10, 30), LocalTime.of(18, 0), zone),
            next,
        )
    }

    @Test
    fun endOfDayReminder_skipsWeekendAndUsesNextWorkday() {
        val settings = UserSettings(
            endOfDayReminderEnabled = true,
            endOfDayReminderMinuteOfDay = 18 * 60,
        )
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 10, 30),
            LocalTime.of(19, 0),
            zone,
        )

        val next = ReminderPlanner.nextEndOfDay(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 11, 2), LocalTime.of(18, 0), zone),
            next,
        )
    }

    @Test
    fun endOfDayReminder_canRunEveryDayWhenWorkdayFilterIsOff() {
        val settings = UserSettings(
            endOfDayReminderEnabled = true,
            endOfDayReminderMinuteOfDay = 9 * 60 + 30,
            reminderWorkdaysOnly = false,
        )
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 11, 6),
            LocalTime.of(10, 0),
            zone,
        )

        val next = ReminderPlanner.nextEndOfDay(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 11, 7), LocalTime.of(9, 30), zone),
            next,
        )
    }

    @Test
    fun monthEndReminder_rollsOverAcrossYearBoundary() {
        val settings = UserSettings(monthEndReminderEnabled = true)
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 12, 31),
            LocalTime.of(19, 0),
            zone,
        )

        val next = ReminderPlanner.nextMonthEnd(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2027, 1, 31), LocalTime.of(18, 0), zone),
            next,
        )
    }

    @Test
    fun cycleEndReminder_usesConfiguredCrossMonthPayCycle() {
        val settings = UserSettings(
            monthEndReminderEnabled = true,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 11, 20),
            LocalTime.of(19, 0),
            zone,
        )

        val next = ReminderPlanner.nextMonthEnd(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 11, 25), LocalTime.of(18, 0), zone),
            next,
        )
    }

    @Test
    fun cycleEndReminder_movesToNextCycleAfterCurrentEndTime() {
        val settings = UserSettings(
            monthEndReminderEnabled = true,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 11, 25),
            LocalTime.of(19, 0),
            zone,
        )

        val next = ReminderPlanner.nextMonthEnd(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 12, 25), LocalTime.of(18, 0), zone),
            next,
        )
    }

    @Test
    fun weeklyCycleEndReminder_usesConfiguredWeekStartAndAdvancesSevenDays() {
        val settings = UserSettings(
            monthEndReminderEnabled = true,
            incomeMode = IncomeMode.WEEKLY,
            weekStartsOn = DayOfWeek.SUNDAY,
        )
        val beforeWeekEnd = ZonedDateTime.of(
            LocalDate.of(2026, 11, 11),
            LocalTime.of(19, 0),
            zone,
        )
        val afterWeekEnd = ZonedDateTime.of(
            LocalDate.of(2026, 11, 14),
            LocalTime.of(19, 0),
            zone,
        )

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 11, 14), LocalTime.of(18, 0), zone),
            ReminderPlanner.nextMonthEnd(settings, beforeWeekEnd),
        )
        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 11, 21), LocalTime.of(18, 0), zone),
            ReminderPlanner.nextMonthEnd(settings, afterWeekEnd),
        )
    }

    @Test
    fun backupReminder_advancesWholeIntervalsFromAnchor() {
        val settings = UserSettings(
            backupReminderEnabled = true,
            backupReminderIntervalDays = 7,
            backupReminderAnchorEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
        )
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 1, 20),
            LocalTime.of(9, 0),
            zone,
        )

        val next = ReminderPlanner.nextBackup(settings, now)

        assertEquals(
            ZonedDateTime.of(LocalDate.of(2026, 1, 22), LocalTime.of(10, 0), zone),
            next,
        )
    }

    @Test
    fun disabledReminders_returnNoSchedule() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 10, 30),
            LocalTime.of(9, 0),
            zone,
        )

        assertTrue(ReminderPlanner.buildSchedule(UserSettings(), now).isEmpty())
        assertNull(
            ReminderPlanner.nextEndOfDay(
                UserSettings(endOfDayReminderEnabled = false),
                now,
            ),
        )
    }
}

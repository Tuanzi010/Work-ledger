package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderActionsTest {
    @Test
    fun endOfDayOffersQuickRecordAndSnooze() {
        val actions = ReminderActionPlanner.actions(ReminderKind.END_OF_DAY)

        assertEquals(
            listOf(ReminderActionType.QUICK_RECORD, ReminderActionType.SNOOZE),
            actions.map(ReminderAction::type),
        )
        assertEquals(listOf("去记一笔", "稍后提醒"), actions.map(ReminderAction::label))
    }

    @Test
    fun monthEndOffersStatisticsAndSnooze() {
        val actions = ReminderActionPlanner.actions(ReminderKind.MONTH_END)

        assertEquals(
            listOf(ReminderActionType.OPEN_STATISTICS, ReminderActionType.SNOOZE),
            actions.map(ReminderAction::type),
        )
    }

    @Test
    fun backupOffersSettingsAndSnooze() {
        val actions = ReminderActionPlanner.actions(ReminderKind.BACKUP)

        assertEquals(
            listOf(ReminderActionType.OPEN_SETTINGS, ReminderActionType.SNOOZE),
            actions.map(ReminderAction::type),
        )
    }

    @Test
    fun everyReminderCanBeSnoozedForThirtyMinutes() {
        assertEquals(30, ReminderActionPlanner.SNOOZE_MINUTES)
        ReminderKind.entries.forEach { kind ->
            assertTrue(
                ReminderActionPlanner.actions(kind)
                    .any { it.type == ReminderActionType.SNOOZE },
            )
        }
    }
}

package com.workledger.app.domain

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

enum class ReminderKind {
    END_OF_DAY,
    MONTH_END,
    BACKUP,
}

data class ReminderOccurrence(
    val kind: ReminderKind,
    val triggerAt: ZonedDateTime,
)

/**
 * 本地提醒只负责在合适的时间提示，不修改记录、不访问网络。
 *
 * 所有时间都按设备当前时区计算。工资周期结束提醒固定为结束日 18:00，
 * 备份提醒从启用当天起按设定间隔重复，并在 10:00 提示。
 */
object ReminderPlanner {
    const val MONTH_END_MINUTE_OF_DAY = 18 * 60
    const val BACKUP_MINUTE_OF_DAY = 10 * 60

    fun nextOccurrence(
        kind: ReminderKind,
        settings: UserSettings,
        now: ZonedDateTime,
    ): ReminderOccurrence? {
        val trigger = when (kind) {
            ReminderKind.END_OF_DAY -> nextEndOfDay(settings, now)
            ReminderKind.MONTH_END -> nextMonthEnd(settings, now)
            ReminderKind.BACKUP -> nextBackup(settings, now)
        } ?: return null
        return ReminderOccurrence(kind = kind, triggerAt = trigger)
    }

    fun buildSchedule(
        settings: UserSettings,
        now: ZonedDateTime,
    ): List<ReminderOccurrence> = ReminderKind.entries.mapNotNull { kind ->
        nextOccurrence(kind, settings, now)
    }

    fun nextEndOfDay(
        settings: UserSettings,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        if (!settings.endOfDayReminderEnabled) return null
        val minute = settings.endOfDayReminderMinuteOfDay.coerceIn(0, 24 * 60 - 1)
        var date = now.toLocalDate()
        repeat(14) {
            val allowedDay = !settings.reminderWorkdaysOnly ||
                date.dayOfWeek in settings.workdays
            if (allowedDay) {
                val candidate = atMinute(date, minute, now)
                if (candidate.isAfter(now)) return candidate
            }
            date = date.plusDays(1)
        }
        return null
    }

    fun nextMonthEnd(
        settings: UserSettings,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        if (!settings.monthEndReminderEnabled) return null
        val currentCycle = settings.payCycleContaining(now.toLocalDate())
        val currentCandidate = atMinute(
            date = currentCycle.end,
            minuteOfDay = MONTH_END_MINUTE_OF_DAY,
            now = now,
        )
        if (currentCandidate.isAfter(now)) {
            return currentCandidate
        }
        val nextCycle = settings.payCycleContaining(
            currentCycle.end.plusDays(1),
        )
        return atMinute(
            date = nextCycle.end,
            minuteOfDay = MONTH_END_MINUTE_OF_DAY,
            now = now,
        )
    }

    fun nextBackup(
        settings: UserSettings,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        if (!settings.backupReminderEnabled) return null
        val interval = settings.backupReminderIntervalDays.coerceIn(1, 365)
        val anchor = settings.backupReminderAnchorEpochDay
            ?.let(LocalDate::ofEpochDay)
            ?: now.toLocalDate()
        var date = anchor.plusDays(interval.toLong())
        if (!date.isAfter(now.toLocalDate())) {
            val daysBehind = ChronoUnit.DAYS.between(date, now.toLocalDate())
            val steps = daysBehind / interval + 1
            date = date.plusDays(steps * interval)
        }
        var candidate = atMinute(date, BACKUP_MINUTE_OF_DAY, now)
        if (!candidate.isAfter(now)) {
            candidate = atMinute(
                date.plusDays(interval.toLong()),
                BACKUP_MINUTE_OF_DAY,
                now,
            )
        }
        return candidate
    }

    private fun atMinute(
        date: LocalDate,
        minuteOfDay: Int,
        now: ZonedDateTime,
    ): ZonedDateTime = date
        .atTime(minuteOfDay / 60, minuteOfDay % 60)
        .atZone(now.zone)
}

package com.workledger.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.workledger.app.domain.ReminderKind
import com.workledger.app.domain.ReminderActionPlanner
import com.workledger.app.domain.ReminderPlanner
import com.workledger.app.domain.UserSettings
import java.time.ZonedDateTime

class ReminderScheduler(private val context: Context) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun reschedule(
        settings: UserSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        val manager = alarmManager ?: return
        ReminderKind.entries.forEach { kind ->
            val pendingIntent = pendingIntent(kind)
            manager.cancel(pendingIntent)
            val next = ReminderPlanner.nextOccurrence(kind, settings, now)
                ?: return@forEach
            val triggerAt = next.triggerAt.toInstant().toEpochMilli()
            runCatching {
                // 使用有 15 分钟容差的窗口闹钟，不申请精确闹钟的专项权限。
                manager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    WINDOW_MILLIS,
                    pendingIntent,
                )
            }.onFailure {
                manager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    fun cancelAll() {
        val manager = alarmManager ?: return
        ReminderKind.entries.forEach { kind ->
            manager.cancel(pendingIntent(kind))
            manager.cancel(snoozePendingIntent(kind))
        }
    }

    /**
     * 读取设置失败时的保守重排。
     *
     * 不 cancel 任何已注册的闹钟，只在没有任何闹钟存活时补一条重试，
     * 避免「读失败 → 全部按关闭处理 → 闹钟被取消且不再重设」的静默失效。
     */
    fun rescheduleAfterFailure(
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        val manager = alarmManager ?: return
        ReminderKind.entries.forEach { kind ->
            val triggerAt = now
                .plusMinutes(FAILURE_RETRY_MINUTES)
                .toInstant()
                .toEpochMilli()
            runCatching {
                manager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    WINDOW_MILLIS,
                    pendingIntent(kind),
                )
            }.onFailure {
                manager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent(kind))
            }
        }
    }

    /**
     * “稍后提醒”只延后当前这一条通知，不改变日常提醒计划。
     */
    fun scheduleSnooze(
        kind: ReminderKind,
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        val manager = alarmManager ?: return
        val triggerAt = now
            .plusMinutes(ReminderActionPlanner.SNOOZE_MINUTES.toLong())
            .toInstant()
            .toEpochMilli()
        runCatching {
            manager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                WINDOW_MILLIS,
                snoozePendingIntent(kind),
            )
        }.onFailure {
            manager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                snoozePendingIntent(kind),
            )
        }
    }

    private fun pendingIntent(kind: ReminderKind): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_REMINDER)
            .putExtra(EXTRA_KIND, kind.name)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BASE + kind.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun snoozePendingIntent(kind: ReminderKind): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_REMINDER)
            .putExtra(EXTRA_KIND, kind.name)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SNOOZE_BASE + kind.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_REMINDER = "com.workledger.app.action.LOCAL_REMINDER"
        const val ACTION_SNOOZE = "com.workledger.app.action.SNOOZE_REMINDER"
        const val EXTRA_KIND = "reminder_kind"
        private const val REQUEST_CODE_BASE = 4200
        private const val REQUEST_CODE_SNOOZE_BASE = 4210
        private const val WINDOW_MILLIS = 15 * 60 * 1000L
        private const val FAILURE_RETRY_MINUTES = 30L
    }
}

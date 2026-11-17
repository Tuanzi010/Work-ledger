package com.workledger.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.workledger.app.domain.UserSettings
import java.time.ZonedDateTime

class AutoBackupScheduler(private val context: Context) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun schedule(
        settings: UserSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        val manager = alarmManager ?: return
        val pendingIntent = pendingIntent()
        manager.cancel(pendingIntent)
        if (
            !settings.autoBackupEnabled ||
            settings.autoBackupDirectoryUri.isBlank()
        ) {
            return
        }
        val triggerAt = nextRun(
            now = now,
            intervalDays = settings.autoBackupIntervalDays,
            lastSuccessEpochMillis =
                settings.autoBackupLastSuccessEpochMillis,
        )
            .toInstant()
            .toEpochMilli()
        runCatching {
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

    fun cancel() {
        alarmManager?.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent {
        val intent = Intent(context, AutoBackupReceiver::class.java)
            .setAction(ACTION_AUTO_BACKUP)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_AUTO_BACKUP = "com.workledger.app.action.AUTO_BACKUP"
        private const val REQUEST_CODE = 4800
        private const val WINDOW_MILLIS = 15 * 60 * 1000L

        fun nextRun(
            now: ZonedDateTime,
            intervalDays: Int,
            lastSuccessEpochMillis: Long? = null,
        ): ZonedDateTime {
            val interval = intervalDays.coerceIn(1, 90)
            val anchor = lastSuccessEpochMillis
                ?.let { epochMillis ->
                    runCatching {
                        java.time.Instant.ofEpochMilli(epochMillis)
                            .atZone(now.zone)
                    }.getOrNull()
                }
                ?: now
            var candidate = anchor
                .toLocalDate()
                .plusDays(interval.toLong())
                .atTime(3, 0)
                .atZone(now.zone)
            // DST or a clock change may make the candidate local time fall
            // before now; advance until it is strictly in the future.
            while (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(interval.toLong())
            }
            return candidate
        }
    }
}

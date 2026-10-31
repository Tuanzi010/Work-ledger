package com.workledger.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.workledger.app.MainActivity
import com.workledger.app.R
import com.workledger.app.domain.ReminderKind
import com.workledger.app.domain.UserSettings

object ReminderNotifications {
    const val CHANNEL_ID = "work_ledger_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "工时提醒",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "下班记录、月末检查与本地备份提醒"
        }
        manager.createNotificationChannel(channel)
    }

    fun isEnabled(kind: ReminderKind, settings: UserSettings): Boolean = when (kind) {
        ReminderKind.END_OF_DAY -> settings.endOfDayReminderEnabled
        ReminderKind.MONTH_END -> settings.monthEndReminderEnabled
        ReminderKind.BACKUP -> settings.backupReminderEnabled
    }

    fun show(context: Context, kind: ReminderKind) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val content = when (kind) {
            ReminderKind.END_OF_DAY ->
                "今天做了多久？现在记一笔，月底统计会更准确"

            ReminderKind.MONTH_END ->
                "本月最后一天，检查工时、请假和一次性收入是否都已记录"

            ReminderKind.BACKUP ->
                "数据只在本机，建议导出一份完整 JSON 备份并放到安全位置"
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_BASE + kind.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title(kind))
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            manager.notify(NOTIFICATION_ID_BASE + kind.ordinal, notification)
        } catch (_: SecurityException) {
            // 权限可能在检查之后被撤销，忽略本次提醒即可。
        }
    }

    private fun title(kind: ReminderKind): String = when (kind) {
        ReminderKind.END_OF_DAY -> "下班了，记一下今天的工时"
        ReminderKind.MONTH_END -> "本月最后一天，检查一下工时"
        ReminderKind.BACKUP -> "该做一次本地备份了"
    }

    private const val NOTIFICATION_ID_BASE = 4300
    private const val REQUEST_CODE_BASE = 4400
}

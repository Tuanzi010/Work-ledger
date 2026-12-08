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
import com.workledger.app.domain.ReminderAction
import com.workledger.app.domain.ReminderActionPlanner
import com.workledger.app.domain.ReminderActionType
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
            description = "下班记录、工资周期核对与本地备份提醒"
        }
        manager.createNotificationChannel(channel)
    }

    fun isEnabled(kind: ReminderKind, settings: UserSettings): Boolean = when (kind) {
        ReminderKind.END_OF_DAY -> settings.endOfDayReminderEnabled
        ReminderKind.MONTH_END -> settings.monthEndReminderEnabled
        ReminderKind.BACKUP -> settings.backupReminderEnabled
    }

    fun show(
        context: Context,
        kind: ReminderKind,
        test: Boolean = false,
    ): Boolean {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val content = if (test) {
            "这是一条本地测试提醒，点“去记一笔”可以直接打开今天的记录面板"
        } else {
            when (kind) {
                ReminderKind.END_OF_DAY ->
                    "今天做了多久？现在记一笔，月底统计会更准确"

                ReminderKind.MONTH_END ->
                    "核对本工资周期的工时、请假和一次性收入后生成结算"

                ReminderKind.BACKUP ->
                    "数据只在本机，建议导出一份完整 JSON 备份并放到安全位置"
            }
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (test) "测试 · ${title(kind)}" else title(kind))
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(openAppIntent(context, kind, test))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        ReminderActionPlanner.actions(kind).forEachIndexed { index, action ->
            builder.addAction(
                R.drawable.ic_notification,
                action.label,
                actionIntent(context, kind, action, index, test),
            )
        }
        try {
            manager.notify(NOTIFICATION_ID_BASE + kind.ordinal, builder.build())
            return true
        } catch (_: SecurityException) {
            // 权限可能在检查之后被撤销，忽略本次提醒即可。
            return false
        }
    }

    private fun openAppIntent(
        context: Context,
        kind: ReminderKind,
        test: Boolean,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_BASE + kind.ordinal + if (test) TEST_REQUEST_OFFSET else 0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun actionIntent(
        context: Context,
        kind: ReminderKind,
        action: ReminderAction,
        index: Int,
        test: Boolean,
    ): PendingIntent {
        val base = ACTION_REQUEST_CODE_BASE + kind.ordinal * 10 + index +
            if (test) TEST_REQUEST_OFFSET else 0
        return when (action.type) {
            ReminderActionType.QUICK_RECORD,
            ReminderActionType.OPEN_STATISTICS,
            ReminderActionType.OPEN_SETTINGS -> {
                val destination = when (action.type) {
                    ReminderActionType.OPEN_STATISTICS -> MainActivity.DESTINATION_STATISTICS
                    ReminderActionType.OPEN_SETTINGS -> MainActivity.DESTINATION_SETTINGS
                    else -> null
                }
                val intent = Intent(context, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    )
                    if (action.type == ReminderActionType.QUICK_RECORD) {
                        putExtra(MainActivity.EXTRA_QUICK_RECORD, true)
                    }
                    if (destination != null) {
                        putExtra(MainActivity.EXTRA_DESTINATION, destination)
                    }
                }
                PendingIntent.getActivity(
                    context,
                    base,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

            ReminderActionType.SNOOZE -> {
                val intent = Intent(context, ReminderReceiver::class.java)
                    .setAction(ReminderScheduler.ACTION_SNOOZE)
                    .putExtra(ReminderScheduler.EXTRA_KIND, kind.name)
                PendingIntent.getBroadcast(
                    context,
                    base,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
        }
    }

    private fun title(kind: ReminderKind): String = when (kind) {
        ReminderKind.END_OF_DAY -> "下班了，记一下今天的工时"
        ReminderKind.MONTH_END -> "本工资周期今天结束，去核对并结算"
        ReminderKind.BACKUP -> "该做一次本地备份了"
    }

    internal const val NOTIFICATION_ID_BASE = 4300
    internal const val REQUEST_CODE_BASE = 4400
    /**
     * 通知动作的 requestCode 段位。
     *
     * PendingIntent 的相等性只看 requestCode + component + action + data，
     * 忽略 extras；这里与小组件同为 MainActivity 且都没有 action，
     * 所以段位必须避开 WorkLedgerWidgetProvider 的 4500/4501，
     * 否则 FLAG_UPDATE_CURRENT 会让后创建的一方覆盖另一方的 extras。
     */
    internal const val ACTION_REQUEST_CODE_BASE = 4600
    internal const val TEST_REQUEST_OFFSET = 100
}

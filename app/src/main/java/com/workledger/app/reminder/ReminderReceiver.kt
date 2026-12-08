package com.workledger.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workledger.app.data.SettingsRepository
import com.workledger.app.domain.ReminderKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND)
            ?.let { stored ->
                ReminderKind.entries.firstOrNull { it.name == stored }
            }
            ?: return
        if (intent.action == ReminderScheduler.ACTION_SNOOZE) {
            ReminderScheduler(context).scheduleSnooze(kind)
            return
        }
        if (intent.action != ReminderScheduler.ACTION_REMINDER) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val settings = SettingsRepository(context).readSettingsOrNull()
                if (settings == null) {
                    // 读取失败时不能按“全部关闭”处理：reschedule 会先 cancel
                    // 再因 nextOccurrence 返回 null 而不重设，提醒从此静默失效。
                    // 保留现有闹钟，等下次触发或开机时再试。
                    ReminderScheduler(context).rescheduleAfterFailure()
                    return@launch
                }
                if (ReminderNotifications.isEnabled(kind, settings)) {
                    ReminderNotifications.show(context, kind)
                }
                ReminderScheduler(context).reschedule(settings)
            } catch (error: Throwable) {
                // 任何异常都不能让闹钟链断掉：按失败保守重排。
                runCatching { ReminderScheduler(context).rescheduleAfterFailure() }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

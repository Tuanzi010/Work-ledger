package com.workledger.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workledger.app.data.SettingsRepository
import com.workledger.app.domain.ReminderKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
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
                val settings = SettingsRepository(context).settings.first()
                if (ReminderNotifications.isEnabled(kind, settings)) {
                    ReminderNotifications.show(context, kind)
                }
                ReminderScheduler(context).reschedule(settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

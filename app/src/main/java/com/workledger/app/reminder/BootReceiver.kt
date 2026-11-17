package com.workledger.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workledger.app.data.SettingsRepository
import com.workledger.app.widget.WorkLedgerWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in SUPPORTED_ACTIONS) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val settings = SettingsRepository(context).settings.first()
                ReminderScheduler(context).reschedule(settings)
                AutoBackupScheduler(context).schedule(settings)
                WorkLedgerWidgetProvider.requestUpdate(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}

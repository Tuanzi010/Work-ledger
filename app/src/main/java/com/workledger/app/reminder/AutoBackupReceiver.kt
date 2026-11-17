package com.workledger.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.workledger.app.AppContainer
import com.workledger.app.WorkLedgerApplication
import com.workledger.app.data.AutoBackupManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AutoBackupScheduler.ACTION_AUTO_BACKUP) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val application = context.applicationContext as? WorkLedgerApplication
                val container = application?.container ?: AppContainer(context)
                val settings = container.settingsRepository.settings.first()
                if (
                    !settings.autoBackupEnabled ||
                    settings.autoBackupDirectoryUri.isBlank()
                ) {
                    AutoBackupScheduler(context).schedule(settings)
                    return@launch
                }
                AutoBackupManager(
                    context = context,
                    settingsRepository = container.settingsRepository,
                    backupRepository = container.backupRepository,
                ).runNow()
                val updatedSettings = container.settingsRepository.settings.first()
                AutoBackupScheduler(context).schedule(updatedSettings)
            } catch (error: Throwable) {
                // The next boot or app resume will reschedule if this process
                // dies while the system is under memory pressure.
                runCatching {
                    val application =
                        context.applicationContext as? WorkLedgerApplication
                    val repository = (
                        application?.container ?: AppContainer(context)
                        ).settingsRepository
                    repository.recordAutoBackupResult(
                        success = false,
                        message = error.message ?: "自动备份失败",
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

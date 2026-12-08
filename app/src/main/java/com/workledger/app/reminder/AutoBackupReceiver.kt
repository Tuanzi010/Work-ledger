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
                // 失败也必须重排：lastSuccess 不变意味着下次本应尽快重试，
                // 不重排的话自动备份会永久停止，直到用户恰好打开 App。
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
                    val settings = repository.readSettingsOrNull()
                    if (settings != null) {
                        AutoBackupScheduler(context).schedule(settings)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

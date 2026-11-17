package com.workledger.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class BackupHealthState {
    DISABLED,
    DIRECTORY_MISSING,
    NEVER_SUCCEEDED,
    HEALTHY,
    OVERDUE,
    FAILED,
}

data class BackupHealth(
    val state: BackupHealthState,
    val lastSuccessDate: LocalDate? = null,
    val daysSinceSuccess: Long? = null,
) {
    val needsAttention: Boolean
        get() = state == BackupHealthState.DIRECTORY_MISSING ||
            state == BackupHealthState.NEVER_SUCCEEDED ||
            state == BackupHealthState.OVERDUE ||
            state == BackupHealthState.FAILED

    val attentionTitle: String?
        get() = when (state) {
            BackupHealthState.DIRECTORY_MISSING -> "自动备份未完成"
            BackupHealthState.NEVER_SUCCEEDED -> "自动备份尚未成功"
            BackupHealthState.OVERDUE -> "自动备份已超期"
            BackupHealthState.FAILED -> "自动备份失败"
            BackupHealthState.DISABLED,
            BackupHealthState.HEALTHY,
            -> null
        }

    fun attentionDetail(
        intervalDays: Int,
        lastError: String,
    ): String = when (state) {
        BackupHealthState.DIRECTORY_MISSING -> "已开启自动备份，但还没有选择目录"
        BackupHealthState.NEVER_SUCCEEDED -> "请立即运行一次并检查目录权限"
        BackupHealthState.OVERDUE -> "最近一次备份已超过 $intervalDays 天"
        BackupHealthState.FAILED -> lastError.ifBlank { "请检查备份目录后重试" }
        BackupHealthState.DISABLED,
        BackupHealthState.HEALTHY,
        -> ""
    }
}

object BackupHealthEvaluator {
    fun evaluate(
        settings: UserSettings,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BackupHealth {
        if (!settings.autoBackupEnabled) {
            return BackupHealth(BackupHealthState.DISABLED)
        }
        if (settings.autoBackupDirectoryUri.isBlank()) {
            return BackupHealth(BackupHealthState.DIRECTORY_MISSING)
        }

        val lastSuccessDate = settings.autoBackupLastSuccessEpochMillis
            ?.takeIf { it > 0L }
            ?.let { epochMillis ->
                runCatching {
                    Instant.ofEpochMilli(epochMillis)
                        .atZone(zoneId)
                        .toLocalDate()
                }.getOrNull()
            }
        val daysSinceSuccess = lastSuccessDate?.let {
            ChronoUnit.DAYS.between(it, today)
        }

        if (settings.autoBackupLastError.isNotBlank()) {
            return BackupHealth(
                state = BackupHealthState.FAILED,
                lastSuccessDate = lastSuccessDate,
                daysSinceSuccess = daysSinceSuccess,
            )
        }
        if (lastSuccessDate == null) {
            return BackupHealth(BackupHealthState.NEVER_SUCCEEDED)
        }
        if (
            daysSinceSuccess != null &&
            daysSinceSuccess > settings.autoBackupIntervalDays.coerceIn(1, 90)
        ) {
            return BackupHealth(
                state = BackupHealthState.OVERDUE,
                lastSuccessDate = lastSuccessDate,
                daysSinceSuccess = daysSinceSuccess,
            )
        }
        return BackupHealth(
            state = BackupHealthState.HEALTHY,
            lastSuccessDate = lastSuccessDate,
            daysSinceSuccess = daysSinceSuccess,
        )
    }
}

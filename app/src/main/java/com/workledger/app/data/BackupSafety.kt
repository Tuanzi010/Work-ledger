package com.workledger.app.data

import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.CancellationException

enum class BackupScope {
    FULL,
    SETTINGS_ONLY,
}

data class BackupDateRange(
    val firstDate: String?,
    val lastDate: String?,
) {
    val label: String
        get() = when {
            firstDate == null -> "无工时日期"
            firstDate == lastDate -> firstDate
            else -> "$firstDate 至 $lastDate"
        }
}

data class BackupImportDiff(
    val currentRecordCount: Int,
    val incomingRecordCount: Int,
    val recordsAdded: Int,
    val recordsReplaced: Int,
    val recordsRemoved: Int,
    val profilesAdded: Int,
    val profilesRemoved: Int,
    val settingsChanged: Boolean,
    val settingsOnly: Boolean,
) {
    val recordChangeCount: Int
        get() = recordsAdded + recordsReplaced + recordsRemoved
}

object BackupComparator {
    fun diff(
        current: StoredLedgerData,
        currentSettings: UserSettings,
        currentActiveProfileId: String,
        incoming: WorkLedgerBackup,
    ): BackupImportDiff {
        if (incoming.backupScope == BackupScope.SETTINGS_ONLY) {
            return BackupImportDiff(
                currentRecordCount = current.records.size,
                incomingRecordCount = 0,
                recordsAdded = 0,
                recordsReplaced = 0,
                recordsRemoved = 0,
                profilesAdded = 0,
                profilesRemoved = 0,
                settingsChanged = currentSettings != incoming.settings,
                settingsOnly = true,
            )
        }

        val currentByKey = current.records.associateBy { it.profileId to it.date }
        val incomingByKey = incoming.records.associateBy { it.profileId to it.date }
        val added = incomingByKey.keys.count { it !in currentByKey }
        val replaced = incomingByKey.keys.count { key ->
            currentByKey[key] != null
        }
        val removed = currentByKey.keys.count { it !in incomingByKey }

        val currentProfileIds = current.profiles.map(WorkProfile::id).toSet()
        val incomingProfileIds = incoming.profiles.map { it.profile.id }.toSet()
        val activeSettings = incoming.profiles
            .firstOrNull { it.profile.id == incoming.activeProfileId }
            ?.settings
            ?: incoming.settings

        return BackupImportDiff(
            currentRecordCount = current.records.size,
            incomingRecordCount = incoming.records.size,
            recordsAdded = added,
            recordsReplaced = replaced,
            recordsRemoved = removed,
            profilesAdded = (incomingProfileIds - currentProfileIds).size,
            profilesRemoved = (currentProfileIds - incomingProfileIds).size,
            settingsChanged = currentActiveProfileId != incoming.activeProfileId ||
                currentSettings != activeSettings,
            settingsOnly = false,
        )
    }

    fun dateRange(records: List<WorkDay>): BackupDateRange {
        val dates = records.map(WorkDay::date).sorted()
        return BackupDateRange(
            firstDate = dates.firstOrNull()?.toString(),
            lastDate = dates.lastOrNull()?.toString(),
        )
    }
}

internal sealed interface RestoreApplyOutcome {
    data object Applied : RestoreApplyOutcome
    data class CaptureFailed(val cause: Throwable) : RestoreApplyOutcome
    data class RolledBack(val cause: Throwable) : RestoreApplyOutcome
    data class RollbackFailed(
        val cause: Throwable,
        val rollbackCause: Throwable,
    ) : RestoreApplyOutcome
}

internal suspend fun <T> applyWithRollback(
    capture: suspend () -> T,
    apply: suspend () -> Unit,
    rollback: suspend (T) -> Unit,
): RestoreApplyOutcome {
    val previous = try {
        capture()
    } catch (error: Throwable) {
        if (error is CancellationException) throw error
        return RestoreApplyOutcome.CaptureFailed(error)
    }

    return try {
        apply()
        RestoreApplyOutcome.Applied
    } catch (error: Throwable) {
        val rollbackError = runCatching { rollback(previous) }.exceptionOrNull()
        if (error is CancellationException) throw error
        if (rollbackError == null) {
            RestoreApplyOutcome.RolledBack(error)
        } else {
            RestoreApplyOutcome.RollbackFailed(error, rollbackError)
        }
    }
}

internal fun BackupImportDiff.summary(): String = when {
    settingsOnly && settingsChanged -> "仅替换当前档案设置"
    settingsOnly -> "设置与当前一致"
    recordChangeCount == 0 && !settingsChanged -> "数据与当前一致"
    else -> buildList {
        if (recordsAdded > 0) add("新增 $recordsAdded")
        if (recordsReplaced > 0) add("覆盖 $recordsReplaced")
        if (recordsRemoved > 0) add("移除 $recordsRemoved")
        if (settingsChanged) add("设置变更")
    }.joinToString(" · ")
}

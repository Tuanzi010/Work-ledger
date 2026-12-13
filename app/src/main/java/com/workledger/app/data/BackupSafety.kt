package com.workledger.app.data

import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.CancellationException

enum class BackupScope {
    FULL,
    SETTINGS_ONLY,
}

/** Complete on-device state captured immediately after a successful restore. */
data class RestoreSafetySnapshot(
    val data: StoredLedgerData,
    val profileSettings: Map<String, UserSettings>,
    val activeProfileId: String,
)

/**
 * A restore can only be undone while the app still matches the state produced
 * by that restore. Any later edit invalidates the offer instead of being
 * silently overwritten by the safety point.
 */
data class RestoreUndoSession(
    val safetyPoint: BackupSafetyPoint,
    val appliedSnapshot: RestoreSafetySnapshot,
) {
    fun canUndo(current: RestoreSafetySnapshot): Boolean =
        current == appliedSnapshot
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
    val settingsChangeGroups: List<String> = emptyList(),
    val closeoutsAdded: Int = 0,
    val closeoutsRemoved: Int = 0,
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
            val groups = settingsChangeGroups(
                current = currentSettings,
                incoming = incoming.settings,
            )
            return BackupImportDiff(
                currentRecordCount = current.records.size,
                incomingRecordCount = 0,
                recordsAdded = 0,
                recordsReplaced = 0,
                recordsRemoved = 0,
                profilesAdded = 0,
                profilesRemoved = 0,
                settingsChanged = groups.isNotEmpty(),
                settingsOnly = true,
                settingsChangeGroups = groups,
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
        val currentCloseoutKeys = current.closeouts
            .map { Triple(it.profileId, it.cycleStart, it.version) }
            .toSet()
        val incomingCloseoutKeys = incoming.closeouts
            .map { Triple(it.profileId, it.cycleStart, it.version) }
            .toSet()
        val closeoutsAdded = (incomingCloseoutKeys - currentCloseoutKeys).size
        val closeoutsRemoved = (currentCloseoutKeys - incomingCloseoutKeys).size
        val activeSettings = incoming.profiles
            .firstOrNull { it.profile.id == incoming.activeProfileId }
            ?.settings
            ?: incoming.settings
        val groups = settingsChangeGroups(
            current = currentSettings,
            incoming = activeSettings,
        ).toMutableList()
        if (currentActiveProfileId != incoming.activeProfileId) {
            groups += "当前档案"
        }
        if (closeoutsAdded > 0 || closeoutsRemoved > 0) {
            groups += "工资结算记录"
        }

        return BackupImportDiff(
            currentRecordCount = current.records.size,
            incomingRecordCount = incoming.records.size,
            recordsAdded = added,
            recordsReplaced = replaced,
            recordsRemoved = removed,
            profilesAdded = (incomingProfileIds - currentProfileIds).size,
            profilesRemoved = (currentProfileIds - incomingProfileIds).size,
            settingsChanged = groups.isNotEmpty(),
            settingsOnly = false,
            settingsChangeGroups = groups,
            closeoutsAdded = closeoutsAdded,
            closeoutsRemoved = closeoutsRemoved,
        )
    }

    fun dateRange(records: List<WorkDay>): BackupDateRange {
        val dates = records.map(WorkDay::date).sorted()
        return BackupDateRange(
            firstDate = dates.firstOrNull()?.toString(),
            lastDate = dates.lastOrNull()?.toString(),
        )
    }

    fun settingsChangeGroups(
        current: UserSettings,
        incoming: UserSettings,
    ): List<String> = buildList {
        if (
            current.standardMinutes != incoming.standardMinutes ||
            current.workdays != incoming.workdays ||
            current.defaultShift != incoming.defaultShift ||
            current.defaultTimeEntryMode != incoming.defaultTimeEntryMode ||
            current.timeRoundingMinutes != incoming.timeRoundingMinutes ||
            current.dayEditorPresentation != incoming.dayEditorPresentation
        ) {
            add("工时与记法")
        }
        if (
            current.incomeMode != incoming.incomeMode ||
            current.hourlyRateCents != incoming.hourlyRateCents ||
            current.dailySalaryCents != incoming.dailySalaryCents ||
            current.monthlySalaryCents != incoming.monthlySalaryCents ||
            current.weeklySalaryCents != incoming.weeklySalaryCents ||
            current.weekStartsOn != incoming.weekStartsOn ||
            current.workdayOvertimeMultiplierBp !=
            incoming.workdayOvertimeMultiplierBp ||
            current.offdayOvertimeMultiplierBp !=
            incoming.offdayOvertimeMultiplierBp ||
            current.workdayOvertimeHourlyRateCents !=
            incoming.workdayOvertimeHourlyRateCents ||
            current.offdayOvertimeHourlyRateCents !=
            incoming.offdayOvertimeHourlyRateCents ||
            current.splitShiftRatesEnabled != incoming.splitShiftRatesEnabled ||
            current.dayShiftHourlyRateCents !=
            incoming.dayShiftHourlyRateCents ||
            current.nightShiftHourlyRateCents !=
            incoming.nightShiftHourlyRateCents ||
            current.overtimeMode != incoming.overtimeMode ||
            current.overtimeCycleThresholdMinutes !=
            incoming.overtimeCycleThresholdMinutes ||
            current.overtimeRestDaysCountTowardThreshold !=
            incoming.overtimeRestDaysCountTowardThreshold ||
            current.fixedAllowanceCents != incoming.fixedAllowanceCents ||
            current.attendanceBonusCents != incoming.attendanceBonusCents ||
            current.mealAllowanceCents != incoming.mealAllowanceCents ||
            current.transportAllowanceCents != incoming.transportAllowanceCents ||
            current.deductionCents != incoming.deductionCents ||
            current.customIncomeRules != incoming.customIncomeRules
        ) {
            add("收入与津贴")
        }
        if (
            current.monthlyIncomeTargetCents !=
            incoming.monthlyIncomeTargetCents ||
            current.monthlyTargetMinutes != incoming.monthlyTargetMinutes ||
            current.goalPeriodMode != incoming.goalPeriodMode ||
            current.payCycleStartDay != incoming.payCycleStartDay ||
            current.payCycleEndDay != incoming.payCycleEndDay
        ) {
            add("目标与工资周期")
        }
        if (
            current.endOfDayReminderEnabled !=
            incoming.endOfDayReminderEnabled ||
            current.endOfDayReminderMinuteOfDay !=
            incoming.endOfDayReminderMinuteOfDay ||
            current.reminderWorkdaysOnly != incoming.reminderWorkdaysOnly ||
            current.monthEndReminderEnabled !=
            incoming.monthEndReminderEnabled ||
            current.backupReminderEnabled != incoming.backupReminderEnabled ||
            current.backupReminderIntervalDays !=
            incoming.backupReminderIntervalDays ||
            current.backupReminderAnchorEpochDay !=
            incoming.backupReminderAnchorEpochDay
        ) {
            add("提醒")
        }
        if (
            current.reduceMotion != incoming.reduceMotion ||
            current.liquidGlassEnabled != incoming.liquidGlassEnabled ||
            current.topBarBackgroundOpacityPercent !=
            incoming.topBarBackgroundOpacityPercent ||
            current.bottomBarBackgroundOpacityPercent !=
            incoming.bottomBarBackgroundOpacityPercent ||
            current.sheetBackgroundOpacityPercent !=
            incoming.sheetBackgroundOpacityPercent ||
            current.liquidGlassIntensityPercent !=
            incoming.liquidGlassIntensityPercent ||
            current.miuixExperimentalEnabled !=
            incoming.miuixExperimentalEnabled
        ) {
            add("外观与实验")
        }
        if (
            current.recordTemplatesEnabled != incoming.recordTemplatesEnabled ||
            current.shiftTemplateApplyEnabled !=
            incoming.shiftTemplateApplyEnabled ||
            current.recordTemplates != incoming.recordTemplates
        ) {
            add("快捷录入")
        }
        if (
            current.rotationSequence != incoming.rotationSequence ||
            current.rotationAnchorDate != incoming.rotationAnchorDate
        ) {
            add("轮班周期")
        }
        if (current.payrollSettlements != incoming.payrollSettlements) {
            add("工资结算")
        }
        if (
            current.autoBackupEnabled != incoming.autoBackupEnabled ||
            current.autoBackupDirectoryUri != incoming.autoBackupDirectoryUri ||
            current.autoBackupIntervalDays != incoming.autoBackupIntervalDays ||
            current.autoBackupRetentionCount !=
            incoming.autoBackupRetentionCount
        ) {
            add("自动备份")
        }
        if (
            current.onboardingComplete != incoming.onboardingComplete ||
            current.autoBackupLastSuccessEpochMillis !=
            incoming.autoBackupLastSuccessEpochMillis ||
            current.autoBackupLastError != incoming.autoBackupLastError
        ) {
            add("其他设置")
        }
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
        if (settingsChanged) {
            add(
                if (settingsChangeGroups.isEmpty()) {
                    "设置变更"
                } else {
                    "设置 ${settingsChangeGroups.size} 类"
                },
            )
        }
        if (closeoutsAdded > 0) add("结算 +$closeoutsAdded")
        if (closeoutsRemoved > 0) add("结算 -$closeoutsRemoved")
    }.joinToString(" · ")
}

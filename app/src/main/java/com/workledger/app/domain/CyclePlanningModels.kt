package com.workledger.app.domain

import java.time.LocalDate

enum class SuggestionSource {
    ROTATION,
    RECORD_TEMPLATE,
    HISTORY,
    STANDARD,
}

enum class SuggestionConfidence {
    HIGH,
    MEDIUM,
    LOW,
}

data class TodaySuggestion(
    val date: LocalDate,
    val source: SuggestionSource,
    val confidence: SuggestionConfidence,
    val status: DayStatus,
    val shift: ShiftType,
    val startMinuteOfDay: Int?,
    val endMinuteOfDay: Int?,
    val breakMinutes: Int,
    val totalMinutes: Int,
    val note: String = "",
    val leaveType: LeaveType? = null,
    val leavePortion: LeavePortion = LeavePortion.FULL,
    val explanation: String,
    val conflict: String? = null,
)

enum class PendingKind {
    MISSING_SCHEDULED_DAY,
    INCOMPLETE_TIMED_ENTRY,
    CALENDAR_CONFLICT,
    INCOME_NOT_CONFIGURED,
    CYCLE_NOT_CLOSED,
    BACKUP_STALE,
}

enum class PendingSeverity {
    BLOCKER,
    WARNING,
    INFO,
}

enum class PendingAction {
    EDIT_DAY,
    OPEN_INCOME,
    OPEN_CLOSEOUT,
    OPEN_BACKUP,
    OPEN_CALENDAR,
}

/** 待处理项可在当前上下文直接执行的解决动作。 */
enum class PendingResolution(val label: String) {
    MAKEUP_WORK("按调休上班处理"),
    MARK_REST("按休息处理"),
    EDIT_RECORD("去改记录"),
}

data class PendingItem(
    val id: String,
    val kind: PendingKind,
    val severity: PendingSeverity,
    val title: String,
    val detail: String,
    val date: LocalDate? = null,
    val actionLabel: String,
    val action: PendingAction,
    val resolutions: List<PendingResolution> = emptyList(),
)

data class CycleForecast(
    val cycle: PayCycle,
    val hasIncome: Boolean,
    val recordedPayCents: Long,
    val projectedPayCents: Long?,
    val recordedMinutes: Int,
    val remainingPlannedDays: Int,
    val remainingPlannedMinutes: Int,
    val assumptions: List<String> = emptyList(),
)

enum class CloseoutStatus {
    CLOSED,
    REOPENED,
}

enum class CloseoutUiState {
    DRAFT,
    READY,
    CLOSED,
    STALE,
    REOPENED,
}

data class CloseoutCheckItem(
    val id: String,
    val severity: PendingSeverity,
    val title: String,
    val detail: String,
    val resolved: Boolean,
)

data class CloseoutCheckResult(
    val items: List<CloseoutCheckItem>,
    val blockers: Int,
    val warnings: Int,
    val fingerprint: String,
) {
    val canClose: Boolean
        get() = blockers == 0
}

data class ActualPayInput(
    val actualPayCents: Long,
    val paidDate: LocalDate,
    val note: String = "",
)

enum class StaleReasonKind {
    RECORD,
    SETTINGS,
    ADJUSTMENT,
}

data class StaleReason(
    val kind: StaleReasonKind,
    val date: LocalDate? = null,
    val detail: String,
)

data class CycleCloseout(
    val id: Long = 0,
    val profileId: String,
    val cycleStart: LocalDate,
    val cycleEnd: LocalDate,
    val version: Int,
    val expectedPayCents: Long,
    val actualPayCents: Long?,
    val paidDate: LocalDate?,
    val note: String = "",
    val lines: List<PayrollSettlementLine> = emptyList(),
    val checkItems: List<CloseoutCheckItem> = emptyList(),
    val sourceRecordHashes: Map<LocalDate, String> = emptyMap(),
    val sourceSettingsHash: String = "",
    val sourceAdjustmentsHash: String = "",
    /** Income mode frozen with this closeout. Null for pre-v1.2.0 backups. */
    val incomeMode: IncomeMode? = null,
    val fingerprint: String,
    val engineVersion: Int,
    val status: CloseoutStatus,
    val closedAt: Long,
    val reopenedAt: Long? = null,
) {
    val isActuallyPaid: Boolean
        get() = actualPayCents != null

    val differenceCents: Long?
        get() = actualPayCents?.minus(expectedPayCents)
}

data class CloseoutScreenState(
    val cycle: PayCycle,
    val availableCycles: List<PayCycle> = listOf(cycle),
    val forecast: CycleForecast,
    val check: CloseoutCheckResult,
    val snapshot: CycleCloseout?,
    val uiState: CloseoutUiState,
    val history: List<CycleCloseout> = emptyList(),
    val previewLines: List<PayrollSettlementLine> = emptyList(),
    val pendingItems: List<PendingItem> = emptyList(),
    val legacySettlement: PayrollSettlement? = null,
    val recordsByDate: Map<LocalDate, WorkDay> = emptyMap(),
    val loading: Boolean = false,
)

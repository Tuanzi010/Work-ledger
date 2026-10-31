package com.workledger.app.ui

import com.workledger.app.domain.WorkDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class DaySaveKey(
    val profileId: String,
    val date: LocalDate,
)

/**
 * A save is idempotent per profile and date while its Room transaction is in
 * flight. Different dates may be queued or completed independently.
 */
class DaySaveTracker {
    private val mutablePending = MutableStateFlow<Set<DaySaveKey>>(emptySet())
    val pending: StateFlow<Set<DaySaveKey>> = mutablePending.asStateFlow()

    @Synchronized
    fun tryStart(key: DaySaveKey): Boolean {
        if (key in mutablePending.value) return false
        mutablePending.value = mutablePending.value + key
        return true
    }

    @Synchronized
    fun finish(key: DaySaveKey) {
        mutablePending.value = mutablePending.value - key
    }
}

enum class DaySheetTargetKind {
    FUTURE,
    DETAIL,
    EDIT,
    NEW,
}

/**
 * 打开日面板时一次性冻结模式。
 *
 * 保存新记录后 Room 会先推送新记录，再送达 DaySaved 事件；如果继续用
 * “当前是否已有记录”实时判断，按钮会在同一个面板里从“保存这一笔”闪成
 * “保存修改”。冻结目标后，新建就是新建，修改就是修改。
 */
sealed interface DaySheetTarget {
    val date: LocalDate

    data class Future(
        override val date: LocalDate,
    ) : DaySheetTarget

    data class Detail(
        override val date: LocalDate,
        val record: WorkDay,
    ) : DaySheetTarget

    data class Edit(
        override val date: LocalDate,
        val record: WorkDay,
    ) : DaySheetTarget

    data class New(
        override val date: LocalDate,
    ) : DaySheetTarget
}

val DaySheetTarget.kind: DaySheetTargetKind
    get() = when (this) {
        is DaySheetTarget.Future -> DaySheetTargetKind.FUTURE
        is DaySheetTarget.Detail -> DaySheetTargetKind.DETAIL
        is DaySheetTarget.Edit -> DaySheetTargetKind.EDIT
        is DaySheetTarget.New -> DaySheetTargetKind.NEW
    }

/** 编辑器只应看到“打开时”的快照；新建模式永远是 null。 */
val DaySheetTarget.editorRecord: WorkDay?
    get() = (this as? DaySheetTarget.Edit)?.record

fun resolveDaySheetTarget(
    date: LocalDate,
    today: LocalDate,
    record: WorkDay?,
): DaySheetTarget = when {
    record != null -> DaySheetTarget.Detail(date, record)
    date.isAfter(today) -> DaySheetTarget.Future(date)
    else -> DaySheetTarget.New(date)
}

/** 快速记录入口默认直接进入编辑；已有记录时保留该记录作为修改基线。 */
fun resolveQuickRecordTarget(
    date: LocalDate,
    record: WorkDay?,
): DaySheetTarget = if (record == null) {
    DaySheetTarget.New(date)
} else {
    DaySheetTarget.Edit(date, record)
}

fun DaySheetTarget.beginEditing(): DaySheetTarget = when (this) {
    is DaySheetTarget.Detail -> DaySheetTarget.Edit(date, record)
    else -> this
}

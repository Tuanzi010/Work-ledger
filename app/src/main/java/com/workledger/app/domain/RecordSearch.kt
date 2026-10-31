package com.workledger.app.domain

import java.time.LocalDate

data class RecordFilter(
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val statuses: Set<DayStatus> = emptySet(),
    val shifts: Set<ShiftType> = emptySet(),
    val noteQuery: String = "",
) {
    fun normalized(): RecordFilter {
        val normalizedStart: LocalDate?
        val normalizedEnd: LocalDate?
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            normalizedStart = endDate
            normalizedEnd = startDate
        } else {
            normalizedStart = startDate
            normalizedEnd = endDate
        }
        return copy(
            startDate = normalizedStart,
            endDate = normalizedEnd,
            noteQuery = noteQuery.trim(),
        )
    }

    fun matches(day: WorkDay): Boolean {
        if (startDate != null && day.date.isBefore(startDate)) return false
        if (endDate != null && day.date.isAfter(endDate)) return false
        if (statuses.isNotEmpty() && day.status !in statuses) return false
        if (shifts.isNotEmpty() && day.shift !in shifts) return false
        val keyword = noteQuery.trim()
        return keyword.isEmpty() || day.note.contains(keyword, ignoreCase = true)
    }

    val hasActiveCriteria: Boolean
        get() = startDate != null ||
            endDate != null ||
            statuses.isNotEmpty() ||
            shifts.isNotEmpty() ||
            noteQuery.isNotBlank()
}

object RecordSearch {
    fun filter(
        records: List<WorkDay>,
        filter: RecordFilter,
    ): List<WorkDay> {
        val normalized = filter.normalized()
        return records
            .asSequence()
            .filter(normalized::matches)
            .sortedWith(
                compareByDescending<WorkDay> { it.date }
                    .thenByDescending { it.updatedAt },
            )
            .toList()
    }
}

object RecordBatchEdit {
    fun applyStatus(
        records: List<WorkDay>,
        status: DayStatus,
        standardMinutes: Int,
        updatedAt: Long,
    ): List<WorkDay> {
        val safeStandardMinutes = standardMinutes.coerceIn(
            0,
            WorkLedgerMath.MAX_DAY_MINUTES,
        )
        return records.map { record ->
            if (status != DayStatus.WORKING) {
                record.copy(
                    status = status,
                    totalMinutes = 0,
                    regularMinutes = null,
                    overtimeMinutes = null,
                    startMinuteOfDay = null,
                    endMinuteOfDay = null,
                    breakMinutes = null,
                    timeRoundingMinutes = null,
                    shiftTemplateId = null,
                    shiftTemplateName = null,
                    shiftShortLabel = null,
                    shiftColorKey = null,
                    leaveType = if (status == DayStatus.LEAVE) {
                        record.leaveType ?: LeaveType.PERSONAL
                    } else {
                        null
                    },
                    leavePortion = if (status == DayStatus.LEAVE) {
                        record.leavePortion
                    } else {
                        LeavePortion.FULL
                    },
                    leavePaid = false,
                    updatedAt = updatedAt,
                )
            } else if (record.status == DayStatus.WORKING) {
                record.copy(
                    status = DayStatus.WORKING,
                    updatedAt = updatedAt,
                )
            } else {
                record.copy(
                    status = DayStatus.WORKING,
                    totalMinutes = safeStandardMinutes,
                    regularMinutes = null,
                    overtimeMinutes = null,
                    startMinuteOfDay = null,
                    endMinuteOfDay = null,
                    breakMinutes = null,
                    timeRoundingMinutes = null,
                    shiftTemplateId = null,
                    shiftTemplateName = null,
                    shiftShortLabel = null,
                    shiftColorKey = null,
                    leaveType = null,
                    leavePortion = LeavePortion.FULL,
                    leavePaid = false,
                    updatedAt = updatedAt,
                )
            }
        }
    }

    fun applyShift(
        records: List<WorkDay>,
        shift: ShiftType,
        updatedAt: Long,
    ): List<WorkDay> {
        return records.map { record ->
            record.copy(
                shift = shift,
                updatedAt = updatedAt,
            )
        }
    }
}

package com.workledger.app.domain

import java.time.LocalDate

/** 结算检查中的批量“确认无出勤”只创建缺失记录，不覆盖任何已有数据。 */
object NoAttendanceBatch {
    const val MAX_DATES = 62
    const val NOTE = "结算检查确认无出勤"

    fun createRecords(
        profileId: String,
        dates: Set<LocalDate>,
        existingDates: Set<LocalDate>,
        cycle: PayCycle,
        today: LocalDate,
        timestamp: Long,
    ): List<WorkDay> = dates
        .asSequence()
        .filter(cycle::contains)
        .filterNot { it.isAfter(today) }
        .filterNot(existingDates::contains)
        .distinct()
        .sorted()
        .map { date ->
            WorkDay(
                profileId = profileId,
                date = date,
                status = DayStatus.REST,
                shift = ShiftType.DAY,
                totalMinutes = 0,
                regularMinutes = 0,
                overtimeMinutes = 0,
                note = NOTE,
                createdAt = timestamp,
                updatedAt = timestamp,
            )
        }
        .toList()
}

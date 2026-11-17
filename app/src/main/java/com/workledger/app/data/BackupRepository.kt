package com.workledger.app.data

import androidx.room.withTransaction
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.WorkProfile

class BackupRepository(
    private val database: AppDatabase,
) {
    suspend fun snapshot(): StoredLedgerData = database.withTransaction {
        StoredLedgerData(
            records = database.workDayDao().getAll().map(WorkDayEntity::toDomain),
            shiftTemplates = database.shiftTemplateDao().getAll()
                .map(ShiftTemplateEntity::toDomain),
            calendarOverrides = database.calendarOverrideDao().getAll()
                .mapNotNull(CalendarOverrideEntity::toDomainOrNull),
            holidayEntries = database.holidayEntryDao().getAll()
                .mapNotNull(HolidayEntryEntity::toDomainOrNull),
            profiles = database.workProfileDao().getAll()
                .map(WorkProfileEntity::toDomain),
            incomeAdjustments = database.incomeAdjustmentDao().getAll()
                .map(IncomeAdjustmentEntity::toDomain),
            closeouts = database.cycleCloseoutDao().getAll()
                .mapNotNull(CycleCloseoutEntity::toDomainOrNull),
        )
    }

    suspend fun replaceAll(data: StoredLedgerData) {
        database.withTransaction {
            database.workDayDao().clearAll()
            database.shiftTemplateDao().clearAll()
            database.calendarOverrideDao().clearAll()
            database.holidayEntryDao().clearAll()
            database.workProfileDao().clearAll()
            database.incomeAdjustmentDao().clearAll()
            database.cycleCloseoutDao().clearAll()
            val profiles = data.profiles.ifEmpty {
                listOf(com.workledger.app.domain.WorkProfile())
            }
            database.workProfileDao().upsertAll(
                profiles.map(WorkProfile::toEntity),
            )
            database.workDayDao().insertAllRaw(
                data.records
                    .sortedBy { it.date }
                    .map { day -> day.copy(id = 0).toEntity() },
            )
            database.shiftTemplateDao().upsertAll(
                ensureBuiltIns(data.shiftTemplates, profiles.map { it.id }.toSet())
                    .map { template -> template.toEntity() },
            )
            database.calendarOverrideDao().upsertAll(
                data.calendarOverrides
                    .sortedBy(CalendarOverride::date)
                    .map(CalendarOverride::toEntity),
            )
            database.holidayEntryDao().upsertAll(
                data.holidayEntries
                    .sortedBy(ChinaHoliday::start)
                    .map(ChinaHoliday::toHolidayEntry),
            )
            database.incomeAdjustmentDao().insertAllRaw(
                data.incomeAdjustments
                    .sortedWith(compareBy<IncomeAdjustment> { it.cycleStart }
                        .thenBy { it.createdAt })
                    .map { adjustment -> adjustment.copy(id = 0).toEntity() },
            )
            database.cycleCloseoutDao().insertAll(
                data.closeouts
                    .sortedWith(
                        compareBy<com.workledger.app.domain.CycleCloseout> {
                            it.cycleStart
                        }.thenBy { it.version },
                    )
                    .map { closeout -> closeout.copy(id = 0).toEntity() },
            )
        }
    }

    /** 恢复完成后用导入数据重建日历目录，保证界面立刻反映新的年度安排。 */
    fun catalogFor(data: StoredLedgerData): HolidayCatalog = HolidayCatalog.merged(data.holidayEntries)

    private fun ensureBuiltIns(
        templates: List<com.workledger.app.domain.ShiftTemplate>,
        profileIds: Set<String>,
    ): List<com.workledger.app.domain.ShiftTemplate> {
        val byKey = templates
            .associateBy { template -> template.profileId to template.id }
            .toMutableMap()
        profileIds.forEach { profileId ->
            DefaultShiftTemplates.all.forEach { builtIn ->
                val key = profileId to builtIn.id
                byKey[key] = byKey[key]?.copy(profileId = profileId, builtIn = true)
                    ?: builtIn.copy(profileId = profileId)
            }
        }
        return byKey.values.toList()
    }
}

package com.workledger.app.data

import androidx.room.withTransaction
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidayCatalog
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 自定义日历标记与本地节假日更新包的读写入口。 */
class CalendarRepository(
    private val database: AppDatabase,
) {
    private val overrideDao = database.calendarOverrideDao()
    private val holidayDao = database.holidayEntryDao()

    val overrides: Flow<List<CalendarOverride>> = overrideDao.observeAll()
        .map { rows -> rows.mapNotNull(CalendarOverrideEntity::toDomainOrNull).sortedBy { it.date } }

    val importedHolidays: Flow<List<ChinaHoliday>> = holidayDao.observeAll()
        .map { rows -> rows.mapNotNull(HolidayEntryEntity::toDomainOrNull) }

    suspend fun saveOverride(
        date: LocalDate,
        type: CalendarOverrideType,
        label: String = "",
        note: String = "",
        timestamp: Long = System.currentTimeMillis(),
    ) {
        val existing = overrideDao.findByDate(date.toString())
        overrideDao.upsert(
            CalendarOverride(
                date = date,
                type = type,
                label = label.trim().take(MAX_LABEL),
                note = note.trim().take(MAX_NOTE),
                createdAt = existing?.createdAt ?: timestamp,
                updatedAt = timestamp,
            ).toEntity(),
        )
    }

    suspend fun removeOverride(date: LocalDate) {
        overrideDao.deleteByDate(date.toString())
    }

    /** 整年替换导入数据，返回写入的节日条数。 */
    suspend fun applyUpdatePack(pack: HolidayUpdatePack): Int = database.withTransaction {
        var count = 0
        pack.years.forEach { year ->
            holidayDao.deleteYear(year.year)
            holidayDao.upsertAll(year.holidays.map(ChinaHoliday::toHolidayEntry))
            count += year.holidays.size
        }
        count
    }

    suspend fun removeImportedYear(year: Int) {
        holidayDao.deleteYear(year)
    }

    suspend fun clearImportedHolidays() {
        holidayDao.clearAll()
    }

    suspend fun snapshotOverrides(): List<CalendarOverride> =
        overrideDao.getAll().mapNotNull(CalendarOverrideEntity::toDomainOrNull)

    suspend fun snapshotHolidays(): List<ChinaHoliday> =
        holidayDao.getAll().mapNotNull(HolidayEntryEntity::toDomainOrNull)

    suspend fun restoreForBackup(
        overrides: List<CalendarOverride>,
        holidays: List<ChinaHoliday>,
    ) = database.withTransaction {
        overrideDao.clearAll()
        holidayDao.clearAll()
        overrideDao.upsertAll(overrides.map(CalendarOverride::toEntity))
        holidayDao.upsertAll(holidays.map(ChinaHoliday::toHolidayEntry))
    }

    suspend fun catalog(): HolidayCatalog = HolidayCatalog.merged(snapshotHolidays())

    companion object {
        const val MAX_LABEL = 24
        const val MAX_NOTE = 60
    }
}

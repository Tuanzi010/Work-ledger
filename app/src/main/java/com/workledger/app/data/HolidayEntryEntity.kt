package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidaySource
import java.time.LocalDate

/**
 * 本地节假日更新包写入的数据表。内置的官方数据不入库，
 * 只有用户手动导入的年度安排才会出现在这里，保证零网络也能扩展年份。
 */
@Entity(
    tableName = "holiday_entries",
    primaryKeys = ["year", "name", "startDate"],
)
data class HolidayEntryEntity(
    val year: Int,
    val name: String,
    val startDate: String,
    val endDate: String,
    /** 逗号分隔的 ISO 日期，记录该假期需要补班的日期。 */
    val makeupDays: String,
    val isConfirmed: Boolean,
)

fun HolidayEntryEntity.toDomainOrNull(): ChinaHoliday? {
    val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return null
    val end = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: return null
    if (end.isBefore(start)) return null
    return ChinaHoliday(
        name = name,
        start = start,
        end = end,
        makeupWorkdays = makeupDays.split(',')
            .mapNotNull { value -> runCatching { LocalDate.parse(value) }.getOrNull() }
            .toSet(),
        isConfirmed = isConfirmed,
        source = HolidaySource.IMPORTED,
    )
}

fun ChinaHoliday.toHolidayEntry(): HolidayEntryEntity = HolidayEntryEntity(
    year = start.year,
    name = name,
    startDate = start.toString(),
    endDate = end.toString(),
    makeupDays = makeupWorkdays.sorted().joinToString(",") { it.toString() },
    isConfirmed = isConfirmed,
)

@Dao
interface HolidayEntryDao {
    @Query("SELECT * FROM holiday_entries ORDER BY startDate ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<HolidayEntryEntity>>

    @Query("SELECT * FROM holiday_entries ORDER BY startDate ASC")
    suspend fun getAll(): List<HolidayEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<HolidayEntryEntity>)

    @Query("DELETE FROM holiday_entries WHERE year = :year")
    suspend fun deleteYear(year: Int)

    @Query("DELETE FROM holiday_entries")
    suspend fun clearAll()
}

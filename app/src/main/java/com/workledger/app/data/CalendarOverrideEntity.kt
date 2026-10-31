package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import java.time.LocalDate

/**
 * 用户自定义日历标记。日期是主键，一个日期最多一条，重复设置直接替换，
 * 因此不会出现同一天既是休息日又是补班日的脏数据。
 */
@Entity(tableName = "calendar_overrides")
data class CalendarOverrideEntity(
    @PrimaryKey
    val date: String,
    val type: String,
    val label: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/** 无法识别的存储值返回 null，由调用方跳过而不是让整个列表崩溃。 */
fun CalendarOverrideEntity.toDomainOrNull(): CalendarOverride? {
    val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
    val parsedType = CalendarOverrideType.entries.firstOrNull { it.name == type } ?: return null
    return CalendarOverride(
        date = parsedDate,
        type = parsedType,
        label = label,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun CalendarOverride.toEntity(): CalendarOverrideEntity = CalendarOverrideEntity(
    date = date.toString(),
    type = type.name,
    label = label,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

@Dao
interface CalendarOverrideDao {
    @Query("SELECT * FROM calendar_overrides ORDER BY date ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<CalendarOverrideEntity>>

    @Query("SELECT * FROM calendar_overrides ORDER BY date ASC")
    suspend fun getAll(): List<CalendarOverrideEntity>

    @Query("SELECT * FROM calendar_overrides WHERE date = :date LIMIT 1")
    suspend fun findByDate(date: String): CalendarOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CalendarOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CalendarOverrideEntity>)

    @Query("DELETE FROM calendar_overrides WHERE date = :date")
    suspend fun deleteByDate(date: String)

    @Query("DELETE FROM calendar_overrides")
    suspend fun clearAll()
}

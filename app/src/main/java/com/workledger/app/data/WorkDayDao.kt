package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkDayDao {
    @Query(
        "SELECT * FROM work_days WHERE profileId = :profileId " +
            "AND date BETWEEN :start AND :end ORDER BY date ASC",
    )
    abstract fun observeBetweenForProfile(
        profileId: String,
        start: String,
        end: String,
    ): Flow<List<WorkDayEntity>>

    @Query(
        "SELECT * FROM work_days WHERE profileId = :profileId " +
            "AND date = :date LIMIT 1",
    )
    abstract fun observeDateForProfile(
        profileId: String,
        date: String,
    ): Flow<WorkDayEntity?>

    fun observeBetween(start: String, end: String): Flow<List<WorkDayEntity>> =
        observeBetweenForProfile(DEFAULT_PROFILE_ID, start, end)

    @Query("SELECT * FROM work_days WHERE profileId = :profileId ORDER BY date ASC")
    abstract fun observeAllForProfile(profileId: String): Flow<List<WorkDayEntity>>

    @Query("SELECT * FROM work_days ORDER BY date ASC")
    abstract fun observeAllProfiles(): Flow<List<WorkDayEntity>>

    fun observeAll(): Flow<List<WorkDayEntity>> = observeAllForProfile(DEFAULT_PROFILE_ID)

    @Query(
        "SELECT * FROM work_days WHERE profileId = :profileId " +
            "AND date < :date ORDER BY date DESC LIMIT 1",
    )
    abstract fun observeLatestBeforeForProfile(
        profileId: String,
        date: String,
    ): Flow<WorkDayEntity?>

    fun observeLatestBefore(date: String): Flow<WorkDayEntity?> =
        observeLatestBeforeForProfile(DEFAULT_PROFILE_ID, date)

    @Query(
        "SELECT * FROM work_days WHERE profileId = :profileId " +
            "AND date = :date LIMIT 1",
    )
    abstract suspend fun findByDateForProfile(
        profileId: String,
        date: String,
    ): WorkDayEntity?

    suspend fun findByDate(date: String): WorkDayEntity? =
        findByDateForProfile(DEFAULT_PROFILE_ID, date)

    @Query("SELECT * FROM work_days ORDER BY date ASC")
    abstract suspend fun getAll(): List<WorkDayEntity>

    @Query(
        "SELECT * FROM work_days WHERE profileId = :profileId " +
            "AND date BETWEEN :start AND :end ORDER BY date ASC",
    )
    abstract suspend fun getBetweenForProfile(
        profileId: String,
        start: String,
        end: String,
    ): List<WorkDayEntity>

    suspend fun getBetween(start: String, end: String): List<WorkDayEntity> =
        getBetweenForProfile(DEFAULT_PROFILE_ID, start, end)

    @Query(
        "SELECT * FROM work_days WHERE profileId = :profileId " +
            "AND date IN (:dates) ORDER BY date ASC",
    )
    abstract suspend fun getByDatesForProfile(
        profileId: String,
        dates: List<String>,
    ): List<WorkDayEntity>

    suspend fun getByDates(dates: List<String>): List<WorkDayEntity> =
        getByDatesForProfile(DEFAULT_PROFILE_ID, dates)

    @Query("SELECT COUNT(*) FROM work_days WHERE profileId = :profileId")
    abstract suspend fun countForProfile(profileId: String): Int

    suspend fun count(): Int = countForProfile(DEFAULT_PROFILE_ID)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRaw(entity: WorkDayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAllRaw(entities: List<WorkDayEntity>)

    @Query("DELETE FROM work_days WHERE profileId = :profileId AND date = :date")
    abstract suspend fun deleteByDateForProfile(profileId: String, date: String)

    suspend fun deleteByDate(date: String) =
        deleteByDateForProfile(DEFAULT_PROFILE_ID, date)

    @Query("DELETE FROM work_days WHERE profileId = :profileId AND date IN (:dates)")
    abstract suspend fun deleteByDatesForProfile(profileId: String, dates: List<String>)

    suspend fun deleteByDates(dates: List<String>) =
        deleteByDatesForProfile(DEFAULT_PROFILE_ID, dates)

    @Query("DELETE FROM work_days")
    abstract suspend fun clearAll()

    @Query("DELETE FROM work_days WHERE profileId = :profileId")
    abstract suspend fun clearProfile(profileId: String)

    @Transaction
    open suspend fun upsertPreservingId(entity: WorkDayEntity) {
        val existing = findByDateForProfile(entity.profileId, entity.date)
        insertRaw(
            entity.copy(
                id = existing?.id ?: 0,
                createdAt = existing?.createdAt ?: entity.createdAt,
            ),
        )
    }

    @Transaction
    open suspend fun upsertAllPreservingId(entities: List<WorkDayEntity>) {
        if (entities.isEmpty()) return
        val latestByProfileAndDate = linkedMapOf<Pair<String, String>, WorkDayEntity>()
        entities.forEach { entity ->
            latestByProfileAndDate[entity.profileId to entity.date] = entity
        }
        val uniqueEntities = latestByProfileAndDate.values.toList()
        val existingByProfileAndDate = uniqueEntities
            .groupBy(WorkDayEntity::profileId)
            .flatMap { (profileId, rows) ->
                rows.map(WorkDayEntity::date)
                    .distinct()
                    .chunked(MAX_SQLITE_BIND_ARGUMENTS)
                    .flatMap { dates -> getByDatesForProfile(profileId, dates) }
            }
            .associateBy { entity -> entity.profileId to entity.date }
        insertAllRaw(
            uniqueEntities.map { entity ->
                val existing = existingByProfileAndDate[
                    entity.profileId to entity.date
                ]
                entity.copy(
                    id = existing?.id ?: 0,
                    createdAt = existing?.createdAt ?: entity.createdAt,
                )
            },
        )
    }

    @Transaction
    open suspend fun takeByDates(dates: List<String>): List<WorkDayEntity> {
        return takeByDatesForProfile(DEFAULT_PROFILE_ID, dates)
    }

    @Transaction
    open suspend fun takeByDatesForProfile(
        profileId: String,
        dates: List<String>,
    ): List<WorkDayEntity> {
        if (dates.isEmpty()) return emptyList()
        val records = getByDatesForProfile(profileId, dates)
        if (records.isNotEmpty()) {
            deleteByDatesForProfile(profileId, dates)
        }
        return records
    }

    @Transaction
    open suspend fun restoreIfDatesAbsent(entities: List<WorkDayEntity>) {
        entities.forEach { entity ->
            check(findByDateForProfile(entity.profileId, entity.date) == null) {
                "A newer record exists for ${entity.date}"
            }
        }
        entities.forEach { entity ->
            insertRaw(entity.copy(id = 0))
        }
    }

    /** 仅当数据库内容仍与预期完全一致时删除，避免撤销覆盖用户后续修改。 */
    @Transaction
    open suspend fun deleteIfUnchanged(entities: List<WorkDayEntity>): Int {
        if (entities.isEmpty()) return 0
        val current = entities
            .groupBy(WorkDayEntity::profileId)
            .flatMap { (profileId, rows) ->
                getByDatesForProfile(
                    profileId,
                    rows.map(WorkDayEntity::date),
                )
            }
            .associateBy { it.profileId to it.date }
        check(
            entities.all { expected ->
                current[expected.profileId to expected.date] == expected
            },
        ) {
            "A newer record exists"
        }
        entities
            .groupBy(WorkDayEntity::profileId)
            .forEach { (profileId, rows) ->
                deleteByDatesForProfile(profileId, rows.map(WorkDayEntity::date))
            }
        return entities.size
    }

    private companion object {
        const val MAX_SQLITE_BIND_ARGUMENTS = 900
    }
}

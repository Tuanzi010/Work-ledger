package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class IncomeAdjustmentDao {
    @Query(
        "SELECT * FROM income_adjustments WHERE profileId = :profileId " +
            "ORDER BY cycleStart DESC, createdAt DESC",
    )
    abstract fun observeForProfile(profileId: String): Flow<List<IncomeAdjustmentEntity>>

    @Query("SELECT * FROM income_adjustments ORDER BY cycleStart DESC, createdAt DESC")
    abstract fun observeAllProfiles(): Flow<List<IncomeAdjustmentEntity>>

    @Query("SELECT * FROM income_adjustments ORDER BY cycleStart ASC, createdAt ASC")
    abstract suspend fun getAll(): List<IncomeAdjustmentEntity>

    @Query(
        "SELECT * FROM income_adjustments WHERE profileId = :profileId " +
            "AND id = :id LIMIT 1",
    )
    abstract suspend fun findByIdForProfile(
        profileId: String,
        id: Long,
    ): IncomeAdjustmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRaw(entity: IncomeAdjustmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAllRaw(entities: List<IncomeAdjustmentEntity>)

    @Query("DELETE FROM income_adjustments WHERE profileId = :profileId AND id = :id")
    abstract suspend fun deleteByIdForProfile(profileId: String, id: Long): Int

    @Query("DELETE FROM income_adjustments WHERE profileId = :profileId")
    abstract suspend fun clearProfile(profileId: String)

    @Query("DELETE FROM income_adjustments")
    abstract suspend fun clearAll()

    @Transaction
    open suspend fun upsertPreservingCreated(entity: IncomeAdjustmentEntity): Long {
        val existing = entity.id.takeIf { it > 0 }?.let { id ->
            findByIdForProfile(entity.profileId, id)
        }
        return insertRaw(
            entity.copy(
                id = existing?.id ?: 0,
                createdAt = existing?.createdAt ?: entity.createdAt,
            ),
        )
    }
}

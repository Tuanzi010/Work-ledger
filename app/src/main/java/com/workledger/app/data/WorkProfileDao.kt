package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkProfileDao {
    @Query("SELECT * FROM work_profiles ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<WorkProfileEntity>>

    @Query("SELECT * FROM work_profiles ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<WorkProfileEntity>

    @Query("SELECT * FROM work_profiles WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): WorkProfileEntity?

    @Query("SELECT COUNT(*) FROM work_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WorkProfileEntity>)

    @Query("DELETE FROM work_profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM work_profiles")
    suspend fun clearAll()
}

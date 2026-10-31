package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftTemplateDao {
    @Query(
        "SELECT * FROM shift_templates WHERE profileId = :profileId " +
            "ORDER BY sortOrder ASC, createdAt ASC",
    )
    fun observeAllForProfile(profileId: String): Flow<List<ShiftTemplateEntity>>

    fun observeAll(): Flow<List<ShiftTemplateEntity>> =
        observeAllForProfile(DEFAULT_PROFILE_ID)

    @Query("SELECT * FROM shift_templates ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllProfiles(): Flow<List<ShiftTemplateEntity>>

    @Query("SELECT * FROM shift_templates ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<ShiftTemplateEntity>

    @Query(
        "SELECT * FROM shift_templates WHERE profileId = :profileId " +
            "AND id = :id LIMIT 1",
    )
    suspend fun findByIdForProfile(
        profileId: String,
        id: String,
    ): ShiftTemplateEntity?

    suspend fun findById(id: String): ShiftTemplateEntity? =
        findByIdForProfile(DEFAULT_PROFILE_ID, id)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ShiftTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ShiftTemplateEntity>)

    @Delete
    suspend fun delete(entity: ShiftTemplateEntity)

    @Query("DELETE FROM shift_templates")
    suspend fun clearAll()

    @Query("DELETE FROM shift_templates WHERE profileId = :profileId")
    suspend fun clearProfile(profileId: String)
}

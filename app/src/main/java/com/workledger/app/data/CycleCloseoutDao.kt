package com.workledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleCloseoutDao {
    @Query(
        "SELECT * FROM cycle_closeouts WHERE profileId = :profileId " +
            "AND cycleStart = :cycleStart ORDER BY version DESC",
    )
    fun observeForCycle(
        profileId: String,
        cycleStart: String,
    ): Flow<List<CycleCloseoutEntity>>

    @Query(
        "SELECT * FROM cycle_closeouts WHERE profileId = :profileId " +
            "AND cycleStart = :cycleStart ORDER BY version DESC LIMIT 1",
    )
    suspend fun latest(
        profileId: String,
        cycleStart: String,
    ): CycleCloseoutEntity?

    @Query(
        "SELECT * FROM cycle_closeouts WHERE profileId = :profileId " +
            "AND cycleStart = :cycleStart ORDER BY version DESC",
    )
    suspend fun allForCycle(
        profileId: String,
        cycleStart: String,
    ): List<CycleCloseoutEntity>

    @Query("SELECT * FROM cycle_closeouts ORDER BY closedAt ASC")
    suspend fun getAll(): List<CycleCloseoutEntity>

    @Query(
        "SELECT MAX(version) FROM cycle_closeouts WHERE profileId = :profileId " +
            "AND cycleStart = :cycleStart",
    )
    suspend fun maxVersion(profileId: String, cycleStart: String): Int?

    @Query(
        "SELECT * FROM cycle_closeouts WHERE profileId = :profileId " +
            "AND cycleStart = :cycleStart AND fingerprint = :fingerprint " +
            "AND status = 'CLOSED' ORDER BY version DESC LIMIT 1",
    )
    suspend fun findClosedByFingerprint(
        profileId: String,
        cycleStart: String,
        fingerprint: String,
    ): CycleCloseoutEntity?

    @Query("SELECT * FROM cycle_closeouts WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): CycleCloseoutEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CycleCloseoutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CycleCloseoutEntity>)

    @Query(
        "UPDATE cycle_closeouts SET status = :status, reopenedAt = :reopenedAt " +
            "WHERE id = :id",
    )
    suspend fun updateStatus(id: Long, status: String, reopenedAt: Long?)

    @Query(
        "UPDATE cycle_closeouts SET actualPayCents = :actualPayCents, " +
            "paidDate = :paidDate, note = :note WHERE id = :id",
    )
    suspend fun updateActual(
        id: Long,
        actualPayCents: Long?,
        paidDate: String?,
        note: String,
    )

    @Query("DELETE FROM cycle_closeouts WHERE profileId = :profileId")
    suspend fun deleteForProfile(profileId: String)

    @Query("DELETE FROM cycle_closeouts")
    suspend fun clearAll()
}

package com.workledger.app.data

import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.IncomeAdjustment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IncomeAdjustmentRepository(
    private val dao: IncomeAdjustmentDao,
) {
    fun observeAll(
        profileId: String = DEFAULT_PROFILE_ID,
    ): Flow<List<IncomeAdjustment>> {
        return dao.observeForProfile(profileId)
            .map { entities -> entities.map(IncomeAdjustmentEntity::toDomain) }
    }

    suspend fun getAll(): List<IncomeAdjustment> {
        return dao.getAll().map(IncomeAdjustmentEntity::toDomain)
    }

    fun observeAllProfiles(): Flow<List<IncomeAdjustment>> {
        return dao.observeAllProfiles()
            .map { entities -> entities.map(IncomeAdjustmentEntity::toDomain) }
    }

    suspend fun findById(
        id: Long,
        profileId: String = DEFAULT_PROFILE_ID,
    ): IncomeAdjustment? {
        return dao.findByIdForProfile(profileId, id)?.toDomain()
    }

    suspend fun save(adjustment: IncomeAdjustment): Long {
        require(adjustment.amountCents > 0) { "Amount must be positive" }
        return dao.upsertPreservingCreated(adjustment.toEntity())
    }

    suspend fun delete(
        id: Long,
        profileId: String = DEFAULT_PROFILE_ID,
    ): Boolean {
        return dao.deleteByIdForProfile(profileId, id) > 0
    }

    suspend fun insertAll(adjustments: List<IncomeAdjustment>) {
        if (adjustments.isEmpty()) return
        dao.insertAllRaw(adjustments.map { it.copy(id = 0).toEntity() })
    }

    suspend fun clearProfile(profileId: String) {
        dao.clearProfile(profileId)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}

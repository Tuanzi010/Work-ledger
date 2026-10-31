package com.workledger.app.data

import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkProfileRepository(
    private val dao: WorkProfileDao,
) {
    fun observeAll(): Flow<List<WorkProfile>> =
        dao.observeAll().map { rows -> rows.map(WorkProfileEntity::toDomain) }

    suspend fun getAll(): List<WorkProfile> =
        dao.getAll().map(WorkProfileEntity::toDomain)

    suspend fun findById(id: String): WorkProfile? =
        dao.findById(id)?.toDomain()

    suspend fun count(): Int = dao.count()

    suspend fun save(profile: WorkProfile) {
        dao.upsert(profile.toEntity())
    }

    suspend fun saveAll(profiles: List<WorkProfile>) {
        if (profiles.isEmpty()) return
        dao.upsertAll(profiles.map(WorkProfile::toEntity))
    }

    suspend fun delete(id: String) {
        check(id != DEFAULT_PROFILE_ID) { "默认工作不能删除" }
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}

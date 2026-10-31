package com.workledger.app.data

import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ShiftTemplateRepository(
    private val dao: ShiftTemplateDao,
) {
    fun observeAll(profileId: String = DEFAULT_PROFILE_ID): Flow<List<ShiftTemplate>> =
        dao.observeAllForProfile(profileId)
            .map { entities -> entities.map(ShiftTemplateEntity::toDomain) }

    fun observeAllProfiles(): Flow<List<ShiftTemplate>> =
        dao.observeAllProfiles()
            .map { entities -> entities.map(ShiftTemplateEntity::toDomain) }

    suspend fun getAll(): List<ShiftTemplate> =
        dao.getAll().map(ShiftTemplateEntity::toDomain)

    suspend fun findById(
        id: String,
        profileId: String = DEFAULT_PROFILE_ID,
    ): ShiftTemplate? =
        dao.findByIdForProfile(profileId, id)?.toDomain()

    suspend fun save(template: ShiftTemplate) {
        dao.upsert(template.toEntity())
    }

    suspend fun delete(template: ShiftTemplate) {
        dao.delete(template.toEntity())
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    /** 新档案复制一套内置班次，避免不同工作共用模板 ID。 */
    suspend fun seedBuiltIns(profileId: String) {
        dao.upsertAll(
            DefaultShiftTemplates.all.map { template ->
                template.copy(profileId = profileId).toEntity()
            },
        )
    }

    suspend fun clearProfile(profileId: String) {
        dao.clearProfile(profileId)
    }
}

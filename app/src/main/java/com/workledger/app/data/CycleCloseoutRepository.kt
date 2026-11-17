package com.workledger.app.data

import androidx.room.withTransaction
import com.workledger.app.domain.ActualPayInput
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CycleCloseout
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CycleCloseoutRepository(
    private val database: AppDatabase,
) {
    private val dao: CycleCloseoutDao
        get() = database.cycleCloseoutDao()

    fun observe(profileId: String, cycleStart: LocalDate): Flow<List<CycleCloseout>> =
        dao.observeForCycle(profileId, cycleStart.toString())
            .map { rows -> rows.mapNotNull(CycleCloseoutEntity::toDomainOrNull) }

    suspend fun latest(profileId: String, cycleStart: LocalDate): CycleCloseout? =
        dao.latest(profileId, cycleStart.toString())?.toDomainOrNull()

    suspend fun all(profileId: String, cycleStart: LocalDate): List<CycleCloseout> =
        dao.allForCycle(profileId, cycleStart.toString())
            .mapNotNull(CycleCloseoutEntity::toDomainOrNull)

    suspend fun save(draft: CycleCloseout): CycleCloseout = database.withTransaction {
        val start = draft.cycleStart.toString()
        if (draft.id > 0L) {
            return@withTransaction dao.findById(draft.id)
                ?.toDomainOrNull()
                ?: error("结算记录不存在")
        }
        val latest = dao.latest(draft.profileId, start)
            ?.toDomainOrNull()
        if (
            latest?.status == CloseoutStatus.CLOSED &&
            latest.fingerprint == draft.fingerprint
        ) {
            return@withTransaction latest
        }
        val version = (dao.maxVersion(draft.profileId, start) ?: 0) + 1
        val entity = draft.copy(version = version).toEntity()
        val id = dao.insert(entity)
        entity.copy(id = id).toDomainOrNull()
            ?: error("结算记录写入后无法读取")
    }

    suspend fun insertAll(closeouts: List<CycleCloseout>) {
        if (closeouts.isEmpty()) return
        dao.insertAll(closeouts.map { it.toEntity() })
    }

    suspend fun reopen(id: Long, atEpochMillis: Long): CycleCloseout =
        database.withTransaction {
            val existing = dao.findById(id)?.toDomainOrNull()
                ?: error("结算记录不存在")
            dao.updateStatus(
                id = id,
                status = CloseoutStatus.REOPENED.name,
                reopenedAt = atEpochMillis,
            )
            existing.copy(
                status = CloseoutStatus.REOPENED,
                reopenedAt = atEpochMillis,
            )
        }

    suspend fun updateActual(
        id: Long,
        actualPayCents: Long?,
        paidDate: LocalDate?,
        note: String,
    ) {
        dao.updateActual(
            id = id,
            actualPayCents = actualPayCents,
            paidDate = paidDate?.toString(),
            note = note.take(200),
        )
    }

    suspend fun deleteForProfile(profileId: String) {
        dao.deleteForProfile(profileId)
    }

    suspend fun snapshot(): List<CycleCloseout> =
        dao.getAll().mapNotNull(CycleCloseoutEntity::toDomainOrNull)

    suspend fun replaceAll(closeouts: List<CycleCloseout>) {
        database.withTransaction {
            dao.clearAll()
            dao.insertAll(
                closeouts.sortedWith(
                    compareBy<CycleCloseout> { it.cycleStart }
                        .thenBy { it.version },
                ).map { it.copy(id = 0).toEntity() },
            )
        }
    }
}

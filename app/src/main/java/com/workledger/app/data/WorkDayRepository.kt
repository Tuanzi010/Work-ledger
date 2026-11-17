package com.workledger.app.data

import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class WorkDayRepository(
    private val workDayDao: WorkDayDao,
) {
    fun observeMonth(
        month: YearMonth,
        profileId: String = DEFAULT_PROFILE_ID,
    ): Flow<List<WorkDay>> {
        return workDayDao
            .observeBetweenForProfile(
                profileId,
                month.atDay(1).toString(),
                month.atEndOfMonth().toString(),
            )
            .map { entities -> entities.map(WorkDayEntity::toDomain) }
    }

    fun observeDate(
        date: LocalDate,
        profileId: String = DEFAULT_PROFILE_ID,
    ): Flow<WorkDay?> {
        return workDayDao.observeDateForProfile(profileId, date.toString())
            .map { entity -> entity?.toDomain() }
    }

    fun observeAll(profileId: String = DEFAULT_PROFILE_ID): Flow<List<WorkDay>> {
        return workDayDao.observeAllForProfile(profileId)
            .map { entities -> entities.map(WorkDayEntity::toDomain) }
    }

    fun observeAllProfiles(): Flow<List<WorkDay>> {
        return workDayDao.observeAllProfiles()
            .map { entities -> entities.map(WorkDayEntity::toDomain) }
    }

    fun observeLatestBefore(
        date: LocalDate,
        profileId: String = DEFAULT_PROFILE_ID,
    ): Flow<WorkDay?> {
        return workDayDao.observeLatestBeforeForProfile(profileId, date.toString())
            .map { it?.toDomain() }
    }

    fun observeRange(
        start: LocalDate,
        end: LocalDate,
        profileId: String = DEFAULT_PROFILE_ID,
    ): Flow<List<WorkDay>> {
        return workDayDao
            .observeBetweenForProfile(profileId, start.toString(), end.toString())
            .map { entities -> entities.map(WorkDayEntity::toDomain) }
    }

    suspend fun findByDate(
        date: LocalDate,
        profileId: String = DEFAULT_PROFILE_ID,
    ): WorkDay? {
        return workDayDao.findByDateForProfile(profileId, date.toString())?.toDomain()
    }

    suspend fun getAll(): List<WorkDay> {
        return workDayDao.getAll().map(WorkDayEntity::toDomain)
    }

    suspend fun getBetween(
        start: LocalDate,
        end: LocalDate,
        profileId: String = DEFAULT_PROFILE_ID,
    ): List<WorkDay> {
        return workDayDao.getBetweenForProfile(profileId, start.toString(), end.toString())
            .map(WorkDayEntity::toDomain)
    }

    suspend fun getByDates(
        dates: Set<LocalDate>,
        profileId: String = DEFAULT_PROFILE_ID,
    ): List<WorkDay> {
        if (dates.isEmpty()) return emptyList()
        return workDayDao.getByDatesForProfile(profileId, dates.map(LocalDate::toString))
            .map(WorkDayEntity::toDomain)
    }

    suspend fun save(day: WorkDay) {
        workDayDao.upsertPreservingId(day.toEntity())
    }

    suspend fun saveAll(days: List<WorkDay>) {
        workDayDao.upsertAllPreservingId(days.map(WorkDay::toEntity))
    }

    suspend fun delete(
        date: LocalDate,
        profileId: String = DEFAULT_PROFILE_ID,
    ) {
        workDayDao.deleteByDateForProfile(profileId, date.toString())
    }

    suspend fun deleteAll(
        dates: Set<LocalDate>,
        profileId: String = DEFAULT_PROFILE_ID,
    ): List<WorkDay> {
        if (dates.isEmpty()) return emptyList()
        return workDayDao.takeByDatesForProfile(profileId, dates.map(LocalDate::toString))
            .map(WorkDayEntity::toDomain)
    }

    suspend fun restoreAllIfAbsent(records: List<WorkDay>) {
        if (records.isEmpty()) return
        workDayDao.restoreIfDatesAbsent(records.map(WorkDay::toEntity))
    }

    suspend fun deleteIfUnchanged(records: List<WorkDay>): Int {
        if (records.isEmpty()) return 0
        return workDayDao.deleteIfUnchanged(records.map(WorkDay::toEntity))
    }

    suspend fun clearAll() {
        workDayDao.clearAll()
    }

    suspend fun clearProfile(profileId: String) {
        workDayDao.clearProfile(profileId)
    }
}

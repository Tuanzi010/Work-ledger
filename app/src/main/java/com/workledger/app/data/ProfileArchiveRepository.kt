package com.workledger.app.data

import androidx.room.withTransaction
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import java.time.Instant
import java.util.UUID

data class ProfileArchiveMergeReport(
    val overridesAdded: Int = 0,
    val overridesSkipped: Int = 0,
    val holidaysAdded: Int = 0,
    val holidaysSkipped: Int = 0,
)

data class ProfileArchiveWriteResult(
    val profile: WorkProfile,
    val merge: ProfileArchiveMergeReport,
    val createdNewProfile: Boolean,
)

enum class ProfileArchiveImportMode {
    NEW_PROFILE,
    REPLACE_CURRENT,
}

/**
 * Reads and writes exactly one profile. Global calendar rows are shared by the
 * app, so imports merge them non-destructively and never delete another
 * profile's calendar context.
 */
class ProfileArchiveRepository(
    private val database: AppDatabase,
    private val profileRepository: WorkProfileRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend fun snapshot(
        profileId: String,
        appVersion: String,
        exportedAt: String = Instant.now().toString(),
    ): ProfileArchive {
        val profile = profileRepository.findById(profileId)
            ?: throw IllegalArgumentException("工作档案不存在")
        val settings = settingsRepository.settingsFor(profileId)
        val data = database.withTransaction {
            ProfileArchive(
                appVersion = appVersion,
                exportedAt = exportedAt,
                profile = profile,
                settings = settings,
                records = database.workDayDao().getAll()
                    .filter { it.profileId == profileId }
                    .map(WorkDayEntity::toDomain),
                shiftTemplates = database.shiftTemplateDao().getAll()
                    .filter { it.profileId == profileId }
                    .map(ShiftTemplateEntity::toDomain),
                calendarOverrides = database.calendarOverrideDao().getAll()
                    .mapNotNull(CalendarOverrideEntity::toDomainOrNull),
                holidayEntries = database.holidayEntryDao().getAll()
                    .mapNotNull(HolidayEntryEntity::toDomainOrNull),
                incomeAdjustments = database.incomeAdjustmentDao().getAll()
                    .filter { it.profileId == profileId }
                    .map(IncomeAdjustmentEntity::toDomain),
                closeouts = database.cycleCloseoutDao().getAll()
                    .filter { it.profileId == profileId }
                    .mapNotNull(CycleCloseoutEntity::toDomainOrNull),
            )
        }
        return data.copy(integrity = data.integrity())
    }

    suspend fun importAsNew(archive: ProfileArchive): ProfileArchiveWriteResult {
        val allProfiles = profileRepository.getAll()
        val existingNames = allProfiles.map { it.name.trim().lowercase() }.toSet()
        val now = System.currentTimeMillis()
        val profile = WorkProfile(
            id = "work-${UUID.randomUUID()}",
            name = uniqueImportedName(archive.profile.name, existingNames),
            colorKey = archive.profile.colorKey,
            sortOrder = (allProfiles.maxOfOrNull(WorkProfile::sortOrder) ?: -1) + 1,
            createdAt = now,
            updatedAt = now,
        )
        settingsRepository.replaceProfileSettings(
            profile.id,
            archive.settings.copy(onboardingComplete = true),
        )
        return try {
            val merge = database.withTransaction {
                profileRepository.save(profile)
                writeProfileData(
                    targetProfileId = profile.id,
                    archive = archive,
                    replaceExisting = false,
                )
            }
            ProfileArchiveWriteResult(
                profile = profile,
                merge = merge,
                createdNewProfile = true,
            )
        } catch (error: Throwable) {
            runCatching { profileRepository.delete(profile.id) }
            runCatching { settingsRepository.deleteProfileSettings(profile.id) }
            throw error
        }
    }

    suspend fun replaceCurrent(
        archive: ProfileArchive,
        targetProfileId: String,
    ): ProfileArchiveWriteResult {
        val target = profileRepository.findById(targetProfileId)
            ?: throw IllegalArgumentException("目标工作档案不存在")
        val previousSettings = settingsRepository.settingsFor(targetProfileId)
        return try {
            settingsRepository.replaceProfileSettings(
                targetProfileId,
                archive.settings.copy(onboardingComplete = true),
            )
            val merge = database.withTransaction {
                writeProfileData(
                    targetProfileId = targetProfileId,
                    archive = archive,
                    replaceExisting = true,
                )
            }
            ProfileArchiveWriteResult(
                profile = target,
                merge = merge,
                createdNewProfile = false,
            )
        } catch (error: Throwable) {
            runCatching {
                settingsRepository.replaceProfileSettings(targetProfileId, previousSettings)
            }
            throw error
        }
    }

    private suspend fun writeProfileData(
        targetProfileId: String,
        archive: ProfileArchive,
        replaceExisting: Boolean,
    ): ProfileArchiveMergeReport {
        val workDayDao = database.workDayDao()
        val templateDao = database.shiftTemplateDao()
        val adjustmentDao = database.incomeAdjustmentDao()
        val closeoutDao = database.cycleCloseoutDao()
        if (replaceExisting) {
            workDayDao.clearProfile(targetProfileId)
            templateDao.clearProfile(targetProfileId)
            adjustmentDao.clearProfile(targetProfileId)
            closeoutDao.deleteForProfile(targetProfileId)
        }

        workDayDao.insertAllRaw(
            archive.records.map { day ->
                day.copy(id = 0, profileId = targetProfileId).toEntity()
            },
        )
        val templates = archive.shiftTemplates
            .map { template -> template.copy(profileId = targetProfileId) }
            .toMutableList()
        DefaultShiftTemplates.all.forEach { builtIn ->
            if (templates.none { it.id == builtIn.id }) {
                templates += builtIn.copy(profileId = targetProfileId)
            }
        }
        templateDao.upsertAll(templates.map(ShiftTemplate::toEntity))
        adjustmentDao.insertAllRaw(
            archive.incomeAdjustments.map { adjustment ->
                adjustment.copy(id = 0, profileId = targetProfileId).toEntity()
            },
        )
        closeoutDao.insertAll(
            archive.closeouts.map { closeout ->
                closeout.copy(id = 0, profileId = targetProfileId).toEntity()
            },
        )
        return mergeGlobalCalendar(
            overrides = archive.calendarOverrides,
            holidays = archive.holidayEntries,
        )
    }

    suspend fun previewMerge(archive: ProfileArchive): ProfileArchiveMergeReport =
        database.withTransaction {
            val existingOverrides = database.calendarOverrideDao().getAll()
                .mapNotNull(CalendarOverrideEntity::toDomainOrNull)
                .associateBy(CalendarOverride::date)
            val existingHolidays = database.holidayEntryDao().getAll()
                .mapNotNull(HolidayEntryEntity::toDomainOrNull)
                .associateBy { it.start.toString() to it.name }
            var overrideAdds = 0
            var overrideSkips = 0
            archive.calendarOverrides.forEach { incoming ->
                val existing = existingOverrides[incoming.date]
                when {
                    existing == null -> overrideAdds++
                    !existing.sameCalendarMeaning(incoming) -> overrideSkips++
                }
            }
            var holidayAdds = 0
            var holidaySkips = 0
            archive.holidayEntries.forEach { incoming ->
                val existing = existingHolidays[incoming.start.toString() to incoming.name]
                when {
                    existing == null -> holidayAdds++
                    !existing.sameHolidayMeaning(incoming) -> holidaySkips++
                }
            }
            ProfileArchiveMergeReport(
                overridesAdded = overrideAdds,
                overridesSkipped = overrideSkips,
                holidaysAdded = holidayAdds,
                holidaysSkipped = holidaySkips,
            )
        }

    private suspend fun mergeGlobalCalendar(
        overrides: List<CalendarOverride>,
        holidays: List<ChinaHoliday>,
    ): ProfileArchiveMergeReport {
        val overrideDao = database.calendarOverrideDao()
        val existingOverrides = overrideDao.getAll()
            .mapNotNull(CalendarOverrideEntity::toDomainOrNull)
            .associateBy(CalendarOverride::date)
        val overrideAdds = mutableListOf<CalendarOverride>()
        var overrideSkipped = 0
        overrides.forEach { incoming ->
            val existing = existingOverrides[incoming.date]
            if (existing == null) {
                overrideAdds += incoming
            } else if (!existing.sameCalendarMeaning(incoming)) {
                overrideSkipped++
            }
        }
        if (overrideAdds.isNotEmpty()) {
            overrideDao.upsertAll(overrideAdds.map(CalendarOverride::toEntity))
        }

        val holidayDao = database.holidayEntryDao()
        val existingHolidays = holidayDao.getAll()
            .mapNotNull(HolidayEntryEntity::toDomainOrNull)
            .associateBy { it.start.toString() to it.name }
        val holidayAdds = mutableListOf<ChinaHoliday>()
        var holidaySkipped = 0
        holidays.forEach { incoming ->
            val key = incoming.start.toString() to incoming.name
            val existing = existingHolidays[key]
            if (existing == null) {
                holidayAdds += incoming
            } else if (!existing.sameHolidayMeaning(incoming)) {
                holidaySkipped++
            }
        }
        if (holidayAdds.isNotEmpty()) {
            holidayDao.upsertAll(holidayAdds.map(ChinaHoliday::toHolidayEntry))
        }
        return ProfileArchiveMergeReport(
            overridesAdded = overrideAdds.size,
            overridesSkipped = overrideSkipped,
            holidaysAdded = holidayAdds.size,
            holidaysSkipped = holidaySkipped,
        )
    }

    private fun CalendarOverride.sameCalendarMeaning(other: CalendarOverride): Boolean =
        date == other.date &&
            type == other.type &&
            label == other.label &&
            note == other.note

    private fun ChinaHoliday.sameHolidayMeaning(other: ChinaHoliday): Boolean =
        start == other.start &&
            end == other.end &&
            name == other.name &&
            makeupWorkdays == other.makeupWorkdays &&
            isConfirmed == other.isConfirmed

    private fun uniqueImportedName(base: String, existing: Set<String>): String {
        val clean = base.trim().take(20).ifBlank { "导入的工作" }
        if (clean.lowercase() !in existing) return clean
        val suffixes = listOf("（导入）") + (2..99).map { "（导入 $it）" }
        return suffixes.firstNotNullOfOrNull { suffix ->
            val candidate = clean.take((20 - suffix.length).coerceAtLeast(1)) + suffix
            candidate.takeIf { it.lowercase() !in existing }
        } ?: "导入的工作"
    }

    private fun ProfileArchive.integrity(): ProfileArchiveIntegrity =
        ProfileArchiveIntegrity(
            recordCount = records.size,
            templateCount = shiftTemplates.size,
            overrideCount = calendarOverrides.size,
            holidayCount = holidayEntries.size,
            adjustmentCount = incomeAdjustments.size,
            closeoutCount = closeouts.size,
            dateFrom = records.minOfOrNull(WorkDay::date)?.toString(),
            dateTo = records.maxOfOrNull(WorkDay::date)?.toString(),
        )
}

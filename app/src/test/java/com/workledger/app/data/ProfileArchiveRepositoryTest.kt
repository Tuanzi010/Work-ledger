package com.workledger.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.DataStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileArchiveRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun exportIncludesOnlyTheSelectedProfileAndNoSecurityFields() = runBlocking {
        val harness = createHarness()
        try {
            val archive = harness.archives.snapshot(DEFAULT_PROFILE_ID, appVersion = "1.1.7")

            assertEquals(DEFAULT_PROFILE_ID, archive.profile.id)
            assertTrue(archive.records.all { it.profileId == DEFAULT_PROFILE_ID })
            assertTrue(archive.shiftTemplates.all { it.profileId == DEFAULT_PROFILE_ID })
            assertFalse(ProfileArchiveCodec.encode(archive).contains("other-only"))
            assertFalse(ProfileArchiveCodec.encode(archive).contains("pinHash"))
            assertFalse(ProfileArchiveCodec.encode(archive).contains("recoveryCode"))
        } finally {
            harness.close()
        }
    }

    @Test
    fun newImportCreatesANewIdRemapsReferencesAndDoesNotChangeExistingProfiles() = runBlocking {
        val harness = createHarness()
        try {
            val incoming = archive(
                profileName = "Primary",
                date = LocalDate.of(2026, 12, 1),
                note = "incoming",
                templateId = "source-template",
            )

            val result = harness.archives.importAsNew(incoming)

            assertNotEquals(incoming.profile.id, result.profile.id)
            assertTrue(result.profile.id.startsWith("work-"))
            assertTrue(result.profile.name.endsWith("（导入）"))
            assertEquals(
                incoming.settings.hourlyRateCents,
                harness.settings.settingsFor(result.profile.id).hourlyRateCents,
            )
            assertTrue(
                harness.workDays.getAll().any {
                    it.profileId == result.profile.id && it.note == "incoming"
                },
            )
            assertTrue(
                harness.database.shiftTemplateDao().getAll().any {
                    it.profileId == result.profile.id && it.id == "source-template"
                },
            )
            assertTrue(
                harness.workDays.getAll().any {
                    it.profileId == DEFAULT_PROFILE_ID && it.note == "default-only"
                },
            )
            assertTrue(
                harness.workDays.getAll().any {
                    it.profileId == "work-other" && it.note == "other-only"
                },
            )
        } finally {
            harness.close()
        }
    }

    @Test
    fun replaceOnlyChangesTheTargetProfileAndPreservesOtherProfiles() = runBlocking {
        val harness = createHarness()
        try {
            val incoming = archive(
                profileName = "Replacement",
                date = LocalDate.of(2026, 12, 2),
                note = "replacement-only",
                templateId = "replacement-template",
            )

            harness.archives.replaceCurrent(incoming, DEFAULT_PROFILE_ID)

            val allRecords = harness.workDays.getAll()
            assertFalse(
                allRecords.any {
                    it.profileId == DEFAULT_PROFILE_ID && it.note == "default-only"
                },
            )
            assertTrue(
                allRecords.any {
                    it.profileId == DEFAULT_PROFILE_ID && it.note == "replacement-only"
                },
            )
            assertTrue(
                allRecords.any {
                    it.profileId == "work-other" && it.note == "other-only"
                },
            )
            assertEquals(
                incoming.settings.hourlyRateCents,
                harness.settings.settingsFor(DEFAULT_PROFILE_ID).hourlyRateCents,
            )
            assertEquals(
                4100,
                harness.settings.settingsFor("work-other").hourlyRateCents,
            )
            assertTrue(
                harness.database.shiftTemplateDao().getAll().none {
                    it.profileId == "work-other" && it.id == "replacement-template"
                },
            )
        } finally {
            harness.close()
        }
    }

    @Test
    fun calendarAndHolidayImportMergeWithoutOverwritingConflicts() = runBlocking {
        val harness = createHarness()
        try {
            val existingOverride = CalendarOverride(
                date = LocalDate.of(2026, 12, 3),
                type = CalendarOverrideType.REST,
                label = "local",
            )
            val existingHoliday = ChinaHoliday(
                name = "Local holiday",
                start = LocalDate.of(2026, 12, 20),
                end = LocalDate.of(2026, 12, 21),
            )
            harness.database.calendarOverrideDao().upsert(existingOverride.toEntity())
            harness.database.holidayEntryDao().upsertAll(
                listOf(existingHoliday.toHolidayEntry()),
            )

            val incoming = archive(
                profileName = "Merge source",
                date = LocalDate.of(2026, 12, 4),
                note = "merge-source",
                templateId = "merge-template",
            ).copy(
                calendarOverrides = listOf(
                    existingOverride.copy(type = CalendarOverrideType.MAKEUP_WORK),
                    CalendarOverride(
                        date = LocalDate.of(2026, 12, 5),
                        type = CalendarOverrideType.COMPANY_HOLIDAY,
                        label = "new",
                    ),
                ),
                holidayEntries = listOf(
                    existingHoliday.copy(end = LocalDate.of(2026, 12, 22)),
                    ChinaHoliday(
                        name = "New holiday",
                        start = LocalDate.of(2027, 1, 1),
                        end = LocalDate.of(2027, 1, 2),
                    ),
                ),
            )

            val first = harness.archives.importAsNew(incoming)
            assertEquals(1, first.merge.overridesAdded)
            assertEquals(1, first.merge.overridesSkipped)
            assertEquals(1, first.merge.holidaysAdded)
            assertEquals(1, first.merge.holidaysSkipped)
            assertEquals(
                CalendarOverrideType.REST.name,
                harness.database.calendarOverrideDao()
                    .findByDate("2026-12-03")
                    ?.type,
            )
            assertEquals(
                "2026-12-21",
                harness.database.holidayEntryDao().getAll()
                    .single { it.name == "Local holiday" }
                    .endDate,
            )

            val second = harness.archives.importAsNew(incoming)
            assertEquals(0, second.merge.overridesAdded)
            assertEquals(1, second.merge.overridesSkipped)
            assertEquals(0, second.merge.holidaysAdded)
            assertEquals(1, second.merge.holidaysSkipped)
        } finally {
            harness.close()
        }
    }

    private suspend fun createHarness(): Harness {
        val harness = Harness()
        harness.profiles.saveAll(
            listOf(
                WorkProfile(
                    id = DEFAULT_PROFILE_ID,
                    name = "Primary",
                    colorKey = ShiftColorKey.BLUE,
                    sortOrder = 0,
                ),
                WorkProfile(
                    id = "work-other",
                    name = "Secondary",
                    colorKey = ShiftColorKey.ORANGE,
                    sortOrder = 1,
                ),
            ),
        )
        harness.settings.replaceProfileSettings(
            DEFAULT_PROFILE_ID,
            UserSettings(onboardingComplete = true, hourlyRateCents = 3_000),
        )
        harness.settings.replaceProfileSettings(
            "work-other",
            UserSettings(onboardingComplete = true, hourlyRateCents = 4_100),
        )
        harness.workDays.save(day(DEFAULT_PROFILE_ID, LocalDate.of(2026, 11, 1), "default-only"))
        harness.workDays.save(day("work-other", LocalDate.of(2026, 11, 2), "other-only"))
        harness.database.shiftTemplateDao().upsertAll(
            listOf(
                template(DEFAULT_PROFILE_ID, "default-template", "Default").toEntity(),
                template("work-other", "other-template", "Other").toEntity(),
            ),
        )
        return harness
    }

    private fun archive(
        profileName: String,
        date: LocalDate,
        note: String,
        templateId: String,
    ): ProfileArchive = ProfileArchive(
        appVersion = "1.1.7",
        exportedAt = "2026-11-12T12:00:00Z",
        profile = WorkProfile(
            id = "work-source",
            name = profileName,
            colorKey = ShiftColorKey.INDIGO,
            sortOrder = 3,
            createdAt = 3,
            updatedAt = 4,
        ),
        settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 5_200,
        ),
        records = listOf(day("work-source", date, note)),
        shiftTemplates = listOf(
            ShiftTemplate(
                id = templateId,
                profileId = "work-source",
                name = "Source shift",
                shortLabel = "S",
                colorKey = ShiftColorKey.INDIGO,
                startMinuteOfDay = 540,
                endMinuteOfDay = 1080,
                breakMinutes = 60,
                timeRoundingMinutes = 5,
                sortOrder = 4,
            ),
        ),
    )

    private fun day(profileId: String, date: LocalDate, note: String): WorkDay = WorkDay(
        profileId = profileId,
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
        note = note,
    )

    private fun template(profileId: String, id: String, name: String): ShiftTemplate =
        DefaultShiftTemplates.day.copy(
            id = id,
            profileId = profileId,
            name = name,
            builtIn = false,
            sortOrder = 9,
        )

    private class Harness {
        private val context = ApplicationProvider.getApplicationContext<Context>()
        private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        private val dataStoreFile = File(
            context.cacheDir,
            "profile-archive-${UUID.randomUUID()}.preferences_pb",
        )
        private val dataStore: DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { dataStoreFile },
            )
        val database: AppDatabase = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        val settings = SettingsRepository(dataStore)
        val profiles = WorkProfileRepository(database.workProfileDao())
        val workDays = WorkDayRepository(database.workDayDao())
        val archives = ProfileArchiveRepository(database, profiles, settings)

        fun close() {
            database.close()
            scope.cancel()
            dataStoreFile.delete()
        }
    }
}

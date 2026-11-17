package com.workledger.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.data.AppDatabase
import com.workledger.app.data.BackupRepository
import com.workledger.app.data.BackupSafetyStore
import com.workledger.app.data.ProfileBackup
import com.workledger.app.data.WorkDayCsv
import com.workledger.app.data.WorkDayRepository
import com.workledger.app.data.WorkLedgerBackup
import com.workledger.app.domain.CsvImportPlanner
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CsvImportUndoIntegrationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun importSkipsExistingByDefaultCreatesSafetyPointAndSnapshotRestoresRecords() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        try {
            val repository = WorkDayRepository(database.workDayDao())
            val backupRepository = BackupRepository(database)
            val safetyStore = BackupSafetyStore(temporaryFolder.newFolder("safety"))
            val existingDate = LocalDate.of(2026, 11, 2)
            val newDate = LocalDate.of(2026, 11, 1)
            repository.save(day(existingDate, 480, "current"))
            val parsed = WorkDayCsv.decode(
                """
                date,status,shift,totalMinutes,overtimeMinutes,note
                2026-11-01,WORKING,DAY,480,0,new day
                2026-11-02,WORKING,NIGHT,600,60,incoming
                """.trimIndent(),
            )
            val before = backupRepository.snapshot()
            val safetyPoint = safetyStore.create(backup(before.records, before.shiftTemplates))
            val plan = CsvImportPlanner.build(
                result = parsed,
                currentRecords = repository.getAll(),
                targetProfileId = DEFAULT_PROFILE_ID,
            )

            assertEquals(1, plan.addCount)
            assertEquals(0, plan.overwriteCount)
            assertEquals(1, plan.skipCount)
            repository.saveAll(
                plan.selectedRecords(DEFAULT_PROFILE_ID, timestamp = 100),
            )

            val afterAdd = repository.getAll()
            assertTrue(afterAdd.any { it.date == newDate })
            assertEquals("current", afterAdd.single { it.date == existingDate }.note)
            assertTrue(safetyPoint.file.isFile)

            val safetyBackup = safetyStore.load(safetyPoint)
            backupRepository.replaceAll(
                com.workledger.app.data.StoredLedgerData(
                    records = safetyBackup.records,
                    shiftTemplates = safetyBackup.shiftTemplates,
                    calendarOverrides = safetyBackup.calendarOverrides,
                    holidayEntries = safetyBackup.holidayEntries,
                    profiles = safetyBackup.profiles.map { it.profile },
                    incomeAdjustments = safetyBackup.incomeAdjustments,
                    closeouts = safetyBackup.closeouts,
                ),
            )

            val restored = repository.getAll()
            assertFalse(restored.any { it.date == newDate })
            assertEquals("current", restored.single { it.date == existingDate }.note)

            val overwritePlan = CsvImportPlanner.build(
                result = parsed,
                currentRecords = restored,
                targetProfileId = DEFAULT_PROFILE_ID,
            ).withSelectedOverwriteDates(setOf(existingDate))
            repository.saveAll(
                overwritePlan.selectedRecords(DEFAULT_PROFILE_ID, timestamp = 101),
            )

            val merged = repository.getAll()
            assertEquals(2, merged.size)
            assertEquals("incoming", merged.single { it.date == existingDate }.note)
            assertEquals(600, merged.single { it.date == existingDate }.totalMinutes)
        } finally {
            database.close()
        }
    }

    private fun backup(
        records: List<WorkDay>,
        templates: List<com.workledger.app.domain.ShiftTemplate>,
    ): WorkLedgerBackup {
        val settings = UserSettings(onboardingComplete = true)
        return WorkLedgerBackup(
            appVersion = "1.1.5",
            exportedAt = "2026-11-12T00:00:00Z",
            records = records,
            shiftTemplates = templates,
            settings = settings,
            profiles = listOf(ProfileBackup(WorkProfile(), settings)),
            activeProfileId = DEFAULT_PROFILE_ID,
        )
    }

    private fun day(date: LocalDate, minutes: Int, note: String): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = minutes,
        regularMinutes = minutes,
        overtimeMinutes = 0,
        note = note,
    )
}

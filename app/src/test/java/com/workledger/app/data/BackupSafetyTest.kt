package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupSafetyTest {
    @Test
    fun fullBackupDiffCountsAddedReplacedAndRemovedRecords() {
        val current = StoredLedgerData(
            records = listOf(
                day("default", LocalDate.of(2026, 10, 1), 480),
                day("default", LocalDate.of(2026, 10, 2), 480),
            ),
            shiftTemplates = emptyList(),
            profiles = listOf(WorkProfile()),
        )
        val incoming = WorkLedgerBackup(
            appVersion = "1.0.17",
            exportedAt = "2026-10-31T10:00:00Z",
            records = listOf(
                day("default", LocalDate.of(2026, 10, 2), 540),
                day("default", LocalDate.of(2026, 10, 3), 480),
            ),
            shiftTemplates = emptyList(),
            settings = UserSettings(onboardingComplete = true),
            profiles = listOf(ProfileBackup(WorkProfile(), UserSettings(onboardingComplete = true))),
            activeProfileId = "default",
        )

        val diff = BackupComparator.diff(
            current = current,
            currentSettings = UserSettings(onboardingComplete = false),
            currentActiveProfileId = "default",
            incoming = incoming,
        )

        assertEquals(1, diff.recordsAdded)
        assertEquals(1, diff.recordsReplaced)
        assertEquals(1, diff.recordsRemoved)
        assertTrue(diff.settingsChanged)
        assertEquals(3, diff.recordChangeCount)
    }

    @Test
    fun settingsOnlyDiffNeverReportsRecordReplacement() {
        val current = StoredLedgerData(
            records = listOf(day("default", LocalDate.of(2026, 10, 1), 480)),
            shiftTemplates = emptyList(),
        )
        val incoming = WorkLedgerBackup(
            appVersion = "1.0.17",
            exportedAt = "2026-10-31T10:00:00Z",
            records = emptyList(),
            shiftTemplates = emptyList(),
            settings = UserSettings(standardMinutes = 450),
            backupScope = BackupScope.SETTINGS_ONLY,
        )

        val diff = BackupComparator.diff(
            current = current,
            currentSettings = UserSettings(standardMinutes = 480),
            currentActiveProfileId = "default",
            incoming = incoming,
        )

        assertTrue(diff.settingsOnly)
        assertTrue(diff.settingsChanged)
        assertEquals(1, diff.currentRecordCount)
        assertEquals(0, diff.recordChangeCount)
    }

    @Test
    fun failedApplyRestoresCapturedState() = runBlocking {
        var value = "original"

        val outcome = applyWithRollback(
            capture = { value },
            apply = {
                value = "partial"
                error("write failed")
            },
            rollback = { previous -> value = previous },
        )

        assertTrue(outcome is RestoreApplyOutcome.RolledBack)
        assertEquals("original", value)
    }

    @Test
    fun rollbackFailureIsReportedSeparately() = runBlocking {
        val outcome = applyWithRollback(
            capture = { 1 },
            apply = { error("write failed") },
            rollback = { error("rollback failed") },
        )

        assertTrue(outcome is RestoreApplyOutcome.RollbackFailed)
    }

    private fun day(
        profileId: String,
        date: LocalDate,
        totalMinutes: Int,
    ): WorkDay = WorkDay(
        profileId = profileId,
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = totalMinutes,
        overtimeMinutes = null,
    )
}

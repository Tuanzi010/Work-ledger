package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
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
        assertTrue(diff.settingsChangeGroups.contains("其他设置"))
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
        assertEquals(listOf("工时与记法"), diff.settingsChangeGroups)
    }

    @Test
    fun restorePreviewGroupsIncomeThemeAndReminderChanges() {
        val current = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
            liquidGlassEnabled = false,
            endOfDayReminderEnabled = false,
        )
        val incoming = current.copy(
            hourlyRateCents = 3_500,
            liquidGlassEnabled = true,
            endOfDayReminderEnabled = true,
        )

        val groups = BackupComparator.settingsChangeGroups(current, incoming)

        assertEquals(
            listOf("收入与津贴", "提醒", "外观与实验"),
            groups,
        )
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

    @Test
    fun undoSessionRejectsEditsMadeAfterRestore() {
        val applied = RestoreSafetySnapshot(
            data = StoredLedgerData(
                records = listOf(day("default", LocalDate.of(2026, 11, 12), 480)),
                shiftTemplates = emptyList(),
                profiles = listOf(WorkProfile()),
            ),
            profileSettings = mapOf(
                "default" to UserSettings(onboardingComplete = true),
            ),
            activeProfileId = "default",
        )
        val session = RestoreUndoSession(
            safetyPoint = BackupSafetyPoint(
                id = "safety-test",
                file = File("safety-test.json"),
                createdAtEpochMillis = 1L,
            ),
            appliedSnapshot = applied,
        )

        assertTrue(session.canUndo(applied))
        assertFalse(
            session.canUndo(
                applied.copy(
                    data = applied.data.copy(
                        records = applied.data.records + day(
                            "default",
                            LocalDate.of(2026, 11, 13),
                            480,
                        ),
                    ),
                ),
            ),
        )
        assertFalse(
            session.canUndo(
                applied.copy(
                    profileSettings = mapOf(
                        "default" to UserSettings(
                            onboardingComplete = true,
                            standardMinutes = 450,
                        ),
                    ),
                ),
            ),
        )
        assertFalse(session.canUndo(applied.copy(activeProfileId = "another")))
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

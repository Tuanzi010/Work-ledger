package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BackupHealthTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 11, 12)

    @Test
    fun disabledAutoBackupIsHealthyForTheUserEvenWithOldFailure() {
        val health = evaluate(
            autoBackupEnabled = false,
            directoryUri = "",
            lastError = "old failure",
        )

        assertEquals(BackupHealthState.DISABLED, health.state)
        assertFalse(health.needsAttention)
    }

    @Test
    fun enabledWithoutDirectoryNeedsAttention() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "",
        )

        assertEquals(BackupHealthState.DIRECTORY_MISSING, health.state)
        assertTrue(health.needsAttention)
    }

    @Test
    fun enabledWithDirectoryThatNeverSucceededIsNeverSucceeded() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "content://backup/tree",
        )

        assertEquals(BackupHealthState.NEVER_SUCCEEDED, health.state)
        assertTrue(health.needsAttention)
    }

    @Test
    fun failedFirstAttemptIsReportedAsFailure() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "content://backup/tree",
            lastError = "空间不足",
        )

        assertEquals(BackupHealthState.FAILED, health.state)
        assertTrue(health.needsAttention)
    }

    @Test
    fun successfulBackupWithinIntervalIsHealthy() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "content://backup/tree",
            lastSuccessDate = today.minusDays(7),
            intervalDays = 7,
        )

        assertEquals(BackupHealthState.HEALTHY, health.state)
        assertFalse(health.needsAttention)
    }

    @Test
    fun successfulBackupPastIntervalIsOverdue() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "content://backup/tree",
            lastSuccessDate = today.minusDays(8),
            intervalDays = 7,
        )

        assertEquals(BackupHealthState.OVERDUE, health.state)
        assertTrue(health.needsAttention)
    }

    @Test
    fun latestFailureWinsOverAnOlderOverdueSuccess() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "content://backup/tree",
            lastSuccessDate = today.minusDays(20),
            intervalDays = 7,
            lastError = "目录失效",
        )

        assertEquals(BackupHealthState.FAILED, health.state)
        assertTrue(health.needsAttention)
    }

    @Test
    fun futureSuccessTimestampFromClockSkewDoesNotBecomeOverdue() {
        val health = evaluate(
            autoBackupEnabled = true,
            directoryUri = "content://backup/tree",
            lastSuccessDate = today.plusDays(1),
            intervalDays = 1,
        )

        assertEquals(BackupHealthState.HEALTHY, health.state)
        assertFalse(health.needsAttention)
    }

    private fun evaluate(
        autoBackupEnabled: Boolean,
        directoryUri: String,
        lastSuccessDate: LocalDate? = null,
        intervalDays: Int = 7,
        lastError: String = "",
    ): BackupHealth {
        val lastSuccessEpochMillis = lastSuccessDate
            ?.atStartOfDay(zone)
            ?.toInstant()
            ?.toEpochMilli()
        return BackupHealthEvaluator.evaluate(
            settings = UserSettings(
                autoBackupEnabled = autoBackupEnabled,
                autoBackupDirectoryUri = directoryUri,
                autoBackupIntervalDays = intervalDays,
                autoBackupLastSuccessEpochMillis = lastSuccessEpochMillis,
                autoBackupLastError = lastError,
            ),
            today = today,
            zoneId = zone,
        )
    }
}

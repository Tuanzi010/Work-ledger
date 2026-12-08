package com.workledger.app.data

import android.net.Uri
import com.workledger.app.domain.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileNotFoundException
import java.io.IOException
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AutoBackupManagerTest {
    @Test
    fun fileNameIsReadableStableAndRecognized() {
        val name = AutoBackupFiles.fileName(
            LocalDateTime.of(2026, 11, 2, 7, 8, 9),
        )

        assertEquals("记一笔-自动备份-20261102-070809.json", name)
        assertTrue(AutoBackupFiles.isAutoBackup(name))
        assertFalse(AutoBackupFiles.isAutoBackup("manual-backup.json"))
    }

    @Test
    fun partiallyWrittenTempFileIsNeverTreatedAsABackup() {
        // 写入中断会留下带临时前缀的半截 JSON；它不能参与轮换，
        // 否则完好备份会被它挤掉。
        val name = AutoBackupFiles.fileName(
            LocalDateTime.of(2026, 11, 2, 7, 8, 9),
        )
        val tempName = AutoBackupFiles.TEMP_PREFIX + name

        assertFalse(AutoBackupFiles.isAutoBackup(tempName))
        assertTrue(AutoBackupFiles.isAutoBackup(name))
        assertFalse(AutoBackupFiles.isAutoBackup(null))
    }

    @Test
    fun rotationKeepsTheConfiguredNewestFilesAndNeverDeletesBelowMinimum() {
        val files = (1..6).map { index ->
            AutoBackupFile(
                uri = Uri.parse("content://backup/$index"),
                name = "backup-$index.json",
                modifiedAt = index.toLong(),
            )
        }

        assertEquals(
            files.take(3),
            AutoBackupFiles.filesToDelete(files, retentionCount = 3),
        )
        assertEquals(
            files.take(4),
            AutoBackupFiles.filesToDelete(files, retentionCount = 1),
        )
    }

    @Test
    fun enablingAutomaticBackupWithDirectoryRequestsAnImmediateRun() {
        val updated = UserSettings(
            autoBackupEnabled = true,
            autoBackupDirectoryUri = "content://backup/tree",
        )

        assertTrue(
            AutoBackupPolicy.shouldRunImmediately(
                previous = updated.copy(autoBackupEnabled = false),
                updated = updated,
            ),
        )
    }

    @Test
    fun choosingDirectoryWhileEnabledRequestsAnImmediateRun() {
        val previous = UserSettings(
            autoBackupEnabled = true,
            autoBackupDirectoryUri = "",
        )
        val updated = previous.copy(
            autoBackupDirectoryUri = "content://backup/tree",
        )

        assertTrue(AutoBackupPolicy.shouldRunImmediately(previous, updated))
    }

    @Test
    fun changingIntervalOrRetentionDoesNotCreateAnExtraBackup() {
        val previous = UserSettings(
            autoBackupEnabled = true,
            autoBackupDirectoryUri = "content://backup/tree",
            autoBackupIntervalDays = 7,
            autoBackupRetentionCount = 7,
        )
        val updated = previous.copy(
            autoBackupIntervalDays = 3,
            autoBackupRetentionCount = 14,
        )

        assertFalse(AutoBackupPolicy.shouldRunImmediately(previous, updated))
    }

    @Test
    fun backupWriteFailuresHaveActionableMessages() {
        val permission = AutoBackupFailureClassifier.classify(
            SecurityException("permission denied"),
        )
        val missing = AutoBackupFailureClassifier.classify(
            FileNotFoundException("no such document"),
        )
        val storage = AutoBackupFailureClassifier.classify(
            IOException("ENOSPC: No space left on device"),
        )
        val provider = AutoBackupFailureClassifier.classify(
            UnsupportedOperationException("DocumentsProvider unavailable"),
        )
        val unknown = AutoBackupFailureClassifier.classify(
            IllegalStateException("unexpected"),
        )

        assertEquals(AutoBackupFailureKind.PERMISSION_DENIED, permission.kind)
        assertEquals(AutoBackupFailureKind.DIRECTORY_UNAVAILABLE, missing.kind)
        assertEquals(AutoBackupFailureKind.STORAGE_FULL, storage.kind)
        assertEquals(AutoBackupFailureKind.PROVIDER_UNAVAILABLE, provider.kind)
        assertEquals(AutoBackupFailureKind.UNKNOWN, unknown.kind)
        assertTrue(permission.userMessage.isNotBlank())
        assertTrue(missing.userMessage.isNotBlank())
        assertTrue(storage.userMessage.isNotBlank())
        assertTrue(provider.userMessage.isNotBlank())
        assertTrue(unknown.userMessage.isNotBlank())
    }

    @Test
    fun disabledOrDirectorylessSettingsNeverRunImmediately() {
        assertFalse(
            AutoBackupPolicy.shouldRunImmediately(
                previous = null,
                updated = UserSettings(autoBackupEnabled = false),
            ),
        )
        assertFalse(
            AutoBackupPolicy.shouldRunImmediately(
                previous = null,
                updated = UserSettings(autoBackupEnabled = true),
            ),
        )
    }
}

package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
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
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupSafetyStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun safetyPointRoundTripsThroughPrivateStorage() = runBlocking {
        val store = BackupSafetyStore(
            directory = temporaryFolder.newFolder("safety"),
            clock = MutableClock(Instant.parse("2026-11-12T01:00:00Z")),
        )
        val backup = backup(totalMinutes = 480)

        val point = store.create(backup)
        val restored = store.load(point)

        assertEquals(480, restored.records.single().totalMinutes)
        assertEquals(point.id, point.file.name)
        assertTrue(point.file.exists())
        assertFalse(
            point.file.parentFile
                ?.listFiles()
                .orEmpty()
                .any { it.name.endsWith(".tmp") },
        )
    }

    @Test
    fun storeKeepsOnlyTheNewestThreePoints() = runBlocking {
        val clock = MutableClock(Instant.parse("2026-11-12T01:00:00Z"))
        val store = BackupSafetyStore(
            directory = temporaryFolder.newFolder("safety"),
            clock = clock,
        )

        repeat(4) { index ->
            store.create(backup(totalMinutes = 480 + index))
            clock.advanceSeconds(60)
        }

        val points = store.list()
        assertEquals(3, points.size)
        assertEquals(listOf(483, 482, 481), points.map { point ->
            store.load(point).records.single().totalMinutes
        })
    }

    @Test
    fun failedWriteLeavesExistingPointsUntouched() = runBlocking {
        val directory = temporaryFolder.newFolder("safety")
        val store = BackupSafetyStore(directory = directory)
        val existing = store.create(backup(totalMinutes = 480))
        directory.listFiles().orEmpty().forEach { file ->
            if (file != existing.file) file.delete()
        }
        val blockedDirectory = temporaryFolder.newFile("blocked")
        val failingStore = BackupSafetyStore(directory = blockedDirectory)

        val result = runCatching {
            failingStore.create(backup(totalMinutes = 540))
        }

        assertTrue(result.isFailure)
        assertTrue(existing.file.exists())
        assertEquals(480, store.load(existing).records.single().totalMinutes)
    }

    private fun backup(totalMinutes: Int): WorkLedgerBackup = WorkLedgerBackup(
        appVersion = "1.1.4",
        exportedAt = "2026-11-12T01:00:00Z",
        records = listOf(
            WorkDay(
                date = LocalDate.of(2026, 11, 12),
                status = DayStatus.WORKING,
                shift = ShiftType.DAY,
                totalMinutes = totalMinutes,
                regularMinutes = totalMinutes,
                overtimeMinutes = 0,
            ),
        ),
        shiftTemplates = emptyList(),
        settings = UserSettings(onboardingComplete = true),
        profiles = emptyList(),
    )

    private class MutableClock(
        private var current: Instant,
    ) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = current

        fun advanceSeconds(seconds: Long) {
            current = current.plusSeconds(seconds)
        }
    }
}

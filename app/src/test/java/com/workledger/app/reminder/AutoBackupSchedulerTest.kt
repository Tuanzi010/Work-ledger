package com.workledger.app.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AutoBackupSchedulerTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun firstRunIsScheduledAtNextIntervalBoundary() {
        val now = ZonedDateTime.of(2026, 11, 2, 1, 30, 0, 0, zone)

        val next = AutoBackupScheduler.nextRun(
            now = now,
            intervalDays = 3,
        )

        assertEquals(
            ZonedDateTime.of(2026, 11, 5, 3, 0, 0, 0, zone),
            next,
        )
    }

    @Test
    fun existingSuccessSetsTheRollingAnchor() {
        val now = ZonedDateTime.of(2026, 11, 20, 12, 0, 0, 0, zone)
        val lastSuccess = ZonedDateTime.of(
            2026,
            11,
            18,
            3,
            0,
            0,
            0,
            zone,
        ).toInstant().toEpochMilli()

        val next = AutoBackupScheduler.nextRun(
            now = now,
            intervalDays = 3,
            lastSuccessEpochMillis = lastSuccess,
        )

        assertEquals(
            ZonedDateTime.of(2026, 11, 21, 3, 0, 0, 0, zone),
            next,
        )
    }

    @Test
    fun staleSuccessAdvancesUntilTheScheduleIsInTheFuture() {
        val now = ZonedDateTime.of(2026, 11, 20, 12, 0, 0, 0, zone)
        val lastSuccess = ZonedDateTime.of(
            2026,
            10,
            1,
            3,
            0,
            0,
            0,
            zone,
        ).toInstant().toEpochMilli()

        val next = AutoBackupScheduler.nextRun(
            now = now,
            intervalDays = 7,
            lastSuccessEpochMillis = lastSuccess,
        )

        assertEquals(
            ZonedDateTime.of(2026, 11, 26, 3, 0, 0, 0, zone),
            next,
        )
    }
}

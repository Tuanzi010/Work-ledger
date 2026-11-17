package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {
    @Test
    fun unknownStoredDelayFallsBackToImmediate() {
        assertEquals(AppLockDelay.IMMEDIATE, AppLockDelay.fromStored(null))
        assertEquals(AppLockDelay.IMMEDIATE, AppLockDelay.fromStored(""))
        assertEquals(AppLockDelay.IMMEDIATE, AppLockDelay.fromStored("BROKEN"))
        assertEquals(
            AppLockDelay.FIVE_MINUTES,
            AppLockDelay.fromStored("FIVE_MINUTES"),
        )
    }

    @Test
    fun delayedLockOnlyTriggersAfterTheConfiguredThreshold() {
        val started = 10_000L
        assertFalse(
            shouldRelockAfterBackground(
                delay = AppLockDelay.THIRTY_SECONDS,
                backgroundedAtElapsedMillis = started,
                nowElapsedMillis = started + 29_999L,
            ),
        )
        assertTrue(
            shouldRelockAfterBackground(
                delay = AppLockDelay.THIRTY_SECONDS,
                backgroundedAtElapsedMillis = started,
                nowElapsedMillis = started + 30_000L,
            ),
        )
    }

    @Test
    fun immediateAndMissingBackgroundTimestampsAreHandledSafely() {
        assertTrue(
            shouldRelockAfterBackground(
                delay = AppLockDelay.IMMEDIATE,
                backgroundedAtElapsedMillis = 1L,
                nowElapsedMillis = 1L,
            ),
        )
        assertFalse(
            shouldRelockAfterBackground(
                delay = AppLockDelay.ONE_MINUTE,
                backgroundedAtElapsedMillis = null,
                nowElapsedMillis = 99_999L,
            ),
        )
        assertFalse(
            shouldRelockAfterBackground(
                delay = AppLockDelay.ONE_MINUTE,
                backgroundedAtElapsedMillis = 50_000L,
                nowElapsedMillis = 49_000L,
            ),
        )
    }
}

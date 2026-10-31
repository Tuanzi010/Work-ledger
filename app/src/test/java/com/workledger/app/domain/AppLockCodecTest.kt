package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockCodecTest {
    @Test
    fun pinHashVerifiesOnlyTheMatchingPin() {
        val salt = ByteArray(16) { 7 }
        val hash = AppLockCodec.hashPin("1234", salt)

        assertTrue(AppLockCodec.verifyPin("1234", with(AppLockCodec) { salt.toHex() }, hash))
        assertFalse(AppLockCodec.verifyPin("4321", with(AppLockCodec) { salt.toHex() }, hash))
    }

    @Test
    fun differentSaltsProduceDifferentHashes() {
        val first = AppLockCodec.hashPin("123456", ByteArray(16) { 1 })
        val second = AppLockCodec.hashPin("123456", ByteArray(16) { 2 })

        assertNotEquals(first, second)
    }

    @Test
    fun pinLengthAndDigitsAreValidated() {
        assertTrue(AppLockCodec.isValidPin("1234"))
        assertTrue(AppLockCodec.isValidPin("123456"))
        assertFalse(AppLockCodec.isValidPin("123"))
        assertFalse(AppLockCodec.isValidPin("1234567"))
        assertFalse(AppLockCodec.isValidPin("12a4"))
    }

    @Test
    fun malformedStoredHashNeverUnlocks() {
        assertFalse(AppLockCodec.verifyPin("1234", "", ""))
        assertFalse(AppLockCodec.verifyPin("1234", "zz", "abcd"))
    }

    @Test
    fun patternHashVerifiesOnlyTheMatchingPattern() {
        val salt = ByteArray(16) { 9 }
        val hash = AppLockCodec.hashPattern(listOf(0, 1, 2, 5, 8), salt)
        val saltHex = with(AppLockCodec) { salt.toHex() }

        assertTrue(
            AppLockCodec.verifyPattern("0-1-2-5-8", saltHex, hash),
        )
        assertFalse(
            AppLockCodec.verifyPattern("8-5-2-1-0", saltHex, hash),
        )
    }

    @Test
    fun patternMustHaveFourUniquePoints() {
        assertTrue(AppLockCodec.isValidPattern(listOf(0, 1, 2, 5)))
        assertFalse(AppLockCodec.isValidPattern(listOf(0, 1, 2)))
        assertFalse(AppLockCodec.isValidPattern(listOf(0, 1, 2, 2)))
        assertFalse(AppLockCodec.isValidPattern(listOf(0, 1, 2, 9)))
    }

    @Test
    fun patternEncodingRoundTripsAndRejectsMalformedText() {
        val encoded = AppLockCodec.encodePattern(listOf(0, 1, 2, 5, 8))
        assertEquals("0-1-2-5-8", encoded)
        assertEquals(listOf(0, 1, 2, 5, 8), AppLockCodec.decodePattern(encoded))
        assertFalse(AppLockCodec.isValidEncodedPattern(""))
        assertFalse(AppLockCodec.isValidEncodedPattern("0-1-x"))
        assertFalse(AppLockCodec.isValidEncodedPattern("0-1-2"))
    }

    @Test
    fun androidPatternRuleAddsCrossedMiddlePointOnce() {
        assertEquals(listOf(0, 1, 2), AppLockPattern.extend(listOf(0), 2))
        assertEquals(listOf(0, 1, 2, 5, 8), AppLockPattern.extend(listOf(0, 1, 2, 5), 8))
        assertEquals(listOf(3, 4), AppLockPattern.extend(listOf(3), 4))
        assertEquals(listOf(0, 8, 7), AppLockPattern.extend(listOf(0, 8, 7), 7))
    }

    @Test
    fun biometricAutoPromptHonorsEveryGuard() {
        assertTrue(
            shouldAutoPromptBiometric(
                configLoaded = true,
                lockActive = true,
                biometricEnabled = true,
                biometricAvailable = true,
                alreadyAttempted = false,
                authenticationInFlight = false,
            ),
        )
        assertFalse(
            shouldAutoPromptBiometric(
                configLoaded = true,
                lockActive = true,
                biometricEnabled = false,
                biometricAvailable = true,
                alreadyAttempted = false,
                authenticationInFlight = false,
            ),
        )
        assertFalse(
            shouldAutoPromptBiometric(
                configLoaded = true,
                lockActive = true,
                biometricEnabled = true,
                biometricAvailable = true,
                alreadyAttempted = true,
                authenticationInFlight = false,
            ),
        )
        assertFalse(
            shouldAutoPromptBiometric(
                configLoaded = true,
                lockActive = true,
                biometricEnabled = true,
                biometricAvailable = false,
                alreadyAttempted = false,
                authenticationInFlight = false,
            ),
        )
        assertFalse(
            shouldAutoPromptBiometric(
                configLoaded = false,
                lockActive = true,
                biometricEnabled = true,
                biometricAvailable = true,
                alreadyAttempted = false,
                authenticationInFlight = false,
            ),
        )
    }
}

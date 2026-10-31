package com.workledger.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EncryptedBackupCodecTest {
    private val plaintext = """{"format":"work-ledger-backup","schemaVersion":6}"""

    @Test
    fun encryptDecryptRoundTrip() {
        val container = EncryptedBackupCodec.encrypt(plaintext, "correct horse")

        assertTrue(EncryptedBackupCodec.isEncrypted(container))
        assertEquals(plaintext, EncryptedBackupCodec.decrypt(container, "correct horse"))
    }

    @Test
    fun wrongPasswordIsRejected() {
        val container = EncryptedBackupCodec.encrypt(plaintext, "correct horse")
        val error = runCatching {
            EncryptedBackupCodec.decrypt(container, "wrong password")
        }.exceptionOrNull()

        assertTrue(error is EncryptedBackupException)
        assertEquals("密码错误或加密备份已损坏", error?.message)
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val container = EncryptedBackupCodec.encrypt(plaintext, "correct horse")
        val tampered = container.replace("\"ciphertext\": \"", "\"ciphertext\": \"A")

        val error = runCatching {
            EncryptedBackupCodec.decrypt(tampered, "correct horse")
        }.exceptionOrNull()
        assertTrue(error is EncryptedBackupException)
    }

    @Test
    fun plainBackupIsNotMistakenForEncryptedContainer() {
        assertFalse(EncryptedBackupCodec.isEncrypted(plaintext))
        assertFalse(EncryptedBackupCodec.isEncrypted("not json"))
    }

    @Test
    fun shortPasswordIsRejected() {
        val error = runCatching {
            EncryptedBackupCodec.encrypt(plaintext, "12345")
        }.exceptionOrNull()

        assertTrue(error is EncryptedBackupException)
    }
}

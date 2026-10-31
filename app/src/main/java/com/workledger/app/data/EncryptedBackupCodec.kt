package com.workledger.app.data

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.crypto.SecretKeyFactory

class EncryptedBackupException(message: String) : IllegalArgumentException(message)

/**
 * 密码派生的 AES-GCM 加密容器。
 *
 * 与 Android Keystore 绑定的密钥不同，这个格式可以跨设备恢复；
 * 代价是密码一旦遗忘就无法解密，必须由用户自行保管。
 */
object EncryptedBackupCodec {
    const val FORMAT = "work-ledger-backup-encrypted"
    const val CONTAINER_VERSION = 1
    const val MIN_PASSWORD_LENGTH = 6
    const val MAX_PASSWORD_LENGTH = 128
    const val ITERATIONS = 120_000

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val MAX_CONTAINER_CHARS = 16 * 1024 * 1024

    fun isEncrypted(text: String): Boolean {
        if (text.isBlank()) return false
        return runCatching {
            JSONObject(text).optString("format") == FORMAT
        }.getOrDefault(false)
    }

    fun encrypt(plaintext: String, password: String): String {
        validatePassword(password)
        require(plaintext.isNotBlank()) { "备份内容为空" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            deriveKey(password, salt),
            GCMParameterSpec(TAG_BITS, iv),
        )
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("format", FORMAT)
            .put("containerVersion", CONTAINER_VERSION)
            .put("kdf", "PBKDF2WithHmacSHA256")
            .put("iterations", ITERATIONS)
            .put("cipher", "AES/GCM/NoPadding")
            .put("salt", salt.base64())
            .put("iv", iv.base64())
            .put("ciphertext", ciphertext.base64())
            .toString(2)
    }

    fun decrypt(containerText: String, password: String): String {
        validatePassword(password)
        if (containerText.length > MAX_CONTAINER_CHARS) {
            throw EncryptedBackupException("加密备份文件超过 16 MB")
        }
        val root = runCatching { JSONObject(containerText) }.getOrElse {
            throw EncryptedBackupException("加密备份容器损坏")
        }
        if (root.optString("format") != FORMAT) {
            throw EncryptedBackupException("这不是记一笔的加密备份")
        }
        if (root.optInt("containerVersion", -1) != CONTAINER_VERSION) {
            throw EncryptedBackupException("暂不支持这个加密备份版本")
        }
        val iterations = root.optInt("iterations", -1)
        if (iterations !in 10_000..1_000_000) {
            throw EncryptedBackupException("加密备份参数无效")
        }
        val salt = root.optString("salt").decodeBase64()
            ?: throw EncryptedBackupException("加密备份缺少盐值")
        val iv = root.optString("iv").decodeBase64()
            ?: throw EncryptedBackupException("加密备份缺少 IV")
        val ciphertext = root.optString("ciphertext").decodeBase64()
            ?: throw EncryptedBackupException("加密备份缺少密文")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            deriveKey(password, salt),
            GCMParameterSpec(TAG_BITS, iv),
        )
        return try {
            val plaintext = cipher.doFinal(ciphertext)
            String(plaintext, Charsets.UTF_8)
        } catch (_: Exception) {
            throw EncryptedBackupException("密码错误或加密备份已损坏")
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        return try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            SecretKeySpec(key, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun validatePassword(password: String) {
        if (password.length !in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) {
            throw EncryptedBackupException(
                "备份密码需要 $MIN_PASSWORD_LENGTH–$MAX_PASSWORD_LENGTH 个字符",
            )
        }
    }

    private fun ByteArray.base64(): String =
        Base64.getEncoder().encodeToString(this)

    private fun String.decodeBase64(): ByteArray? =
        runCatching { Base64.getDecoder().decode(this) }.getOrNull()
}

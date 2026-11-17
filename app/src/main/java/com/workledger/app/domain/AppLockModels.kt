package com.workledger.app.domain

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AppLockMethod {
    PIN,
    PATTERN,
}

enum class AppLockDelay(
    val label: String,
    val afterMillis: Long,
) {
    IMMEDIATE("立即", 0L),
    THIRTY_SECONDS("30 秒", 30_000L),
    ONE_MINUTE("1 分钟", 60_000L),
    FIVE_MINUTES("5 分钟", 300_000L),
    ;

    companion object {
        fun fromStored(value: String?): AppLockDelay =
            entries.firstOrNull { it.name == value } ?: IMMEDIATE
    }
}

data class AppLockConfig(
    val loaded: Boolean = false,
    val enabled: Boolean = false,
    val method: AppLockMethod = AppLockMethod.PIN,
    val pinSaltHex: String = "",
    val pinHashHex: String = "",
    val patternSaltHex: String = "",
    val patternHashHex: String = "",
    val recoveryCodeSaltHex: String = "",
    val recoveryCodeHashHex: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockDelay: AppLockDelay = AppLockDelay.IMMEDIATE,
    val hideInRecents: Boolean = false,
) {
    val hasPin: Boolean
        get() = pinSaltHex.isNotBlank() && pinHashHex.isNotBlank()

    val hasPattern: Boolean
        get() = patternSaltHex.isNotBlank() && patternHashHex.isNotBlank()

    val hasRecoveryCode: Boolean
        get() = recoveryCodeSaltHex.isNotBlank() &&
            recoveryCodeHashHex.isNotBlank()

    val hasCredential: Boolean
        get() = when (method) {
            AppLockMethod.PIN -> hasPin
            AppLockMethod.PATTERN -> hasPattern
        }

    /** 只有已启用且当前解锁方式真正保存过凭据时才拦截界面。 */
    val isActive: Boolean
        get() = loaded && enabled && hasCredential
}

/**
 * 只有应用真正进入后台后才开始计时。IMMEDIATE 在离开时已经锁定，
 * 这里仍返回 true 以兼容进程恢复等没有经历 ON_STOP 的路径。
 */
fun shouldRelockAfterBackground(
    delay: AppLockDelay,
    backgroundedAtElapsedMillis: Long?,
    nowElapsedMillis: Long,
): Boolean {
    val startedAt = backgroundedAtElapsedMillis ?: return false
    if (delay == AppLockDelay.IMMEDIATE) return true
    val elapsed = (nowElapsedMillis - startedAt).coerceAtLeast(0L)
    return elapsed >= delay.afterMillis
}

/**
 * 应用锁 PIN / 图案只保存 PBKDF2 派生值，不保存明文。
 * 4–6 位数字便于单手输入；图案至少连接 4 个点。
 * salt 每次重新设置都会更换。
 */
object AppLockCodec {
    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 6
    const val MIN_PATTERN_POINTS = 4
    const val MAX_PATTERN_POINTS = 9
    const val RECOVERY_CODE_LENGTH = 12
    const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val RECOVERY_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    fun isValidPin(pin: String): Boolean =
        pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all(Char::isDigit)

    fun isValidPattern(points: List<Int>): Boolean =
        points.size in MIN_PATTERN_POINTS..MAX_PATTERN_POINTS &&
            points.all { it in 0..8 } &&
            points.distinct().size == points.size

    fun isValidEncodedPattern(pattern: String): Boolean =
        decodePattern(pattern)?.let(::isValidPattern) == true

    fun encodePattern(points: List<Int>): String {
        require(isValidPattern(points)) { "图案至少连接 4 个点，且不能重复" }
        return points.joinToString("-")
    }

    fun decodePattern(pattern: String): List<Int>? {
        if (pattern.isBlank()) return null
        return runCatching {
            pattern.split('-').map { it.toInt() }
        }.getOrNull()
    }

    fun generateSalt(random: SecureRandom = SecureRandom()): ByteArray =
        ByteArray(16).also(random::nextBytes)

    fun generateRecoveryCode(random: SecureRandom = SecureRandom()): String =
        buildString(RECOVERY_CODE_LENGTH) {
            repeat(RECOVERY_CODE_LENGTH) {
                append(RECOVERY_ALPHABET[random.nextInt(RECOVERY_ALPHABET.length)])
            }
        }

    fun normalizeRecoveryCode(code: String): String =
        code.filter(Char::isLetterOrDigit).uppercase()

    fun formatRecoveryCode(code: String): String =
        normalizeRecoveryCode(code).chunked(4).joinToString("-")

    fun isValidRecoveryCode(code: String): Boolean {
        val normalized = normalizeRecoveryCode(code)
        return normalized.length == RECOVERY_CODE_LENGTH &&
            normalized.all { it in RECOVERY_ALPHABET }
    }

    fun hashRecoveryCode(code: String, salt: ByteArray): String {
        require(isValidRecoveryCode(code)) { "恢复码格式无效" }
        return hashSecret(normalizeRecoveryCode(code), salt)
    }

    fun hashPin(pin: String, salt: ByteArray): String {
        require(isValidPin(pin)) { "PIN 必须是 4–6 位数字" }
        return hashSecret(pin, salt)
    }

    fun hashPattern(points: List<Int>, salt: ByteArray): String {
        require(isValidPattern(points)) { "图案至少连接 4 个点，且不能重复" }
        return hashSecret(encodePattern(points), salt)
    }

    fun hashPattern(pattern: String, salt: ByteArray): String {
        val points = decodePattern(pattern)
        require(points != null && isValidPattern(points)) {
            "图案至少连接 4 个点，且不能重复"
        }
        return hashSecret(encodePattern(points), salt)
    }

    private fun hashSecret(secret: String, salt: ByteArray): String {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            key.toHex()
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPin(
        pin: String,
        saltHex: String,
        expectedHashHex: String,
    ): Boolean {
        if (!isValidPin(pin) || saltHex.isBlank() || expectedHashHex.isBlank()) {
            return false
        }
        val salt = runCatching { saltHex.fromHex() }.getOrNull() ?: return false
        val actual = runCatching { hashPin(pin, salt) }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            expectedHashHex.toByteArray(Charsets.US_ASCII),
        )
    }

    fun verifyRecoveryCode(
        code: String,
        saltHex: String,
        expectedHashHex: String,
    ): Boolean {
        if (!isValidRecoveryCode(code) || saltHex.isBlank() || expectedHashHex.isBlank()) {
            return false
        }
        val salt = runCatching { saltHex.fromHex() }.getOrNull() ?: return false
        val actual = runCatching { hashRecoveryCode(code, salt) }.getOrNull()
            ?: return false
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            expectedHashHex.toByteArray(Charsets.US_ASCII),
        )
    }

    fun verifyPattern(
        pattern: String,
        saltHex: String,
        expectedHashHex: String,
    ): Boolean {
        val points = decodePattern(pattern)
        if (
            points == null ||
            !isValidPattern(points) ||
            saltHex.isBlank() ||
            expectedHashHex.isBlank()
        ) {
            return false
        }
        val salt = runCatching { saltHex.fromHex() }.getOrNull() ?: return false
        val actual = runCatching { hashPattern(points, salt) }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            expectedHashHex.toByteArray(Charsets.US_ASCII),
        )
    }

    fun ByteArray.toHex(): String = joinToString("") { byte ->
        "%02x".format(byte.toInt() and 0xff)
    }

    fun String.fromHex(): ByteArray {
        require(length % 2 == 0) { "十六进制长度无效" }
        return ByteArray(length / 2) { index ->
            substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }
}

/**
 * Android 图案锁的连线规则：跨过未连接的点时自动把中间点加入。
 * 例如从 0 拖到 2，会得到 0-1-2。
 */
object AppLockPattern {
    private val midpoints: Map<Pair<Int, Int>, Int> = buildMap {
        fun both(first: Int, second: Int, middle: Int) {
            put(first to second, middle)
            put(second to first, middle)
        }
        both(0, 2, 1)
        both(3, 5, 4)
        both(6, 8, 7)
        both(0, 6, 3)
        both(1, 7, 4)
        both(2, 8, 5)
        both(0, 8, 4)
        both(2, 6, 4)
    }

    fun extend(points: List<Int>, next: Int): List<Int> {
        require(next in 0..8) { "图案点必须在 0–8 之间" }
        if (next in points) return points
        val last = points.lastOrNull() ?: return points + next
        val middle = midpoints[last to next]
        return if (middle != null && middle !in points) {
            points + middle + next
        } else {
            points + next
        }
    }
}

/**
 * 生物识别自动弹出的纯条件，便于单元测试覆盖。
 * 只在锁屏可见、已开启生物识别、设备支持且本轮尚未尝试过时触发一次。
 */
fun shouldAutoPromptBiometric(
    configLoaded: Boolean,
    lockActive: Boolean,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    alreadyAttempted: Boolean,
    authenticationInFlight: Boolean,
): Boolean = configLoaded &&
    lockActive &&
    biometricEnabled &&
    biometricAvailable &&
    !alreadyAttempted &&
    !authenticationInFlight

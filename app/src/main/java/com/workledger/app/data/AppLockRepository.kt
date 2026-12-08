package com.workledger.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.workledger.app.domain.AppLockCodec
import com.workledger.app.domain.AppLockConfig
import com.workledger.app.domain.AppLockDelay
import com.workledger.app.domain.AppLockMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.appLockDataStore by preferencesDataStore(name = "app_lock")

private data class RecoveryCredential(
    val displayCode: String,
    val saltHex: String,
    val hashHex: String,
)

/**
 * 应用锁配置刻意不写入完整备份：它只属于这台设备。
 * 这样恢复别人的备份不会把本机锁在未知 PIN 之外。
 */
class AppLockRepository(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.appLockDataStore)

    val config: Flow<AppLockConfig> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            val pinSalt = preferences[Keys.PIN_SALT] ?: ""
            val pinHash = preferences[Keys.PIN_HASH] ?: ""
            val patternSalt = preferences[Keys.PATTERN_SALT] ?: ""
            val patternHash = preferences[Keys.PATTERN_HASH] ?: ""
            val hasPin = pinSalt.isNotBlank() && pinHash.isNotBlank()
            val hasPattern = patternSalt.isNotBlank() && patternHash.isNotBlank()
            val storedMethod = preferences[Keys.METHOD]
                ?.let { raw -> runCatching { AppLockMethod.valueOf(raw) }.getOrNull() }
            // v1.0.0 只保存 PIN，没有 method 键；这种情况必须继续按 PIN 解锁。
            val method = when {
                storedMethod == AppLockMethod.PATTERN && hasPattern ->
                    AppLockMethod.PATTERN

                storedMethod == AppLockMethod.PIN && hasPin ->
                    AppLockMethod.PIN

                hasPin -> AppLockMethod.PIN
                hasPattern -> AppLockMethod.PATTERN
                else -> storedMethod ?: AppLockMethod.PIN
            }
            AppLockConfig(
                loaded = true,
                enabled = preferences[Keys.ENABLED] ?: false,
                method = method,
                pinSaltHex = pinSalt,
                pinHashHex = pinHash,
                patternSaltHex = patternSalt,
                patternHashHex = patternHash,
                recoveryCodeSaltHex = preferences[Keys.RECOVERY_CODE_SALT] ?: "",
                recoveryCodeHashHex = preferences[Keys.RECOVERY_CODE_HASH] ?: "",
                biometricEnabled = preferences[Keys.BIOMETRIC] ?: false,
                autoLockDelay = AppLockDelay.fromStored(
                    preferences[Keys.AUTO_LOCK_DELAY],
                ),
                hideInRecents = preferences[Keys.HIDE_IN_RECENTS] ?: false,
            )
        }

    suspend fun setPin(pin: String): String {
        require(AppLockCodec.isValidPin(pin)) { "PIN 必须是 4–6 位数字" }
        val salt = AppLockCodec.generateSalt()
        val hash = withContext(Dispatchers.Default) {
            AppLockCodec.hashPin(pin, salt)
        }
        val recovery = createRecoveryCredential()
        dataStore.edit { preferences ->
            preferences[Keys.ENABLED] = true
            preferences[Keys.METHOD] = AppLockMethod.PIN.name
            preferences[Keys.PIN_SALT] = with(AppLockCodec) { salt.toHex() }
            preferences[Keys.PIN_HASH] = hash
            preferences.storeRecoveryCredential(recovery)
        }
        return recovery.displayCode
    }

    suspend fun setPattern(points: List<Int>): String {
        require(AppLockCodec.isValidPattern(points)) {
            "图案至少连接 4 个点，且不能重复"
        }
        val salt = AppLockCodec.generateSalt()
        val hash = withContext(Dispatchers.Default) {
            AppLockCodec.hashPattern(points, salt)
        }
        val recovery = createRecoveryCredential()
        dataStore.edit { preferences ->
            preferences[Keys.ENABLED] = true
            preferences[Keys.METHOD] = AppLockMethod.PATTERN.name
            preferences[Keys.PATTERN_SALT] = with(AppLockCodec) { salt.toHex() }
            preferences[Keys.PATTERN_HASH] = hash
            preferences.storeRecoveryCredential(recovery)
        }
        return recovery.displayCode
    }

    /** Rotates the one-time recovery code and returns the only visible copy. */
    suspend fun regenerateRecoveryCode(): String {
        val recovery = createRecoveryCredential()
        dataStore.edit { preferences ->
            preferences.storeRecoveryCredential(recovery)
        }
        return recovery.displayCode
    }

    suspend fun verifyRecoveryCode(code: String): Boolean {
        if (isLockedOut()) return false
        val current = config.first()
        val matched = withContext(Dispatchers.Default) {
            AppLockCodec.verifyRecoveryCode(
                code = code,
                saltHex = current.recoveryCodeSaltHex,
                expectedHashHex = current.recoveryCodeHashHex,
            )
        }
        recordAttempt(matched)
        return matched
    }

    /**
     * Recovery is intentionally one-time: a successful reset immediately
     * rotates the recovery code while replacing the PIN.
     */
    suspend fun resetPinWithRecovery(
        recoveryCode: String,
        newPin: String,
    ): String? {
        if (!verifyRecoveryCode(recoveryCode)) return null
        return setPin(newPin)
    }

    suspend fun setMethod(method: AppLockMethod): Boolean {
        val current = config.first()
        val available = when (method) {
            AppLockMethod.PIN -> current.hasPin
            AppLockMethod.PATTERN -> current.hasPattern
        }
        if (!available) return false
        dataStore.edit { preferences ->
            preferences[Keys.ENABLED] = true
            preferences[Keys.METHOD] = method.name
        }
        return true
    }

    suspend fun setEnabled(enabled: Boolean) {
        if (!enabled) {
            dataStore.edit { preferences ->
                preferences[Keys.ENABLED] = false
                preferences[Keys.BIOMETRIC] = false
            }
        } else {
            dataStore.edit { preferences ->
                preferences[Keys.ENABLED] = true
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.BIOMETRIC] = enabled
        }
    }

    suspend fun setAutoLockDelay(delay: AppLockDelay) {
        dataStore.edit { preferences ->
            preferences[Keys.AUTO_LOCK_DELAY] = delay.name
        }
    }

    suspend fun setHideInRecents(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.HIDE_IN_RECENTS] = enabled
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        if (isLockedOut()) return false
        val current = config.first()
        val matched = withContext(Dispatchers.Default) {
            AppLockCodec.verifyPin(pin, current.pinSaltHex, current.pinHashHex)
        }
        recordAttempt(matched)
        return matched
    }

    suspend fun verifyPattern(pattern: String): Boolean {
        if (isLockedOut()) return false
        val current = config.first()
        val matched = withContext(Dispatchers.Default) {
            AppLockCodec.verifyPattern(
                pattern = pattern,
                saltHex = current.patternSaltHex,
                expectedHashHex = current.patternHashHex,
            )
        }
        recordAttempt(matched)
        return matched
    }

    suspend fun verifyCurrent(code: String): Boolean {
        val current = config.first()
        return when (current.method) {
            AppLockMethod.PIN -> verifyPin(code)
            AppLockMethod.PATTERN -> verifyPattern(code)
        }
    }

    suspend fun hasPin(): Boolean = config.first().hasPin

    suspend fun hasPattern(): Boolean = config.first().hasPattern

    /**
     * 剩余冷却时间；0 表示可以继续尝试。
     *
     * 4 位 PIN 只有 10,000 种组合，没有失败上限时脚本可以连续穷举。
     */
    suspend fun lockoutRemainingMillis(
        now: Long = System.currentTimeMillis(),
    ): Long {
        val until = dataStore.data.first()[Keys.LOCKED_UNTIL] ?: return 0L
        return (until - now).coerceAtLeast(0L)
    }

    suspend fun isLockedOut(now: Long = System.currentTimeMillis()): Boolean =
        lockoutRemainingMillis(now) > 0L

    private suspend fun recordAttempt(matched: Boolean) {
        dataStore.edit { preferences ->
            if (matched) {
                preferences[Keys.FAILED_ATTEMPTS] = 0
                preferences[Keys.LOCKED_UNTIL] = 0L
                return@edit
            }
            val attempts = (preferences[Keys.FAILED_ATTEMPTS] ?: 0) + 1
            preferences[Keys.FAILED_ATTEMPTS] = attempts
            if (attempts >= FREE_ATTEMPTS) {
                preferences[Keys.LOCKED_UNTIL] =
                    System.currentTimeMillis() + lockoutMillisFor(attempts)
            }
        }
    }

    /** 连续失败越多，冷却越长；最后一次失败后仍保持最长冷却。 */
    private fun lockoutMillisFor(attempts: Int): Long {
        val steps = (attempts - FREE_ATTEMPTS).coerceIn(0, LOCKOUT_STEPS.lastIndex)
        return LOCKOUT_STEPS[steps]
    }

    private suspend fun createRecoveryCredential(): RecoveryCredential {
        val salt = AppLockCodec.generateSalt()
        val normalized = AppLockCodec.generateRecoveryCode()
        val hash = withContext(Dispatchers.Default) {
            AppLockCodec.hashRecoveryCode(normalized, salt)
        }
        return RecoveryCredential(
            displayCode = AppLockCodec.formatRecoveryCode(normalized),
            saltHex = with(AppLockCodec) { salt.toHex() },
            hashHex = hash,
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences
        .storeRecoveryCredential(credential: RecoveryCredential) {
        this[Keys.RECOVERY_CODE_SALT] = credential.saltHex
        this[Keys.RECOVERY_CODE_HASH] = credential.hashHex
    }

    private object Keys {
        val ENABLED = booleanPreferencesKey("app_lock_enabled")
        val METHOD = stringPreferencesKey("app_lock_method")
        val PIN_SALT = stringPreferencesKey("app_lock_pin_salt")
        val PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val PATTERN_SALT = stringPreferencesKey("app_lock_pattern_salt")
        val PATTERN_HASH = stringPreferencesKey("app_lock_pattern_hash")
        val RECOVERY_CODE_SALT = stringPreferencesKey("app_lock_recovery_code_salt")
        val RECOVERY_CODE_HASH = stringPreferencesKey("app_lock_recovery_code_hash")
        val BIOMETRIC = booleanPreferencesKey("app_lock_biometric")
        val AUTO_LOCK_DELAY = stringPreferencesKey("app_lock_auto_lock_delay")
        val HIDE_IN_RECENTS = booleanPreferencesKey("app_lock_hide_in_recents")
        val FAILED_ATTEMPTS = intPreferencesKey("app_lock_failed_attempts")
        val LOCKED_UNTIL = longPreferencesKey("app_lock_locked_until")
    }

    private companion object {
        /** 连续失败达到这个次数后开始冷却。 */
        const val FREE_ATTEMPTS = 5

        /** 逐级冷却时长，最后一级之后一直沿用。 */
        val LOCKOUT_STEPS = listOf(
            30_000L,
            60_000L,
            300_000L,
            900_000L,
        )
    }
}

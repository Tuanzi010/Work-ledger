package com.workledger.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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
        val current = config.first()
        return withContext(Dispatchers.Default) {
            AppLockCodec.verifyRecoveryCode(
                code = code,
                saltHex = current.recoveryCodeSaltHex,
                expectedHashHex = current.recoveryCodeHashHex,
            )
        }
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
        val current = config.first()
        return withContext(Dispatchers.Default) {
            AppLockCodec.verifyPin(pin, current.pinSaltHex, current.pinHashHex)
        }
    }

    suspend fun verifyPattern(pattern: String): Boolean {
        val current = config.first()
        return withContext(Dispatchers.Default) {
            AppLockCodec.verifyPattern(
                pattern = pattern,
                saltHex = current.patternSaltHex,
                expectedHashHex = current.patternHashHex,
            )
        }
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
    }
}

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
import com.workledger.app.domain.AppLockMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.appLockDataStore by preferencesDataStore(name = "app_lock")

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
                biometricEnabled = preferences[Keys.BIOMETRIC] ?: false,
            )
        }

    suspend fun setPin(pin: String) {
        require(AppLockCodec.isValidPin(pin)) { "PIN 必须是 4–6 位数字" }
        val salt = AppLockCodec.generateSalt()
        val hash = withContext(Dispatchers.Default) {
            AppLockCodec.hashPin(pin, salt)
        }
        dataStore.edit { preferences ->
            preferences[Keys.ENABLED] = true
            preferences[Keys.METHOD] = AppLockMethod.PIN.name
            preferences[Keys.PIN_SALT] = with(AppLockCodec) { salt.toHex() }
            preferences[Keys.PIN_HASH] = hash
        }
    }

    suspend fun setPattern(points: List<Int>) {
        require(AppLockCodec.isValidPattern(points)) {
            "图案至少连接 4 个点，且不能重复"
        }
        val salt = AppLockCodec.generateSalt()
        val hash = withContext(Dispatchers.Default) {
            AppLockCodec.hashPattern(points, salt)
        }
        dataStore.edit { preferences ->
            preferences[Keys.ENABLED] = true
            preferences[Keys.METHOD] = AppLockMethod.PATTERN.name
            preferences[Keys.PATTERN_SALT] = with(AppLockCodec) { salt.toHex() }
            preferences[Keys.PATTERN_HASH] = hash
        }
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

    private object Keys {
        val ENABLED = booleanPreferencesKey("app_lock_enabled")
        val METHOD = stringPreferencesKey("app_lock_method")
        val PIN_SALT = stringPreferencesKey("app_lock_pin_salt")
        val PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val PATTERN_SALT = stringPreferencesKey("app_lock_pattern_salt")
        val PATTERN_HASH = stringPreferencesKey("app_lock_pattern_hash")
        val BIOMETRIC = booleanPreferencesKey("app_lock_biometric")
    }
}

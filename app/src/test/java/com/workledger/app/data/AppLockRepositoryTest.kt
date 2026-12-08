package com.workledger.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.AppLockCodec
import com.workledger.app.domain.AppLockDelay
import com.workledger.app.domain.AppLockMethod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppLockRepositoryTest {
    @Test
    fun setPinEnablesLockAndVerifiesWithoutStoringPlaintext() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            assertFalse(repository.config.first().isActive)

            repository.setPin("2468")
            val config = repository.config.first()
            assertTrue(config.isActive)
            assertTrue(config.hasPin)
            assertTrue(repository.verifyPin("2468"))
            assertFalse(repository.verifyPin("1357"))
            assertFalse(file.readText(Charsets.ISO_8859_1).contains("2468"))

            repository.setEnabled(false)
            assertFalse(repository.config.first().isActive)
            assertFalse(repository.config.first().biometricEnabled)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun biometricFlagSurvivesPinChangeButNotDisable() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-bio-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            repository.setPin("1111")
            repository.setBiometricEnabled(true)
            repository.setPin("2222")

            val changed = repository.config.first()
            assertTrue(changed.biometricEnabled)
            assertTrue(repository.verifyPin("2222"))
            assertFalse(repository.verifyPin("1111"))
            assertEquals(true, changed.enabled)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun patternAndPinCredentialsDoNotOverwriteEachOther() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-pattern-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            repository.setPin("2468")
            repository.setPattern(listOf(0, 1, 2, 5, 8))

            val patternConfig = repository.config.first()
            assertEquals(AppLockMethod.PATTERN, patternConfig.method)
            assertTrue(patternConfig.hasPin)
            assertTrue(patternConfig.hasPattern)
            assertTrue(repository.verifyPattern("0-1-2-5-8"))
            assertTrue(repository.verifyPin("2468"))
            assertFalse(repository.verifyPattern("8-7-6-3-0"))

            assertTrue(repository.setMethod(AppLockMethod.PIN))
            assertEquals(AppLockMethod.PIN, repository.config.first().method)
            assertTrue(repository.verifyPin("2468"))
            assertTrue(repository.hasPattern())

            repository.setPin("8642")
            assertEquals(AppLockMethod.PIN, repository.config.first().method)
            assertTrue(repository.verifyPattern("0-1-2-5-8"))
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun disablingKeepsCredentialsAndReenablingRestoresCurrentMethod() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-reenable-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            repository.setPattern(listOf(0, 3, 6, 7))
            repository.setBiometricEnabled(true)
            repository.setEnabled(false)

            val disabled = repository.config.first()
            assertFalse(disabled.isActive)
            assertFalse(disabled.biometricEnabled)
            assertTrue(disabled.hasPattern)

            repository.setEnabled(true)
            val enabled = repository.config.first()
            assertTrue(enabled.isActive)
            assertEquals(AppLockMethod.PATTERN, enabled.method)
            assertTrue(repository.verifyPattern("0-3-6-7"))
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun repeatedFailuresStartCooldownAndBlockEvenTheCorrectPin() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-lockout-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            repository.setPin("2468")

            // 前几次失败不该触发冷却。
            repeat(4) { assertFalse(repository.verifyPin("0000")) }
            assertFalse(repository.isLockedOut())

            // 第 5 次失败进入冷却。
            assertFalse(repository.verifyPin("0000"))
            assertTrue(repository.isLockedOut())
            assertTrue(repository.lockoutRemainingMillis() > 0L)

            // 冷却期内即使输入正确 PIN 也必须被拒绝，否则限流形同虚设。
            assertFalse(repository.verifyPin("2468"))
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun successfulUnlockClearsFailureCount() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-reset-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            repository.setPin("2468")

            repeat(4) { assertFalse(repository.verifyPin("0000")) }
            assertTrue(repository.verifyPin("2468"))

            // 成功后计数清零，需要重新累计 5 次才会再次冷却。
            repeat(4) { assertFalse(repository.verifyPin("0000")) }
            assertFalse(repository.isLockedOut())
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun legacyPinOnlyPreferencesStillResolveToPinMethod() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-legacy-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val salt = AppLockCodec.generateSalt()
            val hash = AppLockCodec.hashPin("1234", salt)
            store.edit { preferences ->
                preferences[booleanPreferencesKey("app_lock_enabled")] = true
                preferences[stringPreferencesKey("app_lock_pin_salt")] =
                    with(AppLockCodec) { salt.toHex() }
                preferences[stringPreferencesKey("app_lock_pin_hash")] = hash
            }

            val config = AppLockRepository(store).config.first()
            assertEquals(AppLockMethod.PIN, config.method)
            assertTrue(config.isActive)
            assertTrue(config.hasPin)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun autoLockDelayAndRecentTaskPrivacyAreIndependentDevicePreferences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "app-lock-privacy-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = AppLockRepository(store)
            repository.setPin("2468")

            val defaults = repository.config.first()
            assertEquals(AppLockDelay.IMMEDIATE, defaults.autoLockDelay)
            assertFalse(defaults.hideInRecents)

            repository.setAutoLockDelay(AppLockDelay.ONE_MINUTE)
            repository.setHideInRecents(true)
            val configured = repository.config.first()
            assertEquals(AppLockDelay.ONE_MINUTE, configured.autoLockDelay)
            assertTrue(configured.hideInRecents)

            store.edit { preferences ->
                preferences[stringPreferencesKey("app_lock_auto_lock_delay")] =
                    "FUTURE_VALUE"
            }
            assertEquals(
                AppLockDelay.IMMEDIATE,
                repository.config.first().autoLockDelay,
            )
        } finally {
            scope.cancel()
            file.delete()
        }
    }
}

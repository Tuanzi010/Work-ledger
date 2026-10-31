package com.workledger.app.ui

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.AppLockConfig
import com.workledger.app.domain.AppLockMethod
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SecurityScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun patternLockScreenShowsPatternPadAndBiometricFallback() {
        composeRule.setContent {
            WorkLedgerTheme {
                AppLockScreen(
                    method = AppLockMethod.PATTERN,
                    errorMessage = null,
                    biometricEnabled = true,
                    onSubmitPin = {},
                    onSubmitPattern = {},
                    onUseBiometric = {},
                )
            }
        }

        composeRule.onNodeWithTag("lock_pattern_pad").assertIsDisplayed()
        composeRule.onNodeWithTag("lock_biometric_button").assertIsDisplayed()
    }

    @Test
    fun securitySettingsCanOpenPatternSetupFromPatternRow() {
        composeRule.setContent {
            WorkLedgerTheme {
                SecuritySettingsScreen(
                    config = AppLockConfig(
                        loaded = true,
                        enabled = true,
                        method = AppLockMethod.PATTERN,
                        pinSaltHex = "aa",
                        pinHashHex = "bb",
                        patternSaltHex = "cc",
                        patternHashHex = "dd",
                    ),
                    biometricAvailable = false,
                    onBack = {},
                    onSetPin = {},
                    onSetPattern = {},
                    onSelectMethod = {},
                    onEnableLock = {},
                    onDisableLock = {},
                    onBiometricChange = {},
                    onLockNow = {},
                )
            }
        }

        composeRule.onNodeWithTag("app_lock_pattern_method")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("pattern_setup_pad").assertIsDisplayed()
    }

    @Test
    fun offAppLockSwitchKeepsItsFullTouchTarget() {
        composeRule.setContent {
            WorkLedgerTheme {
                SecuritySettingsScreen(
                    config = AppLockConfig(loaded = true),
                    biometricAvailable = false,
                    onBack = {},
                    onSetPin = {},
                    onSetPattern = {},
                    onSelectMethod = {},
                    onEnableLock = {},
                    onDisableLock = {},
                    onBiometricChange = {},
                    onLockNow = {},
                )
            }
        }

        val toggle = composeRule.onNodeWithTag(
            "app_lock_toggle",
            useUnmergedTree = true,
        )
        toggle.assertIsOff()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }
}

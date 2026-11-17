package com.workledger.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.ThemeMode
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsCenterScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsCenterKeepsGeneralSettingsTogether() {
        composeRule.setContent {
            WorkLedgerTheme {
                SettingsCenterScreen(
                    settings = UserSettings(onboardingComplete = true),
                    appLockEnabled = false,
                    refreshRateLabel = "自动选择设备最高刷新率",
                    onBack = {},
                    onOpenExperimental = {},
                    onReduceMotionChanged = {},
                    onOpenProfiles = {},
                    onOpenReminders = {},
                    onOpenSecurity = {},
                    onOpenDataHealth = {},
                    onExportBackup = {},
                    onExportSettingsBackup = {},
                    onExportEncryptedBackup = {},
                    onImportBackup = {},
                    onExportCsv = {},
                    onImportCsv = {},
                    onOpenAbout = {},
                    onOpenProjectAbout = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_center_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_reduce_motion").assertIsOff()
        composeRule.onNodeWithTag("settings_refresh_rate")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("settings_experimental")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("profile_reminders")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("profile_security")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("profile_project_about")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("export_backup")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("profile_liquid_glass").assertDoesNotExist()
    }

    @Test
    fun settingsSearchFiltersOfflineAndShowsSaveStatus() {
        composeRule.setContent {
            WorkLedgerTheme {
                SettingsCenterScreen(
                    settings = UserSettings(onboardingComplete = true),
                    settingsSaveState = SettingsSaveState(
                        phase = SettingsSavePhase.SAVED,
                        label = "收入设置",
                        message = "收入设置 · 已写入本机",
                    ),
                    appLockEnabled = false,
                    refreshRateLabel = "自动选择设备最高刷新率",
                    onBack = {},
                    onOpenExperimental = {},
                    onReduceMotionChanged = {},
                    onOpenProfiles = {},
                    onOpenReminders = {},
                    onOpenSecurity = {},
                    onOpenDataHealth = {},
                    onExportBackup = {},
                    onExportSettingsBackup = {},
                    onExportEncryptedBackup = {},
                    onImportBackup = {},
                    onExportCsv = {},
                    onImportCsv = {},
                    onOpenAbout = {},
                    onOpenProjectAbout = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_save_status").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_field")
            .performTextInput("备份")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_hero").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_search_result_backup")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_result_settings_backup")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("settings_search_result_restore_backup")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun themeModePickerAppliesManualDarkSelection() {
        var selectedMode by mutableStateOf(ThemeMode.SYSTEM)
        var receivedMode: ThemeMode? = null
        composeRule.setContent {
            WorkLedgerTheme(themeMode = selectedMode) {
                SettingsCenterScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        themeMode = selectedMode,
                    ),
                    appLockEnabled = false,
                    refreshRateLabel = "自动选择设备最高刷新率",
                    onBack = {},
                    onOpenExperimental = {},
                    onReduceMotionChanged = {},
                    onThemeModeChanged = { mode ->
                        receivedMode = mode
                        selectedMode = mode
                    },
                    onOpenProfiles = {},
                    onOpenReminders = {},
                    onOpenSecurity = {},
                    onOpenDataHealth = {},
                    onExportBackup = {},
                    onExportSettingsBackup = {},
                    onExportEncryptedBackup = {},
                    onImportBackup = {},
                    onExportCsv = {},
                    onImportCsv = {},
                    onOpenAbout = {},
                    onOpenProjectAbout = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_theme_mode")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("theme_mode_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_mode_option_dark")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(ThemeMode.DARK, receivedMode)
    }

    @Test
    fun quickEntrySwitchesShowManagementOnlyWhenEnabled() {
        var settings by mutableStateOf(
            UserSettings(onboardingComplete = true),
        )
        var manageClicks = 0
        composeRule.setContent {
            WorkLedgerTheme {
                SettingsCenterScreen(
                    settings = settings,
                    appLockEnabled = false,
                    refreshRateLabel = "自动选择设备最高刷新率",
                    onBack = {},
                    onOpenExperimental = {},
                    onReduceMotionChanged = {},
                    onRecordTemplatesEnabledChanged = { enabled ->
                        settings = settings.copy(recordTemplatesEnabled = enabled)
                    },
                    onShiftTemplateApplyEnabledChanged = { enabled ->
                        settings = settings.copy(
                            shiftTemplateApplyEnabled = enabled,
                        )
                    },
                    onOpenRecordTemplates = { manageClicks++ },
                    onOpenProfiles = {},
                    onOpenReminders = {},
                    onOpenSecurity = {},
                    onOpenDataHealth = {},
                    onExportBackup = {},
                    onExportSettingsBackup = {},
                    onExportEncryptedBackup = {},
                    onImportBackup = {},
                    onExportCsv = {},
                    onImportCsv = {},
                    onOpenAbout = {},
                    onOpenProjectAbout = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_manage_record_templates")
            .assertDoesNotExist()
        composeRule.onNodeWithTag("settings_record_templates_enabled")
            .performScrollTo()
            .assertIsOff()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_record_templates_enabled").assertIsOn()
        composeRule.onNodeWithTag("settings_manage_record_templates")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.runOnIdle { assertEquals(1, manageClicks) }

        composeRule.onNodeWithTag("settings_shift_template_apply_enabled")
            .performScrollTo()
            .assertIsOff()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_shift_template_apply_enabled").assertIsOn()
    }

    @Test
    fun glassOpacityControlsAppearOnlyAfterTheExperimentIsEnabled() {
        var settings by mutableStateOf(
            UserSettings(onboardingComplete = true),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                ExperimentalSettingsScreen(
                    settings = settings,
                    onBack = {},
                    onLiquidGlassChanged = { enabled ->
                        settings = settings.copy(liquidGlassEnabled = enabled)
                    },
                    onBottomBackgroundOpacityChanged = {},
                    onSheetBackgroundOpacityChanged = {},
                    onLiquidGlassIntensityChanged = {},
                    onMiuixExperimentalChanged = { enabled ->
                        settings = settings.copy(miuixExperimentalEnabled = enabled)
                    },
                )
            }
        }

        composeRule.onNodeWithTag("glass_sheet_opacity_slider").assertDoesNotExist()
        composeRule.onNodeWithTag("glass_bottom_opacity_slider").assertDoesNotExist()
        composeRule.onNodeWithTag("glass_intensity_slider").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_liquid_glass")
            .assertIsOff()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("glass_details_content").assertDoesNotExist()
        composeRule.onNodeWithTag("glass_details_toggle")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("glass_bottom_opacity_slider")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("glass_sheet_opacity_slider")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("glass_intensity_slider")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("liquid_glass_preview")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("experimental_render_quality")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("settings_miuix_experiment")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("miuix_component_preview")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("settings_miuix_experiment").assertIsOn()
    }
}

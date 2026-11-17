package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AutoBackupSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun configuredDirectoryExposesToggleIntervalsRetentionAndRunNow() {
        var selectedInterval = 0
        var chooseDirectoryClicked = false
        var runNowClicked = false
        composeRule.setContent {
            WorkLedgerTheme {
                AutoBackupSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        miuixExperimentalEnabled = true,
                        autoBackupEnabled = true,
                        autoBackupDirectoryUri = "content://tree/backups",
                        autoBackupIntervalDays = 7,
                        autoBackupRetentionCount = 14,
                    ),
                    running = false,
                    onBack = {},
                    onSelectDirectory = { chooseDirectoryClicked = true },
                    onEnabledChanged = {},
                    onIntervalChanged = { selectedInterval = it },
                    onRetentionChanged = {},
                    onRunNow = { runNowClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("auto_backup_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("auto_backup_choose_directory")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("auto_backup_interval_3")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("auto_backup_run_now")
            .performScrollTo()
            .performClick()

        assertTrue(chooseDirectoryClicked)
        assertEquals(3, selectedInterval)
        assertTrue(runNowClicked)
    }

    @Test
    fun statusExplainsEnabledBackupThatNeverSucceeded() {
        showStatus(
            UserSettings(
                onboardingComplete = true,
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://tree/backups",
            ),
        )

        composeRule.onNodeWithTag("auto_backup_status_title")
            .assertTextEquals("自动备份尚未成功")
        composeRule.onNodeWithTag("auto_backup_status_detail")
            .assertTextContains("立即运行一次", substring = true)
    }

    @Test
    fun statusShowsLatestFailureMessage() {
        showStatus(
            UserSettings(
                onboardingComplete = true,
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://tree/backups",
                autoBackupLastError = "目录没有写入权限",
            ),
        )

        composeRule.onNodeWithTag("auto_backup_status_title")
            .assertTextEquals("自动备份失败")
        composeRule.onNodeWithTag("auto_backup_status_detail")
            .assertTextEquals("目录没有写入权限")
    }

    @Test
    fun statusShowsHealthyBackupAndLastSuccessTime() {
        val lastSuccess = LocalDate.now()
            .minusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        showStatus(
            UserSettings(
                onboardingComplete = true,
                autoBackupEnabled = true,
                autoBackupDirectoryUri = "content://tree/backups",
                autoBackupIntervalDays = 7,
                autoBackupLastSuccessEpochMillis = lastSuccess,
            ),
        )

        composeRule.onNodeWithTag("auto_backup_status_title")
            .assertTextEquals("自动备份正常")
        composeRule.onNodeWithTag("auto_backup_status_detail")
            .assertTextContains("上次成功", substring = true)
    }

    private fun showStatus(settings: UserSettings) {
        composeRule.setContent {
            WorkLedgerTheme {
                AutoBackupSettingsScreen(
                    settings = settings,
                    running = false,
                    onBack = {},
                    onSelectDirectory = {},
                    onEnabledChanged = {},
                    onIntervalChanged = {},
                    onRetentionChanged = {},
                    onRunNow = {},
                )
            }
        }
    }
}

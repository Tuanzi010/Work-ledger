package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.data.BackupImportDiff
import com.workledger.app.data.BackupScope
import com.workledger.app.data.WorkLedgerBackup
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImportBackupSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsOnlyPreviewShowsMetadataAndPreservesRecordCount() {
        val backup = WorkLedgerBackup(
            appVersion = "1.0.17",
            exportedAt = "2026-10-31T10:20:30Z",
            records = emptyList(),
            shiftTemplates = emptyList(),
            settings = UserSettings(onboardingComplete = true),
            backupScope = BackupScope.SETTINGS_ONLY,
        )
        composeRule.setContent {
            WorkLedgerTheme {
                ImportBackupSheet(
                    preview = BackupImportPreview(
                        sourceName = "settings.json",
                        backup = backup,
                        sourceSizeBytes = 2048,
                        encrypted = true,
                        differences = BackupImportDiff(
                            currentRecordCount = 12,
                            incomingRecordCount = 0,
                            recordsAdded = 0,
                            recordsReplaced = 0,
                            recordsRemoved = 0,
                            profilesAdded = 0,
                            profilesRemoved = 0,
                            settingsChanged = true,
                            settingsOnly = true,
                        ),
                    ),
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithText("仅当前档案设置").assertIsDisplayed()
        composeRule.onNodeWithText("AES-GCM 加密 JSON").assertIsDisplayed()
        composeRule.onNodeWithText("旧版备份 · 无摘要").assertIsDisplayed()
        composeRule.onNodeWithText("仅替换当前档案设置").assertIsDisplayed()
        composeRule.onNodeWithTag("import_backup_confirm")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("应用设置并保留 12 天记录").assertIsDisplayed()
    }

    @Test
    fun weeklyBackupPreviewShowsConfiguredWeekCycleInsteadOfMonthlyDays() {
        val backup = WorkLedgerBackup(
            appVersion = "1.2.0",
            exportedAt = "2026-11-14T10:20:30Z",
            records = emptyList(),
            shiftTemplates = emptyList(),
            settings = UserSettings(
                onboardingComplete = true,
                incomeMode = IncomeMode.WEEKLY,
                weeklySalaryCents = 250_000,
                weekStartsOn = DayOfWeek.SUNDAY,
                payCycleStartDay = 1,
                payCycleEndDay = 31,
            ),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                ImportBackupSheet(
                    preview = BackupImportPreview(
                        sourceName = "weekly.json",
                        backup = backup,
                        sourceSizeBytes = 4096,
                        encrypted = false,
                        differences = BackupImportDiff(
                            currentRecordCount = 0,
                            incomingRecordCount = 0,
                            recordsAdded = 0,
                            recordsReplaced = 0,
                            recordsRemoved = 0,
                            profilesAdded = 0,
                            profilesRemoved = 0,
                            settingsChanged = true,
                            settingsOnly = false,
                        ),
                    ),
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithText("每周日开始 · 固定 7 天", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("周薪 ¥2,500.00", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }
}

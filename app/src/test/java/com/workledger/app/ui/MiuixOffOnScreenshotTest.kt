package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WidgetSnapshot
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixOffOnScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureIncomeSettingsWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 800_000,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )

        composeRule.setContent {
            WorkLedgerTheme {
                key(miuixEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SystemBackground),
                    ) {
                        IncomeSettingsScreen(
                            settings = settings.copy(
                                miuixExperimentalEnabled = miuixEnabled,
                            ),
                            today = LocalDate.of(2026, 10, 30),
                            onBack = {},
                            onSave = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        capture("miuix-off-income-monthly.png")

        composeRule.onNodeWithTag("pay_cycle_start_input").performScrollTo()
        capture("miuix-off-pay-cycle.png")

        composeRule.onNodeWithTag("fixed_allowance_input").performScrollTo()
        capture("miuix-off-income-allowances.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        capture("miuix-on-income-monthly.png")

        composeRule.onNodeWithTag("pay_cycle_start_input").performScrollTo()
        capture("miuix-on-pay-cycle.png")

        composeRule.onNodeWithTag("fixed_allowance_input").performScrollTo()
        capture("miuix-on-income-allowances.png")
    }

    @Test
    fun captureSettingsCenterWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        setScreenContent {
            key(miuixEnabled) {
                SettingsCenterScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        reduceMotion = true,
                    ).copy(miuixExperimentalEnabled = miuixEnabled),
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
        capture("miuix-off-settings-center.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        capture("miuix-on-settings-center.png")
    }

    @Test
    fun captureReminderSettingsWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val snapshot = WidgetSnapshot(
            profileName = "默认工作",
            todayStatus = "今天 8h",
            weekSummary = "本周 40h · 出勤 5 天",
            hint = "已记录，轻触查看或修改",
        )
        setScreenContent {
            key(miuixEnabled) {
                ReminderSettingsScreen(
                    settings = UserSettings(
                        endOfDayReminderEnabled = true,
                        monthEndReminderEnabled = true,
                        backupReminderEnabled = true,
                    ).copy(miuixExperimentalEnabled = miuixEnabled),
                    today = LocalDate.of(2026, 10, 30),
                    widgetSnapshot = snapshot,
                    notificationsEnabled = true,
                    onRequestNotifications = {},
                    onBack = {},
                    onSave = {},
                )
            }
        }
        capture("miuix-off-reminders.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        capture("miuix-on-reminders.png")
    }

    @Test
    fun captureIncomeAdjustmentsWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            incomeMode = IncomeMode.MONTHLY,
            monthlySalaryCents = 800_000,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )
        setScreenContent {
            key(miuixEnabled) {
                IncomeAdjustmentsScreen(
                    settings = settings.copy(
                        miuixExperimentalEnabled = miuixEnabled,
                    ),
                    today = LocalDate.of(2026, 10, 30),
                    adjustments = emptyList(),
                    onBack = {},
                    onSave = { _, _, _, _, _ -> },
                    onDelete = {},
                )
            }
        }
        capture("miuix-off-income-adjustments.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        capture("miuix-on-income-adjustments.png")
    }

    @Test
    fun captureConfirmationDialogWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        setScreenContent {
            key(miuixEnabled) {
                MiuixExperimentRoot(enabled = miuixEnabled) {
                    LedgerConfirmDialog(
                        title = "删除这天的记录？",
                        message = "10月30日的工时和备注会一起删除，删除后可在底部消息里撤销",
                        confirmLabel = "删除",
                        destructive = true,
                        onConfirm = {},
                        onDismiss = {},
                    )
                }
            }
        }
        captureLatestDialog("miuix-off-confirm-dialog.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        captureLatestDialog("miuix-on-confirm-dialog.png")
    }

    private fun setScreenContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            WorkLedgerTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SystemBackground),
                ) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(bitmap))
        }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }

    private fun captureLatestDialog(fileName: String) {
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val dialog = requireNotNull(ShadowDialog.getLatestDialog())
        val decorView = requireNotNull(dialog.window).decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(bitmap))
        }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}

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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WidgetSnapshot
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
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
    fun captureWeeklyIncomeWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            onboardingComplete = true,
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 250_000,
            weekStartsOn = DayOfWeek.MONDAY,
            workdays = setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
            ),
        )

        setScreenContent {
            key(miuixEnabled) {
                IncomeSettingsScreen(
                    settings = settings.copy(
                        miuixExperimentalEnabled = miuixEnabled,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("weekly_salary_input").performScrollTo()
        capture("miuix-off-income-weekly.png")
        composeRule.onNodeWithTag("weekly_planned_days").performScrollTo()
        capture("miuix-off-income-weekly-preview.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("weekly_salary_input").performScrollTo()
        capture("miuix-on-income-weekly.png")
        composeRule.onNodeWithTag("weekly_planned_days").performScrollTo()
        capture("miuix-on-income-weekly-preview.png")
    }

    @Test
    fun captureOvertimeModesWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
        )

        composeRule.setContent {
            WorkLedgerTheme {
                key(miuixEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SystemBackground),
                    ) {
                        OvertimeSettingsScreen(
                            settings = settings.copy(
                                miuixExperimentalEnabled = miuixEnabled,
                            ),
                            today = LocalDate.of(2026, 11, 2),
                            onBack = {},
                            onOpenWorkSettings = {},
                            onSave = { _, _, _, _, _, _, _ -> },
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("overtime_page_workday_multiplier_custom")
            .performScrollTo()
        capture("ledger-income-overtime-multiplier-off.png")
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_fixed_hourly_rate")
            .performScrollTo()
            .performTextInput("25")
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_fixed_rate_summary")
            .performScrollTo()
        capture("ledger-income-overtime-fixed-off.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_custom")
            .performScrollTo()
        capture("ledger-income-overtime-multiplier-on.png")
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_fixed_hourly_rate")
            .performScrollTo()
            .performTextInput("25")
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_fixed_rate_summary")
            .performScrollTo()
        capture("ledger-income-overtime-fixed-on.png")
    }

    @Test
    fun captureHolidayPaySectionWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(
                    LocalDate.of(2026, 10, 1),
                    LocalDate.of(2026, 10, 2),
                ),
            ),
        )

        setScreenContent {
            key(miuixEnabled) {
                IncomeSettingsScreen(
                    settings = settings.copy(
                        miuixExperimentalEnabled = miuixEnabled,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }
        composeRule.onNodeWithTag("holiday_pay_enabled_row")
            .performScrollTo()
        capture("miuix-off-holiday-pay.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("holiday_pay_enabled_row")
            .performScrollTo()
        capture("miuix-on-holiday-pay.png")
    }

    @Test
    fun captureHolidayDatePickerWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
            holidayPay = HolidayPaySettings(
                enabled = true,
                multiplierBp = 300,
                dates = setOf(
                    LocalDate.of(2026, 10, 1),
                    LocalDate.of(2026, 10, 2),
                ),
            ),
        )

        setScreenContent {
            key(miuixEnabled) {
                IncomeSettingsScreen(
                    settings = settings.copy(
                        miuixExperimentalEnabled = miuixEnabled,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }
        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        captureLatestDialog("miuix-off-holiday-date-picker.png")
        composeRule.onNodeWithTag("holiday_pay_date_cancel").performClick()

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        captureLatestDialog("miuix-on-holiday-date-picker.png")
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
                        recordTemplatesEnabled = true,
                        shiftTemplateApplyEnabled = true,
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

        composeRule.onNodeWithTag("settings_record_templates_enabled")
            .performScrollTo()
        capture("ledger-quick-entry-settings.png")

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
                    onSendTestNotification = {},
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

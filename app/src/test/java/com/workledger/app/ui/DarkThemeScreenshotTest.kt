package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.ThemeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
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
class DarkThemeScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureDarkMainRecordWithGlassBars() {
        val today = LocalDate.of(2026, 11, 8)
        val month = YearMonth.from(today)
        val workday = WorkDay(
            date = today,
            status = DayStatus.WORKING,
            shift = ShiftType.DAY,
            totalMinutes = 9 * 60,
            regularMinutes = 8 * 60,
            overtimeMinutes = 60,
        )
        val summary = MonthSummary(
            totalMinutes = workday.totalMinutes,
            regularMinutes = workday.regularMinutes ?: 0,
            overtimeMinutes = workday.overtimeMinutes ?: 0,
            workingDays = 1,
        )
        val settings = UserSettings(
            onboardingComplete = true,
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 3_000,
            liquidGlassEnabled = true,
        )
        val insight = MonthInsight(
            month = month,
            summary = summary,
            income = IncomeSummary(
                regularMinutes = 8 * 60,
                overtimeMinutes = 60,
                workdayOvertimeMinutes = 60,
                regularPayCents = 24_000,
                overtimePayCents = 4_500,
                workdayOvertimePayCents = 4_500,
            ),
            longestDay = workday,
            scheduledMinutes = 9 * 60,
            unscheduledMinutes = 0,
            plannedDays = 1,
            plannedMinutes = 9 * 60,
            cycle = settings.payCycleFor(month),
        )
        val state = LedgerUiState(
            today = today,
            selectedMonth = month,
            selectedDate = today,
            settings = settings,
            records = listOf(workday),
            summary = summary,
            insights = listOf(insight),
            cycleInsight = insight,
            copyCandidate = null,
            todayRecord = workday,
            profiles = listOf(WorkProfile()),
        )

        composeRule.setContent {
            WorkLedgerTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(
                    LocalLiquidGlassEnabled provides true,
                    LocalBottomBarBackgroundOpacity provides 0.88f,
                    LocalLiquidGlassIntensity provides 0.9f,
                    LocalLiquidGlassRenderQuality provides
                        LiquidGlassRenderQuality.STANDARD,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SystemBackground),
                    ) {
                        WorkLedgerAdaptiveFrame {
                            LedgerScreen(
                                state = state,
                                onPreviousMonth = {},
                                onNextMonth = {},
                                onDateSelected = {},
                                onOpenToday = {},
                                onOpenStatistics = {},
                                onOpenProfiles = {},
                            )
                        }
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            LedgerBottomBar(
                                selectedTab = MainTab.RECORD,
                                onTabSelected = {},
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        capture("ledger-dark-main-record.png")
    }

    @Test
    fun captureDarkSettingsWithMiuixOffOnAndThemePicker() {
        var miuixEnabled by mutableStateOf(true)
        var selectedMode by mutableStateOf(ThemeMode.DARK)
        val baseSettings = UserSettings(
            onboardingComplete = true,
            themeMode = ThemeMode.DARK,
            liquidGlassEnabled = true,
        )

        composeRule.setContent {
            WorkLedgerTheme(themeMode = selectedMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SystemBackground),
                ) {
                    key(miuixEnabled) {
                        SettingsCenterScreen(
                            settings = baseSettings.copy(
                                miuixExperimentalEnabled = miuixEnabled,
                                themeMode = selectedMode,
                            ),
                            appLockEnabled = false,
                            refreshRateLabel = "自动选择设备最高刷新率",
                            onBack = {},
                            onOpenExperimental = {},
                            onReduceMotionChanged = {},
                            onThemeModeChanged = { selectedMode = it },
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
            }
        }
        composeRule.waitForIdle()
        capture("ledger-dark-settings-miuix-on.png")

        composeRule.runOnIdle { miuixEnabled = false }
        composeRule.waitForIdle()
        capture("ledger-dark-settings-miuix-off.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_theme_mode")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        captureLatestDialog("ledger-dark-theme-picker.png")
    }

    @Test
    fun captureDarkProjectAboutPage() {
        composeRule.setContent {
            WorkLedgerTheme(themeMode = ThemeMode.DARK) {
                ProjectAboutScreen(
                    onBack = {},
                    onOpenSourceLicenses = {},
                )
            }
        }
        composeRule.waitForIdle()
        capture("ledger-dark-project-about.png")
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

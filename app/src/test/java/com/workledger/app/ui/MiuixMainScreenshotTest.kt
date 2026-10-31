package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.ShiftType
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiuixMainScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureThreeMainPagesWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        var selectedTab by mutableStateOf(MainTab.RECORD)
        val today = LocalDate.of(2026, 10, 30)
        val month = YearMonth.from(today)
        val workday = WorkDay(
            date = today,
            status = DayStatus.WORKING,
            shift = ShiftType.DAY,
            totalMinutes = 9 * 60,
            regularMinutes = 8 * 60 + 30,
            overtimeMinutes = 30,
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
        )
        val insight = MonthInsight(
            month = month,
            summary = summary,
            income = IncomeSummary(
                regularMinutes = 8 * 60 + 30,
                overtimeMinutes = 30,
                workdayOvertimeMinutes = 30,
                regularPayCents = 25_500,
                overtimePayCents = 2_250,
                workdayOvertimePayCents = 2_250,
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
            WorkLedgerTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SystemBackground),
                ) {
                    WorkLedgerAdaptiveFrame {
                        key(selectedTab, miuixEnabled) {
                            val visibleState = state.copy(
                                settings = settings.copy(
                                    miuixExperimentalEnabled = miuixEnabled,
                                ),
                            )
                            when (selectedTab) {
                                MainTab.RECORD -> LedgerScreen(
                                    state = visibleState,
                                    onPreviousMonth = {},
                                    onNextMonth = {},
                                    onDateSelected = {},
                                    onOpenToday = {},
                                    onOpenStatistics = {},
                                    onOpenProfiles = {},
                                )

                                MainTab.STATISTICS -> StatisticsScreen(
                                    state = visibleState,
                                    onPreviousMonth = {},
                                    onNextMonth = {},
                                    onToday = {},
                                    onSelectMonth = {},
                                    onOpenIncomeSettings = {},
                                    onOpenIncomeAdjustments = {},
                                    onOpenRecords = {},
                                    onOpenReports = {},
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    settings = visibleState.settings,
                                    today = today,
                                    currentProfile = WorkProfile(),
                                    profileCount = 1,
                                    onOpenSettings = {},
                                    onOpenProfiles = {},
                                    onOpenIncomeSettings = {},
                                    onOpenIncomeAdjustments = {},
                                    onOpenWorkSettings = {},
                                    onOpenShiftTemplates = {},
                                    onOpenRotation = {},
                                    onOpenHolidays = {},
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        LedgerBottomBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        captureForTab(
            tab = MainTab.RECORD,
            setTab = { selectedTab = it },
            setMiuix = { miuixEnabled = it },
        )
        captureForTab(
            tab = MainTab.STATISTICS,
            setTab = { selectedTab = it },
            setMiuix = { miuixEnabled = it },
        )
        captureForTab(
            tab = MainTab.PROFILE,
            setTab = { selectedTab = it },
            setMiuix = { miuixEnabled = it },
        )
    }

    private fun captureForTab(
        tab: MainTab,
        setTab: (MainTab) -> Unit,
        setMiuix: (Boolean) -> Unit,
    ) {
        composeRule.runOnIdle {
            setTab(tab)
            setMiuix(false)
        }
        composeRule.waitForIdle()
        capture("miuix-main-${tab.name.lowercase()}-off.png")

        composeRule.runOnIdle { setMiuix(true) }
        composeRule.waitForIdle()
        capture("miuix-main-${tab.name.lowercase()}-on.png")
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
}

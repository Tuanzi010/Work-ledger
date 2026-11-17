package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.CloseoutCheckResult
import com.workledger.app.domain.CloseoutScreenState
import com.workledger.app.domain.CloseoutUiState
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.GoalRange
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.PayrollSettlementBuilder
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WeeklyPayCycleSchedule
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.domain.WorkProfile
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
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
class WeeklyPayV123ScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    @Test
    fun capturesWeeklyStatisticsWithNewCycleCopy() {
        val fixture = fixture()
        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    StatisticsScreen(
                        state = fixture.state,
                        onPreviousMonth = {},
                        onNextMonth = {},
                        onToday = {},
                        onSelectMonth = {},
                        onOpenIncomeSettings = {},
                        onOpenRecords = {},
                        onOpenReports = {},
                    )
                }
            }
        }
        capture("ledger-v123-weekly-statistics.png")
    }

    @Test
    fun capturesWeeklyIncomeSettingsUnits() {
        val settings = weeklySettings()
        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    IncomeSettingsScreen(
                        settings = settings,
                        today = LocalDate.of(2026, 11, 18),
                        onBack = {},
                        onSave = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("weekly_salary_input").performScrollTo()
        capture("ledger-v123-income-weekly-units.png")
    }

    @Test
    fun capturesWeeklyReportWithProrationTag() {
        val fixture = fixture()
        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    ReportScreen(
                        state = fixture.state,
                        records = fixture.records,
                        onBack = {},
                        onExportPdf = { _, _ -> },
                        onExportImage = { _, _ -> },
                        onExportIcs = { _, _ -> },
                    )
                }
            }
        }
        composeRule.onNodeWithTag("report_proration_tag").performScrollTo()
        capture("ledger-v123-weekly-report-proration.png")
    }

    @Test
    fun capturesWeeklyCloseoutWithCycleIndex() {
        val fixture = fixture()
        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    CycleCloseoutScreen(
                        screen = fixture.closeout,
                        onBack = {},
                        onOpenIncome = {},
                        onOpenPending = {},
                        onOpenDay = {},
                        onConfirm = {},
                        onReopen = {},
                        onRecordActual = { _, _, _ -> },
                        incomeMode = IncomeMode.WEEKLY,
                        weekStartsOn = DayOfWeek.MONDAY,
                    )
                }
            }
        }
        capture("ledger-v123-weekly-closeout.png")
    }

    @Test
    fun capturesReportMonthlyRowsIncludingAllowances() {
        val fixture = fixture()
        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    ReportScreen(
                        state = fixture.state,
                        records = fixture.records,
                        onBack = {},
                        onExportPdf = { _, _ -> },
                        onExportImage = { _, _ -> },
                        onExportIcs = { _, _ -> },
                    )
                }
            }
        }
        composeRule.onNodeWithTag("report_monthly_card").performScrollTo()
        capture("ledger-v123-report-monthly.png")
    }

    @Test
    fun capturesCycleChangeDialog() {
        val settings = weeklySettings()
        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    IncomeSettingsScreen(
                        settings = settings,
                        today = LocalDate.of(2026, 11, 18),
                        onBack = {},
                        onSave = {},
                        hasHistoricalCloseouts = true,
                    )
                }
            }
        }
        composeRule.onNodeWithTag("week_start_7").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()
        captureLatestDialog("ledger-v123-cycle-change-dialog.png")
    }

    private fun weeklySettings() = UserSettings(
        onboardingComplete = true,
        incomeMode = IncomeMode.WEEKLY,
        weeklySalaryCents = 250_000,
        weekStartsOn = DayOfWeek.MONDAY,
        workdays = weekdays,
        fixedAllowanceCents = 30_000,
        attendanceBonusCents = 50_000,
        deductionCents = 5_000,
        monthlyIncomeTargetCents = 1_200_000,
        monthlyTargetMinutes = 9_600,
        goalPeriodMode = GoalPeriodMode.NATURAL_MONTH,
    )

    private fun fixture(): Fixture {
        val today = LocalDate.of(2026, 11, 18)
        val month = YearMonth.of(2026, 11)
        val settings = weeklySettings()
        val records = (0L..5L).flatMap { monthsAgo ->
            val targetMonth = month.minusMonths(monthsAgo)
            (1..targetMonth.lengthOfMonth())
                .map { targetMonth.atDay(it) }
                .filter { it.dayOfWeek in weekdays && !it.isAfter(today) }
                .map(::workday)
        }
        val insights = (5L downTo 0L).map { monthsAgo ->
            WorkLedgerMath.buildMonthlyInsight(
                month = month.minusMonths(monthsAgo),
                days = records,
                settings = settings,
            )
        }
        val cycle = settings.payCycleContaining(today)
        val cycleInsight = WorkLedgerMath.buildPeriodInsight(
            month = month,
            start = cycle.start,
            end = cycle.end,
            days = records,
            settings = settings,
            cycle = cycle,
            goalRange = GoalRange.payCycle(cycle),
        )
        val state = LedgerUiState(
            today = today,
            selectedMonth = month,
            selectedDate = today,
            settings = settings,
            records = records.filter { YearMonth.from(it.date) == month },
            summary = insights.last().summary,
            insights = insights,
            cycleInsight = cycleInsight,
            goalInsight = insights.last(),
            copyCandidate = null,
            todayRecord = records.firstOrNull { it.date == today },
            shiftTemplates = emptyList(),
            calendarOverrides = emptyList(),
            holidayCatalog = HolidayCatalog.builtin,
            profiles = listOf(WorkProfile(id = DEFAULT_PROFILE_ID)),
            activeProfileId = DEFAULT_PROFILE_ID,
            incomeAdjustments = emptyList(),
            payrollSettlements = emptyList(),
            cycleRecords = records.filter { cycle.contains(it.date) },
            closeouts = emptyList(),
            pendingItems = emptyList(),
            cycleForecast = CycleForecast(
                cycle = cycle,
                hasIncome = true,
                recordedPayCents = cycleInsight.income.expectedPayCents,
                projectedPayCents = 250_000,
                recordedMinutes = cycleInsight.summary.totalMinutes,
                remainingPlannedDays = 2,
                remainingPlannedMinutes = 960,
                assumptions = listOf("按当前排班与收入设置推算", "不含个税社保"),
            ),
            currentCloseoutStale = false,
        )

        val endedCycle = WeeklyPayCycleSchedule(DayOfWeek.MONDAY)
            .cycleContaining(LocalDate.of(2026, 11, 13))
        val endedInsight = WorkLedgerMath.buildPeriodInsight(
            month = month,
            start = endedCycle.start,
            end = endedCycle.end,
            days = records,
            settings = settings,
            cycle = endedCycle,
            goalRange = GoalRange.payCycle(endedCycle),
        )
        val settlement = PayrollSettlementBuilder.fromIncome(
            cycle = endedCycle,
            income = endedInsight.income,
            adjustments = emptyList(),
            settledAt = 0L,
        )
        val closeout = CloseoutScreenState(
            cycle = endedCycle,
            availableCycles = listOf(endedCycle),
            forecast = CycleForecast(
                cycle = endedCycle,
                hasIncome = true,
                recordedPayCents = endedInsight.income.expectedPayCents,
                projectedPayCents = endedInsight.income.expectedPayCents,
                recordedMinutes = endedInsight.summary.totalMinutes,
                remainingPlannedDays = 0,
                remainingPlannedMinutes = 0,
            ),
            check = CloseoutCheckResult(
                items = emptyList(),
                blockers = 0,
                warnings = 0,
                fingerprint = "weekly-v123",
            ),
            snapshot = null,
            uiState = CloseoutUiState.READY,
            history = emptyList(),
            previewLines = settlement.lines,
            pendingItems = emptyList(),
            recordsByDate = records.associateBy(WorkDay::date),
        )
        return Fixture(records = records, state = state, closeout = closeout)
    }

    private fun workday(date: LocalDate): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
    )

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle { decorView.draw(Canvas(bitmap)) }
        writeBitmap(fileName, bitmap)
    }

    private fun captureLatestDialog(fileName: String) {
        composeRule.waitForIdle()
        val dialog = requireNotNull(ShadowDialog.getLatestDialog())
        val decorView = requireNotNull(dialog.window).decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle { decorView.draw(Canvas(bitmap)) }
        writeBitmap(fileName, bitmap)
    }

    private fun writeBitmap(fileName: String, bitmap: Bitmap) {
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }

    private data class Fixture(
        val records: List<WorkDay>,
        val state: LedgerUiState,
        val closeout: CloseoutScreenState,
    )
}

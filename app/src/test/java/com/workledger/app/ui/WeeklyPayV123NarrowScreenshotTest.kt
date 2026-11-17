package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.GoalRange
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WeeklyPayV123NarrowScreenshotTest {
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
    fun capturesWeeklyStatisticsAt320dp() {
        val today = LocalDate.of(2026, 11, 18)
        val month = YearMonth.of(2026, 11)
        val settings = UserSettings(
            onboardingComplete = true,
            incomeMode = IncomeMode.WEEKLY,
            weeklySalaryCents = 250_000,
            weekStartsOn = DayOfWeek.MONDAY,
            workdays = weekdays,
            fixedAllowanceCents = 30_000,
            attendanceBonusCents = 50_000,
            monthlyIncomeTargetCents = 1_200_000,
            monthlyTargetMinutes = 9_600,
            goalPeriodMode = GoalPeriodMode.NATURAL_MONTH,
        )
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
            holidayCatalog = HolidayCatalog.builtin,
            profiles = listOf(WorkProfile(id = DEFAULT_PROFILE_ID)),
            activeProfileId = DEFAULT_PROFILE_ID,
            cycleRecords = records.filter { cycle.contains(it.date) },
            cycleForecast = CycleForecast(
                cycle = cycle,
                hasIncome = true,
                recordedPayCents = cycleInsight.income.expectedPayCents,
                projectedPayCents = 250_000,
                recordedMinutes = cycleInsight.summary.totalMinutes,
                remainingPlannedDays = 2,
                remainingPlannedMinutes = 960,
            ),
        )

        composeRule.setContent {
            WorkLedgerTheme {
                Box(Modifier.fillMaxSize().background(SystemBackground)) {
                    StatisticsScreen(
                        state = state,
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
        composeRule.waitForIdle()
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle { decorView.draw(Canvas(bitmap)) }
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(screenshotDir, "ledger-v123-weekly-statistics-320dp.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun workday(date: LocalDate): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 480,
        regularMinutes = 480,
        overtimeMinutes = 0,
    )
}

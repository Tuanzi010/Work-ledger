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
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlanningFeatureScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun capturePayrollSettlementCard() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
        val income = IncomeSummary(
            regularMinutes = 9_600,
            regularPayCents = 800_000,
            fixedAllowanceCents = 30_000,
            mealAllowanceCents = 12_000,
        )
        val insight = MonthInsight(
            month = YearMonth.of(2026, 11),
            summary = MonthSummary(workingDays = 20, totalMinutes = 9_600),
            income = income,
            longestDay = null,
            scheduledMinutes = 9_600,
            unscheduledMinutes = 0,
            plannedDays = 20,
            plannedMinutes = 9_600,
            cycle = cycle,
        )
        val settlement = PayrollSettlement(
            cycleStart = cycle.start,
            cycleEnd = cycle.end,
            expectedPayCents = 842_000,
            actualPayCents = 839_500,
            paidDate = LocalDate.of(2026, 12, 5),
            note = "银行到账",
            settledAt = 1L,
            lines = listOf(
                PayrollSettlementLine(
                    label = "基本工资",
                    amountCents = 800_000,
                    detail = "160小时",
                    category = PayrollSettlementLineCategory.REGULAR,
                ),
                PayrollSettlementLine(
                    label = "餐补",
                    amountCents = 12_000,
                    detail = "按出勤天数",
                    category = PayrollSettlementLineCategory.ALLOWANCE,
                ),
            ),
        )
        val state = LedgerUiState(
            today = LocalDate.of(2026, 11, 2),
            selectedMonth = YearMonth.of(2026, 11),
            selectedDate = LocalDate.of(2026, 11, 2),
            settings = UserSettings(
                onboardingComplete = true,
                incomeMode = IncomeMode.MONTHLY,
                monthlySalaryCents = 800_000,
            ),
            records = emptyList(),
            summary = insight.summary,
            insights = listOf(insight),
            cycleInsight = insight,
            copyCandidate = null,
            payrollSettlements = listOf(settlement),
        )

        setScreenContent {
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
        composeRule.onNodeWithTag("payroll_settlement_card").performScrollTo()
        capture("ledger-payroll-settlement.png")
    }

    @Test
    fun capturePayrollSettlementHistory() {
        val settlements = listOf(
            PayrollSettlement(
                cycleStart = LocalDate.of(2026, 11, 1),
                cycleEnd = LocalDate.of(2026, 11, 30),
                expectedPayCents = 842_000,
                actualPayCents = 839_500,
                paidDate = LocalDate.of(2026, 12, 5),
                settledAt = 2L,
            ),
            PayrollSettlement(
                cycleStart = LocalDate.of(2026, 10, 1),
                cycleEnd = LocalDate.of(2026, 10, 31),
                expectedPayCents = 810_000,
                actualPayCents = 810_000,
                paidDate = LocalDate.of(2026, 11, 5),
                settledAt = 1L,
            ),
            PayrollSettlement(
                cycleStart = LocalDate.of(2026, 9, 1),
                cycleEnd = LocalDate.of(2026, 9, 30),
                expectedPayCents = 795_000,
            ),
            PayrollSettlement(
                cycleStart = LocalDate.of(2026, 8, 1),
                cycleEnd = LocalDate.of(2026, 8, 31),
                expectedPayCents = 780_000,
                actualPayCents = 780_000,
                paidDate = LocalDate.of(2026, 9, 5),
                settledAt = 3L,
            ),
        )
        setScreenContent {
            PayrollSettlementHistoryCard(
                settlements = settlements,
                year = 2026,
            )
        }
        capture("ledger-payroll-history.png")
    }

    @Test
    fun captureRecordTemplateManagement() {
        setScreenContent {
            RecordTemplatesScreen(
                templates = listOf(
                    RecordTemplate(
                        id = "day",
                        name = "工作日标准",
                        status = DayStatus.WORKING,
                        shift = ShiftType.DAY,
                        totalMinutes = 480,
                    ),
                    RecordTemplate(
                        id = "night",
                        name = "夜班常用",
                        status = DayStatus.WORKING,
                        shift = ShiftType.NIGHT,
                        totalMinutes = 480,
                        overtimeMinutes = 60,
                        note = "门禁卡在前台",
                    ),
                    RecordTemplate(
                        id = "rest",
                        name = "周末休息",
                        status = DayStatus.REST,
                        enabled = false,
                    ),
                ),
                miuixEnabled = true,
                onBack = {},
                onDelete = {},
            )
        }
        composeRule.onNodeWithTag("record_template_manage_night").performClick()
        capture("ledger-record-templates.png")
    }

    @Test
    fun captureAutoBackupWithMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val base = UserSettings(
            onboardingComplete = true,
            autoBackupEnabled = true,
            autoBackupDirectoryUri = "content://tree/backups",
            autoBackupIntervalDays = 3,
            autoBackupRetentionCount = 14,
            autoBackupLastSuccessEpochMillis = 1_793_590_000_000L,
        )
        setScreenContent {
            key(miuixEnabled) {
                AutoBackupSettingsScreen(
                    settings = base.copy(
                        miuixExperimentalEnabled = miuixEnabled,
                    ),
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
        capture("miuix-off-auto-backup.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        capture("miuix-on-auto-backup.png")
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
}

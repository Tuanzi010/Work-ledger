package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.workledger.app.domain.CloseoutCheckItem
import com.workledger.app.domain.CloseoutCheckResult
import com.workledger.app.domain.CloseoutScreenState
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CloseoutUiState
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.domain.PendingAction
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingKind
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SuggestionConfidence
import com.workledger.app.domain.SuggestionSource
import com.workledger.app.domain.TodaySuggestion
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlanningV110ScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureDaySuggestion() {
        setScreenContent {
            DayEditorSheet(
                date = TODAY,
                existing = null,
                copyCandidate = null,
                settings = UserSettings(onboardingComplete = true),
                templates = emptyList(),
                plannedSlot = null,
                isToday = true,
                suggestion = suggestion(),
                onDismiss = {},
                onSave = {},
                onDelete = {},
            )
        }
        captureSheet("ledger-v110-day-suggestion.png")
    }

    @Test
    fun captureStatisticsCycleSummary() {
        val cycle = CYCLE
        val insight = insight(cycle)
        val state = LedgerUiState(
            today = TODAY,
            selectedMonth = YEAR_MONTH,
            selectedDate = TODAY,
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
            cycleForecast = forecast(cycle),
            pendingItems = listOf(
                pendingItem(12),
                pendingItem(18),
                pendingItem(22),
            ),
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
        composeRule.onNodeWithTag("pending_summary_card").assertDoesNotExist()
        capture("ledger-v110-statistics.png")
    }

    @Test
    fun captureCloseoutReady() {
        setScreenContent {
            CycleCloseoutScreen(
                screen = closeoutScreen(CloseoutUiState.READY),
                onBack = {},
                onOpenIncome = {},
                onOpenPending = {},
                onOpenDay = {},
                onConfirm = {},
                onReopen = {},
                onRecordActual = { _, _, _ -> },
            )
        }
        capture("ledger-v110-closeout-ready.png")
    }

    @Test
    fun captureCloseoutClosed() {
        setScreenContent {
            CycleCloseoutScreen(
                screen = closeoutScreen(CloseoutUiState.CLOSED),
                onBack = {},
                onOpenIncome = {},
                onOpenPending = {},
                onOpenDay = {},
                onConfirm = {},
                onReopen = {},
                onRecordActual = { _, _, _ -> },
            )
        }
        capture("ledger-v110-closeout-closed.png")
    }

    private fun closeoutScreen(uiState: CloseoutUiState): CloseoutScreenState {
        val snapshot = if (uiState == CloseoutUiState.CLOSED) {
            CycleCloseout(
                id = 1,
                profileId = "default",
                cycleStart = CYCLE.start,
                cycleEnd = CYCLE.end,
                version = 1,
                expectedPayCents = 842_000,
                actualPayCents = 839_500,
                paidDate = CYCLE.end.plusDays(2),
                note = "银行到账",
                lines = listOf(
                    PayrollSettlementLine(
                        label = "基本工资",
                        amountCents = 800_000,
                        detail = "160 小时",
                        category = PayrollSettlementLineCategory.REGULAR,
                    ),
                    PayrollSettlementLine(
                        label = "餐补",
                        amountCents = 42_000,
                        detail = "按出勤天数",
                        category = PayrollSettlementLineCategory.ALLOWANCE,
                    ),
                ),
                fingerprint = "fingerprint",
                engineVersion = 1,
                status = CloseoutStatus.CLOSED,
                closedAt = 1L,
            )
        } else {
            null
        }
        return CloseoutScreenState(
            cycle = CYCLE,
            forecast = forecast(CYCLE),
            check = CloseoutCheckResult(
                items = listOf(
                    CloseoutCheckItem(
                        id = "records-complete",
                        severity = PendingSeverity.WARNING,
                        title = "有 2 天没有记录",
                        detail = "确认这些计划工作日确实没有出勤",
                        resolved = false,
                    ),
                    CloseoutCheckItem(
                        id = "backup-status",
                        severity = PendingSeverity.INFO,
                        title = "自动备份已超期",
                        detail = "结算前可先更新备份",
                        resolved = false,
                    ),
                ),
                blockers = 0,
                warnings = 1,
                fingerprint = "fingerprint",
            ),
            snapshot = snapshot,
            uiState = uiState,
            history = listOfNotNull(snapshot),
            previewLines = listOf(
                PayrollSettlementLine(
                    label = "基本工资",
                    amountCents = 800_000,
                    detail = "160 小时",
                    category = PayrollSettlementLineCategory.REGULAR,
                ),
                PayrollSettlementLine(
                    label = "餐补",
                    amountCents = 42_000,
                    detail = "按出勤天数",
                    category = PayrollSettlementLineCategory.ALLOWANCE,
                ),
            ),
            recordsByDate = if (uiState == CloseoutUiState.READY) {
                mapOf(
                    CYCLE.start to WorkDay(
                        date = CYCLE.start,
                        status = DayStatus.WORKING,
                        shift = ShiftType.DAY,
                        totalMinutes = 480,
                        regularMinutes = 480,
                        overtimeMinutes = 0,
                    ),
                )
            } else {
                emptyMap()
            },
        )
    }

    private fun forecast(cycle: PayCycle): CycleForecast = CycleForecast(
        cycle = cycle,
        hasIncome = true,
        recordedPayCents = 620_000,
        projectedPayCents = 842_000,
        recordedMinutes = 9_240,
        remainingPlannedDays = 6,
        remainingPlannedMinutes = 2_880,
    )

    private fun insight(cycle: PayCycle): MonthInsight = MonthInsight(
        month = YEAR_MONTH,
        summary = MonthSummary(
            workingDays = 17,
            totalMinutes = 9_240,
        ),
        income = IncomeSummary(
            regularMinutes = 8_160,
            regularPayCents = 680_000,
            fixedAllowanceCents = 42_000,
        ),
        longestDay = null,
        scheduledMinutes = 9_600,
        unscheduledMinutes = 0,
        plannedDays = 20,
        plannedMinutes = 9_600,
        cycle = cycle,
    )

    private fun suggestion(): TodaySuggestion = TodaySuggestion(
        date = TODAY,
        source = SuggestionSource.ROTATION,
        confidence = SuggestionConfidence.HIGH,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 18 * 60,
        breakMinutes = 60,
        totalMinutes = 480,
        explanation = "依据：今天的轮班计划",
    )

    private fun pendingItem(day: Int): PendingItem = PendingItem(
        id = "missing:default:2026-11-$day",
        kind = PendingKind.MISSING_SCHEDULED_DAY,
        severity = PendingSeverity.WARNING,
        title = "11月${day}日没有记录",
        detail = "计划工作日 · 8 小时",
        date = LocalDate.of(2026, 11, day),
        actionLabel = "去补记",
        action = PendingAction.EDIT_DAY,
    )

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

    private fun captureSheet(fileName: String) {
        composeRule.waitForIdle()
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
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 11, 20)
        val YEAR_MONTH: YearMonth = YearMonth.of(2026, 11)
        val CYCLE: PayCycle = PayCycle.forMonth(YEAR_MONTH, 1, 30)
    }
}

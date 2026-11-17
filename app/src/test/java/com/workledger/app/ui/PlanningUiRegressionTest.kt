package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.workledger.app.domain.CloseoutCheckResult
import com.workledger.app.domain.CloseoutCheckItem
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CloseoutScreenState
import com.workledger.app.domain.CloseoutUiState
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.PendingAction
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingKind
import com.workledger.app.domain.PendingResolution
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.SuggestionConfidence
import com.workledger.app.domain.SuggestionSource
import com.workledger.app.domain.TodaySuggestion
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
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
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlanningUiRegressionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun suggestionBannerOffersApplyAndIgnoreWithoutSaving() {
        var applied = 0
        var ignored = 0
        composeRule.setContent {
            WorkLedgerTheme {
                DaySuggestionBanner(
                    suggestion = suggestion(),
                    onApply = { applied += 1 },
                    onIgnore = { ignored += 1 },
                )
            }
        }

        composeRule.onNodeWithTag("day_suggestion_banner").assertIsDisplayed()
        composeRule.onNodeWithText("今日建议").assertIsDisplayed()
        composeRule.onNodeWithTag("day_suggestion_apply").performClick()
        composeRule.onNodeWithTag("day_suggestion_ignore").performClick()

        assertEquals(1, applied)
        assertEquals(1, ignored)
    }

    @Test
    fun dayEditorShowsSuggestionAndCanHideItForThisOpenOnly() {
        composeRule.setContent {
            WorkLedgerTheme {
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
        }

        composeRule.onNodeWithTag("day_suggestion_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("day_suggestion_ignore").performClick()
        composeRule.onNodeWithTag("day_suggestion_banner").assertDoesNotExist()
        composeRule.onNodeWithTag("save_day_button").assertIsDisplayed()
    }

    @Test
    fun pendingSummaryShowsTwoRowsAndViewAllAffordance() {
        val items = (1..3).map { day ->
            pendingItem(day)
        }
        var viewedAll = false
        composeRule.setContent {
            WorkLedgerTheme {
                PendingSummaryCard(
                    items = items,
                    onViewAll = { viewedAll = true },
                    onAction = {},
                )
            }
        }

        composeRule.onNodeWithTag("pending_summary_card").assertIsDisplayed()
        composeRule.onNodeWithText("查看全部 3 项").performClick()
        assertTrue(viewedAll)
    }

    @Test
    fun pendingConflictRowExposesDirectCalendarResolution() {
        var selected: PendingResolution? = null
        val item = PendingItem(
            id = "conflict",
            kind = PendingKind.CALENDAR_CONFLICT,
            severity = PendingSeverity.WARNING,
            title = "11月7日安排有冲突",
            detail = "计划休息，但已有上班记录",
            date = LocalDate.of(2026, 11, 7),
            actionLabel = "处理",
            action = PendingAction.OPEN_CALENDAR,
            resolutions = listOf(
                PendingResolution.MAKEUP_WORK,
                PendingResolution.EDIT_RECORD,
            ),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                PendingRow(
                    item = item,
                    onClick = {},
                    onResolution = { selected = it },
                )
            }
        }

        composeRule.onNodeWithTag(
            "pending_resolution_conflict_MAKEUP_WORK",
        ).performClick()

        assertEquals(PendingResolution.MAKEUP_WORK, selected)
    }

    @Test
    fun pendingSheetConfirmsSelectedMissingDatesInOneBatch() {
        var confirmedDates: Set<LocalDate>? = null
        composeRule.setContent {
            WorkLedgerTheme {
                PendingItemsSheet(
                    items = listOf(pendingItem(2), pendingItem(3)),
                    onDismiss = {},
                    onAction = {},
                    onConfirmNoAttendance = { confirmedDates = it },
                )
            }
        }

        composeRule.onNodeWithTag("pending_batch_toggle").performClick()
        composeRule.onNodeWithTag("pending_batch_select_all").performClick()
        composeRule.onNodeWithTag("pending_batch_confirm").performClick()
        composeRule.onNodeWithText("确认 2 天没有出勤？").assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_alert_confirm").performClick()

        assertEquals(
            setOf(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3)),
            confirmedDates,
        )
    }

    @Test
    fun readyCloseoutRequiresConfirmationBeforeCallingTheAction() {
        var confirmed = false
        composeRule.setContent {
            WorkLedgerTheme {
                CycleCloseoutScreen(
                    screen = closeoutState(
                        uiState = CloseoutUiState.READY,
                    ),
                    onBack = {},
                    onOpenIncome = {},
                    onOpenPending = {},
                    onOpenDay = {},
                    onConfirm = { confirmed = true },
                    onReopen = {},
                    onRecordActual = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("closeout_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("closeout_primary_action").performClick()
        composeRule.onNodeWithText("确认结算本周期？").assertIsDisplayed()
        assertEquals(false, confirmed)
        composeRule.onAllNodesWithText("确认结算").onLast().performClick()
        assertEquals(true, confirmed)
    }

    @Test
    fun cycleNotEndedDisablesPrimaryAction() {
        composeRule.setContent {
            WorkLedgerTheme {
                CycleCloseoutScreen(
                    screen = closeoutState(
                        uiState = CloseoutUiState.DRAFT,
                        cycleEnd = TODAY.plusDays(10),
                    ),
                    onBack = {},
                    onOpenIncome = {},
                    onOpenPending = {},
                    onOpenDay = {},
                    onConfirm = {},
                    onReopen = {},
                    onRecordActual = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("closeout_primary_action")
            .assertIsNotEnabled()
    }

    @Test
    fun closeoutCheckFiltersSeparateBlockersFromAttention() {
        val screen = closeoutState(
            uiState = CloseoutUiState.READY,
            check = CloseoutCheckResult(
                items = listOf(
                    CloseoutCheckItem(
                        id = "records-complete",
                        severity = PendingSeverity.BLOCKER,
                        title = "阻断项",
                        detail = "需要先处理",
                        resolved = false,
                    ),
                    CloseoutCheckItem(
                        id = "calendar-conflict",
                        severity = PendingSeverity.WARNING,
                        title = "普通项",
                        detail = "可以核对后继续",
                        resolved = false,
                    ),
                ),
                blockers = 1,
                warnings = 1,
                fingerprint = "filters",
            ),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                CycleCloseoutScreen(
                    screen = screen,
                    onBack = {},
                    onOpenIncome = {},
                    onOpenPending = {},
                    onOpenDay = {},
                    onConfirm = {},
                    onReopen = {},
                    onRecordActual = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("阻断项").assertIsDisplayed()
        composeRule.onNodeWithText("普通项").assertIsDisplayed()
        composeRule.onNodeWithTag("closeout_check_filter_attention").performClick()

        composeRule.onNodeWithText("阻断项").assertDoesNotExist()
        composeRule.onNodeWithText("普通项").assertIsDisplayed()
    }

    @Test
    fun reopenedCloseoutConfirmsAgainInsteadOfUpdatingActualPay() {
        var confirmed = false
        var actualUpdated = false
        val screen = closeoutState(
            uiState = CloseoutUiState.REOPENED,
            check = CloseoutCheckResult(
                items = emptyList(),
                blockers = 0,
                warnings = 0,
                fingerprint = "reopened",
            ),
            snapshot = reopenedSnapshot(),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                CycleCloseoutScreen(
                    screen = screen,
                    onBack = {},
                    onOpenIncome = {},
                    onOpenPending = {},
                    onOpenDay = {},
                    onConfirm = { confirmed = true },
                    onReopen = {},
                    onRecordActual = { _, _, _ -> actualUpdated = true },
                )
            }
        }

        composeRule.onNodeWithTag("closeout_primary_action").performClick()
        composeRule.onNodeWithText("确认结算本周期？").assertIsDisplayed()
        composeRule.onAllNodesWithText("确认结算").onLast().performClick()

        assertTrue(confirmed)
        assertEquals(false, actualUpdated)
    }

    @Test
    fun emptyHistoricalCloseoutOpensItsOwnCycleDate() {
        var openedDate: LocalDate? = null
        val cycleEnd = TODAY.minusDays(30)
        composeRule.setContent {
            WorkLedgerTheme {
                CycleCloseoutScreen(
                    screen = closeoutState(
                        uiState = CloseoutUiState.DRAFT,
                        cycleEnd = cycleEnd,
                        check = CloseoutCheckResult(
                            items = emptyList(),
                            blockers = 0,
                            warnings = 0,
                            fingerprint = "empty",
                        ),
                    ),
                    onBack = {},
                    onOpenIncome = {},
                    onOpenPending = {},
                    onOpenDay = { openedDate = it },
                    onConfirm = {},
                    onReopen = {},
                    onRecordActual = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("closeout_primary_action").performClick()

        assertEquals(cycleEnd.minusDays(20), openedDate)
    }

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

    private fun closeoutState(
        uiState: CloseoutUiState,
        cycleEnd: LocalDate = TODAY.minusDays(1),
        check: CloseoutCheckResult? = null,
        snapshot: CycleCloseout? = null,
    ): CloseoutScreenState {
        val cycle = PayCycle(
            startMonth = YearMonth.from(cycleEnd.minusDays(20)),
            start = cycleEnd.minusDays(20),
            end = cycleEnd,
        )
        val resolvedCheck = check ?: CloseoutCheckResult(
            items = if (uiState == CloseoutUiState.DRAFT) {
                listOf(
                    com.workledger.app.domain.CloseoutCheckItem(
                        id = "cycle-ended",
                        severity = PendingSeverity.BLOCKER,
                        title = "周期未结束",
                        detail = "工资周期结束后才能结算",
                        resolved = false,
                    ),
                )
            } else {
                emptyList()
            },
            blockers = if (uiState == CloseoutUiState.DRAFT) 1 else 0,
            warnings = 0,
            fingerprint = "fingerprint",
        )
        return CloseoutScreenState(
            cycle = cycle,
            forecast = CycleForecast(
                cycle = cycle,
                hasIncome = true,
                recordedPayCents = 50_000L,
                projectedPayCents = 52_000L,
                recordedMinutes = 480,
                remainingPlannedDays = 1,
                remainingPlannedMinutes = 60,
            ),
            check = resolvedCheck,
            snapshot = snapshot,
            uiState = uiState,
            recordsByDate = if (uiState == CloseoutUiState.READY) {
                mapOf(
                    cycle.start to WorkDay(
                        date = cycle.start,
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

    private fun reopenedSnapshot(): CycleCloseout {
        val cycleEnd = TODAY.minusDays(1)
        return CycleCloseout(
            id = 7L,
            profileId = "default",
            cycleStart = cycleEnd.minusDays(20),
            cycleEnd = cycleEnd,
            version = 1,
            expectedPayCents = 100_000L,
            actualPayCents = 90_000L,
            paidDate = cycleEnd,
            note = "已到账",
            fingerprint = "reopened",
            engineVersion = 1,
            status = CloseoutStatus.REOPENED,
            closedAt = 1L,
        )
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 11, 20)
    }
}

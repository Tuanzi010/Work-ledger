package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.PendingAction
import com.workledger.app.domain.PendingItem
import com.workledger.app.domain.PendingKind
import com.workledger.app.domain.PendingSeverity
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.WorkLedgerTheme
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
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiRedesignV129Test {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 10, 30)
    private val month = YearMonth.from(today)

    private fun sampleState(
        todayRecorded: Boolean,
        pendingItems: List<PendingItem> = emptyList(),
    ): LedgerUiState {
        val records = if (todayRecorded) {
            listOf(
                WorkDay(
                    date = today,
                    status = DayStatus.WORKING,
                    shift = ShiftType.DAY,
                    totalMinutes = 540,
                    regularMinutes = 510,
                    overtimeMinutes = 30,
                ),
            )
        } else {
            emptyList()
        }
        val summary = if (todayRecorded) {
            MonthSummary(
                totalMinutes = 540,
                regularMinutes = 510,
                overtimeMinutes = 30,
                workingDays = 1,
            )
        } else {
            MonthSummary()
        }
        val insight = MonthInsight(
            month = month,
            summary = summary,
            income = IncomeSummary(
                regularPayCents = if (todayRecorded) 34783L else 0L,
                workdayOvertimePayCents = if (todayRecorded) 3069L else 0L,
            ),
            longestDay = records.firstOrNull(),
            scheduledMinutes = summary.totalMinutes,
            unscheduledMinutes = 0,
            plannedDays = 20,
            plannedMinutes = 20 * 510,
        )
        return LedgerUiState(
            today = today,
            selectedMonth = month,
            selectedDate = today,
            settings = UserSettings(
                onboardingComplete = true,
                incomeMode = IncomeMode.MONTHLY,
                monthlySalaryCents = 800_000,
                standardMinutes = 510,
            ),
            records = records,
            summary = summary,
            insights = listOf(insight),
            cycleInsight = insight,
            copyCandidate = null,
            pendingItems = pendingItems,
        )
    }

    @Test
    fun homePlacesHeroAboveContextBarAndTodayDockInThumbComfortZone() {
        var pendingOpened = false
        val pending = listOf(
            PendingItem(
                id = "p1",
                kind = PendingKind.BACKUP_STALE,
                severity = PendingSeverity.WARNING,
                title = "备份已超期",
                detail = "9 天未备份",
                actionLabel = "去备份",
                action = PendingAction.OPEN_BACKUP,
            ),
        )
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerScreen(
                    state = sampleState(todayRecorded = false, pendingItems = pending),
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onDateSelected = {},
                    onOpenToday = {},
                    onOpenStatistics = {},
                    onOpenProfiles = {},
                    onOpenPending = { pendingOpened = true },
                )
            }
        }

        val heroBounds = composeRule.onNodeWithTag("summary_card")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val contextBounds = composeRule.onNodeWithTag("record_context_bar")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val dockBounds = composeRule.onNodeWithTag("record_today")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Hero card should sit above context bar: hero.bottom=${heroBounds.bottom}, context.top=${contextBounds.top}",
            heroBounds.bottom <= contextBounds.top + 1f,
        )
        assertTrue(
            "Today action dock should sit in lower half thumb zone: dock.top=${dockBounds.top}, hero.bottom=${heroBounds.bottom}",
            dockBounds.top > heroBounds.bottom,
        )
        composeRule.onNodeWithText("今天记一笔").assertIsDisplayed()
        composeRule.onNodeWithTag("home_pending_pill").assertIsDisplayed().performClick()
        assertTrue("Pending pill should invoke onOpenPending", pendingOpened)
    }

    @Test
    fun homeTodayDockSwitchesToViewModeWhenTodayRecordedAndHidesEmptyPending() {
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerScreen(
                    state = sampleState(todayRecorded = true, pendingItems = emptyList()),
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onDateSelected = {},
                    onOpenToday = {},
                    onOpenStatistics = {},
                    onOpenProfiles = {},
                )
            }
        }

        composeRule.onNodeWithText("查看今天").assertIsDisplayed()
        composeRule.onNodeWithTag("home_pending_pill").assertDoesNotExist()
    }

    @Test
    fun statisticsRendersDailyHoursChartCard() {
        var openedAdjustments = false
        composeRule.setContent {
            WorkLedgerTheme {
                StatisticsScreen(
                    state = sampleState(todayRecorded = true),
                    onPreviousMonth = {},
                    onNextMonth = {},
                    onToday = {},
                    onSelectMonth = {},
                    onOpenIncomeSettings = {},
                    onOpenIncomeAdjustments = { openedAdjustments = true },
                    onOpenRecords = {},
                    onOpenReports = {},
                )
            }
        }

        composeRule.onNodeWithTag("statistics_scope_month").assertIsDisplayed()
        composeRule.onNodeWithTag("statistics_scope_cycle").assertIsDisplayed()
        composeRule.onNodeWithTag("statistics_scope_year").assertIsDisplayed()
        composeRule.onNodeWithText("月薪 ¥8,000").assertIsDisplayed()
        composeRule.onNodeWithTag("statistics_daily_hours_card").assertIsDisplayed()
        composeRule.onNodeWithTag("statistics_daily_hours_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("statistics_manage_adjustments")
            .performScrollTo()
            .performClick()
        assertTrue("Manage adjustments link should invoke callback", openedAdjustments)
        composeRule.onNodeWithTag("statistics_scope_year").performClick()
        composeRule.onNodeWithTag("statistics_year_overview_card").assertIsDisplayed()
    }

    @Test
    fun pendingItemsSheetCapsAtHalfScreenAndPinsBatchConfirmButton() {
        val manyPending = (1..12).map { day ->
            PendingItem(
                id = "missing-$day",
                kind = PendingKind.MISSING_SCHEDULED_DAY,
                severity = PendingSeverity.WARNING,
                title = "10月${day}日还没有记录",
                detail = "默认工作日未记录工时、休息或请假",
                date = LocalDate.of(2026, 10, day),
                actionLabel = "补记",
                action = PendingAction.EDIT_DAY,
            )
        }

        composeRule.setContent {
            WorkLedgerTheme {
                PendingItemsSheet(
                    items = manyPending,
                    onDismiss = {},
                    onAction = {},
                )
            }
        }

        val sheetNode = composeRule.onNodeWithTag("pending_items_sheet")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val sheetBounds = sheetNode.boundsInRoot
        val density = composeRule.density.density
        val screenHeightPx = 844f * density

        assertTrue(
            "PendingItemsSheet should stay half-screen (<= 56% of screen height), got height=${sheetBounds.height} / screen=$screenHeightPx",
            sheetBounds.height <= screenHeightPx * 0.56f,
        )
        assertTrue(
            "PendingItemsSheet top should sit in the lower half of screen, got top=${sheetBounds.top} / screen=$screenHeightPx",
            sheetBounds.top >= screenHeightPx * 0.40f,
        )

        composeRule.onNodeWithTag("pending_batch_toggle").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("pending_batch_select_all").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("pending_batch_confirm").assertIsDisplayed()
    }

    @Test
    fun dayDetailSheetStaysHalfScreenEvenWithLongNoteAndTimedIncome() {
        val longNote = List(12) { "这是一段较长的当日排班与加班核对备注" }.joinToString("，")
        val record = WorkDay(
            date = today,
            status = DayStatus.WORKING,
            shift = ShiftType.DAY,
            totalMinutes = 540,
            regularMinutes = 510,
            overtimeMinutes = 30,
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 19 * 60,
            breakMinutes = 60,
            note = longNote,
        )
        composeRule.setContent {
            WorkLedgerTheme {
                DayDetailSheet(
                    date = today,
                    record = record,
                    settings = UserSettings(
                        onboardingComplete = true,
                        monthlySalaryCents = 800_000,
                        standardMinutes = 510,
                    ),
                    isToday = true,
                    today = today,
                    onDismiss = {},
                    onEdit = {},
                )
            }
        }

        val sheetBounds = composeRule.onNodeWithTag("day_detail_sheet")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val screenHeightPx = 844f * composeRule.density.density
        assertTrue(
            "DayDetailSheet should stay half-screen (<= 60% of screen), got height=${sheetBounds.height} / $screenHeightPx",
            sheetBounds.height <= screenHeightPx * 0.60f,
        )
        composeRule.onNodeWithTag("day_detail_primary").assertIsDisplayed()
        composeRule.onNodeWithTag("day_detail_close").assertIsDisplayed()
    }

    @Test
    fun profileScreenShowsTemplateCountCloseoutHistoryAndCleanHeader() {
        var openedCloseout = false
        composeRule.setContent {
            WorkLedgerTheme {
                ProfileScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        incomeMode = IncomeMode.MONTHLY,
                        monthlySalaryCents = 800_000,
                    ),
                    today = today,
                    currentProfile = com.workledger.app.domain.WorkProfile(name = "我的工作"),
                    profileCount = 1,
                    onOpenSettings = {},
                    onOpenProfiles = {},
                    onOpenIncomeSettings = {},
                    onOpenIncomeAdjustments = {},
                    onOpenOvertimeSettings = {},
                    onOpenWorkSettings = {},
                    onOpenShiftTemplates = {},
                    onOpenRotation = {},
                    onOpenHolidays = {},
                    shiftTemplateCount = 3,
                    closeoutCountThisYear = 9,
                    onOpenCloseoutHistory = { openedCloseout = true },
                    yearSnapshot = ProfileYearSnapshot(
                        totalMinutes = 1682 * 60,
                        expectedPayCents = 8_820_000L,
                        recordedDays = 207,
                    ),
                    onOpenGlobalSearch = {},
                )
            }
        }

        composeRule.onNodeWithTag("profile_global_search").assertIsDisplayed()
        composeRule.onNodeWithText("¥88.2").assertIsDisplayed()
        composeRule.onNodeWithText("3 个").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_closeout_history")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue("Closeout history row should invoke callback", openedCloseout)
    }
}

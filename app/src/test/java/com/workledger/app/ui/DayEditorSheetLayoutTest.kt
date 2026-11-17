package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.material3.SheetValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.DefaultShiftTemplates
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.DayDraft
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.TimeEntryMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalMaterial3Api::class)
class DayEditorSheetLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun halfScreenKeepsSaveVisibleAndCanExpandWithoutChangingSetting() {
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(
                        onboardingComplete = true,
                        dayEditorPresentation = DayEditorPresentation.HALF,
                    ),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_day_button").assertIsDisplayed()
        val halfHeight = composeRule
            .onNodeWithTag("day_editor_sheet")
            .fetchSemanticsNode()
            .size
            .height

        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        composeRule.waitForIdle()

        val fullHeight = composeRule
            .onNodeWithTag("day_editor_sheet")
            .fetchSemanticsNode()
            .size
            .height
        composeRule.onNodeWithTag("save_day_button").assertIsDisplayed()

        assertTrue(
            "Half screen should stay compact, half=$halfHeight full=$fullHeight",
            fullHeight > halfHeight * 1.2f,
        )
    }

    @Test
    fun fullScreenSettingStartsExpandedAndCanCollapseTemporarily() {
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(
                        onboardingComplete = true,
                        dayEditorPresentation = DayEditorPresentation.FULL,
                    ),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_day_button").assertIsDisplayed()
        val fullHeight = composeRule
            .onNodeWithTag("day_editor_sheet")
            .fetchSemanticsNode()
            .size
            .height

        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        composeRule.waitForIdle()

        val halfHeight = composeRule
            .onNodeWithTag("day_editor_sheet")
            .fetchSemanticsNode()
            .size
            .height
        composeRule.onNodeWithTag("save_day_button").assertIsDisplayed()

        assertTrue(
            "Full setting should open taller and collapse temporarily, " +
                "full=$fullHeight half=$halfHeight",
            fullHeight > halfHeight * 1.2f,
        )
    }

    @Test
    fun savingStateShowsProgressLabelAndDisablesTheSaveButton() {
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(
                        onboardingComplete = true,
                        dayEditorPresentation = DayEditorPresentation.HALF,
                    ),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    isSaving = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("保存中…").assertIsDisplayed()
        composeRule.onNodeWithTag("save_day_button").assertIsNotEnabled()
    }

    @Test
    fun quickEntryFeaturesAreHiddenUntilTheirSettingsAreEnabled() {
        var settings by mutableStateOf(
            UserSettings(
                onboardingComplete = true,
                dayEditorPresentation = DayEditorPresentation.FULL,
            ),
        )
        val shiftTemplate = DefaultShiftTemplates.day
        val recordTemplate = RecordTemplate(
            id = "quick-record",
            name = "常用白班",
            totalMinutes = 480,
        )
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = null,
                    copyCandidate = null,
                    settings = settings,
                    templates = listOf(shiftTemplate),
                    recordTemplates = listOf(recordTemplate),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("record_template_save").assertDoesNotExist()
        composeRule.onNodeWithTag("record_template_quick-record").assertDoesNotExist()
        composeRule.onNodeWithTag("day_template_selector").assertDoesNotExist()

        composeRule.runOnIdle {
            settings = settings.copy(
                recordTemplatesEnabled = true,
                shiftTemplateApplyEnabled = true,
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("record_template_save")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("record_template_quick-record")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("day_template_selector")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun deleteConfirmationIsCompactCenteredAndOnlyDeletesAfterConfirm() {
        val date = LocalDate.of(2026, 10, 30)
        var deletedDate: LocalDate? = null
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = date,
                    existing = WorkDay(
                        date = date,
                        status = DayStatus.WORKING,
                        shift = ShiftType.DAY,
                        totalMinutes = 480,
                        regularMinutes = null,
                        overtimeMinutes = null,
                        startMinuteOfDay = 9 * 60,
                        endMinuteOfDay = 18 * 60,
                        breakMinutes = 60,
                        timeRoundingMinutes = 5,
                    ),
                    copyCandidate = null,
                    settings = UserSettings(onboardingComplete = true),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = { deletedDate = it },
                )
            }
        }

        composeRule.onNodeWithTag("delete_day_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val card = composeRule.onNodeWithTag("ledger_alert_dialog")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val maximumWidth = with(composeRule.density) { 320.dp.roundToPx() }
        assertTrue(
            "删除确认弹窗不应铺满整屏，实际宽度 ${card.size.width}px",
            card.size.width <= maximumWidth,
        )

        val cardCenterX = (card.boundsInRoot.left + card.boundsInRoot.right) / 2f
        listOf("删除这天的记录？", "10月30日的工时和备注会一起删除，删除后可在底部消息里撤销")
            .forEach { text ->
                val bounds = composeRule.onNodeWithText(text)
                    .assertIsDisplayed()
                    .fetchSemanticsNode()
                    .boundsInRoot
                assertEquals(
                    "弹窗文本应水平居中：$text",
                    cardCenterX,
                    (bounds.left + bounds.right) / 2f,
                    1f,
                )
            }
        assertNull(deletedDate)

        composeRule.onNodeWithTag("ledger_alert_dismiss").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("ledger_alert_dialog").assertCountEquals(0)
        assertNull(deletedDate)

        composeRule.onNodeWithTag("delete_day_button")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("ledger_alert_confirm").performClick()
        composeRule.waitForIdle()
        assertEquals(date, deletedDate)
        composeRule.onAllNodesWithTag("ledger_alert_dialog").assertCountEquals(0)
    }

    @Test
    fun clockEntryThatRoundsToZeroCannotBeSaved() {
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = WorkDay(
                        date = LocalDate.of(2026, 10, 30),
                        status = DayStatus.WORKING,
                        shift = ShiftType.DAY,
                        totalMinutes = 0,
                        regularMinutes = null,
                        overtimeMinutes = null,
                        startMinuteOfDay = 9 * 60,
                        endMinuteOfDay = 9 * 60 + 1,
                        breakMinutes = 0,
                        timeRoundingMinutes = 5,
                    ),
                    copyCandidate = null,
                    settings = UserSettings(onboardingComplete = true),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_day_button").assertIsNotEnabled()
        composeRule.onNodeWithText("扣除休息后工时需大于 0")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun expandingAndCollapsingKeepsFocusedNoteDraft() {
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(
                        onboardingComplete = true,
                        dayEditorPresentation = DayEditorPresentation.HALF,
                    ),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("day_editor_more_toggle")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("day_editor_note_input")
            .performScrollTo()
            .performTextInput("连续补记草稿")
        composeRule.onNodeWithTag("day_editor_note_input").assertIsFocused()

        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_editor_note_input")
            .assertIsFocused()
            .assertTextContains("连续补记草稿")

        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_editor_note_input")
            .assertIsFocused()
            .assertTextContains("连续补记草稿")
    }

    @Test
    fun dismissingAndReopeningSameDateStartsWithACleanDraft() {
        var visible by mutableStateOf(true)
        composeRule.setContent {
            WorkLedgerTheme {
                if (visible) {
                    DayEditorSheet(
                        date = LocalDate.of(2026, 10, 30),
                        existing = null,
                        copyCandidate = null,
                        settings = UserSettings(onboardingComplete = true),
                        templates = emptyList(),
                        plannedSlot = null,
                        isToday = true,
                        onDismiss = { visible = false },
                        onSave = {},
                        onDelete = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("hour_key_10")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("duration_display").assertTextEquals("10")
        composeRule.onNodeWithTag("day_editor_close").performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { visible = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("duration_display").assertTextEquals("8")
    }

    @Test
    fun newRecordOnOffdayDefaultsToAutomaticOvertime() {
        var saved: DayDraft? = null
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 11, 1),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(onboardingComplete = true),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = { saved = it },
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("save_day_button")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertNull(saved?.overtimeMinutes)
    }

    @Test
    fun explicitlySelectingAutomaticStillStoresAutomaticMode() {
        var saved: DayDraft? = null
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 11, 1),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(onboardingComplete = true),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = { saved = it },
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("day_editor_more_toggle")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_editor_scroll")
            .performScrollToNode(hasTestTag("day_editor_overtime_row"))
        composeRule.onNodeWithTag("day_editor_overtime_auto")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_day_button")
            .performClick()
        composeRule.waitForIdle()

        assertNull(saved?.overtimeMinutes)
    }

    @Test
    fun customOvertimeAcceptsMinutePrecision() {
        var saved: DayDraft? = null
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = LocalDate.of(2026, 10, 30),
                    existing = null,
                    copyCandidate = null,
                    settings = UserSettings(onboardingComplete = true),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = { saved = it },
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("day_editor_more_toggle")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_editor_scroll")
            .performScrollToNode(hasTestTag("day_editor_overtime_row"))
        composeRule.onNodeWithTag("day_editor_overtime_row")
            .performTouchInput { swipeLeft() }
        composeRule.onNodeWithTag("day_editor_overtime_custom")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_editor_custom_overtime_input")
            .performScrollTo()
            .performTextReplacement("1.25")
        composeRule.onNodeWithTag("save_day_button")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(75, saved?.overtimeMinutes)
    }

    @Test
    fun fixedOvertimeRateIsUsedInTheEditorIncomePreview() {
        val date = LocalDate.of(2026, 10, 30)
        composeRule.setContent {
            WorkLedgerTheme {
                DayEditorSheet(
                    date = date,
                    existing = WorkDay(
                        date = date,
                        status = DayStatus.WORKING,
                        shift = ShiftType.DAY,
                        totalMinutes = 600,
                        regularMinutes = null,
                        overtimeMinutes = 120,
                        startMinuteOfDay = 9 * 60,
                        endMinuteOfDay = 20 * 60,
                        breakMinutes = 60,
                        timeRoundingMinutes = 5,
                    ),
                    copyCandidate = null,
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 1_000,
                        standardMinutes = 480,
                        defaultTimeEntryMode = TimeEntryMode.DURATION,
                        workdayOvertimeHourlyRateCents = 2_500,
                    ),
                    templates = emptyList(),
                    plannedSlot = null,
                    isToday = true,
                    onDismiss = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

        composeRule.onNodeWithTag("editor_income")
            .performScrollTo()
            .assertTextEquals("¥130.00")
        composeRule.onNodeWithText(
            "加班 2h × ¥25/小时",
            substring = true,
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun accidentalSwipeCannotMoveEditorSheetToHidden() {
        assertFalse(shouldAcceptDayEditorSheetValue(SheetValue.Hidden))
        assertTrue(shouldAcceptDayEditorSheetValue(SheetValue.Expanded))
    }
}

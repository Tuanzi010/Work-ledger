package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.RecordTemplate
import com.workledger.app.domain.SettingsSearchId
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlobalSearchScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val record = WorkDay(
        date = LocalDate.of(2026, 10, 31),
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = 540,
        regularMinutes = 480,
        overtimeMinutes = 60,
        note = "月末加班",
    )
    private val recordTemplate = RecordTemplate(
        id = "late",
        name = "结账加班",
        note = "财务结账",
        totalMinutes = 60,
    )
    private val shiftTemplate = ShiftTemplate(
        id = "night",
        name = "夜班值班",
        shortLabel = "夜",
        colorKey = ShiftColorKey.INDIGO,
        startMinuteOfDay = 22 * 60,
        endMinuteOfDay = 7 * 60,
        breakMinutes = 60,
        timeRoundingMinutes = 5,
    )

    @Test
    fun typingShowsGroupedResultsAndRowClicksReachCallbacks() {
        var recordClicks = 0
        var settingClicks = SettingsSearchId.EXPERIMENTAL
        setContent(
            onRecordClick = { recordClicks++ },
            onSettingClick = { settingClicks = it },
        )

        composeRule.onNodeWithTag("global_search_intro").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_field").performTextInput("加班")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_record_2026-10-31")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag("global_search_record_template_late")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(1, recordClicks) }

        composeRule.onNodeWithTag("global_search_field").performTextClearance()
        composeRule.onNodeWithTag("global_search_field").performTextInput("Miuix")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_setting_experimental")
            .assertIsDisplayed()
            .performClick()
        composeRule.runOnIdle {
            assertEquals(SettingsSearchId.EXPERIMENTAL, settingClicks)
        }
    }

    @Test
    fun emptyStateAndShiftAndLicenseResultsRender() {
        setContent()

        composeRule.onNodeWithTag("global_search_field").performTextInput("不存在的内容")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_empty").assertIsDisplayed()

        composeRule.onNodeWithTag("global_search_field").performTextClearance()
        composeRule.onNodeWithTag("global_search_field").performTextInput("值班")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_shift_template_night")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("global_search_field").performTextClearance()
        composeRule.onNodeWithTag("global_search_field").performTextInput("Compose")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_license_compose")
            .performScrollTo()
            .assertIsDisplayed()
    }

    private fun setContent(
        onRecordClick: (WorkDay) -> Unit = {},
        onSettingClick: (SettingsSearchId) -> Unit = {},
    ) {
        composeRule.setContent {
            WorkLedgerTheme {
                GlobalSearchScreen(
                    records = listOf(record),
                    settings = UserSettings(
                        onboardingComplete = true,
                        recordTemplatesEnabled = true,
                        recordTemplates = listOf(recordTemplate),
                    ),
                    shiftTemplates = listOf(shiftTemplate),
                    onBack = {},
                    onRecordClick = onRecordClick,
                    onSettingClick = onSettingClick,
                    onRecordTemplateClick = {},
                    onShiftTemplateClick = {},
                    onLicenseClick = {},
                )
            }
        }
        composeRule.waitForIdle()
    }
}

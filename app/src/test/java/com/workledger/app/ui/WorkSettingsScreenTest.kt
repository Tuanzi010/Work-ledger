package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.WorkLedgerTheme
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
class WorkSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectingFullScreenPersistsImmediatelyBeforeTopBarSave() {
        var selectedForPersistence: DayEditorPresentation? = null
        composeRule.setContent {
            WorkLedgerTheme {
                WorkSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        dayEditorPresentation = DayEditorPresentation.HALF,
                    ),
                    onBack = {},
                    onDayEditorPresentationSelected = { selectedForPersistence = it },
                    onSave = { _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("editor_presentation_FULL")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(DayEditorPresentation.FULL, selectedForPersistence)
        composeRule.onNodeWithTag("editor_presentation_FULL").assertIsDisplayed()
        composeRule.onNodeWithText("默认全屏").assertIsDisplayed()
    }

    @Test
    fun reduceMotionMovedToSettingsCenter() {
        composeRule.setContent {
            WorkLedgerTheme {
                WorkSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        reduceMotion = false,
                    ),
                    onBack = {},
                    onDayEditorPresentationSelected = {},
                    onSave = { _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("reduce_motion_toggle").assertDoesNotExist()
    }

    @Test
    fun settingsTopBarCollapsesWhenThePageScrolls() {
        composeRule.setContent {
            WorkLedgerTheme {
                WorkSettingsScreen(
                    settings = UserSettings(onboardingComplete = true),
                    onBack = {},
                    onDayEditorPresentationSelected = {},
                    onSave = { _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("work_settings_screen_top_bar_subtitle")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("work_settings_screen_content")
            .performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("work_settings_screen_top_bar_subtitle")
            .assertDoesNotExist()
        composeRule.onNodeWithTag("work_settings_screen_top_bar_title")
            .assertIsDisplayed()
    }
}

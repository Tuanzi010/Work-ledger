package com.workledger.app.ui

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SetupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingPassesSelectedFullScreenIntoInitialSettings() {
        var completedPresentation: DayEditorPresentation? = null
        composeRule.setContent {
            WorkLedgerTheme {
                SetupScreen(
                    onComplete = { _, _, _, presentation ->
                        completedPresentation = presentation
                    },
                )
            }
        }

        composeRule.onNodeWithTag("editor_presentation_HALF").assertIsSelected()
        composeRule.onNodeWithTag("editor_presentation_FULL")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("editor_presentation_FULL").assertIsSelected()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithText("开始记账").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(DayEditorPresentation.FULL, completedPresentation)
    }
}

package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.DayEditorPresentation
import com.workledger.app.domain.IncomeMode
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek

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
                    dynamicColorEnabled = false,
                    onDynamicColorEnabledChange = {},
                    onComplete = { _, _, _, presentation, _, _, _, _, _, _, _ ->
                        completedPresentation = presentation
                    },
                )
            }
        }

        composeRule.onNodeWithTag("setup_app_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_presentation_HALF").assertIsSelected()
        composeRule.onNodeWithTag("editor_presentation_FULL")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("editor_presentation_FULL").assertIsSelected()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_income_step").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_income_skip").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(DayEditorPresentation.FULL, completedPresentation)
    }

    @Test
    fun onboardingCarriesIncomeModeAndAmountIntoInitialSettings() {
        var completedMode: IncomeMode? = null
        var completedHourlyRate = -1
        var completedMonthlySalary = -1
        composeRule.setContent {
            WorkLedgerTheme {
                SetupScreen(
                    dynamicColorEnabled = false,
                    onDynamicColorEnabledChange = {},
                    onComplete = { _, _, _, _, incomeMode, hourlyRate, _, monthlySalary, _, _, _ ->
                        completedMode = incomeMode
                        completedHourlyRate = hourlyRate
                        completedMonthlySalary = monthlySalary
                    },
                )
            }
        }

        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_income_mode_MONTHLY")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("setup_monthly_salary")
            .performScrollTo()
            .performTextInput("8000")
        composeRule.onNodeWithTag("setup_income_continue")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(IncomeMode.MONTHLY, completedMode)
        assertEquals(0, completedHourlyRate)
        assertEquals(800_000, completedMonthlySalary)
    }

    @Test
    fun onboardingCarriesWeeklySalaryAndWeekStartIntoInitialSettings() {
        var completedMode: IncomeMode? = null
        var completedWeeklySalary = -1
        var completedWeekStart: DayOfWeek? = null
        composeRule.setContent {
            WorkLedgerTheme {
                SetupScreen(
                    dynamicColorEnabled = false,
                    onDynamicColorEnabledChange = {},
                    onComplete = {
                            _, _, _, _, incomeMode, _, _, _, weeklySalary, weekStart, _ ->
                        completedMode = incomeMode
                        completedWeeklySalary = weeklySalary
                        completedWeekStart = weekStart
                    },
                )
            }
        }

        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_income_mode_WEEKLY")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("setup_weekly_salary")
            .performScrollTo()
            .performTextInput("2000")
        composeRule.onNodeWithTag("setup_week_start_7")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("setup_income_continue")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(IncomeMode.WEEKLY, completedMode)
        assertEquals(200_000, completedWeeklySalary)
        assertEquals(DayOfWeek.SUNDAY, completedWeekStart)
    }

    @Test
    fun onboardingCarriesDailySalaryIntoInitialSettings() {
        var completedMode: IncomeMode? = null
        var completedDailySalary = -1
        var completedMonthlySalary = -1
        composeRule.setContent {
            WorkLedgerTheme {
                SetupScreen(
                    dynamicColorEnabled = false,
                    onDynamicColorEnabledChange = {},
                    onComplete = {
                            _, _, _, _, incomeMode, _, dailySalary, monthlySalary, _, _, _ ->
                        completedMode = incomeMode
                        completedDailySalary = dailySalary
                        completedMonthlySalary = monthlySalary
                    },
                )
            }
        }

        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_income_mode_DAILY")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("setup_daily_salary")
            .performScrollTo()
            .performTextInput("300")
        composeRule.onNodeWithTag("setup_income_continue")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(IncomeMode.DAILY, completedMode)
        assertEquals(30_000, completedDailySalary)
        assertEquals(0, completedMonthlySalary)
    }
}
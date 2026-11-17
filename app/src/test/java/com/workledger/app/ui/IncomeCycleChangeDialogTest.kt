package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IncomeCycleChangeDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val baseSettings = UserSettings(
        onboardingComplete = true,
        incomeMode = IncomeMode.WEEKLY,
        hourlyRateCents = 3_000,
        weeklySalaryCents = 200_000,
        weekStartsOn = DayOfWeek.MONDAY,
    )

    private fun setScreen(
        hasHistoricalCloseouts: Boolean,
        onSave: (UserSettings) -> Unit,
    ) {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = baseSettings,
                    today = LocalDate.of(2026, 11, 18),
                    onBack = {},
                    onSave = onSave,
                    hasHistoricalCloseouts = hasHistoricalCloseouts,
                )
            }
        }
    }

    private fun changeWeekStart() {
        composeRule.onNodeWithTag("week_start_7")
            .performScrollTo()
            .performClick()
    }

    @Test
    fun changingCycleWithoutHistorySavesDirectly() {
        var saved: UserSettings? = null
        setScreen(hasHistoricalCloseouts = false, onSave = { saved = it })

        changeWeekStart()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertEquals(DayOfWeek.SUNDAY, requireNotNull(saved).weekStartsOn)
        composeRule.onNodeWithTag("ledger_alert_dialog").assertDoesNotExist()
    }

    @Test
    fun changingCycleWithHistoryShowsConfirmationFirst() {
        var saved: UserSettings? = null
        setScreen(hasHistoricalCloseouts = true, onSave = { saved = it })

        changeWeekStart()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertNull(saved)
        composeRule.onNodeWithText("周期会重新划分").assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_alert_dialog").assertIsDisplayed()
    }

    @Test
    fun cancelKeepsSettingsUnsavedAndStaysOnScreen() {
        var saved: UserSettings? = null
        setScreen(hasHistoricalCloseouts = true, onSave = { saved = it })

        changeWeekStart()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("返回修改").performClick()
        composeRule.waitForIdle()

        assertNull(saved)
        composeRule.onNodeWithTag("ledger_alert_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("income_settings_screen").assertIsDisplayed()
    }

    @Test
    fun confirmSavesNewCycleBoundary() {
        var saved: UserSettings? = null
        setScreen(hasHistoricalCloseouts = true, onSave = { saved = it })

        changeWeekStart()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("仍然保存").performClick()
        composeRule.waitForIdle()

        assertEquals(DayOfWeek.SUNDAY, requireNotNull(saved).weekStartsOn)
        composeRule.onNodeWithTag("ledger_alert_dialog").assertDoesNotExist()
    }

    @Test
    fun unchangedCycleDoesNotPromptEvenWithHistory() {
        var saved: UserSettings? = null
        setScreen(hasHistoricalCloseouts = true, onSave = { saved = it })

        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertEquals(DayOfWeek.MONDAY, requireNotNull(saved).weekStartsOn)
        composeRule.onNodeWithTag("ledger_alert_dialog").assertDoesNotExist()
    }

    @Test
    fun monthlyStartDayChangeAlsoPrompts() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = baseSettings.copy(
                        incomeMode = IncomeMode.MONTHLY,
                        payCycleStartDay = 1,
                        payCycleEndDay = 31,
                    ),
                    today = LocalDate.of(2026, 11, 18),
                    onBack = {},
                    onSave = { saved = it },
                    hasHistoricalCloseouts = true,
                )
            }
        }

        composeRule.onNodeWithTag("pay_cycle_start_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("pay_cycle_start_input").performTextInput("15")
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertNull(saved)
        composeRule.onNodeWithText("周期会重新划分").assertIsDisplayed()
    }
}

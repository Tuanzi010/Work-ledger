package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** v1.2.8 收入设置页的分班次工价区块。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplitShiftRatesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        settings: UserSettings = UserSettings(
            onboardingComplete = true,
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 2_500,
        ),
        onSave: (UserSettings) -> Unit = {},
    ) {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = settings,
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = onSave,
                )
            }
        }
    }

    @Test
    fun hourlyModeShowsSwitchButHidesInputsWhenOff() {
        render()

        composeRule.onNodeWithTag("split_shift_rates_row")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("split_shift_rates_switch", useUnmergedTree = true)
            .assertExists()
        composeRule.onNodeWithTag("day_shift_rate_input").assertDoesNotExist()
        composeRule.onNodeWithTag("night_shift_rate_input").assertDoesNotExist()
    }

    @Test
    fun turningSwitchOnRevealsBothInputs() {
        render()

        composeRule.onNodeWithTag("split_shift_rates_row")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithTag("day_shift_rate_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("night_shift_rate_input")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun enteredShiftRatesAreSaved() {
        var saved: UserSettings? = null
        render(onSave = { saved = it })

        composeRule.onNodeWithTag("split_shift_rates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("day_shift_rate_input")
            .performScrollTo()
            .performTextInput("30")
        composeRule.onNodeWithTag("night_shift_rate_input")
            .performScrollTo()
            .performTextInput("35")
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertTrue(updated.splitShiftRatesEnabled)
        assertEquals(3_000, updated.dayShiftHourlyRateCents)
        assertEquals(3_500, updated.nightShiftHourlyRateCents)
        assertEquals(2_500, updated.hourlyRateCents)
    }

    @Test
    fun blankShiftRatesSaveAsZeroAndKeepSwitchState() {
        var saved: UserSettings? = null
        render(onSave = { saved = it })

        composeRule.onNodeWithTag("split_shift_rates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertTrue(updated.splitShiftRatesEnabled)
        assertEquals(0, updated.dayShiftHourlyRateCents)
        assertEquals(0, updated.nightShiftHourlyRateCents)
    }

    @Test
    fun switchOffSavesDisabledEvenWhenRatesExist() {
        var saved: UserSettings? = null
        render(
            settings = UserSettings(
                onboardingComplete = true,
                incomeMode = IncomeMode.HOURLY,
                hourlyRateCents = 2_500,
                splitShiftRatesEnabled = false,
                dayShiftHourlyRateCents = 3_000,
                nightShiftHourlyRateCents = 3_500,
            ),
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertFalse(updated.splitShiftRatesEnabled)
        // 关闭开关不清空已存工价，只是不参与计算
        assertEquals(3_000, updated.dayShiftHourlyRateCents)
        assertEquals(3_500, updated.nightShiftHourlyRateCents)
    }

    @Test
    fun invalidShiftRateDisablesSave() {
        render()

        composeRule.onNodeWithTag("split_shift_rates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("day_shift_rate_input")
            .performScrollTo()
            .performTextInput("abc")

        composeRule.onNodeWithTag("save_income_settings").assertIsNotEnabled()
    }

    @Test
    fun nonHourlyModesHideTheWholeBlock() {
        render(
            settings = UserSettings(
                onboardingComplete = true,
                incomeMode = IncomeMode.MONTHLY,
                monthlySalaryCents = 500_000,
            ),
        )

        composeRule.onNodeWithTag("split_shift_rates_row").assertDoesNotExist()
    }

    @Test
    fun switchingFromHourlyToDailyHidesTheBlock() {
        render()

        composeRule.onNodeWithTag("split_shift_rates_row")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("income_mode_DAILY")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithTag("split_shift_rates_row").assertDoesNotExist()
    }

    @Test
    fun clearingAnExistingShiftRateFallsBackToZero() {
        var saved: UserSettings? = null
        render(
            settings = UserSettings(
                onboardingComplete = true,
                incomeMode = IncomeMode.HOURLY,
                hourlyRateCents = 2_500,
                splitShiftRatesEnabled = true,
                dayShiftHourlyRateCents = 3_000,
                nightShiftHourlyRateCents = 3_500,
            ),
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("day_shift_rate_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertEquals(0, updated.dayShiftHourlyRateCents)
        assertEquals(3_500, updated.nightShiftHourlyRateCents)
    }
}

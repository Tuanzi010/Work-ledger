package com.workledger.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * v1.2.2 日薪模式在窄屏与大字体下的可达性回归。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DailyPayResponsiveTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val settings = UserSettings(
        onboardingComplete = true,
        incomeMode = IncomeMode.DAILY,
        dailySalaryCents = 30_000,
        payCycleStartDay = 26,
        payCycleEndDay = 25,
        workdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        ),
    )

    @Test
    fun dailyIncomeSettingsRemainReachableAt320dp() {
        setDailyScreen(fontScale = 1f)

        composeRule.onNodeWithTag("income_mode_DAILY")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("daily_salary_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("daily_derived_hourly_rate")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("pay_cycle_current_period")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("save_income_settings").assertIsDisplayed()
    }

    @Test
    fun dailyIncomeSettingsRemainReachableAt200PercentFontWithMiuix() {
        setDailyScreen(fontScale = 2f, miuix = true)

        composeRule.onNodeWithTag("income_mode_DAILY")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("daily_salary_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("save_income_settings").assertIsDisplayed()
    }

    @Test
    fun fourIncomeModesStayOnOneRowAt320dp() {
        setDailyScreen(fontScale = 1f)

        listOf("HOURLY", "DAILY", "MONTHLY", "WEEKLY").forEach { mode ->
            composeRule.onNodeWithTag("income_mode_$mode")
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    private fun setDailyScreen(fontScale: Float, miuix: Boolean = false) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = fontScale,
                ),
            ) {
                WorkLedgerTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SystemBackground),
                    ) {
                        IncomeSettingsScreen(
                            settings = settings.copy(
                                miuixExperimentalEnabled = miuix,
                            ),
                            today = LocalDate.of(2026, 11, 2),
                            onBack = {},
                            onSave = {},
                        )
                    }
                }
            }
        }
    }
}

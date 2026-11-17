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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WeeklyPayResponsiveTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val settings = UserSettings(
        onboardingComplete = true,
        incomeMode = IncomeMode.WEEKLY,
        weeklySalaryCents = 250_000,
        weekStartsOn = DayOfWeek.MONDAY,
        workdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        ),
    )

    @Test
    fun weeklyIncomeSettingsRemainReachableAt320dp() {
        setWeeklyScreen(fontScale = 1f)

        composeRule.onNodeWithTag("weekly_salary_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("week_start_7")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("weekly_planned_days")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("save_income_settings").assertIsDisplayed()
    }

    @Test
    fun weeklyIncomeSettingsRemainReachableAt200PercentFontWithMiuix() {
        setWeeklyScreen(fontScale = 2f, miuix = true)

        composeRule.onNodeWithTag("weekly_salary_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("weekly_planned_days")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("save_income_settings").assertIsDisplayed()
    }

    private fun setWeeklyScreen(fontScale: Float, miuix: Boolean = false) {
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

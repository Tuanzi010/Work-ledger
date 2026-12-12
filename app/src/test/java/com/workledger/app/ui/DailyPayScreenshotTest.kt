package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v1.2.2 日薪模式的视觉回归：收入设置日薪表单、首次引导日薪步骤。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DailyPayScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 11, 17)

    private fun setScreen(content: @Composable () -> Unit) {
        composeRule.setContent {
            WorkLedgerTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SystemBackground),
                ) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun capturesIncomeSettingsInDailyModeMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            onboardingComplete = true,
            incomeMode = IncomeMode.DAILY,
            hourlyRateCents = 3_000,
            dailySalaryCents = 30_000,
            monthlySalaryCents = 500_000,
            weeklySalaryCents = 200_000,
            payCycleStartDay = 26,
            payCycleEndDay = 25,
        )

        setScreen {
            key(miuixEnabled) {
                IncomeSettingsScreen(
                    settings = settings.copy(
                        miuixExperimentalEnabled = miuixEnabled,
                    ),
                    today = today,
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("daily_salary_input").performScrollTo()
        capture("ledger-v122-income-daily-off.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily_salary_input").performScrollTo()
        capture("ledger-v122-income-daily-on.png")
    }

    @Test
    fun capturesIncomeModeSelectorWithFourModes() {
        setScreen {
            IncomeSettingsScreen(
                settings = UserSettings(
                    onboardingComplete = true,
                    incomeMode = IncomeMode.DAILY,
                    dailySalaryCents = 30_000,
                ),
                today = today,
                onBack = {},
                onSave = {},
            )
        }
        composeRule.onNodeWithTag("income_mode_DAILY").performScrollTo()
        capture("ledger-v122-income-mode-selector.png")
    }

    @Test
    fun capturesSetupDailySalaryStep() {
        setScreen {
            SetupScreen(
                dynamicColorEnabled = false,
                onDynamicColorEnabledChange = {},
                onComplete = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
            )
        }
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        composeRule.onNodeWithTag("setup_income_mode_DAILY")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("setup_income_step").assertIsDisplayed()
        capture("ledger-v122-setup-income-modes.png")
    }

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        val decorView = composeRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(bitmap))
        }
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}

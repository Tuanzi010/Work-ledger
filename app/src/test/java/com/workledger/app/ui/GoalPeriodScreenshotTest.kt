package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.UserSettings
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GoalPeriodScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun capturesPayCycleGoalSelection() {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 3_000,
                        monthlyIncomeTargetCents = 500_000,
                        monthlyTargetMinutes = 9_600,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("goal_period_PAY_CYCLE")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        capture("ledger-v116-goal-period.png")
    }

    private fun capture(fileName: String) {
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

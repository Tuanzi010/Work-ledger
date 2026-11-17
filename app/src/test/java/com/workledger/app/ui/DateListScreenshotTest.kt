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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.PayCycle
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
import org.robolectric.shadows.ShadowDialog

/**
 * v1.2.1 指定日期补贴的视觉回归：表单、多选月历、Miuix 开关前后。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DateListScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 11, 17)
    private val cycle = PayCycle.explicitRange(
        startMonth = java.time.YearMonth.of(2026, 11),
        start = LocalDate.of(2026, 11, 1),
        end = LocalDate.of(2026, 11, 30),
    )

    private fun rule(
        dates: List<LocalDate>,
        repeatMonthly: Boolean = false,
    ) = CustomIncomeRule(
        id = "night-dates",
        name = "夜班补贴",
        type = IncomeAdjustmentType.ALLOWANCE,
        amountCents = 3_000,
        cadence = CustomIncomeCadence.DATE_LIST,
        dates = dates,
        repeatMonthly = repeatMonthly,
    )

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
    fun capturesIncomeSettingsWithDateRuleMiuixOffAndOn() {
        var miuixEnabled by mutableStateOf(false)
        val settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 3_000,
            customIncomeRules = listOf(
                rule(
                    dates = listOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 7),
                        LocalDate.of(2026, 11, 9),
                        LocalDate.of(2026, 11, 25),
                    ),
                ),
            ),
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

        composeRule.onNodeWithTag("custom_income_rule_add").performScrollTo()
        capture("ledger-v121-income-date-rule-off.png")

        composeRule.runOnIdle { miuixEnabled = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_income_rule_add").performScrollTo()
        capture("ledger-v121-income-date-rule-on.png")
    }

    @Test
    fun capturesDateMultiPicker() {
        setScreen {
            LedgerDateMultiPickerDialog(
                cycle = cycle,
                initialDates = setOf(
                    LocalDate.of(2026, 11, 1),
                    LocalDate.of(2026, 11, 7),
                    LocalDate.of(2026, 11, 9),
                    LocalDate.of(2026, 11, 25),
                ),
                repeatMonthly = false,
                today = today,
                dailyAmountCents = 3_000,
                onDismiss = {},
                onConfirm = {},
            )
        }
        captureLatestDialog("ledger-v121-date-multi-picker.png")
    }

    @Test
    fun capturesRuleFormWithRepeatMonthly() {
        setScreen {
            CustomIncomeRuleForm(
                initial = rule(
                    dates = listOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 7),
                    ),
                    repeatMonthly = true,
                ),
                cycle = cycle,
                today = today,
                onDismiss = {},
                onConfirm = {},
            )
        }
        composeRule.onNodeWithTag("custom_income_rule_dates").performScrollTo()
        capture("ledger-v121-date-rule-form-repeat.png")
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

    private fun captureLatestDialog(fileName: String) {
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val dialog = requireNotNull(ShadowDialog.getLatestDialog())
        val decorView = requireNotNull(dialog.window).decorView
        val bitmap = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(bitmap))
        }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }
}

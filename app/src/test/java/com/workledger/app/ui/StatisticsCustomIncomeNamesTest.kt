package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.workledger.app.domain.CloseoutCheckResult
import com.workledger.app.domain.CloseoutScreenState
import com.workledger.app.domain.CloseoutUiState
import com.workledger.app.domain.CycleForecast
import com.workledger.app.domain.PayCycle
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatisticsCustomIncomeNamesTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun closeoutPreviewKeepsEachCustomIncomeNameVisible() {
        val cycle = PayCycle.forMonth(YearMonth.of(2026, 11), 1, 30)
        val lines = listOf(
            PayrollSettlementLine(
                label = "基本工资",
                amountCents = 80_000,
                detail = "160 小时",
                category = PayrollSettlementLineCategory.REGULAR,
            ),
            PayrollSettlementLine(
                label = "夜班补贴",
                amountCents = 5_000,
                detail = "每个工资周期",
                category = PayrollSettlementLineCategory.ALLOWANCE,
            ),
            PayrollSettlementLine(
                label = "外勤餐补",
                amountCents = 2_000,
                detail = "按出勤日",
                category = PayrollSettlementLineCategory.ALLOWANCE,
            ),
            PayrollSettlementLine(
                label = "储物柜扣款",
                amountCents = 1_200,
                detail = "每个工资周期",
                category = PayrollSettlementLineCategory.DEDUCTION,
            ),
        )
        val state = CloseoutScreenState(
            cycle = cycle,
            forecast = CycleForecast(
                cycle = cycle,
                hasIncome = true,
                recordedPayCents = 85_800,
                projectedPayCents = 85_800,
                recordedMinutes = 9_600,
                remainingPlannedDays = 0,
                remainingPlannedMinutes = 0,
            ),
            check = CloseoutCheckResult(
                items = emptyList(),
                blockers = 0,
                warnings = 0,
                fingerprint = "preview",
            ),
            snapshot = null,
            uiState = CloseoutUiState.READY,
            previewLines = lines,
        )

        composeRule.setContent {
            WorkLedgerTheme {
                CycleCloseoutScreen(
                    screen = state,
                    onBack = {},
                    onOpenIncome = {},
                    onOpenPending = {},
                    onOpenDay = {},
                    onConfirm = {},
                    onReopen = {},
                    onRecordActual = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("closeout_lines_toggle")
            .performClick()
        composeRule.onNodeWithText("夜班补贴").assertIsDisplayed()
        composeRule.onNodeWithText("外勤餐补").assertIsDisplayed()
        composeRule.onNodeWithText("储物柜扣款").assertIsDisplayed()
        composeRule.onNodeWithText("-¥12.00").assertTextEquals("-¥12.00")
        capture("ledger-v110-closeout-lines.png")
    }

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val decorView = composeRule.activity.window.decorView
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

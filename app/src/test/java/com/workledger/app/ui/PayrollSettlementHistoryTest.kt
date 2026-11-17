package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.workledger.app.domain.PayrollSettlement
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PayrollSettlementHistoryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun historyShowsPaidAndPendingSettlements() {
        composeRule.setContent {
            WorkLedgerTheme {
                PayrollSettlementHistoryCard(
                    settlements = listOf(
                        PayrollSettlement(
                            cycleStart = LocalDate.of(2026, 10, 1),
                            cycleEnd = LocalDate.of(2026, 10, 31),
                            expectedPayCents = 100_000,
                            actualPayCents = 99_000,
                            paidDate = LocalDate.of(2026, 11, 5),
                        ),
                        PayrollSettlement(
                            cycleStart = LocalDate.of(2026, 11, 1),
                            cycleEnd = LocalDate.of(2026, 11, 30),
                            expectedPayCents = 120_000,
                        ),
                    ),
                    year = 2026,
                )
            }
        }

        composeRule.onNodeWithTag("payroll_history_card").assertIsDisplayed()
        composeRule.onNodeWithText("2026 年结算记录").assertIsDisplayed()
        composeRule.onNodeWithText("已结算 2 个 · 已发 1 个").assertIsDisplayed()
        composeRule.onNodeWithTag("payroll_history_summary").assertIsDisplayed()
    }

    @Test
    fun historyExpandsWhenMoreThanThreeRowsExist() {
        val settlements = (1..4).map { month ->
            PayrollSettlement(
                cycleStart = LocalDate.of(2026, month, 1),
                cycleEnd = LocalDate.of(2026, month, 28),
                expectedPayCents = 100_000L + month,
            )
        }
        composeRule.setContent {
            WorkLedgerTheme {
                PayrollSettlementHistoryCard(
                    settlements = settlements,
                    year = 2026,
                )
            }
        }

        composeRule.onNodeWithTag("payroll_history_toggle").performClick()
        composeRule.onNodeWithText("收起").assertIsDisplayed()
    }
}

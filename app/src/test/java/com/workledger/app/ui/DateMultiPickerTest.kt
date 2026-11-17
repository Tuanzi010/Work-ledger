package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.workledger.app.domain.PayCycle
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DateMultiPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 11, 17)

    private fun monthlyCycle(
        start: LocalDate = LocalDate.of(2026, 11, 1),
        end: LocalDate = LocalDate.of(2026, 11, 30),
    ) = PayCycle.explicitRange(
        startMonth = java.time.YearMonth.from(start),
        start = start,
        end = end,
    )

    @Test
    fun februaryHasNoThirtyOrThirtyOneCell() {
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerDateMultiPickerDialog(
                    cycle = monthlyCycle(
                        start = LocalDate.of(2027, 2, 1),
                        end = LocalDate.of(2027, 2, 28),
                    ),
                    initialDates = emptySet(),
                    repeatMonthly = false,
                    today = today,
                    dailyAmountCents = 3_000,
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("date_multi_cell_2027-02-28").assertIsDisplayed()
        composeRule.onNodeWithTag("date_multi_cell_2027-02-29").assertDoesNotExist()
        composeRule.onNodeWithTag("date_multi_cell_2027-02-30").assertDoesNotExist()
        composeRule.onNodeWithTag("date_multi_cell_2027-02-31").assertDoesNotExist()
    }

    @Test
    fun crossMonthCycleRendersBothMonthsAndBlocksOutsideDays() {
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerDateMultiPickerDialog(
                    cycle = monthlyCycle(
                        start = LocalDate.of(2026, 10, 26),
                        end = LocalDate.of(2026, 11, 25),
                    ),
                    initialDates = emptySet(),
                    repeatMonthly = false,
                    today = today,
                    dailyAmountCents = 3_000,
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("date_multi_cell_2026-10-26").assertIsDisplayed()
        // 第二个月在滚动容器里，验证「已渲染」而不是「首屏可见」。
        composeRule.onNodeWithTag("date_multi_cell_2026-11-25").assertExists()
        // 周期外：10/25 在起点之前，11/26 在终点之后。
        composeRule.onNodeWithTag("date_multi_cell_2026-10-25").assertDoesNotExist()
        composeRule.onNodeWithTag("date_multi_cell_2026-11-26").assertDoesNotExist()
    }

    @Test
    fun togglingCellsUpdatesSelectionAndPreview() {
        var confirmed: Set<LocalDate>? = null
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerDateMultiPickerDialog(
                    cycle = monthlyCycle(),
                    initialDates = setOf(LocalDate.of(2026, 11, 1)),
                    repeatMonthly = false,
                    today = today,
                    dailyAmountCents = 3_000,
                    onDismiss = {},
                    onConfirm = { confirmed = it },
                )
            }
        }

        composeRule.onNodeWithTag("date_multi_cell_2026-11-20").performClick()
        composeRule.onNodeWithTag("date_multi_cell_2026-11-25").performClick()
        // 取消已选中的 1 号。
        composeRule.onNodeWithTag("date_multi_cell_2026-11-01").performClick()
        composeRule.onNodeWithTag("date_multi_confirm").performClick()
        composeRule.waitForIdle()

        assertEquals(
            setOf(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 25)),
            confirmed,
        )
    }

    @Test
    fun clearButtonRemovesEverySelection() {
        var confirmed: Set<LocalDate>? = null
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerDateMultiPickerDialog(
                    cycle = monthlyCycle(),
                    initialDates = setOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 7),
                    ),
                    repeatMonthly = false,
                    today = today,
                    dailyAmountCents = 3_000,
                    onDismiss = {},
                    onConfirm = { confirmed = it },
                )
            }
        }

        composeRule.onNodeWithTag("date_multi_clear").performClick()
        // 清空后没有选中项，确认按钮不可用，因此不会再回调。
        composeRule.onNodeWithTag("date_multi_confirm").assertIsNotEnabled()
        assertEquals(null, confirmed)
    }

    @Test
    fun previewSplitsArrivedAndPendingAmounts() {
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerDateMultiPickerDialog(
                    cycle = monthlyCycle(),
                    initialDates = setOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 7),
                        LocalDate.of(2026, 11, 25),
                    ),
                    repeatMonthly = false,
                    today = today,
                    dailyAmountCents = 3_000,
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("date_multi_arrived").assertIsDisplayed()
        composeRule.onNodeWithTag("date_multi_pending").assertIsDisplayed()
        composeRule.onNodeWithText("未来 1 天 → 待到账 ¥30.00").assertExists()
    }

    @Test
    fun repeatMonthlyShowsMonthlyWordingInsteadOfAmountPreview() {
        composeRule.setContent {
            WorkLedgerTheme {
                LedgerDateMultiPickerDialog(
                    cycle = monthlyCycle(),
                    initialDates = setOf(
                        LocalDate.of(2026, 11, 1),
                        LocalDate.of(2026, 11, 7),
                    ),
                    repeatMonthly = true,
                    today = today,
                    dailyAmountCents = 3_000,
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeRule.onNodeWithText("每月 1/7 号生效").assertExists()
        composeRule.onNodeWithTag("date_multi_arrived").assertDoesNotExist()
    }
}

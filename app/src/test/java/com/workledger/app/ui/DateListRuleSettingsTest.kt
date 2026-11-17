package com.workledger.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.CustomIncomeCadence
import com.workledger.app.domain.CustomIncomeRule
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.PayCycle
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 指定日期规则的设置表单回归。
 *
 * 直接渲染 [CustomIncomeRuleForm]：Compose 的 Dialog 窗口在 Robolectric 下
 * 对文本输入会陷入无限重组，抽出表单后既能测到真实逻辑，也不受该限制。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DateListRuleSettingsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 11, 17)
    private val cycle = PayCycle.explicitRange(
        startMonth = java.time.YearMonth.of(2026, 11),
        start = LocalDate.of(2026, 11, 1),
        end = LocalDate.of(2026, 11, 30),
    )

    private fun rule(
        cadence: CustomIncomeCadence = CustomIncomeCadence.DATE_LIST,
        dates: List<LocalDate> = emptyList(),
        repeatMonthly: Boolean = false,
    ) = CustomIncomeRule(
        id = "night-dates",
        name = "夜班补贴",
        type = IncomeAdjustmentType.ALLOWANCE,
        amountCents = 3_000,
        cadence = cadence,
        dates = dates,
        repeatMonthly = repeatMonthly,
    )

    private fun renderForm(
        initial: CustomIncomeRule?,
        onConfirm: (CustomIncomeRule) -> Unit = {},
    ) {
        composeRule.setContent {
            WorkLedgerTheme {
                Surface(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    CustomIncomeRuleForm(
                        initial = initial,
                        cycle = cycle,
                        today = today,
                        onDismiss = {},
                        onConfirm = onConfirm,
                    )
                }
            }
        }
    }

    @Test
    fun dateListRuleWithoutDatesCannotBeSaved() {
        renderForm(initial = rule())

        composeRule.onNodeWithTag("custom_income_rule_dates")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("custom_income_rule_save")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun pickedDatesAreSavedInAscendingOrder() {
        var confirmed: CustomIncomeRule? = null
        renderForm(initial = rule(), onConfirm = { confirmed = it })

        composeRule.onNodeWithTag("custom_income_rule_dates")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("date_multi_cell_2026-11-09").performClick()
        composeRule.onNodeWithTag("date_multi_cell_2026-11-01").performClick()
        composeRule.onNodeWithTag("date_multi_cell_2026-11-07").performClick()
        composeRule.onNodeWithTag("date_multi_confirm").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("custom_income_rule_save")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val saved = requireNotNull(confirmed)
        assertEquals(CustomIncomeCadence.DATE_LIST, saved.cadence)
        assertEquals(
            listOf(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 7),
                LocalDate.of(2026, 11, 9),
            ),
            saved.dates,
        )
        assertFalse(saved.repeatMonthly)
        assertEquals(3_000, saved.amountCents)
    }

    @Test
    fun repeatMonthlyToggleIsPersisted() {
        var confirmed: CustomIncomeRule? = null
        renderForm(
            initial = rule(dates = listOf(LocalDate.of(2026, 11, 1))),
            onConfirm = { confirmed = it },
        )

        composeRule.onNodeWithTag("custom_income_rule_repeat")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("custom_income_rule_save")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertTrue(requireNotNull(confirmed).repeatMonthly)
    }

    @Test
    fun switchingCadenceAwayFromDateListClearsDatesAndRepeatFlag() {
        var confirmed: CustomIncomeRule? = null
        renderForm(
            initial = rule(
                dates = listOf(LocalDate.of(2026, 11, 1)),
                repeatMonthly = true,
            ),
            onConfirm = { confirmed = it },
        )

        composeRule.onNodeWithTag("custom_income_cadence_PAY_CYCLE")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("custom_income_rule_save")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val saved = requireNotNull(confirmed)
        assertEquals(CustomIncomeCadence.PAY_CYCLE, saved.cadence)
        assertTrue(saved.dates.isEmpty())
        assertFalse(saved.repeatMonthly)
    }

    @Test
    fun cadenceGridShowsAllFourOptions() {
        renderForm(initial = null)

        CustomIncomeCadence.entries.forEach { option ->
            composeRule.onNodeWithTag("custom_income_cadence_${option.name}")
                .performScrollTo()
                .assertIsDisplayed()
        }
    }
}

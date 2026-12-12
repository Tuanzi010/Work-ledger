package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.GoalPeriodMode
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.HolidayPaySettings
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.LocalDate
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IncomeSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun weeklyModeSavesSalaryAndWeekStartWithoutLosingOtherIncomeModes() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        incomeMode = IncomeMode.WEEKLY,
                        hourlyRateCents = 3_000,
                        monthlySalaryCents = 500_000,
                        weeklySalaryCents = 200_000,
                        weekStartsOn = DayOfWeek.MONDAY,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                )
            }
        }

        composeRule.onNodeWithTag("weekly_salary_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("weekly_salary_input")
            .performTextInput("2500")
        composeRule.onNodeWithTag("week_start_7")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("从每周日开始，固定 7 天").assertExists()
        composeRule.onNodeWithTag("weekly_planned_days").assertIsDisplayed()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertEquals(IncomeMode.WEEKLY, updated.incomeMode)
        assertEquals(250_000, updated.weeklySalaryCents)
        assertEquals(DayOfWeek.SUNDAY, updated.weekStartsOn)
        assertEquals(3_000, updated.hourlyRateCents)
        assertEquals(500_000, updated.monthlySalaryCents)
    }

    @Test
    fun goalPeriodSelectionIsSavedWithIncomeSettings() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 3_000,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                )
            }
        }

        composeRule.onNodeWithTag("goal_period_PAY_CYCLE")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertEquals(
            GoalPeriodMode.PAY_CYCLE,
            requireNotNull(saved).goalPeriodMode,
        )
    }

    @Test
    fun overtimePayIsReadOnlyOnIncomePageAndKeepsSavedValues() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 3_000,
                        workdayOvertimeMultiplierBp = 150,
                        offdayOvertimeMultiplierBp = 200,
                        workdayOvertimeHourlyRateCents = 2_500,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                )
            }
        }

        // 加班工资已整体移到「加班」页，收入页不再出现任何编辑入口。
        composeRule.onNodeWithTag("income_overtime_workday_summary")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("income_overtime_offday_summary")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("income_overtime_moved_hint")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("workday_multiplier_150").assertDoesNotExist()
        composeRule.onNodeWithTag("workday_multiplier_custom").assertDoesNotExist()
        composeRule.onNodeWithTag("workday_multiplier_fixed_hourly_rate").assertDoesNotExist()
        composeRule.onNodeWithTag("offday_multiplier_200").assertDoesNotExist()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertNotNull(saved)
        val updated = requireNotNull(saved)
        assertEquals(3_000, updated.hourlyRateCents)
        // 收入页保存不能改写任何加班工资字段。
        assertEquals(2_500, updated.workdayOvertimeHourlyRateCents)
        assertEquals(0, updated.offdayOvertimeHourlyRateCents)
        assertEquals(150, updated.workdayOvertimeMultiplierBp)
        assertEquals(200, updated.offdayOvertimeMultiplierBp)
    }

    @Test
    fun holidayPayDateDialogAddsDatesAndSavesCustomMultiplier() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 3_000,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_enabled_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_multiplier_input")
            .performScrollTo()
        composeRule.onNodeWithTag("holiday_pay_multiplier_input")
            .performTextClearance()
        composeRule.onNodeWithTag("holiday_pay_multiplier_input")
            .performTextInput("4.5")
        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_2026-01-01")
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_confirm")
            .performClick()
        composeRule.onNodeWithTag("save_income_settings")
            .performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertEquals(450, updated.holidayPay.multiplierBp)
        assertTrue(updated.holidayPay.enabled)
        assertTrue(LocalDate.of(2026, 1, 1) in updated.holidayPay.dates)
    }

    @Test
    fun cancellingHolidayDateDialogDoesNotChangeSavedDates() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(
                            enabled = true,
                            multiplierBp = 300,
                        ),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_2026-01-01")
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_cancel")
            .performClick()
        composeRule.onNodeWithTag("save_income_settings")
            .performClick()
        composeRule.waitForIdle()

        assertTrue(requireNotNull(saved).holidayPay.dates.isEmpty())
    }

    @Test
    fun holidayDateDialogSelectsWholeGroupAndSavesAllDates() {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 1, 3)
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 3_000,
                        holidayPay = HolidayPaySettings(enabled = true),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                    holidayCatalog = HolidayCatalog(
                        listOf(
                            ChinaHoliday(
                                name = "测试节日",
                                start = start,
                                end = end,
                            ),
                        ),
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_group_$start")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_confirm").performClick()
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        assertEquals(
            setOf(start, start.plusDays(1), end),
            requireNotNull(saved).holidayPay.dates,
        )
    }

    @Test
    fun holidayDateDialogLabelsMonthsWhenHolidayCrossesBoundary() {
        val start = LocalDate.of(2026, 1, 30)
        val end = LocalDate.of(2026, 2, 2)
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        hourlyRateCents = 3_000,
                        holidayPay = HolidayPaySettings(enabled = true),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                    holidayCatalog = HolidayCatalog(
                        listOf(ChinaHoliday(name = "跨月节日", start = start, end = end)),
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_month_${start}_1")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_month_${start}_2")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_date_2026-02-01")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun invalidHolidayMultiplierDisablesSaveWhenHolidayPayIsEnabled() {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(
                            enabled = true,
                            multiplierBp = 300,
                        ),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_multiplier_input")
            .performScrollTo()
        composeRule.onNodeWithTag("holiday_pay_multiplier_input")
            .performTextClearance()
        composeRule.onNodeWithTag("holiday_pay_multiplier_input")
            .performTextInput("10.1")
        composeRule.onNodeWithTag("save_income_settings")
            .assertIsNotEnabled()
    }

    @Test
    fun holidayDatePickerStopsAt750Dates() {
        val start = LocalDate.of(2024, 1, 1)
        val firstRangeEnd = start.plusDays(749)
        val extraDate = LocalDate.of(2026, 10, 1)
        val catalog = HolidayCatalog(
            listOf(
                ChinaHoliday(
                    name = "额外假日",
                    start = extraDate,
                    end = extraDate,
                ),
            ),
        )
        val initialDates = (0L until 750L)
            .map { start.plusDays(it) }
            .toSet()

        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(
                            enabled = true,
                            dates = initialDates,
                        ),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                    holidayCatalog = catalog,
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_$extraDate")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithTag("holiday_pay_date_limit_error")
            .assertIsDisplayed()
        val currentYearCount = initialDates.count { it.year == 2026 }
        composeRule.onNodeWithText(
            "今年 $currentYearCount 天 · 累计 750 / 750 天",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("已达到 750 天上限").assertIsDisplayed()
    }

    @Test
    fun holidayDatePickerDisablesConfirmationWhenLegacySelectionExceedsLimit() {
        val start = LocalDate.of(2024, 1, 1)
        val extraDate = LocalDate.of(2026, 10, 1)
        val catalog = HolidayCatalog(
            listOf(
                ChinaHoliday(
                    name = "额外假日",
                    start = extraDate,
                    end = extraDate,
                ),
            ),
        )
        val initialDates = (0L..750L)
            .map { start.plusDays(it) }
            .toSet()

        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(
                            enabled = true,
                            dates = initialDates,
                        ),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                    holidayCatalog = catalog,
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()

        val currentYearCount = initialDates.count { it.year == 2026 }
        composeRule.onNodeWithText(
            "今年 $currentYearCount 天 · 累计 751 / 750 天",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_date_confirm")
            .assertIsNotEnabled()
        composeRule.onNodeWithText("最多选择 750 天，请取消部分日期")
            .assertIsDisplayed()
    }

    @Test
    fun holidayDatePickerOnlyShowsCurrentYear() {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(enabled = true),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                    holidayCatalog = HolidayCatalog(
                        listOf(
                            ChinaHoliday(
                                name = "去年节日",
                                start = LocalDate.of(2025, 10, 1),
                                end = LocalDate.of(2025, 10, 2),
                            ),
                            ChinaHoliday(
                                name = "今年节日",
                                start = LocalDate.of(2026, 10, 1),
                                end = LocalDate.of(2026, 10, 2),
                            ),
                        ),
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("选择 2026 年节假日日期").assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_date_2026-10-01").assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_date_2025-10-01")
            .assertDoesNotExist()
    }

    @Test
    fun holidayDatePickerClearOnlyRemovesCurrentYearDates() {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(
                            enabled = true,
                            dates = setOf(
                                LocalDate.of(2025, 10, 1),
                                LocalDate.of(2026, 10, 1),
                            ),
                        ),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                    holidayCatalog = HolidayCatalog(
                        listOf(
                            ChinaHoliday(
                                name = "今年节日",
                                start = LocalDate.of(2026, 10, 1),
                                end = LocalDate.of(2026, 10, 2),
                            ),
                        ),
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("今年 1 天 · 累计 2 / 750 天").assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_clear_dates").performClick()
        composeRule.onNodeWithText("今年 0 天 · 累计 1 / 750 天").assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_date_confirm").performClick()
        composeRule.onNodeWithText("今年未选 · 其他年份保留 1 天").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h640dp")
    fun holidayDatePickerFitsNarrowScreenWithTouchTargets() {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        holidayPay = HolidayPaySettings(
                            enabled = true,
                            dates = setOf(LocalDate.of(2026, 10, 1)),
                        ),
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("holiday_pay_dates_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_pay_date_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_pay_date_confirm").assertIsDisplayed()

        val minimumTouchTarget = with(composeRule.density) { 48.dp.roundToPx() }
        val chipBounds = composeRule.onNodeWithTag("holiday_pay_date_2026-10-01")
            .performScrollTo()
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(
            "chip height ${chipBounds.height} < $minimumTouchTarget",
            chipBounds.height >= minimumTouchTarget,
        )
        assertTrue(chipBounds.left >= 0f)
        assertTrue(
            "chip right ${chipBounds.right} > ${
                320f * composeRule.density.density + 1f
            }",
            chipBounds.right <= 320f * composeRule.density.density + 1f,
        )
    }

    @Test
    fun dailyModeSavesDailySalaryAndKeepsOtherIncomeConfigs() {
        var saved: UserSettings? = null
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        incomeMode = IncomeMode.DAILY,
                        hourlyRateCents = 3_000,
                        dailySalaryCents = 30_000,
                        monthlySalaryCents = 500_000,
                        weeklySalaryCents = 200_000,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = { saved = it },
                )
            }
        }

        composeRule.onNodeWithTag("daily_salary_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("daily_salary_input")
            .performScrollTo()
            .performTextInput("350")
        composeRule.onNodeWithTag("save_income_settings").performClick()
        composeRule.waitForIdle()

        val updated = requireNotNull(saved)
        assertEquals(IncomeMode.DAILY, updated.incomeMode)
        assertEquals(35_000, updated.dailySalaryCents)
        assertEquals(3_000, updated.hourlyRateCents)
        assertEquals(500_000, updated.monthlySalaryCents)
        assertEquals(200_000, updated.weeklySalaryCents)
    }

    @Test
    fun switchingToDailyKeepsPayCycleFieldsAndShowsDerivedHourlyRate() {
        composeRule.setContent {
            WorkLedgerTheme {
                IncomeSettingsScreen(
                    settings = UserSettings(
                        onboardingComplete = true,
                        incomeMode = IncomeMode.HOURLY,
                        hourlyRateCents = 3_000,
                        dailySalaryCents = 24_000,
                        payCycleStartDay = 26,
                        payCycleEndDay = 25,
                    ),
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("income_mode_DAILY")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("daily_salary_input").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_derived_hourly_rate")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("pay_cycle_current_period")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

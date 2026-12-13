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
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.OvertimeMode
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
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
 * 加班独立页（v1.2.6）。
 *
 * 本版只做信息架构：阈值档与手动档能保存，但不参与金额计算，
 * 因此测试重点是「选择与设置落库正确」+「页面没说谎」。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OvertimeSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private data class Saved(
        val mode: OvertimeMode,
        val thresholdMinutes: Int,
        val restDaysCount: Boolean,
        val workdayMultiplierBp: Int,
        val offdayMultiplierBp: Int,
        val workdayHourlyRateCents: Int,
        val offdayHourlyRateCents: Int,
    )

    private fun setScreen(
        settings: UserSettings = UserSettings(onboardingComplete = true),
        cycleRecords: List<WorkDay> = emptyList(),
        onSave: (Saved) -> Unit = {},
        onOpenWorkSettings: () -> Unit = {},
    ) {
        composeRule.setContent {
            WorkLedgerTheme {
                OvertimeSettingsScreen(
                    settings = settings,
                    today = LocalDate.of(2026, 11, 2),
                    onBack = {},
                    onOpenWorkSettings = onOpenWorkSettings,
                    onSave = {
                            mode,
                            threshold,
                            restDays,
                            workdayBp,
                            offdayBp,
                            workdayRate,
                            offdayRate,
                        ->
                        onSave(
                            Saved(
                                mode = mode,
                                thresholdMinutes = threshold,
                                restDaysCount = restDays,
                                workdayMultiplierBp = workdayBp,
                                offdayMultiplierBp = offdayBp,
                                workdayHourlyRateCents = workdayRate,
                                offdayHourlyRateCents = offdayRate,
                            ),
                        )
                    },
                    cycleRecords = cycleRecords,
                )
            }
        }
    }

    @Test
    fun followStandardShowsStandardHoursAndNoThresholdInput() {
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                standardMinutes = 8 * 60,
                overtimeMode = OvertimeMode.FOLLOW_STANDARD,
            ),
        )

        composeRule.onNodeWithTag("overtime_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("overtime_open_work_settings")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("overtime_threshold_input").assertDoesNotExist()
        composeRule.onNodeWithTag("overtime_rest_days_row").assertDoesNotExist()
        composeRule.onNodeWithTag("overtime_mode_notice").assertDoesNotExist()
    }

    @Test
    fun thresholdModeShowsThresholdInputAndNotice() {
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
            ),
        )

        composeRule.onNodeWithTag("overtime_threshold_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("overtime_rest_days_row")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("overtime_mode_notice")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("阈值口径已生效").assertExists()
        // 补记会重排整周期，必须写在页面上，否则用户会以为昨天被改坏了。
        composeRule.onNodeWithText(
            "额度按日期先后分配。补记或修改周期内任一天，该周期其他天的加班归属会重新计算",
        ).assertExists()
    }

    @Test
    fun manualModeShowsNoticeWithoutThresholdInput() {
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.MANUAL,
            ),
        )

        composeRule.onNodeWithTag("overtime_mode_notice")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("手动口径已生效").assertExists()
        composeRule.onNodeWithTag("overtime_threshold_input").assertDoesNotExist()
    }

    @Test
    fun savingThresholdModeCarriesThresholdAndRestDayToggle() {
        var saved: Saved? = null
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.FOLLOW_STANDARD,
            ),
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("overtime_mode_CYCLE_THRESHOLD")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("overtime_threshold_input")
            .performScrollTo()
            .performTextInput("176")
        composeRule.onNodeWithTag("overtime_rest_days_row")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("save_overtime_settings").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(saved)
        assertEquals(OvertimeMode.CYCLE_THRESHOLD, result.mode)
        assertEquals(176 * 60, result.thresholdMinutes)
        assertTrue(result.restDaysCount)
    }

    @Test
    fun blankThresholdSavesZeroMeaningAutoDerivation() {
        var saved: Saved? = null
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
                overtimeCycleThresholdMinutes = 120 * 60,
            ),
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("overtime_threshold_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("save_overtime_settings").performClick()
        composeRule.waitForIdle()

        assertEquals(0, requireNotNull(saved).thresholdMinutes)
    }

    @Test
    fun invalidThresholdDisablesSave() {
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
            ),
        )

        composeRule.onNodeWithTag("overtime_threshold_input")
            .performScrollTo()
            .performTextInput("abc")
        composeRule.onNodeWithTag("save_overtime_settings").assertIsNotEnabled()
        composeRule.onNodeWithText("请输入有效小时数").assertExists()
    }

    @Test
    fun savingFollowStandardKeepsRestDaysOffAndThresholdUnset() {
        var saved: Saved? = null
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.FOLLOW_STANDARD,
            ),
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("save_overtime_settings").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(saved)
        assertEquals(OvertimeMode.FOLLOW_STANDARD, result.mode)
        assertEquals(0, result.thresholdMinutes)
        assertFalse(result.restDaysCount)
    }

    @Test
    fun overtimePayFieldsAreEditableOnTheOvertimePage() {
        var saved: Saved? = null
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                hourlyRateCents = 3_000,
                workdayOvertimeMultiplierBp = 150,
                offdayOvertimeMultiplierBp = 200,
            ),
            onSave = { saved = it },
        )

        composeRule.onNodeWithTag("overtime_page_workday_multiplier_fixed_hourly_rate")
            .performScrollTo()
            .performTextInput("25")
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_150").assertDoesNotExist()
        composeRule.onNodeWithTag("overtime_page_workday_multiplier_fixed_rate_summary")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("save_overtime_settings").performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(saved)
        assertEquals(2_500, result.workdayHourlyRateCents)
        assertEquals(150, result.workdayMultiplierBp)
        assertEquals(0, result.offdayHourlyRateCents)
    }

    @Test
    fun budgetBlockUsesCycleRecordsForUsedMinutes() {
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.CYCLE_THRESHOLD,
                overtimeCycleThresholdMinutes = 10 * 60,
            ),
            cycleRecords = listOf(
                WorkDay(
                    date = LocalDate.of(2026, 11, 2),
                    status = DayStatus.WORKING,
                    shift = ShiftType.DAY,
                    totalMinutes = 6 * 60,
                    regularMinutes = 6 * 60,
                    overtimeMinutes = null,
                ),
                WorkDay(
                    date = LocalDate.of(2026, 11, 3),
                    status = DayStatus.REST,
                    shift = ShiftType.DAY,
                    totalMinutes = 5 * 60,
                    regularMinutes = null,
                    overtimeMinutes = 5 * 60,
                ),
            ),
        )

        composeRule.onNodeWithTag("overtime_budget_block")
            .performScrollTo()
            .assertIsDisplayed()
        // 只算 WORKING，休息日 5h 不进「已用工时」。
        composeRule.onNodeWithText("6h").assertExists()
        composeRule.onNodeWithText(" / 10h").assertExists()
    }

    @Test
    fun openWorkSettingsIsWiredForFollowStandard() {
        var opened = false
        setScreen(
            settings = UserSettings(
                onboardingComplete = true,
                overtimeMode = OvertimeMode.FOLLOW_STANDARD,
            ),
            onOpenWorkSettings = { opened = true },
        )

        composeRule.onNodeWithTag("overtime_open_work_settings")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertTrue(opened)
    }
}

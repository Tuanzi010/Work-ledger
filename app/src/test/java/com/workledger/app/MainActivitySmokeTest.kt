package com.workledger.app

import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.graphics.Canvas
import com.workledger.app.data.AppLockRepository
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.ui.defaultOverrideDate
import com.workledger.app.ui.WorkLedgerViewModel
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.io.FileOutputStream
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.system.measureNanoTime
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivitySmokeTest {
    private val fixedToday = LocalDate.of(2026, 10, 30)
    private val fixedZone = ZoneId.of("Asia/Shanghai")

    init {
        // The smoke test asserts weekday-specific hours and income. Pin the
        // view-model clock before the activity is launched so results and
        // screenshots stay deterministic on weekends and holidays.
        WorkLedgerViewModel.Factory.clockOverride = Clock.fixed(
            fixedToday.atTime(12, 0).atZone(fixedZone).toInstant(),
            fixedZone,
        )
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun restoreClockOverride() {
        WorkLedgerViewModel.Factory.clockOverride = null
    }

    @Test
    fun navigationSettingsStatisticsAndExistingFlowsStayConnected() {
        completeOnboarding()

        waitForTag("record_screen")

        // v1.1.8: static shortcuts resolve today/yesterday from the current
        // local date, protect an open draft, and can open statistics directly.
        deliverShortcut(MainActivity.ACTION_SHORTCUT_TODAY)
        waitForTag("day_editor_sheet")
        composeRule.onNodeWithTag("day_editor_title").assertTextEquals("10月30日")
        captureSheet("ledger-v118-shortcut-today.png")

        deliverShortcut(MainActivity.ACTION_SHORTCUT_YESTERDAY)
        waitForText("当前记录尚未保存", substring = true)
        composeRule.onNodeWithTag("day_editor_title").assertTextEquals("10月30日")
        composeRule.onNodeWithTag("day_editor_close").performClick()
        waitForTagGone("day_editor_sheet")
        waitForTextGone("当前记录尚未保存", substring = true)

        deliverShortcut(MainActivity.ACTION_SHORTCUT_YESTERDAY)
        waitForTag("day_editor_sheet")
        composeRule.onNodeWithTag("day_editor_title").assertTextEquals("10月29日")
        composeRule.onNodeWithTag("day_editor_close").performClick()
        waitForTagGone("day_editor_sheet")

        val shortcutStatisticsNanos = measureNanoTime {
            deliverShortcut(MainActivity.ACTION_SHORTCUT_STATISTICS)
            waitForTag("statistics_screen")
        }
        printUiMedianMetric("shortcut_launch_to_statistics_ms", listOf(shortcutStatisticsNanos))
        composeRule.onNodeWithTag("tab_stats").assertIsSelected()
        captureActivity("ledger-v118-shortcut-statistics.png")

        val statisticsScrollSamples = List(3) {
            measureNanoTime {
                composeRule.onNodeWithTag("statistics_scroll").performTouchInput { swipeUp() }
                composeRule.waitForIdle()
            }
        }
        printUiMedianMetric("statistics_scroll_swipe_ms", statisticsScrollSamples)

        val pageSwitchSamples = List(3) {
            composeRule.onNodeWithTag("tab_record").performClick()
            waitForTag("record_screen")
            measureNanoTime {
                composeRule.onNodeWithTag("tab_stats").performClick()
                waitForTag("statistics_screen")
            }
        }
        printUiMedianMetric("page_switch_record_to_statistics_ms", pageSwitchSamples)

        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")

        composeRule.onNodeWithTag("record_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_record").assertIsSelected()
        composeRule.onNodeWithTag("tab_record").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_stats").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_profile").assertIsDisplayed()
        composeRule.onAllNodesWithTag("bottom_bar_capsule").assertCountEquals(1)
        composeRule.onNodeWithText("今天记一笔").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_income_link").assertDoesNotExist()
        captureActivity("ledger-home-empty.png")
        captureActivity("ledger-bottom-bar.png")

        composeRule.onNodeWithTag("record_today").performClick()
        waitForTag("hour_key_9")
        composeRule.onNodeWithTag("save_day_button").assertIsDisplayed()
        captureSheet("ledger-editor-half.png")
        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        captureSheet("ledger-editor-full.png")
        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        composeRule.onNodeWithTag("entry_mode_clock").performScrollTo().performClick()
        waitForTag("timed_total")
        composeRule.onNodeWithTag("timed_total").assertTextEquals("8")
        composeRule.onNodeWithTag("timed_break_increase")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("timed_total").assertTextEquals("7.75")
        composeRule.onNodeWithTag("timed_break_decrease").performClick()
        composeRule.onNodeWithTag("timed_total").assertTextEquals("8")
        captureSheet("ledger-timed-editor.png")
        composeRule.onNodeWithTag("start_time_field").performScrollTo().performClick()
        waitForTag("time_picker_dialog")
        captureSheet("ledger-time-picker.png")
        composeRule.onNodeWithTag("time_picker_cancel").performClick()
        waitForTagGone("time_picker_dialog")
        composeRule.onNodeWithTag("entry_mode_duration").performScrollTo().performClick()
        waitForTag("duration_display")
        composeRule.onNodeWithTag("hour_key_9").performScrollTo().performClick()
        composeRule.onNodeWithTag("duration_display").assertTextEquals("9")
        // New drafts default to automatic overtime, so the panel opens with
        // automatic already selected and the standard-hours rule applied.
        composeRule.onNodeWithTag("day_editor_more_toggle")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("day_editor_scroll")
            .performScrollToNode(hasTestTag("day_editor_overtime_row"))
        composeRule.onNodeWithTag("day_editor_overtime_auto")
            .assertIsDisplayed()
        captureSheet("ledger-editor.png")
        composeRule.onNodeWithTag("save_day_button")
            .assertIsDisplayed()
            .assertIsEnabled()
        composeRule.onNodeWithTag("save_day_button").performClick()

        waitForTagGone("save_day_button")
        waitForTag("summary_total")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("summary_total").assertTextEquals("9")
            }.isSuccess
        }
        composeRule.onNodeWithTag("summary_average").assertTextEquals("9")
        composeRule.onNodeWithTag("summary_overtime").assertTextEquals("加班 1h · 11%")
        composeRule.onNodeWithText("查看今天").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_income_link").assertDoesNotExist()
        composeRule.onNodeWithTag("record_today").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_card").performScrollTo()
        composeRule.onNodeWithTag("record_today").assertIsDisplayed()
        waitForTextGone("已记下 10月29日")

        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        composeRule.onNodeWithTag("statistics_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_stats").assertIsSelected()
        composeRule.onNodeWithTag("insights_sheet").assertDoesNotExist()
        composeRule.onNodeWithText("完成").assertDoesNotExist()
        composeRule.onNodeWithTag("cycle_summary_card", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("未配置收入").assertIsDisplayed()
        captureActivity("ledger-statistics-setup.png")
        composeRule.onNodeWithTag("cycle_summary_closeout_row")
            .performScrollTo()
            .performClick()

        waitForTag("income_settings_screen")
        composeRule.onNodeWithTag("income_settings_screen_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("hourly_rate_input").assertIsDisplayed()
        composeRule.onNodeWithTag("hourly_rate_input").performTextInput("30")
        captureActivity("ledger-income-settings.png")
        composeRule.onNodeWithTag("save_income_settings").performClick()

        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_top_bar").assertIsDisplayed()
        waitForTextGone("收入设置已保存")
        composeRule.onNodeWithTag("tab_profile").assertIsSelected()
        composeRule.onNodeWithText("收入设置").assertIsDisplayed()
        composeRule.onNodeWithText("时薪 ¥30", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings")
            .performScrollTo()
            .performClick()
        waitForTag("settings_center_screen")
        captureActivity("ledger-settings-center.png")
        composeRule.onNodeWithTag("settings_search_field").performTextInput("备份")
        composeRule.onNodeWithTag("settings_search_result_backup")
            .assertIsDisplayed()
        captureActivity("ledger-settings-search.png")
        composeRule.onNodeWithTag("settings_search_field").performTextClearance()
        composeRule.onNodeWithTag("settings_experimental")
            .performScrollTo()
            .performClick()
        waitForTag("experimental_settings_screen")
        captureActivity("ledger-experimental-settings.png")
        composeRule.onNodeWithTag("profile_liquid_glass")
            .performScrollTo()
            .assertIsOff()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("profile_liquid_glass").assertIsOn()
            }.isSuccess
        }
        captureActivity("ledger-profile-liquid-glass.png")
        captureActivity("ledger-liquid-glass-collapsed.png")
        composeRule.onNodeWithTag("glass_details_toggle")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("glass_details_content").assertExists()
            }.isSuccess
        }
        composeRule.onNodeWithTag("glass_bottom_opacity_slider")
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithTag("glass_sheet_opacity_slider")
            .performScrollTo()
            .assertExists()
        captureActivity("ledger-liquid-glass-custom.png")
        composeRule.onNodeWithTag("settings_miuix_experiment")
            .performScrollTo()
            .performClick()
        waitForTag("miuix_component_preview")
        captureActivity("ledger-miuix-experiment.png")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        captureActivity("ledger-liquid-glass.png")
        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_settings")
            .performScrollTo()
            .performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("settings_experimental")
            .performScrollTo()
            .performClick()
        waitForTag("experimental_settings_screen")
        composeRule.onNodeWithTag("profile_liquid_glass")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("profile_liquid_glass").assertIsOff()
            }.isSuccess
        }
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("export_csv").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("import_csv").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("export_backup").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("export_settings_backup")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("import_backup").performScrollTo().assertIsDisplayed()
        captureActivity("ledger-backup.png")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")
        captureActivity("ledger-profile.png")
        composeRule.onNodeWithText("下一节日 · 元旦", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Back without saving must discard both edited income and work values.
        composeRule.onNodeWithTag("profile_income_settings").performScrollTo().performClick()
        waitForTag("income_settings_screen")
        composeRule.onNodeWithTag("hourly_rate_input").performTextClearance()
        composeRule.onNodeWithTag("hourly_rate_input").performTextInput("45")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_income_settings").performScrollTo().performClick()
        waitForTag("income_settings_screen")
        composeRule.onNodeWithTag("hourly_rate_input").assertTextContains("30")
        composeRule.onNodeWithContentDescription("返回").performClick()

        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithTag("summary_income", useUnmergedTree = true)
            .assertTextEquals("¥285.00")
        composeRule.onNodeWithTag("summary_income_link").assertIsDisplayed()
        captureActivity("ledger-home.png")

        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        composeRule.onNodeWithTag("insights_expected_pay")
            .performScrollTo()
            .assertTextEquals("¥285.00")
        captureActivity("ledger-statistics.png")
        composeRule.onNodeWithTag("cycle_summary_closeout_row").assertIsDisplayed()
        composeRule.onNodeWithTag("insights_trend_chart")
            .performScrollTo()
            .assertIsDisplayed()

        // Swiping the trend chart and the record calendar share the ViewModel month.
        composeRule.onNodeWithTag("insights_trend_chart")
            .performScrollTo()
        waitForTextGone("收入设置已保存")
        captureActivity("ledger-trend.png")
        captureActivity("ledger-top-bar-collapsed.png")
        composeRule.onNodeWithTag("insights_trend_chart")
            .performTouchInput { swipeRight() }
        waitForText("2026年9月")
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForText("九月")
        composeRule.onNodeWithTag("summary_total").assertTextEquals("0")
        composeRule.onNodeWithText("回到今天").assertIsDisplayed()
        composeRule.onNodeWithTag("record_today").performClick()
        waitForText("十月")
        waitForText("查看今天")
        composeRule.onNodeWithText("查看今天").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_total").assertTextEquals("9")

        composeRule.onNodeWithTag("record_today").performSemanticsAction(
            SemanticsActions.OnClick,
        ) { click ->
            click()
        }
        waitForTag("day_detail_hours")
        composeRule.onNodeWithTag("day_detail_hours").assertTextEquals("9")
        composeRule.onNodeWithTag("day_income").assertTextEquals("¥285.00")
        captureSheet("ledger-day-detail.png")
        composeRule.onAllNodesWithTag("save_day_button").assertCountEquals(0)

        composeRule.onNodeWithTag("day_detail_primary").performClick()
        waitForTag("editor_income")
        composeRule.onNodeWithTag("editor_income").assertTextEquals("¥285.00")
        captureSheet("ledger-editor.png")
        composeRule.onNodeWithTag("day_editor_close").performClick()
        waitForTagGone("editor_income")

        // Deleting remains recoverable.
        composeRule.onNodeWithTag("record_today").performClick()
        waitForTag("day_detail_primary")
        composeRule.onNodeWithTag("day_detail_primary").performClick()
        waitForTag("save_day_button")
        composeRule.onNodeWithText("删除这条记录").performScrollTo().performClick()
        composeRule.onNodeWithText("删除").performClick()
        waitForText("撤销")
        composeRule.onNodeWithText("撤销").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("summary_total").assertTextEquals("9")
            }.isSuccess
        }
        waitForTextGone("已恢复", substring = true)

        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_work_settings").performScrollTo().performClick()
        waitForTag("work_settings_screen")
        composeRule.onNodeWithTag("work_settings_screen_top_bar_subtitle")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("standard_hours_increase").performClick()
        composeRule.onNodeWithText("8.5 小时").assertIsDisplayed()
        captureActivity("ledger-work-settings.png")
        captureActivity("ledger-settings-top-bar-v2.png")
        captureActivity("ledger-motion-settings.png")
        composeRule.onNodeWithTag("editor_presentation_HALF")
            .performScrollTo()
            .assertIsSelected()
        captureActivity("ledger-editor-presentation.png")
        composeRule.onNodeWithTag("editor_presentation_FULL").performClick()
        composeRule.onNodeWithTag("editor_presentation_FULL").assertIsSelected()
        composeRule.onNodeWithText("默认全屏").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_presentation_HALF").performClick()
        composeRule.onNodeWithTag("editor_presentation_HALF").assertIsSelected()
        composeRule.onNodeWithText("默认半屏").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_work_settings").performScrollTo().performClick()
        waitForTag("work_settings_screen")
        composeRule.onNodeWithText("8 小时").assertIsDisplayed()
        composeRule.onNodeWithTag("standard_hours_increase").performClick()
        composeRule.onNodeWithTag("save_work_settings").performClick()

        waitForTag("profile_screen")
        waitForTextGone("工时设置已保存")
        composeRule.onNodeWithTag("profile_settings")
            .performScrollTo()
            .performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("profile_about")
            .performScrollTo()
            .performClick()
        waitForTag("about_privacy_screen")
        captureActivity("ledger-about.png")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("profile_project_about")
            .performScrollTo()
            .performClick()
        waitForTag("project_about_screen")
        captureActivity("ledger-project-about.png")
        composeRule.onNodeWithTag("project_open_source_row")
            .performScrollTo()
            .performClick()
        waitForTag("open_source_screen")
        captureActivity("ledger-open-source.png")
        composeRule.onNodeWithTag("open_source_search")
            .performTextInput("Miuix")
        composeRule.onNodeWithTag("license_entry_miuix")
            .performScrollTo()
            .performClick()
        waitForTag("license_detail_screen")
        composeRule.onNodeWithTag("license_text")
            .performScrollTo()
            .assertIsDisplayed()
        captureActivity("ledger-license-detail.png")
        pressSystemBack()
        waitForTag("open_source_screen")
        pressSystemBack()
        waitForTag("project_about_screen")
        pressSystemBack()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")

        // System back returns profile root to record, and statistics root to record.
        pressSystemBack()
        waitForTag("record_screen")
        composeRule.onNodeWithTag("summary_total").assertTextEquals("9")
        composeRule.onNodeWithTag("summary_overtime").assertTextEquals("加班 0.5h · 6%")
        composeRule.onNodeWithTag("summary_income", useUnmergedTree = true)
            .assertTextEquals("¥277.50")

        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        pressSystemBack()
        waitForTag("record_screen")

        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        composeRule.activityRule.scenario.recreate()
        waitForTag("statistics_screen")
        composeRule.onNodeWithTag("tab_stats").assertIsSelected()
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithTag("summary_total").assertTextEquals("9")
        composeRule.onNodeWithTag("summary_income", useUnmergedTree = true)
            .assertTextEquals("¥277.50")
        composeRule.onNodeWithTag("record_month_header").performScrollTo()
        captureActivity("ledger-home.png")

        // Saving a timed entry reuses the same day and exposes its time range in detail.
        composeRule.onNodeWithTag("record_today").performClick()
        waitForTag("day_detail_primary")
        composeRule.onNodeWithTag("day_detail_primary").performClick()
        waitForTag("entry_mode_clock")
        composeRule.onNodeWithTag("entry_mode_clock").performScrollTo().performClick()
        waitForTag("timed_total")
        composeRule.onNodeWithTag("timed_total").assertTextEquals("9")
        composeRule.onNodeWithTag("save_day_button")
            .assertIsDisplayed()
            .performClick()
        waitForTagGone("save_day_button")
        waitForTextGone("已记下", substring = true)
        composeRule.onNodeWithTag("summary_total").assertTextEquals("9")
        composeRule.onNodeWithTag("record_today").performClick()
        waitForTag("day_detail_time_range")
        composeRule.onNodeWithTag("day_detail_time_range").assertIsDisplayed()
        captureSheet("ledger-timed-day-detail.png")

        composeRule.onNodeWithTag("day_detail_close").performClick()
        waitForTagGone("day_detail_sheet")
        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")

        // v0.9 shift templates: create a custom colored template for the calendar.
        composeRule.onNodeWithTag("profile_shift_templates")
            .performScrollTo()
            .performClick()
        waitForTag("shift_templates_screen")
        composeRule.onNodeWithText("白班").assertIsDisplayed()
        composeRule.onNodeWithText("夜班").assertIsDisplayed()
        captureActivity("ledger-shift-templates.png")

        composeRule.onNodeWithTag("new_shift_template").performClick()
        waitForTag("template_editor_screen")
        composeRule.onNodeWithTag("template_name_input")
            .performTextInput("项目班")
        composeRule.onNodeWithTag("template_short_label_input")
            .performTextInput("项")
        composeRule.onNodeWithTag("template_color_TEAL").performClick()
        composeRule.onNodeWithTag("template_break_increase").performScrollTo().performClick()
        captureActivity("ledger-template-editor.png")
        composeRule.onNodeWithTag("save_shift_template").performClick()
        waitForTag("shift_templates_screen")
        waitForText("项目班")
        waitForTextGone("已保存班次", substring = true)
        captureActivity("ledger-shift-templates.png")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")

        // Rotation plans are previews; saving them must not create fake work records.
        composeRule.onNodeWithTag("profile_rotation").performScrollTo().performClick()
        waitForTag("rotation_screen")
        composeRule.onNodeWithTag("rotation_add_leave").performScrollTo().performClick()
        composeRule.onNodeWithText("未来 14 天预览").performScrollTo().assertIsDisplayed()
        captureActivity("ledger-rotation.png")
        composeRule.onNodeWithTag("save_rotation_cycle").performClick()
        waitForTag("profile_screen")
        waitForTextGone("轮班已保存", substring = true)
        composeRule.onNodeWithTag("profile_rotation").performScrollTo()
        composeRule.onNodeWithText("每 3 个工作日循环", substring = true)
            .assertIsDisplayed()

        composeRule.onNodeWithTag("profile_holidays").performScrollTo().performClick()
        waitForTag("holidays_screen")
        val holidayToday = fixedToday
        val holidayDisplayYear = HolidayCatalog.builtin.defaultDisplayYear(holidayToday)
        val upcomingHolidays = HolidayCatalog.builtin
            .upcomingInYear(holidayToday, holidayDisplayYear)
        val firstHoliday = upcomingHolidays.first()
        composeRule.onNodeWithTag("holiday_year_$holidayDisplayYear").assertIsSelected()
        composeRule.onNodeWithTag("holiday_${firstHoliday.start}")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("2026 年内置安排已结束").assertDoesNotExist()
        captureActivity("ledger-holidays.png")

        // A finished year shows a clear empty state with a next-year shortcut.
        val emptyHolidayYear = (holidayDisplayYear - 1).takeIf { year ->
            HolidayCatalog.builtin.upcomingInYear(holidayToday, year).isEmpty()
        }
        if (emptyHolidayYear != null) {
            composeRule.onNodeWithTag("holiday_year_$emptyHolidayYear").performClick()
            composeRule.onNodeWithTag("holidays_empty").assertIsDisplayed()
            composeRule.onNodeWithTag("holiday_next_year").assertIsDisplayed()
            captureActivity("ledger-holidays-empty.png")
            composeRule.onNodeWithTag("holiday_next_year").performClick()
            composeRule.onNodeWithTag("holiday_year_$holidayDisplayYear").assertIsSelected()
        }

        // The selected holiday year also anchors a new custom calendar marker.
        val customHolidayDate = defaultOverrideDate(
            today = holidayToday,
            selectedYear = holidayDisplayYear,
        )
        composeRule.onNodeWithTag("override_add").performScrollTo().performClick()
        waitForTag("override_editor")
        waitForText(
            "${customHolidayDate.year}年" +
                "${customHolidayDate.monthValue}月${customHolidayDate.dayOfMonth}日",
        )
        composeRule.onNodeWithTag("override_type_COMPANY_HOLIDAY")
            .performSemanticsAction(SemanticsActions.OnClick) { click ->
                click()
            }
        composeRule.onNodeWithTag("override_type_COMPANY_HOLIDAY").assertIsSelected()
        composeRule.onNodeWithTag("override_label_field")
            .performScrollTo()
            .performTextInput("公司纪念日")
        composeRule.onNodeWithTag("override_note_field")
            .performScrollTo()
            .performTextInput("全员放假")
        composeRule.onNodeWithTag("override_save").performScrollTo().performClick()
        waitForText("标记为公司假", substring = true)
        waitForTag("override_$customHolidayDate")
        captureActivity("ledger-holiday-custom.png")
        composeRule.onNodeWithTag("override_ask_remove_$customHolidayDate")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("override_remove_$customHolidayDate").performClick()
        waitForTagGone("override_$customHolidayDate")

        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")

        // Future dates show the planned shift sheet instead of an editable record.
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithContentDescription("下一个月").performClick()
        waitForText("十一月")
        composeRule.onNodeWithTag("calendar_day_2026-11-01").performClick()
        waitForTag("future_plan_sheet")
        composeRule.onNodeWithText("轮班计划").assertIsDisplayed()
        composeRule.onNodeWithText("未来日期不能保存实际工时", substring = true)
            .assertIsDisplayed()
        captureSheet("ledger-future-plan.png")
        composeRule.onNodeWithTag("future_plan_dismiss").performClick()
        waitForTagGone("future_plan_sheet")

        // v0.10: monthly salary, pay cycle, allowances and targets stay independent.
        composeRule.onNodeWithText("回到今天").performClick()
        waitForText("十月")
        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_income_settings").performScrollTo().performClick()
        waitForTag("income_settings_screen")
        composeRule.onNodeWithTag("income_mode_MONTHLY").performClick()
        waitForTag("monthly_salary_input")
        composeRule.onNodeWithTag("monthly_salary_input").performTextInput("8000")
        captureActivity("ledger-income-monthly.png")

        composeRule.onNodeWithTag("income_mode_WEEKLY").performClick()
        waitForTag("weekly_salary_input")
        composeRule.onNodeWithTag("weekly_salary_input").performTextInput("2500")
        composeRule.onNodeWithTag("weekly_planned_days").performScrollTo()
        captureActivity("ledger-income-weekly.png")
        composeRule.onNodeWithTag("income_mode_MONTHLY").performClick()
        waitForTag("monthly_salary_input")

        composeRule.onNodeWithTag("pay_cycle_quick_26").performScrollTo().performClick()
        composeRule.onNodeWithTag("pay_cycle_end_input").performTextClearance()
        composeRule.onNodeWithTag("pay_cycle_end_input").performTextInput("25")
        waitForText("本周期 10月26日 – 11月25日", substring = true)
        captureActivity("ledger-pay-cycle.png")

        composeRule.onNodeWithTag("fixed_allowance_input").performScrollTo()
            .performTextInput("300")
        composeRule.onNodeWithTag("attendance_bonus_input").performScrollTo()
            .performTextInput("200")
        composeRule.onNodeWithTag("meal_allowance_input").performScrollTo()
            .performTextInput("15")
        composeRule.onNodeWithTag("transport_allowance_input").performScrollTo()
            .performTextInput("10")
        composeRule.onNodeWithTag("deduction_input").performScrollTo()
            .performTextInput("50")
        composeRule.onNodeWithTag("income_target_input").performScrollTo()
            .performTextInput("9000")
        composeRule.onNodeWithTag("hours_target_input").performScrollTo()
            .performTextInput("160")
        composeRule.onNodeWithText("固定津贴").performScrollTo()
        captureActivity("ledger-income-allowances.png")
        composeRule.onNodeWithTag("save_income_settings").performClick()

        waitForTag("profile_screen")
        waitForTextGone("收入设置已保存")
        composeRule.onNodeWithText("月薪 ¥8,000.00", substring = true)
            .assertIsDisplayed()
        captureActivity("ledger-profile.png")

        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        composeRule.onNodeWithTag("insights_expected_pay")
            .performScrollTo()
            .assertTextEquals("¥2,767.74")
        composeRule.onNodeWithText("本周期预计应发").performScrollTo()
        captureActivity("ledger-statistics.png")
        composeRule.onNodeWithTag("insights_income_target_percent")
            .performScrollTo()
            .assertTextEquals("10%")
        composeRule.onNodeWithTag("insights_minutes_target_percent")
            .performScrollTo()
            .assertTextEquals("6%")
        composeRule.onNodeWithTag("statistics_targets").performScrollTo()
        composeRule.waitForIdle()
        captureActivity("ledger-targets.png")

        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithTag("summary_income", useUnmergedTree = true)
            .assertTextEquals("¥853.52")
        captureActivity("ledger-home.png")
        composeRule.onNodeWithTag("record_today").performClick()
        waitForTag("day_detail_hours")
        composeRule.onNodeWithTag("day_income").assertTextEquals("¥378.52")
        composeRule.onNodeWithTag("day_detail_close").performClick()
        waitForTagGone("day_detail_sheet")

        // Switching back to hourly must not erase the saved monthly values.
        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_income_settings").performScrollTo().performClick()
        waitForTag("income_settings_screen")
        composeRule.onNodeWithTag("income_mode_HOURLY").performClick()
        waitForTag("hourly_rate_input")
        composeRule.onNodeWithTag("income_mode_MONTHLY").performClick()
        waitForTag("monthly_salary_input")
        composeRule.onNodeWithTag("monthly_salary_input").assertTextContains("8,000.00")
        composeRule.onNodeWithContentDescription("返回").performClick()
        waitForTag("profile_screen")

        // v0.12: statistics can open a cross-filter record list with undoable batch edits.
        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        clickClearOfBottomBar("statistics_open_records", "statistics_scroll")
        waitForTag("record_search_screen")
        composeRule.onNodeWithTag("tab_record").assertDoesNotExist()
        val todayTag = fixedToday.toString()
        waitForTag("record_search_row_$todayTag")
        composeRule.onNodeWithTag("record_search_count").assertTextEquals("1 条记录")
        captureActivity("ledger-record-search.png")

        composeRule.onNodeWithTag("record_filter_status_REST")
            .performScrollTo()
            .performClick()
        waitForText("没有符合条件的记录")
        composeRule.onNodeWithTag("record_filter_status_REST").performClick()
        waitForTag("record_search_row_$todayTag")

        composeRule.onNodeWithTag("record_search_select_mode").performClick()
        composeRule.onNodeWithTag("record_search_row_$todayTag")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("record_search_row_$todayTag").performScrollTo()
        captureActivity("ledger-record-batch.png")
        composeRule.onNodeWithTag("record_batch_status").performClick()
        waitForTag("record_choice_dialog")
        composeRule.onNodeWithTag("record_batch_status_LEAVE").performClick()
        waitForText("已将 1 条记录设为请假")
        waitForTagGone("record_choice_dialog")
        waitForTextGone("已将 1 条记录设为请假")

        composeRule.onNodeWithTag("record_search_row_$todayTag")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("record_batch_status").performClick()
        waitForTag("record_choice_dialog")
        composeRule.onNodeWithTag("record_batch_status_WORKING").performClick()
        waitForText("已将 1 条记录设为上班")
        waitForTextGone("已将 1 条记录设为上班")

        composeRule.onNodeWithTag("record_search_row_$todayTag")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("record_batch_shift").performClick()
        waitForTag("record_choice_dialog")
        composeRule.onNodeWithTag("record_batch_shift_NIGHT").performClick()
        waitForText("已将 1 条记录改为夜班")
        waitForTextGone("已将 1 条记录改为夜班")

        composeRule.onNodeWithTag("record_search_row_$todayTag")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("record_batch_delete").performClick()
        waitForText("删除选中的记录？")
        composeRule.onAllNodesWithText("删除")[1].performClick()
        waitForText("已删除 1 条记录")
        composeRule.onNodeWithText("撤销").performClick()
        waitForText("已恢复 1 条记录")
        waitForTag("record_search_row_$todayTag")

        pressSystemBack()
        waitForTag("statistics_screen")
        pressSystemBack()
        waitForTag("record_screen")

        // v0.14: multiple work profiles keep records, settings and templates separate.
        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_current_work").performScrollTo().performClick()
        waitForTag("profile_manage_screen")
        composeRule.onNodeWithTag("profile_row_default").assertIsDisplayed()
        captureActivity("ledger-profiles.png")

        composeRule.onNodeWithTag("profile_add_work").performScrollTo().performClick()
        waitForTag("profile_create_name")
        composeRule.onNodeWithTag("profile_create_name")
            .performTextInput("夜班兼职")
        composeRule.onNodeWithTag("profile_color_INDIGO").performClick()
        composeRule.onNodeWithTag("profile_create_button").performClick()
        waitForText("夜班兼职")
        waitForTextGone("已保存工作“夜班兼职”")
        composeRule.onNodeWithTag("profile_row_default").assertIsDisplayed()
        captureActivity("ledger-profiles-switched.png")

        pressSystemBack()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_current_work_name", useUnmergedTree = true)
            .assertTextEquals("夜班兼职")
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithTag("record_current_work_name", useUnmergedTree = true)
            .assertTextEquals("夜班兼职")
        composeRule.onNodeWithText("今天记一笔").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_current_work").performScrollTo().performClick()
        waitForTag("profile_manage_screen")
        composeRule.onNodeWithTag("profile_row_default").performClick()
        waitForText("已切换到“我的工作”")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag(
                    "profile_status_default",
                    useUnmergedTree = true,
                ).assertTextEquals("当前使用中")
            }.isSuccess
        }
        waitForTextGone("已切换到“我的工作”")
        composeRule.onNodeWithTag("profile_manage_top_bar").assertIsDisplayed()
        pressSystemBack()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_current_work_name", useUnmergedTree = true)
            .assertTextEquals("我的工作")

        // v0.15: leave type, half-day, paid leave and one-time income.
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithTag("record_today").performClick()
        waitForTag("day_detail_sheet")
        composeRule.onNodeWithTag("day_detail_primary").performClick()
        waitForTag("day_editor_sheet")
        composeRule.onNodeWithTag("day_status_LEAVE").performScrollTo().performClick()
        waitForTag("leave_editor_panel")
        composeRule.onNodeWithTag("leave_type_SICK").performScrollTo().performClick()
        composeRule.onNodeWithTag("leave_portion_MORNING").performScrollTo().performClick()
        composeRule.onNodeWithTag("leave_paid_toggle").performScrollTo().performClick()
        captureSheet("ledger-leave-types.png")
        composeRule.onNodeWithTag("save_day_button").performClick()
        waitForTagGone("save_day_button")

        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_income_adjustments")
            .performScrollTo()
            .performClick()
        waitForTag("income_adjustments_screen")
        composeRule.onNodeWithTag("adjustment_type_BONUS").performClick()
        composeRule.onNodeWithTag("adjustment_amount_input")
            .performScrollTo()
            .performTextInput("500")
        composeRule.onNodeWithTag("adjustment_note_input")
            .performScrollTo()
            .performTextInput("季度奖金")
        captureActivity("ledger-income-adjustments.png")
        composeRule.onNodeWithTag("adjustment_save").performScrollTo().performClick()
        waitForText("已保存奖金")
        waitForText("+¥500.00")
        waitForTextGone("已保存奖金")

        pressSystemBack()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("tab_stats").performClick()
        waitForTag("statistics_screen")
        composeRule.onNodeWithTag("cycle_summary_closeout_row")
            .performScrollTo()
            .performClick()
        waitForTag("closeout_screen")
        composeRule.onNodeWithTag("closeout_lines_toggle").performClick()
        composeRule.onNodeWithText("计薪请假").performScrollTo().assertExists()
        composeRule.onNodeWithText("季度奖金", substring = true)
            .performScrollTo()
            .assertExists()
        captureActivity("ledger-income-composition-v015.png")
        pressSystemBack()
        waitForTag("statistics_screen")

        clickClearOfBottomBar("statistics_open_reports", "statistics_scroll")
        waitForTag("report_screen")
        composeRule.onNodeWithTag("report_summary_minutes").assertExists()
        composeRule.onNodeWithTag("report_summary_pay").assertExists()
        composeRule.onNodeWithTag("report_export_pdf").assertExists()
        composeRule.onNodeWithTag("report_export_image").assertExists()
        composeRule.onNodeWithTag("report_export_ics").assertExists()
        captureActivity("ledger-report.png")
        composeRule.onNodeWithTag("report_mode_ANNUAL").performClick()
        waitForTag("report_year_value")
        captureActivity("ledger-annual-report.png")
        pressSystemBack()
        waitForTag("statistics_screen")
        // Returning from a child route must restore the list scroll position.
        composeRule.onNodeWithTag("statistics_open_reports").assertIsDisplayed()

        // v0.17: local reminders, widget preview and quick-record entry.
        composeRule.onNodeWithTag("tab_profile").performClick()
        waitForTag("profile_screen")
        composeRule.onNodeWithTag("profile_settings")
            .performScrollTo()
            .performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("profile_about")
            .performScrollTo()
            .performClick()
        waitForTag("about_privacy_screen")
        pressSystemBack()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("profile_about").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_reminders")
            .performScrollTo()
            .performClick()
        waitForTag("reminder_settings_screen")
        captureActivity("ledger-reminders.png")
        composeRule.onNodeWithTag("reminder_end_of_day_toggle")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("reminder_end_of_day_time").assertExists()
        composeRule.onNodeWithTag("reminder_month_end_toggle")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("reminder_backup_toggle")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("reminder_interval_14")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("reminder_widget_preview")
            .performScrollTo()
            .assertIsDisplayed()
        captureActivity("ledger-widget-preview.png")
        composeRule.onNodeWithTag("save_reminders").performClick()
        waitForText("提醒设置已保存")
        waitForTag("settings_center_screen")
        waitForTextGone("提醒设置已保存")

        // v0.18: app lock, biometric fallback hint and encrypted-backup settings.
        composeRule.onNodeWithTag("profile_security")
            .performScrollTo()
            .performClick()
        waitForTag("security_screen")
        captureActivity("ledger-security.png")
        runBlocking {
            AppLockRepository(composeRule.activity).setPin("1234")
        }
        waitForTag("app_lock_pin_method")
        captureActivity("ledger-security-enabled.png")
        composeRule.onNodeWithTag("app_lock_lock_now").performScrollTo().performClick()
        waitForTag("app_lock_screen")
        captureActivity("ledger-lock.png")
        composeRule.onNodeWithTag("lock_pin_input").performTextInput("1234")
        composeRule.onNodeWithTag("lock_unlock_button").performClick()
        waitForTagGone("app_lock_screen")
        waitForTag("profile_screen")

        composeRule.onNodeWithTag("profile_settings")
            .performScrollTo()
            .performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("profile_security")
            .performScrollTo()
            .performClick()
        waitForTag("security_screen")

        // v1.0.1: pattern lock setup and lock screen screenshots.
        runBlocking {
            AppLockRepository(composeRule.activity)
                .setPattern(listOf(0, 1, 2, 5, 8))
        }
        waitForTag("app_lock_pattern_method")
        captureActivity("ledger-security-pattern.png")
        composeRule.onNodeWithTag("app_lock_pattern_method")
            .performScrollTo()
            .performClick()
        waitForTag("pattern_setup_pad")
        captureSheet("ledger-pattern-setup.png")
        composeRule.onNodeWithTag("pattern_dialog_cancel").performClick()
        waitForTagGone("pattern_setup_pad")
        composeRule.onNodeWithTag("app_lock_lock_now").performScrollTo().performClick()
        waitForTag("lock_pattern_pad")
        captureActivity("ledger-pattern-lock.png")

        runBlocking {
            AppLockRepository(composeRule.activity).setEnabled(false)
        }
        waitForTagGone("app_lock_screen")
        waitForTag("profile_screen")

        // v0.19: local data health report and redacted diagnostic export entry.
        composeRule.onNodeWithTag("profile_settings")
            .performScrollTo()
            .performClick()
        waitForTag("settings_center_screen")
        composeRule.onNodeWithTag("profile_data_health")
            .performScrollTo()
            .performClick()
        waitForTag("data_health_screen")
        composeRule.onNodeWithTag("data_health_export").assertExists()
        captureActivity("ledger-data-health.png")
        pressSystemBack()
        waitForTag("settings_center_screen")
        pressSystemBack()
        waitForTag("profile_screen")

        // v1.0.14: five consecutive backfills must not wait for the previous
        // snackbar, and every save closes only its own date editor.
        composeRule.onNodeWithTag("tab_record").performClick()
        waitForTag("record_screen")
        composeRule.onNodeWithContentDescription("上一个月").performClick()
        val previousMonth = fixedToday.minusMonths(1)
        (1..5).forEach { dayOfMonth ->
            val backfill = previousMonth.withDayOfMonth(dayOfMonth)
            waitForTag("calendar_day_$backfill")
            composeRule.onNodeWithTag("calendar_day_$backfill")
                .performScrollTo()
                .performClick()
            waitForTag("save_day_button")
            composeRule.onNodeWithTag("save_day_button").performClick()
            waitForTagGone("day_editor_sheet")
        }

        // v1.0.14: the active sheet target and its editable draft survive an
        // Activity rebuild. System back discards it without changing the month,
        // and reopening the same date starts clean.
        val draftDate = previousMonth.withDayOfMonth(6)
        composeRule.onNodeWithTag("calendar_day_$draftDate")
            .performScrollTo()
            .performClick()
        waitForTag("day_editor_sheet")
        composeRule.onNodeWithTag("entry_mode_duration")
            .performScrollTo()
            .performClick()
        waitForTag("hour_key_10")
        composeRule.onNodeWithTag("hour_key_10")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("duration_display").assertTextEquals("10")
        // 直接等按钮自身文案切换，避免全量跑时全局文本搜索偶发超时。
        composeRule.onNodeWithTag("day_editor_expand_toggle").performClick()
        waitForToggleLabel("收起")
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.recreate()
        waitForTag("day_editor_sheet")
        composeRule.onNodeWithTag("duration_display").assertTextEquals("10")
        waitForToggleLabel("收起")
        composeRule.onNodeWithTag("day_editor_expand_toggle")
            .assertTextContains("收起")
        pressSystemBack()
        waitForTagGone("day_editor_sheet")
        waitForTag("record_screen")
        waitForText("九月")

        composeRule.onNodeWithTag("calendar_day_$draftDate")
            .performScrollTo()
            .performClick()
        waitForTag("day_editor_sheet")
        composeRule.onNodeWithTag("entry_mode_duration")
            .performScrollTo()
            .performClick()
        // 该日不在轮班计划内，回落到标准工时 8.5 小时。
        composeRule.onNodeWithTag("duration_display").assertTextEquals("8.5")
        composeRule.onNodeWithTag("day_editor_close").performClick()
        waitForTagGone("day_editor_sheet")
    }

    private fun completeOnboarding() {
        waitForText("第一笔，", substring = true)
        captureActivity("ledger-setup.png")
        composeRule.onNodeWithTag("editor_presentation_HALF")
            .performScrollTo()
            .assertIsSelected()
        captureActivity("ledger-setup-panel.png")
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        waitForText("把工作日，", substring = true)
        captureActivity("ledger-setup-workdays.png")
        composeRule.onNodeWithText("下一步").performScrollTo().performClick()
        waitForTag("setup_income_step")
        captureActivity("ledger-setup-income.png")
        composeRule.onNodeWithTag("setup_income_continue").performScrollTo().performClick()
        waitForTag("setup_overtime_step")
        captureActivity("ledger-setup-overtime.png")
        composeRule.onNodeWithTag("setup_overtime_continue").performScrollTo().performClick()
    }

    /**
     * The floating tab bar intentionally sits over the scrolling page. Compose's
     * performScrollTo only guarantees the node is inside the full-screen viewport,
     * so a row can still land underneath the bar. Lift it clear with a short swipe
     * before clicking, matching what a user does in the app.
     */
    private fun clickClearOfBottomBar(tag: String, scrollTag: String) {
        val node = composeRule.onNodeWithTag(tag)
        node.performScrollTo()
        composeRule.waitForIdle()
        val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height.toFloat()
        val density = composeRule.activity.resources.displayMetrics.density
        val safeBottom = rootHeight - 112f * density
        repeat(4) {
            val bottom = node.fetchSemanticsNode().boundsInRoot.bottom
            if (bottom <= safeBottom) return@repeat
            val distance = bottom - safeBottom + 12f * density
            // Precise scroll instead of a fling-style swipe: a swipe can coast
            // past the target and leave the row under the top bar.
            composeRule.onNodeWithTag(scrollTag).performSemanticsAction(
                SemanticsActions.ScrollBy,
            ) { scrollBy ->
                scrollBy(0f, distance)
            }
            composeRule.waitForIdle()
        }
        node.performClick()
    }

    private fun printUiMedianMetric(name: String, nanos: List<Long>) {
        val sorted = nanos.sorted()
        val median = sorted[sorted.size / 2]
        println(
            "PERF_BASELINE environment=robolectric_ui sdk=${Build.VERSION.SDK_INT} " +
                "version=${BuildConfig.VERSION_NAME}/${BuildConfig.VERSION_CODE} " +
                "os=${System.getProperty("os.name")} java=${System.getProperty("java.version")}",
        )
        println("PERF_BASELINE $name=${median / 1_000_000.0}")
        println("PERF_BASELINE ${name}_sample_count=${nanos.size}")
        println(
            "PERF_BASELINE ${name}_samples_ms=${
                nanos.joinToString(",") { value -> (value / 1_000_000.0).toString() }
            }",
        )
    }

    private fun deliverShortcut(action: String) {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.dispatchLaunchForTest(
                Intent(activity, MainActivity::class.java).setAction(action),
            )
        }
        composeRule.waitForIdle()
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTagGone(tag: String) {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    /**
     * 等「展开 / 收起」按钮切到目标文案。
     *
     * 用 testTag + 文本的组合匹配，而不是全局搜文本：全量跑时组合树重建频繁，
     * 全局搜索容易在某一帧落空；组合匹配同时兼容 Text 与 EditableText。
     */
    private fun waitForToggleLabel(label: String) {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodes(
                hasTestTag("day_editor_expand_toggle") and hasText(label),
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTextGone(text: String, substring: Boolean = false) {
        // Snackbar 事件现在是异步展示的：刚保存完时提示可能还没出现。
        // 只有连续 1 秒都不存在才认为它真的消失了，避免“先返回、后弹出”
        // 的提示盖住后续图表手势或截图。
        var emptySince = 0L
        composeRule.waitUntil(timeoutMillis = 15_000) {
            val empty = composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes()
                .isEmpty()
            if (!empty) {
                emptySince = 0L
                false
            } else {
                if (emptySince == 0L) {
                    emptySince = System.currentTimeMillis()
                }
                System.currentTimeMillis() - emptySince >= 1_000L
            }
        }
    }

    private fun pressSystemBack() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private fun captureActivity(fileName: String) {
        // 截图前等底部提示退场，避免发布图里混入“已保存”类 Snackbar。
        var emptySince = 0L
        composeRule.waitUntil(timeoutMillis = 15_000) {
            val empty = composeRule.onAllNodesWithTag("snackbar")
                .fetchSemanticsNodes()
                .isEmpty()
            if (!empty) {
                emptySince = 0L
                false
            } else {
                if (emptySince == 0L) {
                    emptySince = System.currentTimeMillis()
                }
                System.currentTimeMillis() - emptySince >= 600L
            }
        }
        composeRule.waitForIdle()
        val screenshotDir = File("build/screenshots").apply { mkdirs() }
        val decorView = composeRule.activity.window.decorView
        val screenshot = Bitmap.createBitmap(
            decorView.width,
            decorView.height,
            Bitmap.Config.ARGB_8888,
        )
        composeRule.runOnIdle {
            decorView.draw(Canvas(screenshot))
        }
        FileOutputStream(File(screenshotDir, fileName)).use { output ->
            screenshot.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
    }

    private fun captureSheet(fileName: String) {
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



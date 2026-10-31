package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidayCatalog
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HolidaysScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 10, 30)

    @Test
    fun endedCurrentYearOffersPendingNextYearWithoutFakeDates() {
        composeRule.setContent {
            WorkLedgerTheme {
                HolidaysScreen(
                    today = today,
                    catalog = HolidayCatalog(emptyList()),
                    overrides = emptyList(),
                    importedYears = emptyList(),
                    dayContextFor = {
                        com.workledger.app.domain.CalendarResolver.contextOf(
                            it,
                            HolidayCatalog(emptyList()),
                            emptyMap(),
                        )
                    },
                    noticeFor = { null },
                    onSaveOverride = { _, _, _, _ -> },
                    onRemoveOverride = {},
                    onImportPack = {},
                    onPrepareTemplate = {},
                    onRemoveImportedYear = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("今年假期已结束")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("holiday_next_year")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("holiday_year_status")
            .assertTextEquals("2027 年 · 待公布")
        composeRule.onNodeWithText("2027 年暂无可展示的后续节日")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun pastHolidayRowsAreHiddenWhileUpcomingRowsRemain() {
        val past = ChinaHoliday(
            name = "过去假期",
            start = LocalDate.of(2026, 1, 1),
            end = LocalDate.of(2026, 1, 1),
            isConfirmed = true,
        )
        val upcoming = ChinaHoliday(
            name = "未来假期",
            start = LocalDate.of(2026, 12, 25),
            end = LocalDate.of(2026, 12, 25),
            isConfirmed = true,
        )
        val catalog = HolidayCatalog(listOf(past, upcoming))

        composeRule.setContent {
            WorkLedgerTheme {
                HolidaysScreen(
                    today = today,
                    catalog = catalog,
                    overrides = emptyList(),
                    importedYears = emptyList(),
                    dayContextFor = {
                        com.workledger.app.domain.CalendarResolver.contextOf(
                            it,
                            catalog,
                            emptyMap(),
                        )
                    },
                    noticeFor = { null },
                    onSaveOverride = { _, _, _, _ -> },
                    onRemoveOverride = {},
                    onImportPack = {},
                    onPrepareTemplate = {},
                    onRemoveImportedYear = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("holiday_${past.start}").assertDoesNotExist()
        composeRule.onNodeWithTag("holiday_${upcoming.start}")
            .performScrollTo()
            .assertIsDisplayed()
    }
}


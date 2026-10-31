package com.workledger.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.UserSettings
import com.workledger.app.ui.LedgerUiState
import com.workledger.app.ui.MonthStats
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class MonthSummaryLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nineteenPointFiveHoursKeepsUnitAndMetricsSeparated() {
        val today = LocalDate.of(2026, 10, 29)
        val month = YearMonth.from(today)
        val summary = MonthSummary(
            totalMinutes = 19 * 60 + 30,
            regularMinutes = 16 * 60,
            overtimeMinutes = 3 * 60 + 30,
            workingDays = 2,
        )
        val insight = MonthInsight(
            month = month,
            summary = summary,
            income = IncomeSummary(),
            longestDay = null,
            scheduledMinutes = 0,
            unscheduledMinutes = summary.totalMinutes,
            plannedDays = 0,
            plannedMinutes = 0,
        )
        val state = LedgerUiState(
            today = today,
            selectedMonth = month,
            selectedDate = today,
            settings = UserSettings(
                onboardingComplete = true,
                hourlyRateCents = 3000,
            ),
            records = emptyList(),
            summary = summary,
            insights = listOf(insight),
            cycleInsight = insight,
            copyCandidate = null,
        )

        composeRule.setContent {
            WorkLedgerTheme {
                Box(
                    modifier = Modifier
                        .width(328.dp)
                        .background(SystemBackground)
                        .padding(16.dp),
                ) {
                    MonthStats(
                        state = state,
                        onOpenStatistics = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("summary_total").assertTextEquals("19.5")
        composeRule.onNodeWithTag("summary_hours_unit").assertTextEquals("小时")
        composeRule.onNodeWithTag("summary_working_days").assertTextEquals("2")
        composeRule.onNodeWithTag("summary_average").assertTextEquals("9.75")

        val nodes = listOf(
            "summary_total",
            "summary_hours_unit",
            "summary_working_days",
            "summary_average",
        )
        val bounds = nodes.associateWith { tag ->
            composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        }
        nodes.forEachIndexed { index, first ->
            for (second in nodes.drop(index + 1)) {
                assertDoesNotOverlap(
                    first = first,
                    firstBounds = bounds.getValue(first),
                    second = second,
                    secondBounds = bounds.getValue(second),
                )
            }
        }

        val cardBounds = composeRule.onNodeWithTag("summary_card")
            .fetchSemanticsNode()
            .boundsInRoot
        bounds.forEach { (tag, rect) ->
            assertTrue(
                "$tag must stay inside the summary card: $rect outside $cardBounds",
                rect.left >= cardBounds.left - 0.5f &&
                    rect.right <= cardBounds.right + 0.5f,
            )
        }
    }

    private fun assertDoesNotOverlap(
        first: String,
        firstBounds: Rect,
        second: String,
        secondBounds: Rect,
    ) {
        val separated = firstBounds.right <= secondBounds.left + 0.5f ||
            secondBounds.right <= firstBounds.left + 0.5f ||
            firstBounds.bottom <= secondBounds.top + 0.5f ||
            secondBounds.bottom <= firstBounds.top + 0.5f
        assertTrue(
            "$first $firstBounds must not overlap $second $secondBounds",
            separated,
        )
    }
}

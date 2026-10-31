package com.workledger.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.IncomeSummary
import com.workledger.app.domain.MonthInsight
import com.workledger.app.domain.MonthSummary
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkProfile
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth
import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class AdaptiveLayoutSpecTest {
    @Test
    fun phoneSplitScreenFoldableAndTabletUseExpectedWidthClasses() {
        val split = resolveWorkLedgerWindowSpec(480f, 600f, 1f)
        val foldable = resolveWorkLedgerWindowSpec(673f, 841f, 1f)
        val tablet = resolveWorkLedgerWindowSpec(1024f, 1366f, 1f)

        assertEquals(WorkLedgerWindowClass.COMPACT, split.windowClass)
        assertEquals(WorkLedgerWindowClass.MEDIUM, foldable.windowClass)
        assertEquals(720f, foldable.contentMaxWidthDp)
        assertEquals(24f, foldable.horizontalPagePaddingDp)
        assertEquals(WorkLedgerWindowClass.EXPANDED, tablet.windowClass)
        assertEquals(840f, tablet.contentMaxWidthDp)
        assertEquals(32f, tablet.horizontalPagePaddingDp)
    }

    @Test
    fun narrowPhoneWithTwoHundredPercentFontStacksDenseHeaderRows() {
        val compact = resolveWorkLedgerWindowSpec(320f, 640f, 2f)
        val landscape = resolveWorkLedgerWindowSpec(640f, 320f, 1f)

        assertEquals(12f, compact.horizontalPagePaddingDp)
        assertTrue(compact.stackRecordContextBar)
        assertTrue(compact.stackSectionHeader)
        assertEquals(64f, compact.bottomBarItemHeightDp)
        assertTrue(landscape.shortWindow)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CompactAccessibilityLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun recordContextStacksAndKeepsBothControlsAtLeast48Dp() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 2f,
                ),
            ) {
                WorkLedgerTheme {
                    WorkLedgerAdaptiveFrame {
                        RecordContextBar(
                            name = "一份很长的工作档案名称",
                            profileCount = 3,
                            month = YearMonth.of(2026, 10),
                            onOpenProfiles = {},
                            onPreviousMonth = {},
                            onNextMonth = {},
                        )
                    }
                }
            }
        }

        val work = composeRule.onNodeWithTag("record_current_work")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val month = composeRule.onNodeWithTag("record_month_header")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val minimum = with(composeRule.density) { 48.dp.roundToPx() }

        assertTrue(work.size.height >= minimum)
        assertTrue(month.size.height >= minimum)
        assertTrue(
            "高字体会把档案和月份拆成上下两行",
            work.boundsInRoot.bottom <= month.boundsInRoot.top + 1f,
        )
    }

    @Test
    fun topBarBackActionAndHeadingSurviveLargeText() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 2f,
                ),
            ) {
                WorkLedgerTheme {
                    WorkLedgerAdaptiveFrame {
                        WorkLedgerTopBar(
                            title = "工时与班次和收入设置",
                            subtitle = "长标题与长副标题在两百百分比字体下仍需完整可读。",
                            onBack = {},
                            testTag = "large_text_top_bar",
                            trailing = {
                                TextButton(onClick = {}) {
                                    Text("保存")
                                }
                            },
                        )
                    }
                }
            }
        }

        val back = composeRule.onNodeWithContentDescription("返回")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val minimum = with(composeRule.density) { 48.dp.roundToPx() }
        assertTrue(back.size.width >= minimum)
        assertTrue(back.size.height >= minimum)
        composeRule.onNodeWithTag("large_text_top_bar_title")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithTag("large_text_top_bar_subtitle")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("large_text_top_bar")
            .fetchSemanticsNode()
            .let { topBar ->
                assertTrue(topBar.size.height < composeRule.density.density * 240f)
            }
    }

    @Test
    fun bottomBarGrowsAtLargeTextAndExposesSelectedState() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 2f,
                ),
            ) {
                WorkLedgerTheme {
                    WorkLedgerAdaptiveFrame {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            LedgerBottomBar(
                                selectedTab = MainTab.RECORD,
                                onTabSelected = {},
                            )
                        }
                    }
                }
            }
        }

        val recordTab = composeRule.onNodeWithTag("tab_record")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "当前页面",
                ),
            )
            .fetchSemanticsNode()
        composeRule.onNodeWithTag("tab_stats")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "未选中",
                ),
            )
        val minimum = with(composeRule.density) { 64.dp.roundToPx() }
        assertTrue(recordTab.size.height >= minimum)
    }

    @Test
    fun segmentedAndChoiceControlsMeetTouchTargetAtLargeText() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 2f,
                ),
            ) {
                WorkLedgerTheme {
                    WorkLedgerAdaptiveFrame {
                        Column {
                            IosSegmentedControl(
                                options = listOf("半屏", "全屏"),
                                selected = "半屏",
                                label = { it },
                                onSelect = {},
                                optionTag = { "segment_$it" },
                            )
                            Spacer(Modifier.height(12.dp))
                            IosChoiceChip(
                                label = "高字选项",
                                selected = true,
                                onClick = {},
                                modifier = Modifier.height(48.dp),
                                testTag = "choice_large_text",
                            )
                        }
                    }
                }
            }
        }

        val minimum = with(composeRule.density) { 48.dp.roundToPx() }
        listOf("segment_半屏", "segment_全屏", "choice_large_text").forEach { tag ->
            val node = composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .fetchSemanticsNode()
            assertTrue("$tag height=${node.size.height}", node.size.height >= minimum)
        }
    }

    @Test
    fun capturesPhoneAtThreeHundredTwentyDpWithTwoHundredPercentFont() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = 2f,
                ),
            ) {
                WorkLedgerTheme {
                    AccessibilityLedgerSample()
                }
            }
        }

        composeRule.onNodeWithTag("record_context_bar").assertIsDisplayed()
        val dayDescription = composeRule
            .onNodeWithTag("calendar_day_2026-10-31")
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
            .joinToString()
        assertTrue(dayDescription.contains("暂无记录"))
        assertTrue(dayDescription.contains("今天"))
        composeRule.capture("ledger-accessibility-large-text.png")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1024dp-h1366dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletAdaptiveFrameTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun expandedWindowCentersAn840DpContentColumn() {
        composeRule.setContent {
            WorkLedgerTheme {
                WorkLedgerAdaptiveFrame {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("tablet_content"),
                    )
                }
            }
        }

        val content = composeRule.onNodeWithTag("adaptive_content")
            .fetchSemanticsNode()
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().size.width
        val widthDp = with(composeRule.density) {
            content.size.width.toDp().value
        }
        val leftGap = content.boundsInRoot.left
        val rightGap = rootWidth - content.boundsInRoot.right
        assertEquals(840f, widthDp, 1f)
        assertTrue("左右留白 $leftGap / $rightGap", abs(leftGap - rightGap) <= 2f)
    }

    @Test
    fun capturesExpandedTabletLayout() {
        composeRule.setContent {
            WorkLedgerTheme {
                AccessibilityLedgerSample()
            }
        }

        composeRule.onNodeWithTag("record_context_bar").assertIsDisplayed()
        composeRule.capture("ledger-tablet-adaptive.png")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w640dp-h320dp-land")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LandscapeAccessibilityLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun landscapePhoneKeepsNavigationAndContentUsable() {
        composeRule.setContent {
            WorkLedgerTheme {
                AccessibilityLedgerSample()
            }
        }

        composeRule.onNodeWithTag("record_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_record").assertIsDisplayed()
        composeRule.capture("ledger-landscape-adaptive.png")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w480dp-h600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplitScreenAdaptiveLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun splitScreenKeepsCompactSingleColumnAndNavigation() {
        composeRule.setContent {
            WorkLedgerTheme {
                AccessibilityLedgerSample()
            }
        }

        val content = composeRule.onNodeWithTag("adaptive_content")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val contentWidthDp = with(composeRule.density) {
            content.size.width.toDp().value
        }
        assertEquals(480f, contentWidthDp, 1f)
        composeRule.onNodeWithTag("record_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_record").assertIsDisplayed()
        composeRule.capture("ledger-split-screen-adaptive.png")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w673dp-h841dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FoldableAdaptiveLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun foldableUsesMediumWidthAndRemainsSingleColumn() {
        composeRule.setContent {
            WorkLedgerTheme {
                AccessibilityLedgerSample()
            }
        }

        val content = composeRule.onNodeWithTag("adaptive_content")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val contentWidthDp = with(composeRule.density) {
            content.size.width.toDp().value
        }
        assertEquals(673f, contentWidthDp, 1f)
        composeRule.onNodeWithTag("record_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_record").assertIsDisplayed()
        composeRule.capture("ledger-foldable-adaptive.png")
    }
}

@androidx.compose.runtime.Composable
private fun AccessibilityLedgerSample() {
    val today = LocalDate.of(2026, 10, 31)
    val month = YearMonth.from(today)
    val summary = MonthSummary()
    val state = remember(today) {
        LedgerUiState(
            today = today,
            selectedMonth = month,
            selectedDate = today,
            settings = UserSettings(
                onboardingComplete = true,
                hourlyRateCents = 3000,
            ),
            records = emptyList(),
            summary = summary,
            insights = emptyList(),
            cycleInsight = MonthInsight(
                month = month,
                summary = summary,
                income = IncomeSummary(),
                longestDay = null,
                scheduledMinutes = 0,
                unscheduledMinutes = 0,
                plannedDays = 0,
                plannedMinutes = 0,
            ),
            copyCandidate = null,
            profiles = listOf(WorkProfile()),
        )
    }

    WorkLedgerAdaptiveFrame {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SystemBackground),
        ) {
            LedgerScreen(
                state = state,
                onPreviousMonth = {},
                onNextMonth = {},
                onDateSelected = {},
                onOpenToday = {},
                onOpenStatistics = {},
                onOpenProfiles = {},
            )
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                LedgerBottomBar(
                    selectedTab = MainTab.RECORD,
                    onTabSelected = {},
                )
            }
        }
    }
}

private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>.capture(
    fileName: String,
) {
    waitForIdle()
    val decorView = activity.window.decorView
    val bitmap = Bitmap.createBitmap(
        decorView.width,
        decorView.height,
        Bitmap.Config.ARGB_8888,
    )
    runOnIdle {
        decorView.draw(Canvas(bitmap))
    }
    val directory = File("build/screenshots").apply { mkdirs() }
    FileOutputStream(File(directory, fileName)).use { output ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
    }
}

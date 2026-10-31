package com.workledger.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TopBarLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longSubtitleStaysSingleLineInsteadOfDisappearing() {
        composeRule.setContent {
            WorkLedgerTheme {
                Box(modifier = Modifier.width(280.dp)) {
                    WorkLedgerTopBar(
                        title = "工时与班次",
                        subtitle = "标准工时决定加班拆分，工作日决定月计划，" +
                            "这里还有一段较长的说明用来验证小屏不会整段消失。",
                        testTag = "top_bar_layout_test",
                        onBack = {},
                        trailing = { Text("保存") },
                    )
                }
            }
        }

        val subtitle = composeRule
            .onNodeWithTag("top_bar_layout_test_subtitle")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        composeRule.onNodeWithText("保存").assertIsDisplayed()
        val oneLineHeight = with(composeRule.density) { 24.dp.roundToPx() }
        val compactHeight = with(composeRule.density) { 120.dp.roundToPx() }
        val topBar = composeRule
            .onNodeWithTag("top_bar_layout_test")
            .fetchSemanticsNode()

        assertTrue(
            "Long subtitle should stay on one line, height=${subtitle.size.height}",
            subtitle.size.height <= oneLineHeight,
        )
        assertTrue(
            "Decorative glow must not inflate the top bar, height=${topBar.size.height}",
            topBar.size.height < compactHeight,
        )
    }

    @Test
    fun collapsedStateHidesSubtitleAndKeepsTitleCompact() {
        composeRule.setContent {
            WorkLedgerTheme {
                Box(modifier = Modifier.width(280.dp)) {
                    WorkLedgerTopBar(
                        title = "记时",
                        subtitle = "今天已记 9 小时 · 白班。",
                        collapsed = true,
                        testTag = "top_bar_collapsed_test",
                    )
                }
            }
        }

        composeRule.onNodeWithTag("top_bar_collapsed_test_subtitle")
            .assertDoesNotExist()
        composeRule.onNodeWithTag("top_bar_collapsed_test_title")
            .assertIsDisplayed()
        val topBar = composeRule.onNodeWithTag("top_bar_collapsed_test")
            .fetchSemanticsNode()
        val maxHeight = with(composeRule.density) { 80.dp.roundToPx() }
        assertTrue(
            "Collapsed top bar should stay under 80dp, height=${topBar.size.height}",
            topBar.size.height < maxHeight,
        )
    }

    @Test
    fun longTitleCanUseTwoLinesWithoutCoveringTrailingAction() {
        composeRule.setContent {
            WorkLedgerTheme {
                Box(modifier = Modifier.width(280.dp)) {
                    WorkLedgerTopBar(
                        title = "工时与班次和收入设置与目标",
                        subtitle = "顶栏标题过长时允许两行，操作区仍然可用。",
                        testTag = "top_bar_long_title_test",
                        onBack = {},
                        trailing = { Text("保存") },
                    )
                }
            }
        }

        val title = composeRule
            .onNodeWithTag("top_bar_long_title_test_title")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        composeRule.onNodeWithText("保存").assertIsDisplayed()
        val oneLineHeight = with(composeRule.density) { 32.dp.roundToPx() }
        assertTrue(
            "Long title should wrap instead of disappearing, height=${title.size.height}",
            title.size.height > oneLineHeight,
        )
    }

    @Test
    fun pageSpecificLeadingMarksRenderAtTheTopBarStart() {
        composeRule.setContent {
            WorkLedgerTheme {
                WorkLedgerTopBar(
                    title = "统计",
                    subtitle = "当前周期",
                    leadingMark = TopBarMark.STATISTICS,
                    testTag = "top_bar_mark_test",
                )
            }
        }

        composeRule.onNodeWithTag(
            "top_bar_mark_statistics",
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(
            "top_bar_mark_brand",
            useUnmergedTree = true,
        ).assertDoesNotExist()
    }
}

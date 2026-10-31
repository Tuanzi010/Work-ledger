package com.workledger.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.workledger.app.ui.theme.WorkLedgerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BottomBarLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun floatingBarStaysCompactAndCentered() {
        composeRule.setContent {
            WorkLedgerTheme {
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
        composeRule.waitForIdle()

        val bar = composeRule.onNodeWithTag("bottom_bar")
            .fetchSemanticsNode()
        val widthDp = with(composeRule.density) { bar.size.width.toDp().value }
        assertTrue("底栏应保持紧凑，实际 ${widthDp}dp", widthDp in 228f..264f)

        val rootWidth = composeRule.onRoot().fetchSemanticsNode().size.width
        val leftGap = bar.boundsInRoot.left
        val rightGap = rootWidth - bar.boundsInRoot.right
        assertTrue(
            "底栏应水平居中，左右留白 $leftGap / $rightGap",
            abs(leftGap - rightGap) <= 2f,
        )
    }
}

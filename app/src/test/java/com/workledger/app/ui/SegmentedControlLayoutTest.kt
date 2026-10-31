package com.workledger.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.workledger.app.ui.theme.WorkLedgerTheme
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SegmentedControlLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectedSliderUsesTheSameInsetOnAllFourSides() {
        composeRule.setContent {
            WorkLedgerTheme {
                Box(modifier = Modifier.width(320.dp)) {
                    IosSegmentedControl(
                        options = listOf("上班", "休息", "请假"),
                        selected = "上班",
                        label = { it },
                        onSelect = {},
                        controlTag = "segment_frame",
                    )
                }
            }
        }

        val frame = composeRule.onNodeWithTag("segment_frame")
            .fetchSemanticsNode()
        val thumb = composeRule.onNodeWithTag("segmented_control_selection")
            .fetchSemanticsNode()
        val leftInset = thumb.boundsInRoot.left - frame.boundsInRoot.left
        val rightInset = frame.boundsInRoot.right - thumb.boundsInRoot.right
        val topInset = thumb.boundsInRoot.top - frame.boundsInRoot.top
        val bottomInset = frame.boundsInRoot.bottom - thumb.boundsInRoot.bottom

        assertTrue(
            "左右 inset=$leftInset/$rightInset top/bottom=$topInset/$bottomInset",
            abs(topInset - leftInset) <= 1f && abs(bottomInset - leftInset) <= 1f,
        )
    }
}

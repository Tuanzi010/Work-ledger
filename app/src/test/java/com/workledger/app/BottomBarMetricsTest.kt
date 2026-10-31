package com.workledger.app

import com.workledger.app.ui.BottomBarMetrics
import org.junit.Assert.assertEquals
import org.junit.Test

class BottomBarMetricsTest {
    @Test
    fun cellWidth_splitsRowEvenlyAndIgnoresUnmeasuredRow() {
        assertEquals(120f, BottomBarMetrics.cellWidth(360f, 3), 0.001f)
        assertEquals(0f, BottomBarMetrics.cellWidth(0f, 3), 0.001f)
        assertEquals(0f, BottomBarMetrics.cellWidth(360f, 0), 0.001f)
    }

    @Test
    fun capsuleOffset_tracksSelectedIndex() {
        assertEquals(0f, BottomBarMetrics.capsuleOffset(0, 3, 100f), 0.001f)
        assertEquals(100f, BottomBarMetrics.capsuleOffset(1, 3, 100f), 0.001f)
        assertEquals(200f, BottomBarMetrics.capsuleOffset(2, 3, 100f), 0.001f)
    }

    @Test
    fun capsuleOffset_clampsOutOfRangeIndex() {
        assertEquals(0f, BottomBarMetrics.capsuleOffset(-3, 3, 100f), 0.001f)
        assertEquals(200f, BottomBarMetrics.capsuleOffset(9, 3, 100f), 0.001f)
    }

    @Test
    fun capsuleOffset_dampsDragPastTheEdges() {
        val leftEdge = BottomBarMetrics.capsuleOffset(
            index = 0,
            tabCount = 3,
            cellWidthPx = 100f,
            dragOffsetPx = -50f,
        )
        val rightEdge = BottomBarMetrics.capsuleOffset(
            index = 2,
            tabCount = 3,
            cellWidthPx = 100f,
            dragOffsetPx = 50f,
        )

        assertEquals(-1f, leftEdge, 0.001f)
        assertEquals(201f, rightEdge, 0.001f)
    }

    @Test
    fun capsuleOffset_keepsInnerDragUnchanged() {
        assertEquals(
            130f,
            BottomBarMetrics.capsuleOffset(1, 3, 100f, dragOffsetPx = 30f),
            0.001f,
        )
    }

    @Test
    fun targetIndex_switchesOnlyAfterHalfACell() {
        assertEquals(0, BottomBarMetrics.targetIndex(49f, 100f, 3, currentIndex = 0))
        assertEquals(1, BottomBarMetrics.targetIndex(50f, 100f, 3, currentIndex = 0))
        assertEquals(2, BottomBarMetrics.targetIndex(260f, 100f, 3, currentIndex = 1))
        assertEquals(0, BottomBarMetrics.targetIndex(-20f, 100f, 3, currentIndex = 1))
    }

    @Test
    fun targetIndex_keepsCurrentIndexWhenNotMeasured() {
        assertEquals(1, BottomBarMetrics.targetIndex(80f, 0f, 3, currentIndex = 1))
    }

    @Test
    fun settleTarget_fastRightDragMovesOneTabForward() {
        assertEquals(
            1,
            BottomBarMetrics.settleTarget(
                currentIndex = 0,
                dragOffsetPx = 60f,
                cellWidthPx = 100f,
                velocityPxPerSecond = 900f,
                velocityThresholdPxPerSecond = 700f,
            ),
        )
    }

    @Test
    fun settleTarget_fastLeftDragMovesOneTabBack() {
        assertEquals(
            1,
            BottomBarMetrics.settleTarget(
                currentIndex = 2,
                dragOffsetPx = -40f,
                cellWidthPx = 100f,
                velocityPxPerSecond = -900f,
                velocityThresholdPxPerSecond = 700f,
            ),
        )
    }

    @Test
    fun settleTarget_slowDragUnderHalfCellSnapsBack() {
        assertEquals(
            1,
            BottomBarMetrics.settleTarget(
                currentIndex = 1,
                dragOffsetPx = 30f,
                cellWidthPx = 100f,
                velocityPxPerSecond = 120f,
                velocityThresholdPxPerSecond = 700f,
            ),
        )
    }

    @Test
    fun settleTarget_slowDragPastHalfCellSwitches() {
        assertEquals(
            2,
            BottomBarMetrics.settleTarget(
                currentIndex = 1,
                dragOffsetPx = 70f,
                cellWidthPx = 100f,
                velocityPxPerSecond = 100f,
                velocityThresholdPxPerSecond = 700f,
            ),
        )
    }

    @Test
    fun clampDragOffset_respectsEdgesAndDampingRoom() {
        assertEquals(
            -4f,
            BottomBarMetrics.clampDragOffset(
                dragOffsetPx = -400f,
                currentIndex = 0,
                tabCount = 3,
                cellWidthPx = 100f,
            ),
            0.001f,
        )
        assertEquals(
            4f,
            BottomBarMetrics.clampDragOffset(
                dragOffsetPx = 400f,
                currentIndex = 2,
                tabCount = 3,
                cellWidthPx = 100f,
            ),
            0.001f,
        )
        assertEquals(
            104f,
            BottomBarMetrics.clampDragOffset(
                dragOffsetPx = 130f,
                currentIndex = 1,
                tabCount = 3,
                cellWidthPx = 100f,
            ),
            0.001f,
        )
    }

    @Test
    fun settleTarget_keepsCurrentTabWithoutMeasuredWidth() {
        assertEquals(
            2,
            BottomBarMetrics.settleTarget(
                currentIndex = 2,
                dragOffsetPx = 80f,
                cellWidthPx = 0f,
                velocityPxPerSecond = 2000f,
                velocityThresholdPxPerSecond = 700f,
            ),
        )
    }
}

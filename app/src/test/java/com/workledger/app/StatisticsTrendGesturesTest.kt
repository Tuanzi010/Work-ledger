package com.workledger.app

import com.workledger.app.ui.resistedTrendOffset
import com.workledger.app.ui.targetRingFraction
import com.workledger.app.ui.trendPreviewMonth
import com.workledger.app.ui.trendSwipeTargetMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class StatisticsTrendGesturesTest {
    private val selectedMonth = YearMonth.of(2026, 10)

    @Test
    fun dragPastThresholdSelectsTheAdjacentMonth() {
        assertEquals(
            YearMonth.of(2026, 9),
            trendSwipeTargetMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = 28f,
                thresholdPx = 24f,
                velocityPx = 0f,
                flingVelocityPx = 800f,
            ),
        )
        assertEquals(
            YearMonth.of(2026, 11),
            trendSwipeTargetMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = -28f,
                thresholdPx = 24f,
                velocityPx = 0f,
                flingVelocityPx = 800f,
            ),
        )
    }

    @Test
    fun shortSlowDragSnapsBackWithoutChangingMonth() {
        assertNull(
            trendSwipeTargetMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = 12f,
                thresholdPx = 24f,
                velocityPx = 250f,
                flingVelocityPx = 800f,
            ),
        )
    }

    @Test
    fun previewMonthChangesOnlyAfterCrossingTheDragThreshold() {
        assertEquals(
            selectedMonth,
            trendPreviewMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = 23f,
                thresholdPx = 24f,
            ),
        )
        assertEquals(
            YearMonth.of(2026, 9),
            trendPreviewMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = 25f,
                thresholdPx = 24f,
            ),
        )
        assertEquals(
            YearMonth.of(2026, 11),
            trendPreviewMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = -25f,
                thresholdPx = 24f,
            ),
        )
    }

    @Test
    fun quickFlingCanCrossTheThresholdWithLessTravel() {
        assertEquals(
            YearMonth.of(2026, 9),
            trendSwipeTargetMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = 13f,
                thresholdPx = 24f,
                velocityPx = 1_200f,
                flingVelocityPx = 800f,
            ),
        )
        assertEquals(
            YearMonth.of(2026, 11),
            trendSwipeTargetMonth(
                selectedMonth = selectedMonth,
                dragOffsetPx = -13f,
                thresholdPx = 24f,
                velocityPx = -1_200f,
                flingVelocityPx = 800f,
            ),
        )
    }

    @Test
    fun overscrollResistsThenStopsAtOneCell() {
        assertEquals(40f, resistedTrendOffset(value = 40f, cellWidthPx = 60f))
        assertEquals(
            55.04f,
            resistedTrendOffset(value = 80f, cellWidthPx = 60f),
            0.001f,
        )
        assertEquals(60f, resistedTrendOffset(value = 200f, cellWidthPx = 60f))
        assertEquals(-60f, resistedTrendOffset(value = -200f, cellWidthPx = 60f))
    }

    @Test
    fun targetRingCapsVisualProgressWithoutChangingDisplayedPercentage() {
        assertEquals(0f, targetRingFraction(-10))
        assertEquals(0.5f, targetRingFraction(50))
        assertEquals(1f, targetRingFraction(100))
        assertEquals(1f, targetRingFraction(125))
    }

    @Test
    fun monthSwipeCrossesYearBoundaryInBothDirections() {
        val january = YearMonth.of(2027, 1)
        val december = YearMonth.of(2026, 12)

        assertEquals(
            december,
            trendSwipeTargetMonth(
                selectedMonth = january,
                dragOffsetPx = 30f,
                thresholdPx = 24f,
                velocityPx = 0f,
                flingVelocityPx = 800f,
            ),
        )
        assertEquals(
            january,
            trendSwipeTargetMonth(
                selectedMonth = december,
                dragOffsetPx = -30f,
                thresholdPx = 24f,
                velocityPx = 0f,
                flingVelocityPx = 800f,
            ),
        )
    }
}

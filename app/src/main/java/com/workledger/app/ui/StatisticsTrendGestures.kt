package com.workledger.app.ui

import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.sign

internal fun resistedTrendOffset(
    value: Float,
    cellWidthPx: Float,
): Float {
    val safeCellWidth = cellWidthPx.coerceAtLeast(1f)
    val softLimit = safeCellWidth * 0.80f
    val magnitude = abs(value)
    if (magnitude <= softLimit) return value
    val overshoot = (magnitude - softLimit) * 0.22f
    return sign(value) * (softLimit + overshoot).coerceAtMost(safeCellWidth)
}

internal fun trendSwipeTargetMonth(
    selectedMonth: YearMonth,
    dragOffsetPx: Float,
    thresholdPx: Float,
    velocityPx: Float,
    flingVelocityPx: Float,
): YearMonth? {
    if (thresholdPx <= 0f) return null
    val goPrevious = dragOffsetPx > thresholdPx ||
        (velocityPx > flingVelocityPx && dragOffsetPx > thresholdPx * 0.45f)
    val goNext = dragOffsetPx < -thresholdPx ||
        (velocityPx < -flingVelocityPx && dragOffsetPx < -thresholdPx * 0.45f)
    return when {
        goPrevious -> selectedMonth.minusMonths(1)
        goNext -> selectedMonth.plusMonths(1)
        else -> null
    }
}

internal fun trendPreviewMonth(
    selectedMonth: YearMonth,
    dragOffsetPx: Float,
    thresholdPx: Float,
): YearMonth = when {
    thresholdPx <= 0f -> selectedMonth
    dragOffsetPx > thresholdPx -> selectedMonth.minusMonths(1)
    dragOffsetPx < -thresholdPx -> selectedMonth.plusMonths(1)
    else -> selectedMonth
}

internal fun targetRingFraction(completionPercent: Int): Float =
    (completionPercent / 100f).coerceIn(0f, 1f)

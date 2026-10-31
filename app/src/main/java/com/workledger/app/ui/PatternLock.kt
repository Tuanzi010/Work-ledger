package com.workledger.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.workledger.app.domain.AppLockPattern
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft

/**
 * 3×3 九点图案输入。支持连续滑动，跨过未连接的点时自动补中间点。
 * 松开手指后通过 onFinish 返回完整图案。
 */
@Composable
fun PatternLockPad(
    points: List<Int>,
    onPointsChange: (List<Int>) -> Unit,
    onFinish: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = "pattern_pad",
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag(testTag)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val geometry = PatternPadGeometry(
                        width = size.width.toFloat(),
                        height = size.height.toFloat(),
                    )
                    val first = geometry.hitTest(down.position)
                    if (first == null) {
                        down.consume()
                        // 等抬手，避免把这次触摸留给下一个手势。
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            change.consume()
                            if (!change.pressed) break
                        }
                        return@awaitEachGesture
                    }

                    var selection = listOf(first)
                    onPointsChange(selection)
                    down.consume()
                    var tracking = true
                    while (tracking) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (change.pressed) {
                            val hit = geometry.hitTest(change.position)
                            if (hit != null) {
                                val extended = AppLockPattern.extend(selection, hit)
                                if (extended != selection) {
                                    selection = extended
                                    onPointsChange(selection)
                                }
                            }
                            change.consume()
                        } else {
                            change.consume()
                            tracking = false
                        }
                    }
                    if (selection.isNotEmpty()) {
                        onFinish(selection)
                    }
                }
            },
    ) {
        val side = minOf(size.width, size.height)
        val padding = side * 0.16f
        val step = (side - padding * 2f) / 2f
        fun center(index: Int): Offset = Offset(
            x = padding + (index % 3) * step,
            y = padding + (index / 3) * step,
        )

        points.zipWithNext().forEach { (from, to) ->
            drawLine(
                color = IosBlue.copy(alpha = 0.55f),
                start = center(from),
                end = center(to),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        for (index in 0..8) {
            val selected = index in points
            drawCircle(
                color = if (selected) IosBlue else IosBlueSoft,
                radius = if (selected) 19.dp.toPx() else 16.dp.toPx(),
                center = center(index),
            )
            drawCircle(
                color = if (selected) Color.White else IosBlue.copy(alpha = 0.4f),
                radius = 5.dp.toPx(),
                center = center(index),
            )
        }
    }
}

private class PatternPadGeometry(
    width: Float,
    height: Float,
) {
    private val side = minOf(width, height)
    private val padding = side * 0.16f
    private val step = (side - padding * 2f) / 2f
    private val hitRadius = maxOf(step * 0.42f, 24f)

    private fun center(index: Int): Offset = Offset(
        x = padding + (index % 3) * step,
        y = padding + (index / 3) * step,
    )

    fun hitTest(position: Offset): Int? {
        for (index in 0..8) {
            if ((center(index) - position).getDistance() <= hitRadius) {
                return index
            }
        }
        return null
    }
}

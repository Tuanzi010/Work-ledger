package com.workledger.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.platform.LocalDensity
import com.workledger.app.ui.theme.IosBlue
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.IosLabel
import com.workledger.app.ui.theme.IosSecondaryLabel
import com.workledger.app.ui.theme.IosSeparator
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.SystemBackground
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.motionTween
import kotlin.math.roundToInt

enum class TopBarMark {
    BRAND,
    STATISTICS,
    PROFILE,
}

@Composable
fun WorkLedgerTopBar(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    leadingMark: TopBarMark = TopBarMark.BRAND,
    collapsed: Boolean = false,
    testTag: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    val detail = onBack != null
    val reduceMotion = LocalReduceMotion.current
    val fontScale = LocalDensity.current.fontScale
    val showBrandMark = fontScale < 1.6f
    val glassProgress = rememberLiquidGlassProgress()
    // The top bar uses one tuned surface; it is no longer user-adjustable.
    val backgroundOpacity = 0.86f
    val glassIntensity = rememberLiquidGlassIntensity()
    val standardGlass = LocalLiquidGlassRenderQuality.current ==
        LiquidGlassRenderQuality.STANDARD
    val collapseProgress by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.StandardMillis,
            reduceMotion = reduceMotion,
        ),
        label = "top-bar-collapse",
    )
    val verticalPadding = lerp(8.dp, 3.dp, collapseProgress)
    val rowHeight = lerp(48.dp, 40.dp, collapseProgress)
    val markSize = lerp(40.dp, 30.dp, collapseProgress)
    val titleSize = lerp(24.sp, 18.sp, collapseProgress)
    val titleLineHeight = lerp(30.sp, 24.sp, collapseProgress)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(SystemBackground)
            .drawBehind {
                if (glassProgress > 0f) {
                    drawRect(
                        color = liquidGlassTopBarBaseColor(
                            glassProgress = glassProgress,
                            backgroundOpacity = backgroundOpacity,
                        ),
                    )
                    if (standardGlass) {
                        drawRect(
                            brush = liquidGlassTopBarBrush(
                                progress = glassProgress,
                                intensity = glassIntensity,
                            ),
                        )
                        drawRect(
                            brush = liquidGlassFrostBrush(
                                progress = glassProgress,
                                intensity = glassIntensity,
                            ),
                        )
                        drawRect(
                            color = LiquidGlassHighlight.copy(
                                alpha = LiquidGlassHighlight.alpha *
                                    glassProgress *
                                    glassIntensity,
                            ),
                            topLeft = Offset.Zero,
                            size = androidx.compose.ui.geometry.Size(
                                width = size.width,
                                height = 1.dp.toPx(),
                            ),
                        )
                    }
                }
                // 无卡片边界的顶栏用一层极淡的品牌光晕建立层次，
                // 只参与绘制，不参与测量，也不遮挡下面的内容。
                val glowRadius = if (standardGlass) 88.dp.toPx() else 56.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            IosBlue.copy(
                                alpha = (if (standardGlass) 0.10f else 0.05f) *
                                    (1f - collapseProgress * 0.72f),
                            ),
                            Color.Transparent,
                        ),
                        center = Offset(20.dp.toPx(), 28.dp.toPx()),
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = Offset(20.dp.toPx(), 28.dp.toPx()),
                )
            }
            .statusBarsPadding()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 2.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (detail) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "返回",
                                onClick = onBack!!,
                            )
                            .semantics { contentDescription = "返回" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(markSize)
                                .clip(CircleShape)
                                .background(IosBlueSoft.copy(alpha = 0.9f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "‹",
                                style = MaterialTheme.typography.headlineMedium,
                                color = IosBlue,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                } else if (showBrandMark) {
                    LedgerTopBarMark(mark = leadingMark, markSize = markSize)
                    Spacer(Modifier.width(10.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = rowHeight),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() }
                                .then(
                                    if (testTag != null) {
                                        Modifier.testTag("${testTag}_title")
                                    } else {
                                        Modifier
                                    },
                                ),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = titleSize,
                                lineHeight = titleLineHeight,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = IosLabel,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        trailing()
                    }
                    AnimatedVisibility(
                        visible = !collapsed,
                        enter = fadeIn(
                            motionTween(
                                WorkLedgerMotion.FastMillis,
                                reduceMotion,
                            ),
                        ) + expandVertically(
                            motionTween(
                                WorkLedgerMotion.StandardMillis,
                                reduceMotion,
                            ),
                        ),
                        exit = fadeOut(
                            motionTween(
                                WorkLedgerMotion.InstantMillis,
                                reduceMotion,
                            ),
                        ) + shrinkVertically(
                            motionTween(
                                WorkLedgerMotion.StandardMillis,
                                reduceMotion,
                            ),
                        ),
                    ) {
                        Text(
                            text = subtitle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 1.dp)
                                .then(
                                    if (testTag != null) {
                                        Modifier.testTag("${testTag}_subtitle")
                                    } else {
                                        Modifier
                                    },
                                ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            ),
                            color = IosSecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(
                        IosSeparator.copy(
                            alpha = maxOf(
                                0.42f * collapseProgress,
                                0.72f * glassProgress,
                            ),
                        ),
                    ),
            )
        }
    }
}

/**
 * 根页面把滚动位置交给顶栏，但顶栏不反向持有页面滚动状态。
 * 24dp 后才折叠，避免轻微回弹时在展开/折叠之间抖动。
 */
@Composable
internal fun rememberTopBarCollapsed(scrollState: ScrollState): Boolean {
    val threshold = with(LocalDensity.current) { 24.dp.roundToPx() }
    val collapsed = remember(scrollState, threshold) {
        derivedStateOf { scrollState.value > threshold }
    }
    return collapsed.value
}

@Composable
private fun LedgerTopBarMark(
    mark: TopBarMark,
    markSize: Dp = 30.dp,
) {
    val shape = RoundedCornerShape(markSize * 0.34f)
    Box(
        modifier = Modifier
            .size(markSize)
            .testTag("top_bar_mark_${mark.name.lowercase()}")
            .shadow(2.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4AA3FF),
                        IosBlue,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(markSize * 0.55f)) {
            val stroke = 1.6.dp.toPx()
            when (mark) {
                TopBarMark.BRAND -> {
                    drawCircle(
                        color = Color.White,
                        radius = size.minDimension * 0.39f,
                        style = Stroke(width = stroke),
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width / 2f, size.height * 0.32f),
                        end = Offset(size.width / 2f, size.height * 0.54f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width / 2f, size.height * 0.54f),
                        end = Offset(size.width * 0.65f, size.height * 0.64f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width * 0.50f, size.height * 0.12f),
                        end = Offset(size.width * 0.50f, size.height * 0.20f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }

                TopBarMark.STATISTICS -> {
                    val barWidth = size.width * 0.16f
                    val radius = CornerRadius(barWidth / 2f)
                    val baseline = size.height * 0.82f
                    listOf(
                        Triple(0.16f, 0.26f, 0.82f),
                        Triple(0.42f, 0.44f, 0.82f),
                        Triple(0.68f, 0.62f, 0.82f),
                    ).forEach { (x, heightRatio, endY) ->
                        val barHeight = size.height * heightRatio
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(
                                x = size.width * x,
                                y = size.height * endY - barHeight,
                            ),
                            size = Size(barWidth, barHeight),
                            cornerRadius = radius,
                        )
                    }
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(size.width * 0.12f, baseline),
                        end = Offset(size.width * 0.88f, baseline),
                        strokeWidth = stroke * 0.8f,
                        cap = StrokeCap.Round,
                    )
                }

                TopBarMark.PROFILE -> {
                    drawCircle(
                        color = Color.White,
                        radius = size.minDimension * 0.17f,
                        center = Offset(size.width / 2f, size.height * 0.32f),
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.48f),
                        size = Size(size.width * 0.56f, size.height * 0.42f),
                        style = Stroke(
                            width = stroke * 1.5f,
                            cap = StrokeCap.Round,
                        ),
                    )
                }
            }
        }
    }
}

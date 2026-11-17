package com.workledger.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import com.workledger.app.domain.LiquidGlassIntensity
import com.workledger.app.domain.SurfaceOpacity
import com.workledger.app.ui.theme.IosBlueSoft
import com.workledger.app.ui.theme.LocalReduceMotion
import com.workledger.app.ui.theme.WorkLedgerMotion
import com.workledger.app.ui.theme.motionTween

enum class LiquidGlassRenderQuality {
    STANDARD,
    LIGHT,
}

/**
 * 低内存、省电和减少动态效果场景使用轻量玻璃：
 * 保留底色与交互，减少渐变、高光、阴影和持续动画的绘制成本。
 */
fun resolveLiquidGlassRenderQuality(
    lowRamDevice: Boolean,
    memoryClassMb: Int,
    powerSaveMode: Boolean,
    reduceMotion: Boolean,
): LiquidGlassRenderQuality =
    if (lowRamDevice || memoryClassMb in 1..192 || powerSaveMode || reduceMotion) {
        LiquidGlassRenderQuality.LIGHT
    } else {
        LiquidGlassRenderQuality.STANDARD
    }

val LocalLiquidGlassRenderQuality = staticCompositionLocalOf {
    LiquidGlassRenderQuality.STANDARD
}

/**
 * 外观偏好只在组合树中传播，不参与收入、工时或数据库逻辑。
 */
val LocalLiquidGlassEnabled = compositionLocalOf { false }
val LocalBottomBarBackgroundOpacity = compositionLocalOf {
    SurfaceOpacity.DEFAULT_BOTTOM_PERCENT / 100f
}
val LocalLiquidGlassIntensity = compositionLocalOf {
    LiquidGlassIntensity.DEFAULT_PERCENT / 100f
}

internal val LiquidGlassBorder = Color(0xE8FFFFFF)
internal val LiquidGlassHighlight = Color(0xBFFFFFFF)

internal fun liquidGlassBorderColor(dark: Boolean): Color =
    if (dark) Color(0x665A6A80) else LiquidGlassBorder

internal fun liquidGlassHighlightColor(dark: Boolean): Color =
    if (dark) Color(0x33FFFFFF) else LiquidGlassHighlight

@Composable
internal fun rememberLiquidGlassProgress(): Float {
    val enabled = LocalLiquidGlassEnabled.current
    val reduceMotion = LocalReduceMotion.current
    val target = if (enabled) 1f else 0f
    if (LocalLiquidGlassRenderQuality.current == LiquidGlassRenderQuality.LIGHT) {
        return target
    }
    return animateFloatAsState(
        targetValue = target,
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.StandardMillis,
            reduceMotion = reduceMotion,
        ),
        label = "liquid-glass-progress",
    ).value
}

@Composable
internal fun rememberBottomBarBackgroundOpacity(): Float {
    val target = LocalBottomBarBackgroundOpacity.current.coerceIn(0f, 1f)
    val reduceMotion = LocalReduceMotion.current
    if (LocalLiquidGlassRenderQuality.current == LiquidGlassRenderQuality.LIGHT) {
        return target
    }
    return animateFloatAsState(
        targetValue = target,
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.FastMillis,
            reduceMotion = reduceMotion,
        ),
        label = "bottom-bar-background-opacity",
    ).value
}

@Composable
internal fun rememberLiquidGlassIntensity(): Float {
    val target = LocalLiquidGlassIntensity.current.coerceIn(0f, 1f)
    val reduceMotion = LocalReduceMotion.current
    if (LocalLiquidGlassRenderQuality.current == LiquidGlassRenderQuality.LIGHT) {
        return target
    }
    return animateFloatAsState(
        targetValue = target,
        animationSpec = motionTween(
            durationMillis = WorkLedgerMotion.FastMillis,
            reduceMotion = reduceMotion,
        ),
        label = "liquid-glass-intensity",
    ).value
}

internal fun surfaceOpacityFactor(percent: Int): Float =
    SurfaceOpacity.normalize(percent) / 100f

internal fun liquidGlassIntensityFactor(percent: Int): Float =
    LiquidGlassIntensity.normalize(percent) / 100f

internal fun effectiveSurfaceOpacity(
    configuredOpacity: Float,
    glassProgress: Float,
): Float {
    val opacity = configuredOpacity.coerceIn(0f, 1f)
    val progress = glassProgress.coerceIn(0f, 1f)
    return 1f - (1f - opacity) * progress
}

internal fun liquidGlassTopBarBaseColor(
    glassProgress: Float,
    backgroundOpacity: Float,
    dark: Boolean = false,
): Color {
    val opacity = effectiveSurfaceOpacity(backgroundOpacity, glassProgress)
    val base = if (dark) Color(0xFF1B1D22) else Color.White
    return base.copy(alpha = 0.72f * opacity * glassProgress)
}

internal fun liquidGlassTopBarBrush(
    progress: Float,
    intensity: Float = 1f,
    dark: Boolean = false,
): Brush {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeIntensity = intensity.coerceIn(0f, 1f)
    val frost = if (dark) Color(0xFF29313C) else Color(0xFFF8FBFF)
    val tint = if (dark) Color(0xFF182432) else Color(0xFFEAF4FF)
    return Brush.linearGradient(
        colorStops = arrayOf(
            0f to (if (dark) Color(0xFF39414D) else Color.White).copy(
                alpha = (if (dark) 0.10f else 0.28f) *
                    safeProgress * safeIntensity,
            ),
            0.38f to frost.copy(
                alpha = 0.20f * safeProgress * safeIntensity,
            ),
            0.76f to tint.copy(
                alpha = 0.24f * safeProgress * safeIntensity,
            ),
            1f to IosBlueSoft.copy(
                alpha = (if (dark) 0.20f else 0.36f) *
                    safeProgress * safeIntensity,
            ),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
}

internal fun liquidGlassBottomBarBrush(
    progress: Float,
    intensity: Float = 1f,
    dark: Boolean = false,
): Brush {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeIntensity = intensity.coerceIn(0f, 1f)
    val frost = if (dark) Color(0xFF29313C) else Color(0xFFF8FBFF)
    val tint = if (dark) Color(0xFF182432) else Color(0xFFE8F3FF)
    return Brush.linearGradient(
        colorStops = arrayOf(
            0f to (if (dark) Color(0xFF39414D) else Color.White).copy(
                alpha = (if (dark) 0.10f else 0.30f) *
                    safeProgress * safeIntensity,
            ),
            0.34f to frost.copy(
                alpha = 0.18f * safeProgress * safeIntensity,
            ),
            0.74f to tint.copy(
                alpha = 0.22f * safeProgress * safeIntensity,
            ),
            1f to IosBlueSoft.copy(
                alpha = (if (dark) 0.18f else 0.32f) *
                    safeProgress * safeIntensity,
            ),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
}

internal fun liquidGlassSelectionBrush(
    progress: Float,
    intensity: Float = 1f,
    dark: Boolean = false,
): Brush {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeIntensity = intensity.coerceIn(0f, 1f)
    val warm = if (dark) Color(0xFF2B3542) else Color(0xFFEFF7FF)
    return Brush.linearGradient(
        colorStops = arrayOf(
            0f to (if (dark) Color(0xFF39414D) else Color.White).copy(
                alpha = (if (dark) 0.08f else 0.30f) *
                    safeProgress * safeIntensity,
            ),
            0.55f to warm.copy(
                alpha = 0.22f * safeProgress * safeIntensity,
            ),
            1f to IosBlueSoft.copy(
                alpha = (if (dark) 0.22f else 0.42f) *
                    safeProgress * safeIntensity,
            ),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
}

/**
 * Soft frost and inner reflection for the glass surfaces. This is a static
 * draw layer rather than a full-screen background blur, so low-memory and
 * power-save devices can skip it without changing layout or hit targets.
 */
internal fun liquidGlassFrostBrush(
    progress: Float,
    intensity: Float,
    dark: Boolean = false,
): Brush {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeIntensity = intensity.coerceIn(0f, 1f)
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0f to (if (dark) Color(0xFF6F7888) else Color.White).copy(
                alpha = (if (dark) 0.035f else 0.10f) *
                    safeProgress * safeIntensity,
            ),
            0.42f to Color.Transparent,
            0.78f to (if (dark) Color(0xFF26384D) else Color(0xFFD9E9FF)).copy(
                alpha = 0.055f * safeProgress * safeIntensity,
            ),
            1f to (if (dark) Color(0xFF6F7888) else Color.White).copy(
                alpha = (if (dark) 0.045f else 0.12f) *
                    safeProgress * safeIntensity,
            ),
        ),
    )
}

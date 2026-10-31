package com.workledger.app.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 1.0.6 起全站共用的动效策略。
 *
 * 页面只认 90/160/220/320ms 四档时长；系统关闭动画或用户在设置中
 * 开启“减少动态效果”时，状态仍然变化，但过渡时长归零，按压反馈保留。
 */
object WorkLedgerMotion {
    const val InstantMillis = 90
    const val FastMillis = 160
    const val StandardMillis = 220
    const val EmphasizedMillis = 320

    const val PressScale = 0.97f
    const val SpringDampingRatio = 0.9f
    const val SpringStiffness = 560f

    val StandardEasing: Easing = FastOutSlowInEasing
    val EmphasizedEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun duration(baseMillis: Int, reduceMotion: Boolean): Int =
        if (reduceMotion) 0 else baseMillis
}

/** 应用内“减少动态效果”偏好 + 系统动画开关合并后的有效状态。 */
val LocalReduceMotion = staticCompositionLocalOf { false }

fun resolveReduceMotion(
    appPreference: Boolean,
    systemAnimationsEnabled: Boolean,
): Boolean = appPreference || !systemAnimationsEnabled

fun <T> motionTween(
    durationMillis: Int,
    reduceMotion: Boolean,
    easing: Easing = WorkLedgerMotion.StandardEasing,
): TweenSpec<T> = tween(
    durationMillis = WorkLedgerMotion.duration(durationMillis, reduceMotion),
    easing = easing,
)

fun <T> motionSpring(
    reduceMotion: Boolean,
    dampingRatio: Float = WorkLedgerMotion.SpringDampingRatio,
    stiffness: Float = WorkLedgerMotion.SpringStiffness,
): AnimationSpec<T> = if (reduceMotion) {
    snap()
} else {
    spring(
        dampingRatio = dampingRatio,
        stiffness = stiffness,
    )
}

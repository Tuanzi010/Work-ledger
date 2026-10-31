package com.workledger.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

enum class WorkLedgerWindowClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

/**
 * Shared window decisions keep phone, split-screen, foldable and tablet
 * behavior consistent without maintaining a second navigation shell.
 */
data class WorkLedgerWindowSpec(
    val windowClass: WorkLedgerWindowClass,
    val contentMaxWidthDp: Float,
    val horizontalPagePaddingDp: Float,
    val stackRecordContextBar: Boolean,
    val stackSectionHeader: Boolean,
    val bottomBarItemHeightDp: Float,
    val shortWindow: Boolean,
)

internal fun resolveWorkLedgerWindowSpec(
    widthDp: Float,
    heightDp: Float,
    fontScale: Float,
): WorkLedgerWindowSpec {
    val safeWidth = widthDp.coerceAtLeast(0f)
    val safeHeight = heightDp.coerceAtLeast(0f)
    val safeFontScale = fontScale.coerceAtLeast(1f)
    val windowClass = when {
        safeWidth < 600f -> WorkLedgerWindowClass.COMPACT
        safeWidth < 840f -> WorkLedgerWindowClass.MEDIUM
        else -> WorkLedgerWindowClass.EXPANDED
    }
    val contentMaxWidth = when (windowClass) {
        WorkLedgerWindowClass.COMPACT -> 600f
        WorkLedgerWindowClass.MEDIUM -> 720f
        WorkLedgerWindowClass.EXPANDED -> 840f
    }
    val horizontalPadding = when {
        safeWidth < 360f -> 12f
        windowClass == WorkLedgerWindowClass.COMPACT -> 16f
        windowClass == WorkLedgerWindowClass.MEDIUM -> 24f
        else -> 32f
    }

    return WorkLedgerWindowSpec(
        windowClass = windowClass,
        contentMaxWidthDp = contentMaxWidth,
        horizontalPagePaddingDp = horizontalPadding,
        stackRecordContextBar = safeWidth < 360f || safeFontScale >= 1.6f,
        stackSectionHeader = safeWidth < 360f || safeFontScale >= 1.5f,
        bottomBarItemHeightDp = if (safeFontScale >= 1.35f) 64f else 52f,
        shortWindow = safeHeight < 480f,
    )
}

val LocalWorkLedgerWindowSpec = staticCompositionLocalOf {
    resolveWorkLedgerWindowSpec(
        widthDp = 360f,
        heightDp = 800f,
        fontScale = 1f,
    )
}

/**
 * Uses spare tablet/foldable width as breathing room while keeping the
 * readable single-column task flow and all runtime state in one place.
 */
@Composable
fun WorkLedgerAdaptiveFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("adaptive_frame"),
    ) {
        val density = LocalDensity.current
        val spec = remember(maxWidth, maxHeight, density.fontScale) {
            resolveWorkLedgerWindowSpec(
                widthDp = maxWidth.value,
                heightDp = maxHeight.value,
                fontScale = density.fontScale,
            )
        }

        CompositionLocalProvider(LocalWorkLedgerWindowSpec provides spec) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = spec.contentMaxWidthDp.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .testTag("adaptive_content"),
                content = content,
            )
        }
    }
}

internal fun tabStateDescription(selected: Boolean): String =
    if (selected) "当前页面" else "未选中"

internal fun toggleStateDescription(checked: Boolean): String =
    if (checked) "已开启" else "已关闭"

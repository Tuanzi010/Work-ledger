package com.workledger.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.workledger.app.domain.ThemeMode

private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** True for the resolved app theme, including a manual light/dark override. */
val LocalLedgerDarkTheme = staticCompositionLocalOf { false }

@Suppress("DEPRECATION")
@Composable
fun WorkLedgerTheme(
    dynamicColorEnabled: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = themeMode.isDark(isSystemInDarkTheme())
    val systemDynamic = dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        systemDynamic && darkTheme -> dynamicDarkColorScheme(context)
        systemDynamic -> dynamicLightColorScheme(context)
        darkTheme -> ledgerMaterialScheme(LedgerPalette.Dark, dark = true)
        else -> ledgerMaterialScheme(LedgerPalette.Light, dark = false)
    }
    val palette = if (systemDynamic) {
        dynamicLedgerPalette(colorScheme)
    } else {
        if (darkTheme) LedgerPalette.Dark else LedgerPalette.Light
    }

    // Assignment happens before MaterialTheme provides the new scheme, so all
    // legacy aliases read the same palette during this composition.
    LedgerPaletteRegistry.current = palette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            val window = activity.window
            view.setBackgroundColor(palette.systemBackground.toArgb())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLedgerDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}

private fun ledgerMaterialScheme(
    palette: LedgerPalette,
    dark: Boolean,
): ColorScheme {
    val base = if (dark) {
        darkColorScheme(
            primary = palette.blue,
            onPrimary = Color(0xFF001D36),
            primaryContainer = palette.blueSoft,
            onPrimaryContainer = palette.label,
            secondary = palette.green,
            onSecondary = Color(0xFF00210E),
            secondaryContainer = palette.greenSoft,
            onSecondaryContainer = palette.label,
            tertiary = palette.orange,
            onTertiary = Color(0xFF2B1700),
            tertiaryContainer = palette.orangeSoft,
            onTertiaryContainer = palette.label,
            background = palette.systemBackground,
            onBackground = palette.label,
            surface = palette.elevatedBackground,
            onSurface = palette.label,
            surfaceVariant = palette.fill,
            onSurfaceVariant = palette.secondaryLabel,
            outline = palette.separator,
            outlineVariant = palette.fillSecondary,
            error = palette.red,
            onError = Color(0xFF3A090B),
            errorContainer = palette.redSoft,
            onErrorContainer = palette.label,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = palette.blue,
            onPrimary = Color.White,
            primaryContainer = palette.blueSoft,
            onPrimaryContainer = palette.blue,
            secondary = palette.green,
            onSecondary = Color.White,
            secondaryContainer = palette.greenSoft,
            onSecondaryContainer = palette.label,
            tertiary = palette.orange,
            onTertiary = Color.White,
            tertiaryContainer = palette.orangeSoft,
            onTertiaryContainer = palette.orange,
            background = palette.systemBackground,
            onBackground = palette.label,
            surface = palette.elevatedBackground,
            onSurface = palette.label,
            surfaceVariant = palette.fill,
            onSurfaceVariant = palette.secondaryLabel,
            outline = palette.separator,
            outlineVariant = palette.fill,
            error = palette.red,
            onError = Color.White,
            errorContainer = palette.redSoft,
            onErrorContainer = palette.red,
            scrim = Color.Black,
        )
    }
    return base
}

/** Maps Android 12+ wallpaper colors into every legacy semantic alias. */
private fun dynamicLedgerPalette(scheme: ColorScheme): LedgerPalette {
    val fillSecondary = lerp(scheme.surfaceVariant, scheme.background, 0.46f)
    val indigo = lerp(scheme.primary, scheme.tertiary, 0.28f)
    val teal = lerp(scheme.secondary, scheme.primary, 0.42f)
    return LedgerPalette(
        systemBackground = scheme.background,
        elevatedBackground = scheme.surface,
        label = scheme.onBackground,
        secondaryLabel = scheme.onSurfaceVariant,
        tertiaryLabel = lerp(scheme.onSurfaceVariant, scheme.outline, 0.34f),
        separator = scheme.outlineVariant,
        fill = scheme.surfaceVariant,
        fillSecondary = fillSecondary,
        blue = scheme.primary,
        blueSoft = scheme.primaryContainer,
        green = scheme.secondary,
        greenSoft = scheme.secondaryContainer,
        orange = scheme.tertiary,
        orangeSoft = scheme.tertiaryContainer,
        red = scheme.error,
        redSoft = scheme.errorContainer,
        indigo = indigo,
        indigoSoft = lerp(scheme.primaryContainer, scheme.tertiaryContainer, 0.35f),
        teal = teal,
        tealSoft = lerp(
            scheme.secondaryContainer,
            scheme.primaryContainer,
            0.42f,
        ),
        gray = scheme.secondary,
        snackbarBackground = scheme.inverseSurface,
    )
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

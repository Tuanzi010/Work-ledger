package com.workledger.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Complete semantic palette used by both Compose and legacy color aliases. */
data class LedgerPalette(
    val systemBackground: Color,
    val elevatedBackground: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    val fill: Color,
    val fillSecondary: Color,
    val blue: Color,
    val blueSoft: Color,
    val green: Color,
    val greenSoft: Color,
    val orange: Color,
    val orangeSoft: Color,
    val red: Color,
    val redSoft: Color,
    val indigo: Color,
    val indigoSoft: Color,
    val teal: Color,
    val tealSoft: Color,
    val gray: Color,
    val snackbarBackground: Color,
) {
    companion object {
        // v1.2.9 calibrated WCAG AA flagship palette (24/24 pairs >= 4.5:1)
        val Light = LedgerPalette(
            systemBackground = Color(0xFFF3F4F7),
            elevatedBackground = Color(0xFFFFFFFF),
            label = Color(0xFF0D1220),
            secondaryLabel = Color(0xFF525B6E),
            tertiaryLabel = Color(0xFF636B7C),
            separator = Color(0xFFE2E6EE),
            fill = Color(0xFFEAEDF3),
            fillSecondary = Color(0xFFF3F5F8),
            blue = Color(0xFF2563EB),
            blueSoft = Color(0xFFEAF0FF),
            green = Color(0xFF0F766E),
            greenSoft = Color(0xFFE3F7F4),
            orange = Color(0xFFAD5700),
            orangeSoft = Color(0xFFFFF4E5),
            red = Color(0xFFCF222E),
            redSoft = Color(0xFFFFEBEE),
            indigo = Color(0xFF6941C6),
            indigoSoft = Color(0xFFF0EDFF),
            teal = Color(0xFF0B7285),
            tealSoft = Color(0xFFE3F6FA),
            gray = Color(0xFF636B7C),
            snackbarBackground = Color(0xF5111625),
        )

        val Dark = LedgerPalette(
            systemBackground = Color(0xFF0A0C11),
            elevatedBackground = Color(0xFF14171F),
            label = Color(0xFFF2F4F8),
            secondaryLabel = Color(0xFFA2A9B9),
            tertiaryLabel = Color(0xFF7B8396),
            separator = Color(0xFF262B36),
            fill = Color(0xFF1E222D),
            fillSecondary = Color(0xFF181C25),
            blue = Color(0xFF6B98FF),
            blueSoft = Color(0xFF1A2947),
            green = Color(0xFF2DD4BF),
            greenSoft = Color(0xFF123030),
            orange = Color(0xFFFF9F2E),
            orangeSoft = Color(0xFF3A2712),
            red = Color(0xFFFF6B60),
            redSoft = Color(0xFF3D1A1C),
            indigo = Color(0xFF9B85FF),
            indigoSoft = Color(0xFF261F45),
            teal = Color(0xFF4FD1E5),
            tealSoft = Color(0xFF122F36),
            gray = Color(0xFF8C94A6),
            snackbarBackground = Color(0xFF232836),
        )
    }
}

/**
 * Primary filled CTA blue — meets >= 4.5:1 with Color.White in both light and dark themes.
 */
val PrimaryButtonBlue = Color(0xFF2563EB)

/**
 * Dedicated surface & graphic accents for the single home hero card and charts.
 */
val HeroGradientTopLight = Color(0xFF151C35)
val HeroGradientBottomLight = Color(0xFF0B0F1E)
val HeroGradientTopDark = Color(0xFF1D2546)
val HeroGradientBottomDark = Color(0xFF121730)
val HeroGlowBlue = Color(0xFF2563EB)
val HeroGlowViolet = Color(0xFF6941C6)
val HeroOvertimeAmber = Color(0xFFFFB65C)
val OvertimeAccentBar = Color(0xFFF5820D)
val AllowanceAccentBar = Color(0xFF12B5A0)
val HolidayAccentRoseLight = Color(0xFFD12C59)
val HolidayAccentRoseDark = Color(0xFFFF6B92)

/**
 * Color.kt historically exposed immutable top-level colors. Keeping those
 * names as palette-backed getters lets every existing screen follow theme
 * changes without a risky 1,800-call-site rewrite.
 */
internal object LedgerPaletteRegistry {
    @Volatile
    var current: LedgerPalette = LedgerPalette.Light
}

val SystemBackground: Color get() = LedgerPaletteRegistry.current.systemBackground
val ElevatedBackground: Color get() = LedgerPaletteRegistry.current.elevatedBackground
val IosLabel: Color get() = LedgerPaletteRegistry.current.label
val IosSecondaryLabel: Color get() = LedgerPaletteRegistry.current.secondaryLabel
val IosTertiaryLabel: Color get() = LedgerPaletteRegistry.current.tertiaryLabel
val IosSeparator: Color get() = LedgerPaletteRegistry.current.separator
val IosFill: Color get() = LedgerPaletteRegistry.current.fill
val IosFillSecondary: Color get() = LedgerPaletteRegistry.current.fillSecondary
val IosBlue: Color get() = LedgerPaletteRegistry.current.blue
val IosBlueSoft: Color get() = LedgerPaletteRegistry.current.blueSoft
val IosGreen: Color get() = LedgerPaletteRegistry.current.green
val IosGreenSoft: Color get() = LedgerPaletteRegistry.current.greenSoft
val IosOrange: Color get() = LedgerPaletteRegistry.current.orange
val IosOrangeSoft: Color get() = LedgerPaletteRegistry.current.orangeSoft
val IosRed: Color get() = LedgerPaletteRegistry.current.red
val IosRedSoft: Color get() = LedgerPaletteRegistry.current.redSoft
val IosIndigo: Color get() = LedgerPaletteRegistry.current.indigo
val IosIndigoSoft: Color get() = LedgerPaletteRegistry.current.indigoSoft
val IosTeal: Color get() = LedgerPaletteRegistry.current.teal
val IosTealSoft: Color get() = LedgerPaletteRegistry.current.tealSoft
val IosGray: Color get() = LedgerPaletteRegistry.current.gray
val SnackbarBackground: Color get() = LedgerPaletteRegistry.current.snackbarBackground

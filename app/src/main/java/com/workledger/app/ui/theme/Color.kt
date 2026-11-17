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
        val Light = LedgerPalette(
            systemBackground = Color(0xFFF2F2F7),
            elevatedBackground = Color(0xFFFFFFFF),
            label = Color(0xFF1C1C1E),
            secondaryLabel = Color(0xFF636366),
            tertiaryLabel = Color(0xFF6E6E73),
            separator = Color(0xFFD1D1D6),
            fill = Color(0xFFE9E9EB),
            fillSecondary = Color(0xFFF2F2F7),
            blue = Color(0xFF0062CC),
            blueSoft = Color(0xFFE5F1FF),
            green = Color(0xFF1F7A38),
            greenSoft = Color(0xFFE8F7EC),
            orange = Color(0xFFA65300),
            orangeSoft = Color(0xFFFFF4E5),
            red = Color(0xFFC62828),
            redSoft = Color(0xFFFFEBEA),
            indigo = Color(0xFF5856D6),
            indigoSoft = Color(0xFFEDEDFC),
            teal = Color(0xFF08798A),
            tealSoft = Color(0xFFE5F7FA),
            gray = Color(0xFF6E6E73),
            snackbarBackground = Color(0xF21C1C1E),
        )

        val Dark = LedgerPalette(
            systemBackground = Color(0xFF101114),
            elevatedBackground = Color(0xFF1C1C20),
            label = Color(0xFFF2F2F7),
            secondaryLabel = Color(0xFFB6B6BE),
            tertiaryLabel = Color(0xFF92929A),
            separator = Color(0xFF3A3A3F),
            fill = Color(0xFF2C2C31),
            fillSecondary = Color(0xFF232327),
            blue = Color(0xFF69AFFF),
            blueSoft = Color(0xFF18324E),
            green = Color(0xFF70D68B),
            greenSoft = Color(0xFF173A25),
            orange = Color(0xFFFFB867),
            orangeSoft = Color(0xFF422B14),
            red = Color(0xFFFF7B7B),
            redSoft = Color(0xFF481D20),
            indigo = Color(0xFFAAA8FF),
            indigoSoft = Color(0xFF2D2B52),
            teal = Color(0xFF68D2DF),
            tealSoft = Color(0xFF163A3E),
            gray = Color(0xFFA1A1A8),
            snackbarBackground = Color(0xFF303036),
        )
    }
}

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

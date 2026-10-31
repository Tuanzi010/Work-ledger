package com.workledger.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.workledger.app.ui.tabStateDescription
import com.workledger.app.ui.toggleStateDescription
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityContrastTest {
    @Test
    fun semanticTextAndAccentColorsMeetWcagAaOnLightSurfaces() {
        val foregrounds = listOf(
            "label" to IosLabel,
            "secondary" to IosSecondaryLabel,
            "tertiary" to IosTertiaryLabel,
            "blue" to IosBlue,
            "green" to IosGreen,
            "orange" to IosOrange,
            "red" to IosRed,
            "indigo" to IosIndigo,
            "teal" to IosTeal,
        )
        val backgrounds = listOf(
            "white" to ElevatedBackground,
            "system" to SystemBackground,
        )

        foregrounds.forEach { (name, foreground) ->
            backgrounds.forEach { (backgroundName, background) ->
                val ratio = contrastRatio(foreground, background)
                assertTrue(
                    "$name on $backgroundName contrast=$ratio",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun whiteLabelsStayReadableOnPrimaryFilledControls() {
        listOf(IosBlue, IosGreen, IosOrange, IosRed, IosIndigo, IosTeal)
            .forEach { color ->
                assertTrue(
                    "white on $color contrast=${contrastRatio(Color.White, color)}",
                    contrastRatio(Color.White, color) >= 4.5,
                )
            }
    }

    @Test
    fun stateDescriptionsDoNotRelyOnColorAlone() {
        assertEquals("当前页面", tabStateDescription(true))
        assertEquals("未选中", tabStateDescription(false))
        assertEquals("已开启", toggleStateDescription(true))
        assertEquals("已关闭", toggleStateDescription(false))
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        return (max(firstLuminance, secondLuminance) + 0.05) /
            (min(firstLuminance, secondLuminance) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val component = value.toDouble()
            return if (component <= 0.04045) {
                component / 12.92
            } else {
                ((component + 0.055) / 1.055).pow(2.4)
            }
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }
}

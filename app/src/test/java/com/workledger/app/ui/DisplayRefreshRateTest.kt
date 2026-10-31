package com.workledger.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayRefreshRateTest {
    @Test
    fun sixtyNinetyAndOneHundredTwentyHertzDevicesAllKeepTheirMode() {
        listOf(60f, 90f, 120f).forEach { rate ->
            assertEquals(
                rate,
                selectPreferredRefreshRateHz(
                    supportedRefreshRates = listOf(rate),
                    fallbackRefreshRate = 60f,
                ),
                0f,
            )
        }
    }

    @Test
    fun highestSupportedRefreshRateWins() {
        assertEquals(
            120f,
            selectPreferredRefreshRateHz(
                supportedRefreshRates = listOf(60f, 90f, 120f, 0f),
                fallbackRefreshRate = 60f,
            ),
            0f,
        )
    }

    @Test
    fun invalidSupportedRateUsesValidFallback() {
        assertEquals(
            90f,
            selectPreferredRefreshRateHz(
                supportedRefreshRates = listOf(-1f, 0f, 500f),
                fallbackRefreshRate = 90f,
            ),
            0f,
        )
        assertEquals(
            60f,
            selectPreferredRefreshRateHz(
                supportedRefreshRates = listOf(-1f, 0f, 500f),
                fallbackRefreshRate = 500f,
            ),
            0f,
        )
    }

    @Test
    fun refreshRateStatusIsReadable() {
        assertEquals("自动选择设备最高刷新率", refreshRateStatusLabel(null))
        assertEquals("120 Hz · 已请求最高档", refreshRateStatusLabel(120f))
        assertEquals("自动选择设备最高刷新率", refreshRateStatusLabel(0f))
    }

    @Test
    fun surfaceOpacityFactorNormalizesTheStoredPercentage() {
        assertEquals(0f, surfaceOpacityFactor(0), 0.0001f)
        assertEquals(0.82f, surfaceOpacityFactor(82), 0.0001f)
        assertEquals(1f, surfaceOpacityFactor(140), 0.0001f)
    }

    @Test
    fun liquidGlassIntensityAllowsFullyTransparentDecoration() {
        assertEquals(0f, liquidGlassIntensityFactor(-1), 0.0001f)
        assertEquals(0.82f, liquidGlassIntensityFactor(82), 0.0001f)
        assertEquals(1f, liquidGlassIntensityFactor(140), 0.0001f)
    }

    @Test
    fun glassDisabledRestoresOpaqueBaseSurface() {
        assertEquals(
            1f,
            effectiveSurfaceOpacity(configuredOpacity = 0.4f, glassProgress = 0f),
            0.0001f,
        )
        assertEquals(
            0.4f,
            effectiveSurfaceOpacity(configuredOpacity = 0.4f, glassProgress = 1f),
            0.0001f,
        )
        assertEquals(
            0f,
            effectiveSurfaceOpacity(configuredOpacity = 0f, glassProgress = 1f),
            0.0001f,
        )
    }
}

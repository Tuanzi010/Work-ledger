package com.workledger.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidGlassQualityTest {
    @Test
    fun standardHardwareKeepsFullGlassRendering() {
        assertEquals(
            LiquidGlassRenderQuality.STANDARD,
            resolveLiquidGlassRenderQuality(
                lowRamDevice = false,
                memoryClassMb = 512,
                powerSaveMode = false,
                reduceMotion = false,
            ),
        )
    }

    @Test
    fun lowRamDeviceUsesLightRendering() {
        assertEquals(
            LiquidGlassRenderQuality.LIGHT,
            resolveLiquidGlassRenderQuality(
                lowRamDevice = true,
                memoryClassMb = 512,
                powerSaveMode = false,
                reduceMotion = false,
            ),
        )
    }

    @Test
    fun lowMemoryClassUsesLightRendering() {
        assertEquals(
            LiquidGlassRenderQuality.LIGHT,
            resolveLiquidGlassRenderQuality(
                lowRamDevice = false,
                memoryClassMb = 192,
                powerSaveMode = false,
                reduceMotion = false,
            ),
        )
        assertEquals(
            LiquidGlassRenderQuality.STANDARD,
            resolveLiquidGlassRenderQuality(
                lowRamDevice = false,
                memoryClassMb = 193,
                powerSaveMode = false,
                reduceMotion = false,
            ),
        )
    }

    @Test
    fun powerSaveOrReduceMotionUsesLightRendering() {
        assertEquals(
            LiquidGlassRenderQuality.LIGHT,
            resolveLiquidGlassRenderQuality(
                lowRamDevice = false,
                memoryClassMb = 512,
                powerSaveMode = true,
                reduceMotion = false,
            ),
        )
        assertEquals(
            LiquidGlassRenderQuality.LIGHT,
            resolveLiquidGlassRenderQuality(
                lowRamDevice = false,
                memoryClassMb = 512,
                powerSaveMode = false,
                reduceMotion = true,
            ),
        )
    }
}

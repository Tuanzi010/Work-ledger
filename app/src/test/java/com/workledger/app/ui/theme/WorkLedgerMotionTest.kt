package com.workledger.app.ui.theme

import androidx.compose.animation.core.SnapSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkLedgerMotionTest {
    @Test
    fun reduceMotionCollapsesTweensToZeroWithoutChangingTokens() {
        assertEquals(220, WorkLedgerMotion.duration(WorkLedgerMotion.StandardMillis, false))
        assertEquals(0, WorkLedgerMotion.duration(WorkLedgerMotion.StandardMillis, true))
        assertEquals(320, WorkLedgerMotion.EmphasizedMillis)
    }

    @Test
    fun reduceMotionUsesSnapWhileNormalModeKeepsSpring() {
        assertTrue(motionSpring<Float>(reduceMotion = true) is SnapSpec)
        assertTrue(motionSpring<Float>(reduceMotion = false) !is SnapSpec)
        val tween = motionTween<Float>(
            durationMillis = WorkLedgerMotion.FastMillis,
            reduceMotion = true,
        )
        assertEquals(0, tween.durationMillis)
    }

    @Test
    fun effectiveReduceMotionHonoursEitherUserOrSystemPreference() {
        assertEquals(false, resolveReduceMotion(false, true))
        assertEquals(true, resolveReduceMotion(true, true))
        assertEquals(true, resolveReduceMotion(false, false))
    }
}

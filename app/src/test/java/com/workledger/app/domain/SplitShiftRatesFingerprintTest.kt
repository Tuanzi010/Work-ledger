package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * v1.2.8 分班次工价对结算指纹的影响。
 *
 * 开关关闭时指纹必须与 v1.2.7 完全一致，否则升级会把历史结算全标「依据已变化」。
 */
class SplitShiftRatesFingerprintTest {
    private val date = LocalDate.of(2026, 10, 29)

    private fun context(settings: UserSettings) = PlanningContext(
        settings = settings,
        cycle = settings.payCycleFor(YearMonth.from(date)),
        today = date,
    )

    private fun baseSettings(
        enabled: Boolean = false,
        dayRateCents: Int = 0,
        nightRateCents: Int = 0,
    ) = UserSettings(
        incomeMode = IncomeMode.HOURLY,
        hourlyRateCents = 2_500,
        splitShiftRatesEnabled = enabled,
        dayShiftHourlyRateCents = dayRateCents,
        nightShiftHourlyRateCents = nightRateCents,
    )

    @Test
    fun disabledSwitchKeepsFingerprintIdenticalToV127() {
        val baseline = CycleCloseoutEngine.fingerprint(context(baseSettings()))

        // 开关关闭时，班次工价即便有值也不参与指纹
        val withRatesButDisabled = CycleCloseoutEngine.fingerprint(
            context(baseSettings(dayRateCents = 3_000, nightRateCents = 3_500)),
        )

        assertEquals(baseline, withRatesButDisabled)
    }

    @Test
    fun enablingSwitchChangesFingerprint() {
        val disabled = CycleCloseoutEngine.fingerprint(context(baseSettings()))
        val enabled = CycleCloseoutEngine.fingerprint(
            context(baseSettings(enabled = true)),
        )

        assertNotEquals(disabled, enabled)
    }

    @Test
    fun changingShiftRateWhileEnabledChangesFingerprint() {
        val before = CycleCloseoutEngine.fingerprint(
            context(baseSettings(enabled = true, dayRateCents = 3_000)),
        )
        val after = CycleCloseoutEngine.fingerprint(
            context(baseSettings(enabled = true, dayRateCents = 3_100)),
        )

        assertNotEquals(before, after)
    }

    @Test
    fun enabledFingerprintIsStableAcrossRepeatedCalls() {
        val settings = baseSettings(
            enabled = true,
            dayRateCents = 3_000,
            nightRateCents = 3_500,
        )

        assertEquals(
            CycleCloseoutEngine.fingerprint(context(settings)),
            CycleCloseoutEngine.fingerprint(context(settings)),
        )
    }
}

package com.workledger.app.ui

import android.app.Activity
import android.os.Build
import kotlin.math.roundToInt

/**
 * Prefer the fastest mode exposed by the display. Invalid and suspiciously
 * low values are ignored so a vendor bug cannot pin the UI below 60 Hz.
 */
internal fun selectPreferredRefreshRateHz(
    supportedRefreshRates: Iterable<Float>,
    fallbackRefreshRate: Float = 60f,
): Float {
    val bestSupported = supportedRefreshRates
        .filter { rate -> rate.isFinite() && rate >= 30f && rate <= 240f }
        .maxOrNull()
    if (bestSupported != null) return bestSupported

    return fallbackRefreshRate
        .takeIf { rate -> rate.isFinite() && rate in 30f..240f }
        ?: 60f
}

internal fun refreshRateStatusLabel(rateHz: Float?): String {
    val rate = rateHz
        ?.takeIf { value -> value.isFinite() && value in 30f..240f }
        ?.roundToInt()
    return if (rate == null) {
        "自动选择设备最高刷新率"
    } else {
        "$rate Hz · 已请求最高档"
    }
}

/**
 * Android's frame-rate hint is best-effort: the system still owns thermal and
 * power decisions. The preference is applied once per activity instance.
 */
@Suppress("DEPRECATION")
internal fun Activity.enableHighestRefreshRate(): Float {
    val currentDisplay = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            windowManager.defaultDisplay
        }
    }.getOrNull()
    val supportedRates = runCatching {
        currentDisplay?.supportedModes.orEmpty().map { mode -> mode.refreshRate }
    }.getOrDefault(emptyList())
    val fallbackRate = runCatching {
        currentDisplay?.refreshRate ?: 60f
    }.getOrDefault(60f)
    val selectedRate = selectPreferredRefreshRateHz(
        supportedRefreshRates = supportedRates,
        fallbackRefreshRate = fallbackRate,
    )
    val preferredMode = runCatching {
        currentDisplay?.supportedModes
            ?.filter { mode ->
                mode.refreshRate.isFinite() &&
                    mode.refreshRate >= 30f &&
                    mode.refreshRate <= 240f
            }
            ?.maxByOrNull { mode -> mode.refreshRate }
    }.getOrNull()

    runCatching {
        window.attributes = window.attributes.apply {
            preferredRefreshRate = selectedRate
            preferredMode?.let { mode ->
                preferredDisplayModeId = mode.modeId
            }
        }
    }
    return selectedRate
}

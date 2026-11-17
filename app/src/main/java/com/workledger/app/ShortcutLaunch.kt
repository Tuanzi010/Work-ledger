package com.workledger.app

import java.time.LocalDate

/**
 * Static shortcut actions are intentionally separate from notification extras:
 * the launcher action must remain stable even if an older notification is
 * restored after an app upgrade.
 */
enum class ShortcutTarget {
    TODAY_RECORD,
    YESTERDAY_RECORD,
    STATISTICS,
}

fun shortcutTargetForAction(action: String?): ShortcutTarget? = when (action) {
    MainActivity.ACTION_SHORTCUT_TODAY -> ShortcutTarget.TODAY_RECORD
    MainActivity.ACTION_SHORTCUT_YESTERDAY -> ShortcutTarget.YESTERDAY_RECORD
    MainActivity.ACTION_SHORTCUT_STATISTICS -> ShortcutTarget.STATISTICS
    else -> null
}

/** Record shortcuts always resolve from the current local date, never build time. */
fun ShortcutTarget.recordDate(today: LocalDate): LocalDate? = when (this) {
    ShortcutTarget.TODAY_RECORD -> today
    ShortcutTarget.YESTERDAY_RECORD -> today.minusDays(1)
    ShortcutTarget.STATISTICS -> null
}

/** The app lock is authoritative: shortcut routing waits until unlock completes. */
fun shortcutMayRoute(
    appLockLoaded: Boolean,
    appLockActive: Boolean,
    sessionUnlocked: Boolean,
): Boolean = appLockLoaded && (!appLockActive || sessionUnlocked)

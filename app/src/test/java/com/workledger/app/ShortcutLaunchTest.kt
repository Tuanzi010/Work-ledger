package com.workledger.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShortcutLaunchTest {
    @Test
    fun staticShortcutActionsMapToStableTargets() {
        assertEquals(
            ShortcutTarget.TODAY_RECORD,
            shortcutTargetForAction(MainActivity.ACTION_SHORTCUT_TODAY),
        )
        assertEquals(
            ShortcutTarget.YESTERDAY_RECORD,
            shortcutTargetForAction(MainActivity.ACTION_SHORTCUT_YESTERDAY),
        )
        assertEquals(
            ShortcutTarget.STATISTICS,
            shortcutTargetForAction(MainActivity.ACTION_SHORTCUT_STATISTICS),
        )
        assertNull(shortcutTargetForAction("com.workledger.app.action.UNKNOWN"))
        assertNull(shortcutTargetForAction(null))
    }

    @Test
    fun recordDatesUseTheCurrentLocalDayAndHandleCrossMonth() {
        val today = LocalDate.of(2027, 1, 1)

        assertEquals(
            today,
            ShortcutTarget.TODAY_RECORD.recordDate(today),
        )
        assertEquals(
            LocalDate.of(2026, 12, 31),
            ShortcutTarget.YESTERDAY_RECORD.recordDate(today),
        )
        assertNull(ShortcutTarget.STATISTICS.recordDate(today))
    }

    @Test
    fun shortcutRoutingWaitsForLockConfigurationAndUnlock() {
        assertTrue(shortcutMayRoute(true, appLockActive = false, sessionUnlocked = false))
        assertTrue(shortcutMayRoute(true, appLockActive = true, sessionUnlocked = true))
        assertTrue(!shortcutMayRoute(false, appLockActive = false, sessionUnlocked = true))
        assertTrue(!shortcutMayRoute(true, appLockActive = true, sessionUnlocked = false))
    }

    @Test
    fun shortcutResourceContainsThreeEnabledExplicitIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parser = context.resources.getXml(R.xml.shortcuts)
        val ids = linkedSetOf<String>()
        var enabledCount = 0
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (
                parser.eventType == XmlPullParser.START_TAG &&
                parser.name == "shortcut"
            ) {
                ids += parser.getAttributeValue(androidNamespace, "shortcutId")
                if (parser.getAttributeValue(androidNamespace, "enabled") == "true") {
                    enabledCount++
                }
            }
            if (
                parser.eventType == XmlPullParser.START_TAG &&
                parser.name == "intent"
            ) {
                assertEquals(
                    "com.workledger.app.MainActivity",
                    parser.getAttributeValue(androidNamespace, "targetClass"),
                )
                assertEquals(
                    "com.workledger.app",
                    parser.getAttributeValue(androidNamespace, "targetPackage"),
                )
            }
            parser.next()
        }

        assertEquals(setOf("record_today", "record_yesterday", "view_statistics"), ids)
        assertEquals(3, enabledCount)
    }

    private companion object {
        const val androidNamespace = "http://schemas.android.com/apk/res/android"
    }
}

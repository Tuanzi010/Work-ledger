package com.workledger.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WidgetSnapshot
import com.workledger.app.ui.theme.WorkLedgerTheme
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReminderSettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val snapshot = WidgetSnapshot(
        profileName = "默认工作",
        todayStatus = "今天 8h",
        weekSummary = "本周 40h · 出勤 5 天",
        hint = "已记录，轻触查看或修改",
        targetLabel = "本月 40h / 160h · 25%",
        targetProgress = 25,
    )

    @Test
    fun testNotificationButtonCallsCallbackAndShowsMonthlyTargetPreview() {
        var clicked = false
        composeRule.setContent {
            WorkLedgerTheme {
                ReminderSettingsScreen(
                    settings = UserSettings(),
                    today = LocalDate.of(2026, 10, 30),
                    widgetSnapshot = snapshot,
                    notificationsEnabled = true,
                    onRequestNotifications = {},
                    onSendTestNotification = { clicked = true },
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("reminder_test_notification")
            .assertIsDisplayed()
            .performClick()
        composeRule.runOnIdle { assertTrue(clicked) }
        composeRule.onNodeWithTag("reminder_widget_preview").assertIsDisplayed()
    }

    @Test
    fun testNotificationButtonIsHiddenWithoutPermission() {
        composeRule.setContent {
            WorkLedgerTheme {
                ReminderSettingsScreen(
                    settings = UserSettings(),
                    today = LocalDate.of(2026, 10, 30),
                    widgetSnapshot = snapshot,
                    notificationsEnabled = false,
                    onRequestNotifications = {},
                    onSendTestNotification = {},
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithTag("reminder_test_notification").assertDoesNotExist()
        composeRule.onNodeWithTag("reminder_notification_permission").assertIsDisplayed()
    }
}

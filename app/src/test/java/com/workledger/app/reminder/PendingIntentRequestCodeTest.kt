package com.workledger.app.reminder

import com.workledger.app.domain.ReminderActionPlanner
import com.workledger.app.domain.ReminderKind
import com.workledger.app.widget.WorkLedgerWidgetProvider
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * PendingIntent 的相等性判定忽略 extras 与 flags，只看
 * requestCode + component + action + data + type + categories。
 * 通知动作和桌面小组件都指向 MainActivity 且都没有设置 action，
 * 所以只要 requestCode 段位重叠，FLAG_UPDATE_CURRENT 就会让后创建的一方
 * 覆盖另一方的 extras —— 表现为「去记一笔」退化成只打开 App，
 * 或点小组件却弹出记账面板。
 */
class PendingIntentRequestCodeTest {
    private val widgetCodes = listOf(
        WorkLedgerWidgetProvider.REQUEST_OPEN,
        WorkLedgerWidgetProvider.REQUEST_QUICK,
    )

    private fun notificationActionCodes(): List<Int> = buildList {
        ReminderKind.entries.forEach { kind ->
            ReminderActionPlanner.actions(kind).forEachIndexed { index, _ ->
                add(
                    ReminderNotifications.ACTION_REQUEST_CODE_BASE +
                        kind.ordinal * 10 + index,
                )
                add(
                    ReminderNotifications.ACTION_REQUEST_CODE_BASE +
                        kind.ordinal * 10 + index +
                        ReminderNotifications.TEST_REQUEST_OFFSET,
                )
            }
        }
    }

    @Test
    fun notificationActionsNeverShareARequestCodeWithTheWidget() {
        val codes = notificationActionCodes()

        assertFalse(codes.isEmpty())
        codes.forEach { code ->
            assertFalse(
                "通知动作 requestCode $code 与小组件冲突",
                widgetCodes.contains(code),
            )
        }
    }

    @Test
    fun notificationActionRequestCodesAreUnique() {
        val codes = notificationActionCodes()

        assertFalse(
            "通知动作 requestCode 出现重复：$codes",
            codes.size != codes.toSet().size,
        )
    }
}

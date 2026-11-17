package com.workledger.app.domain

/**
 * 通知上的快捷动作只描述意图，具体 PendingIntent 由通知层创建。
 * 这样可以在纯 JVM 测试里固定每个提醒提供哪些按钮。
 */
enum class ReminderActionType {
    QUICK_RECORD,
    OPEN_STATISTICS,
    OPEN_SETTINGS,
    SNOOZE,
}

data class ReminderAction(
    val type: ReminderActionType,
    val label: String,
)

object ReminderActionPlanner {
    const val SNOOZE_MINUTES = 30

    fun actions(kind: ReminderKind): List<ReminderAction> = when (kind) {
        ReminderKind.END_OF_DAY -> listOf(
            ReminderAction(ReminderActionType.QUICK_RECORD, "去记一笔"),
            ReminderAction(ReminderActionType.SNOOZE, "稍后提醒"),
        )

        ReminderKind.MONTH_END -> listOf(
            ReminderAction(ReminderActionType.OPEN_STATISTICS, "查看统计"),
            ReminderAction(ReminderActionType.SNOOZE, "稍后提醒"),
        )

        ReminderKind.BACKUP -> listOf(
            ReminderAction(ReminderActionType.OPEN_SETTINGS, "打开设置"),
            ReminderAction(ReminderActionType.SNOOZE, "稍后提醒"),
        )
    }
}

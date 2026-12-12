package com.workledger.app.ui

enum class MainTab(
    val label: String,
    val testTag: String,
) {
    RECORD("记时", "tab_record"),
    STATISTICS("统计", "tab_stats"),
    PROFILE("我的", "tab_profile"),
}

enum class ProfileRoute {
    HOME,
    SETTINGS,
    GLOBAL_SEARCH,
    EXPERIMENTAL,
    PROFILES,
    INCOME,
    INCOME_ADJUSTMENTS,
    OVERTIME,
    WORK,
    SHIFT_TEMPLATES,
    TEMPLATE_EDITOR,
    RECORD_TEMPLATES,
    ROTATION,
    HOLIDAYS,
    REMINDERS,
    SECURITY,
    DATA_HEALTH,
    AUTO_BACKUP,
    ABOUT,
    PROJECT_ABOUT,
    OPEN_SOURCE,
    OPEN_SOURCE_DETAIL,
}

enum class StatisticsRoute {
    HOME,
    RECORDS,
    REPORTS,
    CLOSE_OUT,
}

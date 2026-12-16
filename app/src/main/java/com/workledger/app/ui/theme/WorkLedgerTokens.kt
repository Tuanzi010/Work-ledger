package com.workledger.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * v1.2.9 全站统一布局尺度。4dp 基础栅格，卡片靠色差不靠描边。
 */
object WorkLedgerTokens {
    // 页面节奏
    val PageHorizontal = 16.dp
    val TopBarToContent = 10.dp
    val SectionGap = 20.dp
    val SectionTitleGap = 8.dp
    val CardGap = 12.dp

    // 卡片与控件
    val CardPadding = 16.dp
    val CardRadius = 22.dp
    val PrimaryCardRadius = 26.dp
    val InnerRadius = 14.dp
    val TopBarRadius = 26.dp
    val ButtonRadius = 26.dp
    val RowMinHeight = 56.dp
    val TouchTarget = 48.dp
    val InputMinHeight = 52.dp
    val IconTile = 36.dp

    // 底部悬浮导航占位（首页有今日操作条 + 小巧居中底栏，其余页为小巧居中底栏）
    val BottomContentInset = 112.dp
    val HomeBottomContentInset = 188.dp
}

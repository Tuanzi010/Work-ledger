package com.workledger.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 1.0.4 起全站共用的布局尺度。
 *
 * 页面优先使用这些 token，避免同类组件在不同页面出现 10/12/14/16/18dp
 * 混用。4dp 是基础栅格，间距只从这里取。
 */
object WorkLedgerTokens {
    // 页面节奏
    val PageHorizontal = 16.dp
    val TopBarToContent = 12.dp
    val SectionGap = 20.dp
    val SectionTitleGap = 8.dp
    val CardGap = 12.dp

    // 卡片与控件
    val CardPadding = 16.dp
    val CardRadius = 18.dp
    val PrimaryCardRadius = 20.dp
    val InnerRadius = 12.dp
    val TopBarRadius = 26.dp
    val ButtonRadius = 14.dp
    val RowMinHeight = 56.dp
    val TouchTarget = 48.dp
    val InputMinHeight = 52.dp
    val IconTile = 32.dp

    // 底部悬浮导航占位
    val BottomContentInset = 112.dp
}


package com.workledger.app.domain

import java.util.Locale

enum class SettingsSearchId {
    REDUCE_MOTION,
    REFRESH_RATE,
    EXPERIMENTAL,
    PROFILES,
    REMINDERS,
    SECURITY,
    DATA_HEALTH,
    BACKUP,
    ENCRYPTED_BACKUP,
    SETTINGS_BACKUP,
    RESTORE_BACKUP,
    EXPORT_CSV,
    IMPORT_CSV,
    ABOUT,
    PROJECT_ABOUT,
}

data class SettingsSearchEntry(
    val id: SettingsSearchId,
    val title: String,
    val subtitle: String,
    val section: String,
    val keywords: String,
)

object SettingsSearch {
    val entries: List<SettingsSearchEntry> = listOf(
        SettingsSearchEntry(
            id = SettingsSearchId.REDUCE_MOTION,
            title = "减少动态效果",
            subtitle = "页面切换与展开立即完成",
            section = "外观与交互",
            keywords = "动效 动画 过渡 弹簧 motion",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.REFRESH_RATE,
            title = "高刷新率适配",
            subtitle = "查看当前显示刷新率状态",
            section = "外观与交互",
            keywords = "屏幕 帧率 120Hz 90Hz display refresh",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.EXPERIMENTAL,
            title = "实验功能",
            subtitle = "液态玻璃与 Miuix 控件",
            section = "外观与交互",
            keywords = "液态玻璃 透明度 Miuix 实验 liquid glass",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.PROFILES,
            title = "工作档案",
            subtitle = "新建、切换或管理独立工作配置",
            section = "工作与提醒",
            keywords = "工作 档案 切换 profile",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.REMINDERS,
            title = "提醒与小组件",
            subtitle = "下班、月末与定期备份提醒",
            section = "工作与提醒",
            keywords = "通知 小组件 桌面 提醒 reminder widget",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.SECURITY,
            title = "应用锁",
            subtitle = "PIN、图案与生物识别",
            section = "安全与数据",
            keywords = "密码 指纹 面容 图案 锁定 PIN biometric",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.DATA_HEALTH,
            title = "数据体检",
            subtitle = "检查异常工时、重复日期与备份状态",
            section = "安全与数据",
            keywords = "诊断 健康 重复 异常 data health",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.BACKUP,
            title = "完整备份 JSON",
            subtitle = "导出全部工时、设置和日历数据",
            section = "安全与数据",
            keywords = "备份 导出 JSON 完整 backup export",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.ENCRYPTED_BACKUP,
            title = "加密备份 JSON",
            subtitle = "密码加密并跨设备恢复",
            section = "安全与数据",
            keywords = "加密 密码 AES 备份 backup password",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.SETTINGS_BACKUP,
            title = "仅设置备份",
            subtitle = "只保存当前档案的设置，不含工时记录",
            section = "安全与数据",
            keywords = "设置 备份 配置 preferences settings backup",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.RESTORE_BACKUP,
            title = "从 JSON 恢复",
            subtitle = "校验预览后恢复本机数据",
            section = "安全与数据",
            keywords = "恢复 备份 导入 JSON 还原 restore import",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.EXPORT_CSV,
            title = "导出 CSV",
            subtitle = "保存工时记录表格",
            section = "安全与数据",
            keywords = "CSV Excel 导出 表格 export",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.IMPORT_CSV,
            title = "导入 CSV",
            subtitle = "字段映射预览后按日期合并",
            section = "安全与数据",
            keywords = "CSV Excel 导入 映射 表格 import",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.ABOUT,
            title = "关于与隐私",
            subtitle = "版本、本地存储与产品说明",
            section = "关于",
            keywords = "关于 隐私 版本 about privacy",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.PROJECT_ABOUT,
            title = "关于此项目",
            subtitle = "GitHub、MIT 协议与第三方开源库",
            section = "关于",
            keywords = "关于 项目 开源 许可 GitHub MIT 第三方 about project license",
        ),
    )

    fun search(query: String): List<SettingsSearchEntry> {
        val tokens = normalize(query)
            .split(' ')
            .filter(String::isNotBlank)
        if (tokens.isEmpty()) return entries
        return entries.filter { entry ->
            val haystack = normalize(
                "${entry.title} ${entry.subtitle} ${entry.section} ${entry.keywords}",
            )
            tokens.all(haystack::contains)
        }
    }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
}

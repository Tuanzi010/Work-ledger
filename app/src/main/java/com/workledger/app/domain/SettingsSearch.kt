package com.workledger.app.domain

import java.util.Locale

enum class SettingsSearchId {
    GLOBAL_SEARCH,
    REDUCE_MOTION,
    THEME_MODE,
    DYNAMIC_COLOR,
    REFRESH_RATE,
    EXPERIMENTAL,
    RECORD_TEMPLATES,
    SHIFT_TEMPLATE_APPLY,
    INCOME_SETTINGS,
    PROFILES,
    REMINDERS,
    SECURITY,
    DATA_HEALTH,
    AUTO_BACKUP,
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
            id = SettingsSearchId.GLOBAL_SEARCH,
            title = "全库搜索",
            subtitle = "记录、设置、模板与开源许可一次查找",
            section = "查找",
            keywords = "搜索 查找 记录 模板 许可 search global",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.REDUCE_MOTION,
            title = "减少动态效果",
            subtitle = "页面切换与展开立即完成",
            section = "外观与交互",
            keywords = "动效 动画 过渡 弹簧 motion",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.THEME_MODE,
            title = "显示模式",
            subtitle = "跟随系统、浅色或深色",
            section = "外观与交互",
            keywords = "深色 浅色 夜间 白天 跟随系统 主题 外观 dark light theme mode",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.DYNAMIC_COLOR,
            title = "莫奈动态取色",
            subtitle = "跟随系统壁纸颜色，Android 12 及以上可用",
            section = "外观与交互",
            keywords = "主题 颜色 取色 莫奈 壁纸 动态色 Monet dynamic color material you",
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
            id = SettingsSearchId.RECORD_TEMPLATES,
            title = "记录模板",
            subtitle = "开启后在记一笔中保存与套用",
            section = "快捷录入",
            keywords = "记录 模板 快捷 套用 record template",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.SHIFT_TEMPLATE_APPLY,
            title = "套用班次",
            subtitle = "开启后在记一笔中快速带入时间",
            section = "快捷录入",
            keywords = "班次 模板 套用 快捷 shift template",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.INCOME_SETTINGS,
            title = "收入设置",
            subtitle = "时薪、月薪、周薪、目标周期与加班倍率",
            section = "收入与工资",
            keywords = "收入 工资 时薪 月薪 周薪 每周 目标 自然月 工资周期 加班 节假日 法定 倍率 三倍 3倍 overtime holiday pay goal weekly",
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
            subtitle = "下班、工资周期与定期备份提醒",
            section = "工作与提醒",
            keywords = "通知 小组件 桌面 提醒 reminder widget",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.SECURITY,
            title = "应用锁",
            subtitle = "PIN、自动锁定与最近任务隐私",
            section = "安全与数据",
            keywords = "密码 指纹 面容 图案 锁定 自动 延时 最近任务 截屏 PIN biometric",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.DATA_HEALTH,
            title = "数据体检",
            subtitle = "检查异常工时、重复日期与备份状态",
            section = "安全与数据",
            keywords = "诊断 健康 重复 异常 data health",
        ),
        SettingsSearchEntry(
            id = SettingsSearchId.AUTO_BACKUP,
            title = "自动备份",
            subtitle = "本地目录、轮换频率与运行状态",
            section = "安全与数据",
            keywords = "自动 备份 轮换 目录 SAF JSON backup rotation",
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

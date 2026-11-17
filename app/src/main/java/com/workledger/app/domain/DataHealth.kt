package com.workledger.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DataHealthSeverity(val label: String, val rank: Int) {
    OK("正常", 0),
    INFO("提示", 1),
    WARNING("建议检查", 2),
    ERROR("需要修复", 3),
}

data class DataHealthIssue(
    val severity: DataHealthSeverity,
    val title: String,
    val detail: String,
)

data class DataHealthReport(
    val issues: List<DataHealthIssue>,
    val recordCount: Int,
    val profileCount: Int,
    val checkedAt: LocalDate,
) {
    val highestSeverity: DataHealthSeverity =
        issues.maxByOrNull { it.severity.rank }?.severity ?: DataHealthSeverity.OK

    val isHealthy: Boolean
        get() = highestSeverity.rank <= DataHealthSeverity.INFO.rank

    fun countOf(severity: DataHealthSeverity): Int =
        issues.count { it.severity == severity }

    /** 可保存后反馈给开发者的脱敏摘要，不含备注、金额和具体收入。 */
    fun toDiagnosticText(appVersion: String): String = buildString {
        appendLine("记一笔数据体检摘要")
        appendLine("版本：$appVersion")
        appendLine("检查日期：$checkedAt")
        appendLine("记录数：$recordCount")
        appendLine("工作档案数：$profileCount")
        appendLine("总体状态：${highestSeverity.label}")
        appendLine("问题数：${issues.size}")
        appendLine()
        if (issues.isEmpty()) {
                appendLine("未发现需要处理的问题")
        } else {
            issues.forEachIndexed { index, issue ->
                appendLine("${index + 1}. [${issue.severity.label}] ${issue.title}")
                appendLine("   ${issue.detail}")
            }
        }
        appendLine()
            appendLine("说明：本摘要不含工时备注、金额、姓名或设备信息")
    }
}

object DataHealthAnalyzer {
    fun analyze(
        records: List<WorkDay>,
        templates: List<ShiftTemplate>,
        settings: UserSettings,
        adjustments: List<IncomeAdjustment> = emptyList(),
        today: LocalDate,
        profileCount: Int? = null,
        backupHealth: BackupHealth? = null,
    ): DataHealthReport {
        val issues = mutableListOf<DataHealthIssue>()

        val duplicates = records
            .groupingBy { it.profileId to it.date }
            .eachCount()
            .filterValues { it > 1 }
        if (duplicates.isNotEmpty()) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.ERROR,
                title = "存在重复日期记录",
        detail = "${duplicates.size} 个日期重复，请先导出备份",
            )
        }

        val futureCount = records.count { it.date.isAfter(today) }
        if (futureCount > 0) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.WARNING,
                title = "存在未来日期记录",
        detail = "$futureCount 条记录晚于今天，请检查系统时间",
            )
        }

        val invalidMinutes = records.filter { day ->
            day.totalMinutes < 0 ||
                day.totalMinutes > 24 * 60 ||
                (day.status == DayStatus.WORKING && day.totalMinutes == 0) ||
                (day.status != DayStatus.WORKING && day.totalMinutes != 0)
        }
        if (invalidMinutes.isNotEmpty()) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.ERROR,
                title = "工时数值异常",
        detail = "${invalidMinutes.size} 条工时与状态不一致",
            )
        }

        val templateKeys = templates.map { it.profileId to it.id }.toSet()
        val missingTemplates = records.filter { day ->
            day.shiftTemplateId != null &&
                (day.profileId to day.shiftTemplateId) !in templateKeys
        }
        if (missingTemplates.isNotEmpty()) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.WARNING,
                title = "班次引用缺失",
        detail = "${missingTemplates.size} 条记录引用了已删除班次",
            )
        }

        val rotationMissing = settings.rotationSequence
            .mapNotNull(RotationSlot::decode)
            .filterIsInstance<RotationSlot.Shift>()
            .count { slot ->
                templates.none { template -> template.id == slot.templateId }
            }
        if (rotationMissing > 0) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.WARNING,
                title = "轮班引用缺失",
        detail = "轮班周期有 $rotationMissing 个班次已删除",
            )
        }

        val invalidAdjustments = adjustments.count { adjustment ->
            adjustment.amountCents <= 0 || adjustment.cycleEnd.isBefore(adjustment.cycleStart)
        }
        if (invalidAdjustments > 0) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.ERROR,
                title = "一次性收入数据异常",
        detail = "$invalidAdjustments 条收入调整金额或周期无效",
            )
        }

        if (!settings.hasIncomeConfigured) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.INFO,
                title = "尚未配置收入",
        detail = "统计保留工时汇总，但不显示预计应发",
            )
        }

        if (settings.onboardingComplete && records.isEmpty()) {
            issues += DataHealthIssue(
                severity = DataHealthSeverity.INFO,
                title = "还没有工时记录",
        detail = "从记时页点今天或任意日期开始第一笔",
            )
        }

        val anchor = settings.backupReminderAnchorEpochDay
        val automaticBackupIsHealthy =
            backupHealth?.state == BackupHealthState.HEALTHY
        if (
            settings.backupReminderEnabled &&
            anchor != null &&
            !automaticBackupIsHealthy
        ) {
            val days = ChronoUnit.DAYS.between(LocalDate.ofEpochDay(anchor), today)
            if (days >= settings.backupReminderIntervalDays) {
                issues += DataHealthIssue(
                    severity = DataHealthSeverity.INFO,
                    title = "备份可能已过期",
        detail = "距上次备份 $days 天，建议导出完整备份",
                )
            }
        }

        return DataHealthReport(
            issues = issues.sortedByDescending { it.severity.rank },
            recordCount = records.size,
            profileCount = profileCount
                ?: records.map(WorkDay::profileId).distinct().size.coerceAtLeast(1),
            checkedAt = today,
        )
    }
}

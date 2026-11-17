package com.workledger.app.domain

import java.time.LocalDate

object PendingItemEngine {
    fun pending(context: PlanningContext): List<PendingItem> {
        val cycle = context.cycle
        val settings = context.settings
        val end = minOf(context.today, cycle.end)
        val recordsByDate = context.recordsByDate
        val items = mutableListOf<PendingItem>()
        val explicitPlanning = context.rotationPlan != null ||
            context.calendarOverrides.keys.any(cycle::contains) ||
            (
                settings.recordTemplatesEnabled &&
                    settings.recordTemplates.any(RecordTemplate::enabled)
                )

        if (explicitPlanning || settings.hasIncomeConfigured) {
            val lowerBound = maxOf(
                cycle.start,
                profileStartDate(context),
            )
            var date = lowerBound
            while (!date.isAfter(end)) {
                val resolved = CycleScheduleResolver.resolve(context, date)
                val record = recordsByDate[date]
                if (resolved.isPlannedWorkday && record == null) {
                    items += PendingItem(
                        id = "missing:${context.profile.id}:$date",
                        kind = PendingKind.MISSING_SCHEDULED_DAY,
                        severity = PendingSeverity.WARNING,
                        title = "${date.monthValue}月${date.dayOfMonth}日没有记录",
                        detail = resolved.reason,
                        date = date,
                        actionLabel = "去补记",
                        action = PendingAction.EDIT_DAY,
                    )
                }
                date = date.plusDays(1)
            }
        }

        context.cycleRecords.forEach { record ->
            val oneEndMissing =
                (record.startMinuteOfDay == null) != (record.endMinuteOfDay == null)
            val invalidClock = record.hasClockTimes &&
                WorkLedgerMath.calculateTimedWork(record) == null
            if (oneEndMissing || invalidClock) {
                items += PendingItem(
                    id = "incomplete:${context.profile.id}:${record.date}",
                    kind = PendingKind.INCOMPLETE_TIMED_ENTRY,
                    severity = PendingSeverity.BLOCKER,
                    title = "${record.date.monthValue}月${record.date.dayOfMonth}日时间不完整",
                    detail = "补齐开始与结束时间后再结算",
                    date = record.date,
                    actionLabel = "去处理",
                    action = PendingAction.EDIT_DAY,
                )
            }
            val resolved = CycleScheduleResolver.resolve(context, record.date)
            resolved.conflict?.let { conflict ->
                val canAlignCalendar = record.status != DayStatus.WORKING ||
                    record.totalMinutes > 0
                items += PendingItem(
                    id = "conflict:${context.profile.id}:${record.date}",
                    kind = PendingKind.CALENDAR_CONFLICT,
                    severity = PendingSeverity.WARNING,
                    title = "${record.date.monthValue}月${record.date.dayOfMonth}日安排有冲突",
                    detail = conflict,
                    date = record.date,
                    actionLabel = if (canAlignCalendar) "处理" else "去改记录",
                    action = PendingAction.OPEN_CALENDAR,
                    resolutions = buildList {
                        if (canAlignCalendar) {
                            add(
                                if (record.status == DayStatus.WORKING) {
                                    PendingResolution.MAKEUP_WORK
                                } else {
                                    PendingResolution.MARK_REST
                                },
                            )
                        }
                        add(PendingResolution.EDIT_RECORD)
                    },
                )
            }
        }

        if (!settings.hasIncomeConfigured) {
            items += PendingItem(
                id = "income:${context.profile.id}:${cycle.start}",
                kind = PendingKind.INCOME_NOT_CONFIGURED,
                severity = PendingSeverity.BLOCKER,
                title = "尚未配置收入",
                detail = "配置时薪、月薪或周薪后才能预测与结算",
                actionLabel = "去设置",
                action = PendingAction.OPEN_INCOME,
            )
        }

        val latest = context.latestCloseout
        if (cycle.end.isBefore(context.today) && latest?.status != CloseoutStatus.CLOSED) {
            items += PendingItem(
                id = "close:${context.profile.id}:${cycle.start}",
                kind = PendingKind.CYCLE_NOT_CLOSED,
                severity = PendingSeverity.WARNING,
                title = "本工资周期尚未结算",
                detail = "核对工时与收入后生成本周期结算",
                date = cycle.end,
                actionLabel = "去结算",
                action = PendingAction.OPEN_CLOSEOUT,
            )
        }

        val backupHealth = BackupHealthEvaluator.evaluate(
            settings = settings,
            today = context.today,
        )
        if (backupHealth.needsAttention) {
            items += PendingItem(
                id = "backup:${context.profile.id}",
                kind = PendingKind.BACKUP_STALE,
                severity = PendingSeverity.INFO,
                title = backupHealth.attentionTitle.orEmpty(),
                detail = backupHealth.attentionDetail(
                    intervalDays = settings.autoBackupIntervalDays,
                    lastError = settings.autoBackupLastError,
                ),
                actionLabel = "去备份",
                action = PendingAction.OPEN_BACKUP,
            )
        }

        return items
            .distinctBy(PendingItem::id)
            .sortedWith(
                compareBy<PendingItem> { it.severity.ordinal }
                    .thenBy { it.date ?: LocalDate.MAX }
                    .thenBy { it.id },
            )
    }

    private fun profileStartDate(context: PlanningContext): LocalDate {
        val created = context.profile.createdAt
            .takeIf { it > 0L }
            ?.let {
                java.time.Instant.ofEpochMilli(it)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
            }
        return created ?: context.today.minusDays(14)
    }
}

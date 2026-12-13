package com.workledger.app.domain

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.LocalDate

object CycleCloseoutEngine {
    const val ENGINE_VERSION = 1

    /**
     * Returns the same income lines that will be frozen by [close].
     * The preview never writes data and is also used before the first close.
     */
    fun preview(context: PlanningContext): PayrollSettlement? {
        if (!context.settings.hasIncomeConfigured) return null
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = context.cycleRecords,
            settings = context.settings,
            cycle = context.cycle,
            adjustments = context.adjustments,
            holidayPayMultipliers = context.settings.holidayPayMultipliers(
                context.calendarOverrides,
            ),
            scheduledWorkdayOverrides = context.incomeWorkdayOverrides,
            // 结算预览按整周期冻结，指定日期补贴全部计入。
            asOf = null,
        )
        return PayrollSettlementBuilder.fromIncome(
            cycle = context.cycle,
            income = income,
            adjustments = context.adjustments,
            settledAt = 0L,
        )
    }

    fun check(context: PlanningContext): CloseoutCheckResult {
        val blockers = mutableListOf<CloseoutCheckItem>()
        val warnings = mutableListOf<CloseoutCheckItem>()
        val info = mutableListOf<CloseoutCheckItem>()
        val cycleEnded = context.today.isAfter(context.cycle.end)
        if (!cycleEnded) {
            blockers += CloseoutCheckItem(
                id = "cycle-ended",
                severity = PendingSeverity.BLOCKER,
                title = "周期未结束",
                detail = "工资周期结束后才能结算",
                resolved = false,
            )
        }
        if (!context.settings.hasIncomeConfigured) {
            blockers += CloseoutCheckItem(
                id = "income-configured",
                severity = PendingSeverity.BLOCKER,
                title = "收入设置未完成",
                detail = "配置时薪、月薪或周薪后再结算",
                resolved = false,
            )
        }

        val incomplete = context.cycleRecords.count { record ->
            (record.startMinuteOfDay == null) != (record.endMinuteOfDay == null) ||
                (
                    record.hasClockTimes &&
                        WorkLedgerMath.calculateTimedWork(record) == null
                    )
        }
        val missing = countMissingScheduledDays(context)
        if (incomplete > 0) {
            blockers += CloseoutCheckItem(
                id = "records-complete",
                severity = PendingSeverity.BLOCKER,
                title = "工时记录不完整",
                detail = "$incomplete 条记录缺少时间",
                resolved = false,
            )
        } else if (missing > 0) {
            warnings += CloseoutCheckItem(
                id = "records-complete",
                severity = PendingSeverity.WARNING,
                title = "有 $missing 天没有记录",
                detail = "确认这些计划工作日确实没有出勤",
                resolved = false,
            )
        }

        val conflicts = context.cycleRecords.count {
            CycleScheduleResolver.resolve(context, it.date).conflict != null
        }
        if (conflicts > 0) {
            warnings += CloseoutCheckItem(
                id = "calendar-conflict",
                severity = PendingSeverity.WARNING,
                title = "有 $conflicts 天安排冲突",
                detail = "轮班、日历与记录存在不一致",
                resolved = false,
            )
        }
        val backupHealth = BackupHealthEvaluator.evaluate(
            settings = context.settings,
            today = context.today,
        )
        if (backupHealth.needsAttention) {
            info += CloseoutCheckItem(
                id = "backup-status",
                severity = PendingSeverity.INFO,
                title = backupHealth.attentionTitle.orEmpty(),
                detail = backupHealth.attentionDetail(
                    intervalDays = context.settings.autoBackupIntervalDays,
                    lastError = context.settings.autoBackupLastError,
                ),
                resolved = false,
            )
        }

        val items = blockers + warnings + info
        return CloseoutCheckResult(
            items = items,
            blockers = blockers.size,
            warnings = warnings.size,
            fingerprint = fingerprint(context),
        )
    }

    fun fingerprint(context: PlanningContext): String {
        val digest = MessageDigest.getInstance("SHA-256")
        fun add(value: String) {
            digest.update(value.toByteArray(StandardCharsets.UTF_8))
            digest.update(0)
        }
        add("engine=$ENGINE_VERSION")
        add("profile=${context.profile.id}")
        add("cycle=${context.cycle.start}/${context.cycle.end}")
        add("settings=${sourceSettingsHash(context)}")
        add("calendar=${sourceCalendarHash(context)}")
        context.cycleRecords.sortedBy(WorkDay::date).forEach { record ->
            add(
                "record=${record.date}:${sourceRecordHash(record)}",
            )
        }
        add("adjustments=${sourceAdjustmentsHash(context)}")
        return digest.digest().toHex()
    }

    fun close(
        context: PlanningContext,
        actual: ActualPayInput?,
        closedAtEpochMillis: Long,
    ): CycleCloseout {
        val check = check(context)
        require(check.canClose) { "结算检查仍有阻断项" }
        require(context.today.isAfter(context.cycle.end)) { "周期尚未结束" }
        val income = WorkLedgerMath.calculateIncomeForSettings(
            days = context.cycleRecords,
            settings = context.settings,
            cycle = context.cycle,
            adjustments = context.adjustments,
            holidayPayMultipliers = context.settings.holidayPayMultipliers(
                context.calendarOverrides,
            ),
            scheduledWorkdayOverrides = context.incomeWorkdayOverrides,
            // 正式结算冻结整周期，指定日期补贴全部计入。
            asOf = null,
        )
        val settlement = PayrollSettlementBuilder.fromIncome(
            cycle = context.cycle,
            income = income,
            adjustments = context.adjustments,
            settledAt = closedAtEpochMillis,
        )
        require(settlement.expectedPayCents == income.expectedPayCents)
        require(
            settlement.expectedPayCents == settlement.lines.fold(0L) { total, line ->
                if (line.category == PayrollSettlementLineCategory.DEDUCTION) {
                    total - line.amountCents
                } else {
                    total + line.amountCents
                }
            }.coerceAtLeast(0L),
        ) { "结算明细合计与应发金额不一致" }
        return CycleCloseout(
            profileId = context.profile.id,
            cycleStart = context.cycle.start,
            cycleEnd = context.cycle.end,
            version = 0,
            expectedPayCents = settlement.expectedPayCents,
            actualPayCents = actual?.actualPayCents,
            paidDate = actual?.paidDate,
            note = actual?.note.orEmpty().take(200),
            lines = settlement.lines,
            checkItems = check.items,
            sourceRecordHashes = context.cycleRecords
                .sortedBy(WorkDay::date)
                .associate { it.date to sourceRecordHash(it) },
            sourceSettingsHash = sourceSettingsHash(context),
            sourceAdjustmentsHash = sourceAdjustmentsHash(context),
            incomeMode = context.settings.incomeMode,
            fingerprint = check.fingerprint,
            engineVersion = ENGINE_VERSION,
            status = CloseoutStatus.CLOSED,
            closedAt = closedAtEpochMillis,
        )
    }

    fun isStale(
        snapshot: CycleCloseout,
        context: PlanningContext,
    ): Boolean = staleReasons(snapshot, context).isNotEmpty()

    fun staleReasons(
        snapshot: CycleCloseout,
        context: PlanningContext,
    ): List<StaleReason> = buildList {
        val currentHashes = context.cycleRecords
            .sortedBy(WorkDay::date)
            .associate { it.date to sourceRecordHash(it) }
        val changedDates = (snapshot.sourceRecordHashes.keys + currentHashes.keys)
            .toSortedSet()
            .filter { snapshot.sourceRecordHashes[it] != currentHashes[it] }
        changedDates.forEach { date ->
            add(
                StaleReason(
                    kind = StaleReasonKind.RECORD,
                    date = date,
                    detail = "${date.monthValue}月${date.dayOfMonth}日的记录已修改",
                ),
            )
        }
        if (snapshot.sourceSettingsHash != sourceSettingsHash(context)) {
            add(
                StaleReason(
                    kind = StaleReasonKind.SETTINGS,
                    detail = "收入设置已变化",
                ),
            )
        }
        if (snapshot.sourceAdjustmentsHash != sourceAdjustmentsHash(context)) {
            add(
                StaleReason(
                    kind = StaleReasonKind.ADJUSTMENT,
                    detail = "一次性收入已变化",
                ),
            )
        }
    }

    internal fun sourceRecordHash(record: WorkDay): String = sha256(
        listOf(
            record.date,
            record.status.name,
            record.shift.name,
            record.totalMinutes,
            record.regularMinutes,
            record.overtimeMinutes,
            record.startMinuteOfDay,
            record.endMinuteOfDay,
            record.breakMinutes,
            record.timeRoundingMinutes,
            record.shiftTemplateId,
            record.leaveType?.name,
            record.leavePortion.name,
            record.leavePaid,
            record.updatedAt,
        ).joinToString("|"),
    )

    private fun sourceSettingsHash(context: PlanningContext): String {
        val settings = context.settings
        val base = listOf(
                settings.standardMinutes,
                settings.workdays.sortedBy { it.value },
                settings.incomeMode.name,
                settings.hourlyRateCents,
                settings.monthlySalaryCents,
                settings.workdayOvertimeMultiplierBp,
                settings.offdayOvertimeMultiplierBp,
                settings.workdayOvertimeHourlyRateCents,
                settings.offdayOvertimeHourlyRateCents,
                settings.fixedAllowanceCents,
                settings.attendanceBonusCents,
                settings.mealAllowanceCents,
                settings.transportAllowanceCents,
                settings.deductionCents,
                settings.customIncomeRules,
                settings.payCycleStartDay,
                settings.payCycleEndDay,
                settings.rotationAnchorDate,
                settings.rotationSequence,
        )
        // Keep the pre-v1.1.3 hash for untouched installs so upgrading does
        // not mark every historical closeout as stale. Once holiday pay is
        // configured, its exact dates and multiplier participate in the hash.
        val holidayPay = settings.holidayPay
        val holidaySignature = if (holidayPay == HolidayPaySettings()) {
            emptyList()
        } else {
            listOf(
                "holidayPay=${holidayPay.enabled}:${holidayPay.multiplierBp}:" +
                    holidayPay.dates.sorted().joinToString(","),
            )
        }
        // Weekly fields only participate while weekly payroll is active so
        // untouched monthly closeouts remain stable after upgrading.
        val weeklySignature = if (settings.incomeMode == IncomeMode.WEEKLY) {
            listOf(
                "weeklySalary=${settings.weeklySalaryCents}",
                "weekStartsOn=${settings.weekStartsOn.value}",
            )
        } else {
            emptyList()
        }
        // Same rule for daily pay: only active daily payroll contributes, so
        // untouched hourly/monthly/weekly closeouts keep their old fingerprint.
        val dailySignature = if (settings.incomeMode == IncomeMode.DAILY) {
            listOf("dailySalary=${settings.dailySalaryCents}")
        } else {
            emptyList()
        }
        // Same rule for overtime mode (v1.2.7): only a non-default mode
        // participates, so installs still on 「跟随工时」 keep their old
        // fingerprint and upgrading never marks historical closeouts stale.
        val overtimeSignature = if (
            settings.overtimeMode != OvertimeMode.FOLLOW_STANDARD
        ) {
            listOf(
                "overtimeMode=${settings.overtimeMode.name}",
                "overtimeThreshold=${settings.overtimeCycleThresholdMinutes}",
                "overtimeRestDays=${settings.overtimeRestDaysCountTowardThreshold}",
            )
        } else {
            emptyList()
        }
        // Same rule for split shift rates (v1.2.8): only an enabled switch
        // participates, so upgrading never marks historical closeouts stale.
        val splitShiftSignature = if (settings.splitShiftRatesEnabled) {
            listOf(
                "splitShift=1",
                "dayRate=${settings.dayShiftHourlyRateCents}",
                "nightRate=${settings.nightShiftHourlyRateCents}",
            )
        } else {
            emptyList()
        }
        return sha256(
            (
                base + holidaySignature + weeklySignature + dailySignature +
                    overtimeSignature + splitShiftSignature
                )
                .joinToString("|"),
        )
    }

    /** Calendar overrides participate in the closeout fingerprint so a changed plan is not deduplicated. */
    private fun sourceCalendarHash(context: PlanningContext): String = sha256(
        context.calendarOverrides.values
            .filter { context.cycle.contains(it.date) }
            .sortedBy(CalendarOverride::date)
            .joinToString("|") { override ->
                listOf(
                    override.date,
                    override.type.name,
                    override.label,
                    override.note,
                    override.createdAt,
                    override.updatedAt,
                ).joinToString(":")
            },
    )

    private fun sourceAdjustmentsHash(context: PlanningContext): String = sha256(
        context.adjustments
            .filter {
                it.cycleStart == context.cycle.start &&
                    it.cycleEnd == context.cycle.end
            }
            .sortedBy(IncomeAdjustment::createdAt)
            .joinToString("|") {
                "${it.id}:${it.type.name}:${it.amountCents}:${it.note}:${it.updatedAt}"
            },
    )

    private fun countMissingScheduledDays(context: PlanningContext): Int {
        if (!context.settings.hasIncomeConfigured && context.rotationPlan == null) {
            return 0
        }
        var missing = 0
        var date = maxOf(context.cycle.start, profileStartDate(context))
        val end = minOf(context.today.minusDays(1), context.cycle.end)
        while (!date.isAfter(end)) {
            if (
                date !in context.recordsByDate &&
                CycleScheduleResolver.resolve(context, date).isPlannedWorkday
            ) {
                missing += 1
            }
            date = date.plusDays(1)
        }
        return missing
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

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
        return bytes.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") {
        "%02x".format(it)
    }
}

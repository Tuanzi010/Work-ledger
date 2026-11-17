package com.workledger.app.domain

import java.time.LocalDate

enum class ScheduleSource {
    CUSTOM_CALENDAR,
    OFFICIAL_CALENDAR,
    ROTATION,
    RECORD,
    DEFAULT_WORKDAYS,
    STANDARD,
}

data class ResolvedDay(
    val date: LocalDate,
    val isPlannedWorkday: Boolean,
    val plannedMinutes: Int,
    val status: DayStatus,
    val source: ScheduleSource,
    val templateId: String? = null,
    val leaveType: LeaveType? = null,
    val leavePortion: LeavePortion = LeavePortion.FULL,
    val conflict: String? = null,
    val reason: String,
)

object CycleScheduleResolver {
    fun resolve(
        context: PlanningContext,
        date: LocalDate,
    ): ResolvedDay {
        val settings = context.settings
        val record = context.recordsByDate[date]
        val slot = context.rotationPlan?.slotFor(date)
        val calendar = CalendarResolver.contextOf(
            date = date,
            catalog = context.holidayCatalog,
            overrides = context.calendarOverrides,
        )
        val customNotice = calendar.conflictNotice(
            plannedSlot = slot,
            record = record,
            templates = context.templates,
        )

        val base = when {
            calendar.override?.type?.forcesWorkday == true -> ResolvedDay(
                date = date,
                isPlannedWorkday = true,
                plannedMinutes = settings.standardMinutes,
                status = DayStatus.WORKING,
                source = ScheduleSource.CUSTOM_CALENDAR,
                reason = "按自定义“${calendar.override.displayName}”上班",
            )

            calendar.override?.isDayOff == true -> ResolvedDay(
                date = date,
                isPlannedWorkday = false,
                plannedMinutes = 0,
                status = DayStatus.REST,
                source = ScheduleSource.CUSTOM_CALENDAR,
                reason = "按自定义“${calendar.override.displayName}”休息",
            )

            calendar.mark.forcesWorkday -> ResolvedDay(
                date = date,
                isPlannedWorkday = true,
                plannedMinutes = settings.standardMinutes,
                status = DayStatus.WORKING,
                source = ScheduleSource.OFFICIAL_CALENDAR,
                reason = calendar.mark.detail.ifBlank { "官方调休上班日" },
            )

            calendar.mark.isDayOff -> ResolvedDay(
                date = date,
                isPlannedWorkday = false,
                plannedMinutes = 0,
                status = DayStatus.REST,
                source = ScheduleSource.OFFICIAL_CALENDAR,
                reason = calendar.mark.detail.ifBlank { "官方假期" },
            )

            slot is RotationSlot.Shift -> {
                val template = context.templates.firstOrNull {
                    it.id == slot.templateId
                }
                ResolvedDay(
                    date = date,
                    isPlannedWorkday = true,
                    plannedMinutes = template?.calculation?.roundedMinutes
                        ?: settings.standardMinutes,
                    status = DayStatus.WORKING,
                    source = ScheduleSource.ROTATION,
                    templateId = template?.id,
                    reason = template?.let { "按轮班计划 · ${it.name}" }
                        ?: "按轮班计划上班",
                )
            }

            slot == RotationSlot.Leave -> ResolvedDay(
                date = date,
                isPlannedWorkday = false,
                plannedMinutes = 0,
                status = DayStatus.LEAVE,
                source = ScheduleSource.ROTATION,
                leaveType = LeaveType.ANNUAL,
                reason = "按轮班计划请假",
            )

            slot == RotationSlot.Rest -> ResolvedDay(
                date = date,
                isPlannedWorkday = false,
                plannedMinutes = 0,
                status = DayStatus.REST,
                source = ScheduleSource.ROTATION,
                reason = "按轮班计划休息",
            )

            date.dayOfWeek in settings.workdays -> ResolvedDay(
                date = date,
                isPlannedWorkday = true,
                plannedMinutes = settings.standardMinutes,
                status = DayStatus.WORKING,
                source = ScheduleSource.DEFAULT_WORKDAYS,
                reason = "按工作日设置上班 · ${settings.standardMinutes / 60} 小时",
            )

            else -> ResolvedDay(
                date = date,
                isPlannedWorkday = false,
                plannedMinutes = 0,
                status = DayStatus.REST,
                source = ScheduleSource.DEFAULT_WORKDAYS,
                reason = "按工作日设置休息",
            )
        }

        if (record == null) {
            return base.copy(conflict = base.conflict ?: customNotice)
        }

        val recordStatus = record.status
        val recordMinutes = when (recordStatus) {
            DayStatus.WORKING -> record.totalMinutes
            DayStatus.LEAVE -> scaledLeaveMinutes(
                minutes = settings.standardMinutes,
                portion = record.leavePortion,
            )
            DayStatus.REST -> 0
        }
        val conflict = listOfNotNull(
            base.conflict,
            customNotice,
            when {
                base.status == DayStatus.WORKING && recordStatus != DayStatus.WORKING ->
                    "计划上班，但已有${recordStatus.label}记录"

                base.status == DayStatus.REST && recordStatus == DayStatus.WORKING ->
                    "计划休息，但已有上班记录"

                base.status == DayStatus.LEAVE && recordStatus != DayStatus.LEAVE ->
                    "轮班计划请假，但已有${recordStatus.label}记录"

                recordStatus == DayStatus.WORKING && record.totalMinutes <= 0 ->
                    "上班记录工时为 0"

                else -> null
            },
        ).distinct().firstOrNull()

        return ResolvedDay(
            date = date,
            isPlannedWorkday = recordStatus == DayStatus.WORKING,
            plannedMinutes = recordMinutes,
            status = recordStatus,
            source = ScheduleSource.RECORD,
            templateId = record.shiftTemplateId,
            leaveType = record.leaveType,
            leavePortion = record.leavePortion,
            conflict = conflict,
            reason = "按已有${recordStatus.label}记录",
        )
    }

    private fun scaledLeaveMinutes(
        minutes: Int,
        portion: LeavePortion,
    ): Int = (
        minutes.toLong() * portion.fractionBasisPoints.toLong() / 10_000L
        ).toInt().coerceAtLeast(0)
}

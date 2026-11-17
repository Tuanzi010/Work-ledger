package com.workledger.app.domain

import java.time.LocalDate

object TodaySuggestionEngine {
    fun suggest(
        context: PlanningContext,
        date: LocalDate,
    ): TodaySuggestion? {
        if (context.recordsByDate.containsKey(date)) return null
        if (context.rotationPlan?.slots.isNullOrEmpty()) return null
        val resolved = CycleScheduleResolver.resolve(context, date)
        val rotationSlot = context.rotationPlan?.slotFor(date)

        when (rotationSlot) {
            is RotationSlot.Shift -> {
                val template = context.templates.firstOrNull {
                    it.id == rotationSlot.templateId
                }
                if (template != null && template.calculation != null) {
                    return suggestionFromTemplate(
                        date = date,
                        template = template,
                        source = SuggestionSource.ROTATION,
                        confidence = SuggestionConfidence.HIGH,
                        explanation = "依据：今天的轮班计划",
                        conflict = resolved.conflict,
                    )
                }
            }

            RotationSlot.Rest -> return TodaySuggestion(
                date = date,
                source = SuggestionSource.ROTATION,
                confidence = SuggestionConfidence.HIGH,
                status = DayStatus.REST,
                shift = context.settings.defaultShift,
                startMinuteOfDay = null,
                endMinuteOfDay = null,
                breakMinutes = 0,
                totalMinutes = 0,
                explanation = "依据：今天的轮班计划",
                conflict = resolved.conflict,
            )

            RotationSlot.Leave -> return TodaySuggestion(
                date = date,
                source = SuggestionSource.ROTATION,
                confidence = SuggestionConfidence.HIGH,
                status = DayStatus.LEAVE,
                shift = context.settings.defaultShift,
                startMinuteOfDay = null,
                endMinuteOfDay = null,
                breakMinutes = 0,
                totalMinutes = 0,
                leaveType = LeaveType.ANNUAL,
                explanation = "依据：今天的轮班计划",
                conflict = resolved.conflict,
            )

            null -> Unit
        }

        // Suggestions are opt-in through an explicit rotation plan. Without
        // one, do not infer a shift from templates or historical habits.
        return null
    }

    private fun suggestionFromTemplate(
        date: LocalDate,
        template: ShiftTemplate,
        source: SuggestionSource,
        confidence: SuggestionConfidence,
        explanation: String,
        conflict: String?,
    ): TodaySuggestion {
        val calculation = requireNotNull(template.calculation)
        return TodaySuggestion(
            date = date,
            source = source,
            confidence = confidence,
            status = DayStatus.WORKING,
            shift = if (calculation.crossesMidnight) ShiftType.NIGHT else ShiftType.DAY,
            startMinuteOfDay = template.startMinuteOfDay,
            endMinuteOfDay = template.endMinuteOfDay,
            breakMinutes = template.breakMinutes,
            totalMinutes = calculation.roundedMinutes,
            explanation = explanation,
            conflict = conflict,
        )
    }

}

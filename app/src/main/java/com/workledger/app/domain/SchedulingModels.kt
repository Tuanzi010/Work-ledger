package com.workledger.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ShiftColorKey {
    BLUE,
    GREEN,
    INDIGO,
    ORANGE,
    RED,
    TEAL,
}

data class ShiftTemplate(
    val id: String,
    val profileId: String = DEFAULT_PROFILE_ID,
    val name: String,
    val shortLabel: String,
    val colorKey: ShiftColorKey,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val breakMinutes: Int,
    val timeRoundingMinutes: Int,
    val builtIn: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
) {
    val calculation: TimedWorkCalculation?
        get() = WorkLedgerMath.calculateTimedWork(
            startMinuteOfDay = startMinuteOfDay,
            endMinuteOfDay = endMinuteOfDay,
            breakMinutes = breakMinutes,
            timeRoundingMinutes = timeRoundingMinutes,
        )

    val isValid: Boolean
        get() = name.isNotBlank() &&
            shortLabel.isNotBlank() &&
            calculation != null
}

object DefaultShiftTemplates {
    val day = ShiftTemplate(
        id = "builtin-day",
        name = "白班",
        shortLabel = "白",
        colorKey = ShiftColorKey.GREEN,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 18 * 60,
        breakMinutes = 60,
        timeRoundingMinutes = 5,
        builtIn = true,
        sortOrder = 0,
        createdAt = 1,
        updatedAt = 1,
    )

    val night = ShiftTemplate(
        id = "builtin-night",
        name = "夜班",
        shortLabel = "夜",
        colorKey = ShiftColorKey.INDIGO,
        startMinuteOfDay = 22 * 60,
        endMinuteOfDay = 6 * 60 + 30,
        breakMinutes = 30,
        timeRoundingMinutes = 5,
        builtIn = true,
        sortOrder = 1,
        createdAt = 1,
        updatedAt = 1,
    )

    val all: List<ShiftTemplate> = listOf(day, night)

    fun ensurePresent(templates: List<ShiftTemplate>): List<ShiftTemplate> {
        val byId = templates.associateBy(ShiftTemplate::id).toMutableMap()
        all.forEach { builtIn ->
            byId[builtIn.id] = byId[builtIn.id]?.copy(builtIn = true) ?: builtIn
        }
        return byId.values.sortedWith(
            compareBy<ShiftTemplate> { it.sortOrder }.thenBy { it.createdAt },
        )
    }
}

sealed interface RotationSlot {
    data class Shift(val templateId: String) : RotationSlot
    data object Rest : RotationSlot
    data object Leave : RotationSlot

    fun encode(): String = when (this) {
        is Shift -> "$SHIFT_PREFIX$templateId"
        Rest -> REST_TOKEN
        Leave -> LEAVE_TOKEN
    }

    companion object {
        private const val SHIFT_PREFIX = "SHIFT:"
        private const val REST_TOKEN = "REST"
        private const val LEAVE_TOKEN = "LEAVE"

        fun decode(value: String): RotationSlot? = when {
            value == REST_TOKEN -> Rest
            value == LEAVE_TOKEN -> Leave
            value.startsWith(SHIFT_PREFIX) -> {
                value.removePrefix(SHIFT_PREFIX)
                    .takeIf(String::isNotBlank)
                    ?.let(::Shift)
            }

            else -> null
        }
    }
}

data class RotationPlan(
    val anchorDate: LocalDate,
    val slots: List<RotationSlot>,
) {
    fun slotFor(date: LocalDate): RotationSlot? {
        if (slots.isEmpty()) return null
        val offset = ChronoUnit.DAYS.between(anchorDate, date)
        return slots[Math.floorMod(offset, slots.size.toLong()).toInt()]
    }

    fun preview(
        start: LocalDate,
        end: LocalDate,
    ): List<Pair<LocalDate, RotationSlot>> {
        if (end.isBefore(start) || slots.isEmpty()) return emptyList()
        var date = start
        val result = mutableListOf<Pair<LocalDate, RotationSlot>>()
        while (!date.isAfter(end)) {
            slotFor(date)?.let { result += date to it }
            date = date.plusDays(1)
        }
        return result
    }

    fun upcomingPreview(
        today: LocalDate,
        dayCount: Int = 14,
    ): List<Pair<LocalDate, RotationSlot>> {
        val safeCount = dayCount.coerceAtLeast(1)
        return preview(today, today.plusDays(safeCount.toLong() - 1))
    }

    companion object {
        fun fromSettings(settings: UserSettings): RotationPlan? {
            if (settings.rotationSequence.isEmpty()) return null
            val anchor = settings.rotationAnchorDate ?: return null
            val slots = settings.rotationSequence
                .mapNotNull(RotationSlot::decode)
            return slots.takeIf { it.isNotEmpty() }
                ?.let { RotationPlan(anchor, it) }
        }
    }
}

data class ChinaHoliday(
    val name: String,
    val start: LocalDate,
    val end: LocalDate,
    val makeupWorkdays: Set<LocalDate> = emptySet(),
    val isConfirmed: Boolean = true,
    val source: HolidaySource = HolidaySource.BUILTIN,
) {
    fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && !date.isAfter(end)
}

object ChinaHolidays {
    private val officialHolidays = listOf(
        ChinaHoliday(
            name = "元旦",
            start = LocalDate.of(2026, 1, 1),
            end = LocalDate.of(2026, 1, 3),
            makeupWorkdays = setOf(LocalDate.of(2026, 1, 4)),
        ),
        ChinaHoliday(
            name = "春节",
            start = LocalDate.of(2026, 2, 15),
            end = LocalDate.of(2026, 2, 23),
            makeupWorkdays = setOf(
                LocalDate.of(2026, 2, 14),
                LocalDate.of(2026, 2, 28),
            ),
        ),
        ChinaHoliday(
            name = "清明节",
            start = LocalDate.of(2026, 4, 4),
            end = LocalDate.of(2026, 4, 6),
        ),
        ChinaHoliday(
            name = "劳动节",
            start = LocalDate.of(2026, 5, 1),
            end = LocalDate.of(2026, 5, 5),
            makeupWorkdays = setOf(LocalDate.of(2026, 5, 9)),
        ),
        ChinaHoliday(
            name = "端午节",
            start = LocalDate.of(2026, 6, 19),
            end = LocalDate.of(2026, 6, 21),
        ),
        ChinaHoliday(
            name = "中秋节",
            start = LocalDate.of(2026, 9, 25),
            end = LocalDate.of(2026, 9, 27),
        ),
        ChinaHoliday(
            name = "国庆节",
            start = LocalDate.of(2026, 10, 1),
            end = LocalDate.of(2026, 10, 7),
            makeupWorkdays = setOf(
                LocalDate.of(2026, 9, 20),
                LocalDate.of(2026, 10, 10),
            ),
        ),
    )

    // The State Council has not published the 2027 holiday/vacation arrangement.
    // Show only the statutory festival dates and label them as pending in the UI.
    private val statutory2027 = listOf(
        ChinaHoliday(
            name = "元旦",
            start = LocalDate.of(2027, 1, 1),
            end = LocalDate.of(2027, 1, 1),
            isConfirmed = false,
        ),
        ChinaHoliday(
            name = "春节",
            start = LocalDate.of(2027, 2, 6),
            end = LocalDate.of(2027, 2, 6),
            isConfirmed = false,
        ),
        ChinaHoliday(
            name = "清明节",
            start = LocalDate.of(2027, 4, 5),
            end = LocalDate.of(2027, 4, 5),
            isConfirmed = false,
        ),
        ChinaHoliday(
            name = "劳动节",
            start = LocalDate.of(2027, 5, 1),
            end = LocalDate.of(2027, 5, 1),
            isConfirmed = false,
        ),
        ChinaHoliday(
            name = "端午节",
            start = LocalDate.of(2027, 6, 9),
            end = LocalDate.of(2027, 6, 9),
            isConfirmed = false,
        ),
        ChinaHoliday(
            name = "中秋节",
            start = LocalDate.of(2027, 9, 15),
            end = LocalDate.of(2027, 9, 15),
            isConfirmed = false,
        ),
        ChinaHoliday(
            name = "国庆节",
            start = LocalDate.of(2027, 10, 1),
            end = LocalDate.of(2027, 10, 1),
            isConfirmed = false,
        ),
    )

    val holidays = officialHolidays + statutory2027

    private val makeupDates = holidays.flatMap(ChinaHoliday::makeupWorkdays).toSet()

    fun holidayFor(date: LocalDate): ChinaHoliday? =
        holidays.firstOrNull { it.contains(date) }

    fun holidayName(date: LocalDate): String? =
        holidayFor(date)?.takeIf(ChinaHoliday::isConfirmed)?.name

    fun isMakeupWorkday(date: LocalDate): Boolean = date in makeupDates

    fun daysInMonth(month: java.time.YearMonth): Int =
        (1..month.lengthOfMonth()).count { day ->
            holidays.any { holiday ->
                holiday.isConfirmed && holiday.contains(month.atDay(day))
            }
        }

    fun upcoming(today: LocalDate): List<ChinaHoliday> =
        holidays
            .filter { holiday -> !holiday.end.isBefore(today) }
            .sortedWith(
                compareBy<ChinaHoliday> { it.start }.thenBy { it.end },
            )
}

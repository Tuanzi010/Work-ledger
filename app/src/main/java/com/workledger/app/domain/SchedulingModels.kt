package com.workledger.app.domain

import java.time.DayOfWeek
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

/**
 * 轮班周期：只在「工作日设置」里的日子推进，周六周日不消耗班次。
 *
 * 例：工作日为周一至周五，序列为「白班 ×5、夜班 ×5」时，
 * 第一周整周白班，第二周整周夜班；中间的周六周日不占位。
 */
data class RotationPlan(
    val anchorDate: LocalDate,
    val slots: List<RotationSlot>,
    val workdays: Set<DayOfWeek> = DEFAULT_WORKDAYS,
) {
    /** 序列第一项实际生效的日期（起点若是休息日，顺延到下一个工作日）。 */
    fun effectiveStart(): LocalDate = firstRotationWorkday(anchorDate)

    fun isRotationWorkday(date: LocalDate): Boolean =
        workdays.isNotEmpty() && date.dayOfWeek in workdays

    /** 非工作日返回 null，表示这天不占轮班位置。 */
    fun slotFor(date: LocalDate): RotationSlot? {
        if (slots.isEmpty() || workdays.isEmpty()) return null
        if (date.dayOfWeek !in workdays) return null
        val index = workdayIndex(date)
        return slots[Math.floorMod(index, slots.size.toLong()).toInt()]
    }

    /** 含休息日的预览；休息日的 slot 为 null。 */
    fun preview(
        start: LocalDate,
        end: LocalDate,
    ): List<Pair<LocalDate, RotationSlot?>> {
        if (end.isBefore(start) || slots.isEmpty()) return emptyList()
        var date = start
        val result = mutableListOf<Pair<LocalDate, RotationSlot?>>()
        while (!date.isAfter(end)) {
            result += date to slotFor(date)
            date = date.plusDays(1)
        }
        return result
    }

    fun upcomingPreview(
        today: LocalDate,
        dayCount: Int = 14,
    ): List<Pair<LocalDate, RotationSlot?>> {
        val safeCount = dayCount.coerceAtLeast(1)
        return preview(today, today.plusDays(safeCount.toLong() - 1))
    }

    /** 一个完整周期折合多少个自然日（含中间的休息日，算到下一个周期开始）。 */
    fun calendarDaysPerCycle(): Int {
        if (slots.isEmpty() || workdays.isEmpty()) return slots.size
        val start = effectiveStart()
        var date = start
        var workdayCount = 0
        while (workdayCount <= slots.size) {
            if (date.dayOfWeek in workdays) workdayCount += 1
            if (workdayCount > slots.size) break
            date = date.plusDays(1)
        }
        return ChronoUnit.DAYS.between(start, date).toInt().coerceAtLeast(slots.size)
    }

    private fun workdayIndex(date: LocalDate): Long {
        val start = effectiveStart()
        return if (!date.isBefore(start)) {
            countWorkdays(start, date)
        } else {
            -countWorkdays(date, start)
        }
    }

    private fun firstRotationWorkday(from: LocalDate): LocalDate {
        if (workdays.isEmpty()) return from
        var date = from
        repeat(7) {
            if (date.dayOfWeek in workdays) return date
            date = date.plusDays(1)
        }
        return from
    }

    /** 统计 [start, endExclusive) 内的工作日数量。 */
    private fun countWorkdays(start: LocalDate, endExclusive: LocalDate): Long {
        if (!start.isBefore(endExclusive)) return 0L
        val totalDays = ChronoUnit.DAYS.between(start, endExclusive)
        val fullWeeks = totalDays / 7
        var count = fullWeeks * workdays.size
        var date = start.plusDays(fullWeeks * 7)
        while (date.isBefore(endExclusive)) {
            if (date.dayOfWeek in workdays) count += 1
            date = date.plusDays(1)
        }
        return count
    }

    companion object {
        val DEFAULT_WORKDAYS: Set<DayOfWeek> = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )

        fun fromSettings(settings: UserSettings): RotationPlan? {
            if (settings.rotationSequence.isEmpty()) return null
            val anchor = settings.rotationAnchorDate ?: return null
            val slots = settings.rotationSequence
                .mapNotNull(RotationSlot::decode)
            return slots.takeIf { it.isNotEmpty() }
                ?.let { RotationPlan(anchor, it, settings.workdays) }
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

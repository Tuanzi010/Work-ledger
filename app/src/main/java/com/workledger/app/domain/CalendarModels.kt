package com.workledger.app.domain

import java.time.LocalDate
import java.time.YearMonth

/** 节假日数据来源：内置官方数据，或用户导入的本地更新包。 */
enum class HolidaySource {
    BUILTIN,
    IMPORTED,
}

/** 用户自定义的日历标记类型。 */
enum class CalendarOverrideType(
    val label: String,
    val shortLabel: String,
    val forcesWorkday: Boolean,
) {
    REST("休息日", "休", false),
    COMPANY_HOLIDAY("公司假", "假", false),
    MAKEUP_WORK("调休上班", "班", true),
    EXTRA_WORK("补班", "补", true),
}

/** 一个日期最多一条自定义标记，重复设置按替换处理。 */
data class CalendarOverride(
    val date: LocalDate,
    val type: CalendarOverrideType,
    val label: String = "",
    val note: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
) {
    val displayName: String
        get() = label.trim().ifBlank { type.label }

    val isDayOff: Boolean
        get() = !type.forcesWorkday
}

enum class HolidayYearStatus(
    val label: String,
    val explanation: String,
) {
    PUBLISHED(
        label = "已公布",
        explanation = "放假区间与调休上班均已确认",
    ),
    STATUTORY_ONLY(
        label = "仅法定日期",
        explanation = "只列法定节日当天，放假天数与调休安排待官方公布",
    ),
    NOT_PUBLISHED(
        label = "待公布",
        explanation = "该年度放假安排尚未公布，可导入本地更新包或自建公司假",
    ),
}

data class HolidayYear(
    val year: Int,
    val status: HolidayYearStatus,
    val holidays: List<ChinaHoliday>,
)

/**
 * 合并内置官方数据与本地更新包数据。同一年份同名节日以更新包为准，
 * 这样 2027 的“待公布占位”会在官方安排导入后自动被真实区间替换。
 */
class HolidayCatalog(
    val entries: List<ChinaHoliday>,
) {
    private val confirmed = entries.filter(ChinaHoliday::isConfirmed)
    private val makeupDates: Set<LocalDate> =
        confirmed.flatMap(ChinaHoliday::makeupWorkdays).toSet()

    fun holidayFor(date: LocalDate): ChinaHoliday? =
        confirmed.firstOrNull { it.contains(date) }
            ?: entries.firstOrNull { it.contains(date) }

    fun holidayName(date: LocalDate): String? =
        confirmed.firstOrNull { it.contains(date) }?.name

    fun isMakeupWorkday(date: LocalDate): Boolean = date in makeupDates

    /** 只显示今天及之后，按开始日期由近到远排序，跨年同样成立。 */
    fun upcoming(today: LocalDate): List<ChinaHoliday> =
        entries
            .filter { holiday -> !holiday.end.isBefore(today) }
            .sortedWith(compareBy({ it.start }, { it.end }, { it.name }))

    /**
     * 节假日页首次打开时应展示的年份。
     * 今年还有后续假期时留在今年；否则直接跳到最近的有后续数据的年份，
     * 避免用户先看到一个空的当前年份。
     */
    fun defaultDisplayYear(today: LocalDate): Int {
        val upcoming = upcoming(today)
        val stillHasCurrentYear = upcoming.any { holiday ->
            holiday.start.year <= today.year && holiday.end.year >= today.year
        }
        return when {
            stillHasCurrentYear -> today.year
            upcoming.isNotEmpty() -> upcoming.first().start.year
            else -> today.year
        }
    }

    /** 年度选择范围：今年到最后一个已知年份的下一年。 */
    fun displayYears(today: LocalDate): List<Int> {
        val lastKnown = lastKnownYear() ?: today.year
        return (today.year..maxOf(lastKnown, today.year) + 1).toList()
    }

    /** 某一年的近期安排，包含从上一年的跨年假期。 */
    fun upcomingInYear(today: LocalDate, year: Int): List<ChinaHoliday> =
        upcoming(today).filter { holiday ->
            holiday.start.year <= year && holiday.end.year >= year
        }

    fun lastKnownYear(): Int? = entries.maxOfOrNull { it.start.year }

    /**
     * 年度状态：有已确认区间即“已公布”；只有未确认的法定日期即“仅法定日期”；
     * 完全没有任何数据但年份不早于最后一个已知年份时，视为“待公布”。
     */
    fun year(year: Int): HolidayYear {
        val holidays = entries
            .filter { it.start.year == year || it.end.year == year }
            .sortedWith(compareBy({ it.start }, { it.end }, { it.name }))
        val status = when {
            holidays.any { it.isConfirmed } -> HolidayYearStatus.PUBLISHED
            holidays.isNotEmpty() -> HolidayYearStatus.STATUTORY_ONLY
            else -> HolidayYearStatus.NOT_PUBLISHED
        }
        return HolidayYear(year = year, status = status, holidays = holidays)
    }

    /** 最近一个有数据的年份，用于“今年假期没有啦，是否看下一年”这类引导。 */
    fun nextInterestingYear(from: Int): Int? =
        entries.map { it.start.year }.filter { it >= from }.minOrNull()

    fun daysInMonth(month: YearMonth): Int =
        (1..month.lengthOfMonth()).count { day ->
            confirmed.any { it.contains(month.atDay(day)) }
        }

    companion object {
        val builtin: HolidayCatalog = HolidayCatalog(ChinaHolidays.holidays)

        fun merged(imported: List<ChinaHoliday>): HolidayCatalog {
            if (imported.isEmpty()) return builtin
            val importedKeys = imported.map { it.name to it.start.year }.toSet()
            val keptBuiltin = builtin.entries
                .filterNot { it.name to it.start.year in importedKeys }
                .map { it.copy(source = HolidaySource.BUILTIN) }
            val normalizedImported = imported.map { it.copy(source = HolidaySource.IMPORTED) }
            return HolidayCatalog(
                (keptBuiltin + normalizedImported).sortedWith(
                    compareBy({ it.start.year }, { it.start }, { it.end }, { it.name }),
                ),
            )
        }
    }
}

/** 日历格的视觉层级：官方假期、用户自定义、待公布，或未标记。 */
enum class CalendarMarkLevel {
    NONE,
    OFFICIAL,
    CUSTOM,
    PENDING,
}

data class CalendarDayMark(
    val level: CalendarMarkLevel,
    val title: String,
    val badge: String?,
    val isDayOff: Boolean,
    val forcesWorkday: Boolean,
    val detail: String,
) {
    val isMarked: Boolean
        get() = level != CalendarMarkLevel.NONE
}

/**
 * 单个日期的日历上下文：官方/导入节假日、调休上班日、用户自定义标记。
 * 用户自定义优先级最高，其次是已确认的官方或导入数据，最后才是待公布占位。
 */
data class CalendarDayContext(
    val date: LocalDate,
    val holiday: ChinaHoliday?,
    val makeupWorkday: Boolean,
    val override: CalendarOverride?,
) {
    val mark: CalendarDayMark by lazy { buildMark() }

    /** 结合用户工作日设置判断这天按日历应不应该上班。 */
    fun isWorkday(workdays: Set<java.time.DayOfWeek>): Boolean = when {
        mark.forcesWorkday -> true
        mark.isDayOff -> false
        else -> date.dayOfWeek in workdays
    }

    /**
     * 自定义标记与轮班计划、已有记录、官方假期之间的冲突提示。
     * 只用于提示，不自动改动任何记录。
     */
    fun conflictNotice(
        plannedSlot: RotationSlot?,
        record: WorkDay?,
        templates: List<ShiftTemplate> = emptyList(),
    ): String? {
        val custom = override ?: return null
        val notices = mutableListOf<String>()
        holiday
            ?.takeIf { it.isConfirmed && it.name != custom.displayName }
            ?.let { official ->
                notices += "与官方${official.name}重叠，按你的“${custom.displayName}”显示"
            }
        if (makeupWorkday && custom.isDayOff) {
            notices += "官方这天是调休上班日，已被你标记为${custom.type.label}"
        }
        if (!custom.isDayOff && !makeupWorkday) {
            when (plannedSlot) {
                is RotationSlot.Shift -> Unit
                RotationSlot.Rest -> notices += "轮班计划把这天排为休息"
                RotationSlot.Leave -> notices += "轮班计划把这天排为请假"
                null -> Unit
            }
        }
        if (custom.isDayOff) {
            when (plannedSlot) {
                is RotationSlot.Shift -> {
                    val name = templates.firstOrNull { it.id == plannedSlot.templateId }?.name
                        ?: "班次"
                    notices += "轮班计划把这天排为$name"
                }

                RotationSlot.Rest, RotationSlot.Leave, null -> Unit
            }
        }
        record?.let { existing ->
            val status = existing.status.label
            if (custom.isDayOff && status == DayStatus.WORKING.label) {
                notices += "这天已有 ${status}记录，标记只作提醒"
            } else if (!custom.isDayOff && status != DayStatus.WORKING.label) {
                notices += "这天已记为$status，标记只作提醒"
            }
        }
        return notices.firstOrNull()?.let { "提示：$it" }
    }

    private fun buildMark(): CalendarDayMark {
        override?.let { custom ->
            return CalendarDayMark(
                level = CalendarMarkLevel.CUSTOM,
                title = custom.displayName,
                badge = custom.type.shortLabel,
                isDayOff = custom.isDayOff,
                forcesWorkday = custom.type.forcesWorkday,
                detail = "自定义${custom.type.label}：${custom.displayName}",
            )
        }
        val found = holiday
        if (found != null && found.isConfirmed) {
            return CalendarDayMark(
                level = CalendarMarkLevel.OFFICIAL,
                title = found.name,
                badge = "假",
                isDayOff = true,
                forcesWorkday = false,
                detail = "${found.name} 假期",
            )
        }
        if (makeupWorkday) {
            return CalendarDayMark(
                level = CalendarMarkLevel.OFFICIAL,
                title = "调休上班",
                badge = "班",
                isDayOff = false,
                forcesWorkday = true,
                detail = "调休上班日",
            )
        }
        if (found != null) {
            return CalendarDayMark(
                level = CalendarMarkLevel.PENDING,
                title = found.name,
                badge = "待",
                isDayOff = false,
                forcesWorkday = false,
                detail = "${found.name}法定节日日期，放假安排待公布",
            )
        }
        return CalendarDayMark(
            level = CalendarMarkLevel.NONE,
            title = "",
            badge = null,
            isDayOff = false,
            forcesWorkday = false,
            detail = "",
        )
    }
}

object CalendarResolver {
    fun contextOf(
        date: LocalDate,
        catalog: HolidayCatalog,
        overrides: Map<LocalDate, CalendarOverride>,
    ): CalendarDayContext = CalendarDayContext(
        date = date,
        holiday = catalog.holidayFor(date),
        makeupWorkday = catalog.isMakeupWorkday(date),
        override = overrides[date],
    )
}

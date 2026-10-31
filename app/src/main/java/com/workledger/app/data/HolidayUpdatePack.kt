package com.workledger.app.data

import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidaySource
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class HolidayPackYear(
    val year: Int,
    val holidays: List<ChinaHoliday>,
)

/**
 * 本地节假日更新包。用户在电脑上准备好 JSON 文件，通过系统文件选择器导入，
 * 应用不联网，也不做任何自动下载。
 */
data class HolidayUpdatePack(
    val source: String,
    val years: List<HolidayPackYear>,
)

class HolidayPackFormatException(message: String) : IllegalArgumentException(message)

object HolidayUpdatePackCodec {
    const val FORMAT = "work-ledger-holidays"
    const val SCHEMA_VERSION = 1
    const val MAX_PACK_CHARS = 512 * 1024
    const val MIN_YEAR = 2020
    const val MAX_YEAR = 2100
    const val MAX_YEARS = 8
    const val MAX_HOLIDAYS_PER_YEAR = 40
    const val MAX_NAME_LENGTH = 20

    fun encode(pack: HolidayUpdatePack): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("source", pack.source)
            .put(
                "years",
                JSONArray().apply {
                    pack.years.sortedBy { it.year }.forEach { year ->
                        put(
                            JSONObject()
                                .put("year", year.year)
                                .put(
                                    "holidays",
                                    JSONArray().apply {
                                        year.holidays
                                            .sortedBy { it.start }
                                            .forEach { holiday -> put(holidayToJson(holiday)) }
                                    },
                                ),
                        )
                    }
                },
            )
        return root.toString(2)
    }

    fun decode(text: String): HolidayUpdatePack {
        if (text.isBlank()) {
            throw HolidayPackFormatException("更新包文件为空")
        }
        if (text.length > MAX_PACK_CHARS) {
            throw HolidayPackFormatException("更新包文件超过 512 KB")
        }
        return try {
            decodeInternal(JSONObject(text))
        } catch (error: HolidayPackFormatException) {
            throw error
        } catch (_: Exception) {
            throw HolidayPackFormatException("更新包结构不完整或内容已损坏")
        }
    }

    private fun decodeInternal(root: JSONObject): HolidayUpdatePack {
        if (root.optString("format") != FORMAT) {
            throw HolidayPackFormatException("这不是记一笔的节假日更新包")
        }
        if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw HolidayPackFormatException("暂不支持这个更新包版本")
        }
        val source = root.optString("source", "本地更新包").takeIf { it.isNotBlank() }
            ?.truncate(MAX_NAME_LENGTH * 2)
            ?: "本地更新包"
        val yearsJson = root.optJSONArray("years")
            ?: throw HolidayPackFormatException("更新包缺少 years 数组")
        if (yearsJson.length() == 0) {
            throw HolidayPackFormatException("更新包没有任何年份数据")
        }
        if (yearsJson.length() > MAX_YEARS) {
            throw HolidayPackFormatException("更新包年份过多（最多 $MAX_YEARS 年）")
        }

        val years = buildList {
            for (index in 0 until yearsJson.length()) {
                val yearObject = yearsJson.optJSONObject(index)
                    ?: throw HolidayPackFormatException("years[$index] 不是对象")
                val year = yearObject.optInt("year", -1)
                if (year !in MIN_YEAR..MAX_YEAR) {
                    throw HolidayPackFormatException("更新包年份超出范围（$MIN_YEAR–$MAX_YEAR）")
                }
                val holidaysJson = yearObject.optJSONArray("holidays")
                    ?: throw HolidayPackFormatException("$year 年缺少 holidays 数组")
                if (holidaysJson.length() > MAX_HOLIDAYS_PER_YEAR) {
                    throw HolidayPackFormatException("$year 年节日过多（最多 $MAX_HOLIDAYS_PER_YEAR 个）")
                }
                val holidays = buildList {
                    for (day in 0 until holidaysJson.length()) {
                        val item = holidaysJson.optJSONObject(day)
                            ?: throw HolidayPackFormatException("$year 年第 ${day + 1} 条不是对象")
                        add(holidayFromJson(item, year))
                    }
                }
                val duplicate = holidays
                    .groupBy { it.name }
                    .entries
                    .firstOrNull { it.value.size > 1 }
                if (duplicate != null) {
                    throw HolidayPackFormatException("$year 年的“${duplicate.key}”重复")
                }
                if (holidays.isEmpty()) {
                    throw HolidayPackFormatException("$year 年没有任何节日")
                }
                add(HolidayPackYear(year, holidays))
            }
        }
        val duplicateYear = years.groupingBy { it.year }.eachCount().entries
            .firstOrNull { it.value > 1 }
        if (duplicateYear != null) {
            throw HolidayPackFormatException("更新包中 ${duplicateYear.key} 年重复")
        }
        return HolidayUpdatePack(source = source, years = years.sortedBy { it.year })
    }

    private fun holidayFromJson(item: JSONObject, year: Int): ChinaHoliday {
        val name = item.optString("name").trim()
        if (name.isEmpty() || name.length > MAX_NAME_LENGTH) {
            throw HolidayPackFormatException("节日名称为空或过长（最多 $MAX_NAME_LENGTH 字）")
        }
        val start = item.parseDate("start")
        val end = item.parseDate("end")
        if (end.isBefore(start)) {
            throw HolidayPackFormatException("$year 年“$name”的结束日期早于开始日期")
        }
        if (start.year < year - 1 || end.year > year + 1) {
            throw HolidayPackFormatException("$year 年“$name”的日期超出该年度范围")
        }
        val makeup = (item.optJSONArray("makeupWorkdays") ?: JSONArray()).let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.optString(index)
                    add(
                        runCatching { LocalDate.parse(value) }.getOrNull()
                            ?: throw HolidayPackFormatException("$year 年“$name”的补班日期无效"),
                    )
                }
            }.toSet()
        }
        if (makeup.size > MAX_HOLIDAYS_PER_YEAR) {
            throw HolidayPackFormatException("$year 年“$name”的补班日期过多")
        }
        val confirmed = item.optBoolean("confirmed", true)
        return ChinaHoliday(
            name = name,
            start = start,
            end = end,
            makeupWorkdays = makeup,
            isConfirmed = confirmed,
            source = HolidaySource.IMPORTED,
        )
    }

    private fun JSONObject.parseDate(key: String): LocalDate {
        val value = optString(key)
        return runCatching { LocalDate.parse(value) }.getOrNull()
            ?: throw HolidayPackFormatException("缺少或无效的日期字段 $key")
    }

    private fun holidayToJson(holiday: ChinaHoliday): JSONObject = JSONObject()
        .put("name", holiday.name)
        .put("start", holiday.start.toString())
        .put("end", holiday.end.toString())
        .put(
            "makeupWorkdays",
            JSONArray().apply {
                holiday.makeupWorkdays.sorted().forEach { put(it.toString()) }
            },
        )
        .put("confirmed", holiday.isConfirmed)

    private fun String.truncate(limit: Int): String = if (length <= limit) this else take(limit)
}

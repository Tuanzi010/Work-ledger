package com.workledger.app.data

import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidaySource
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HolidayUpdatePackCodecTest {
    @Test
    fun roundTrip_preservesYearsAndMakeupDays() {
        val pack = HolidayUpdatePack(
            source = "国务院办公厅 2028",
            years = listOf(
                HolidayPackYear(
                    year = 2028,
                    holidays = listOf(
                        ChinaHoliday(
                            name = "春节",
                            start = LocalDate.of(2028, 1, 26),
                            end = LocalDate.of(2028, 2, 1),
                            makeupWorkdays = setOf(
                                LocalDate.of(2028, 1, 22),
                                LocalDate.of(2028, 2, 5),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val decoded = HolidayUpdatePackCodec.decode(HolidayUpdatePackCodec.encode(pack))

        assertEquals("国务院办公厅 2028", decoded.source)
        assertEquals(1, decoded.years.size)
        val holiday = decoded.years.single().holidays.single()
        assertEquals("春节", holiday.name)
        assertEquals(LocalDate.of(2028, 1, 26), holiday.start)
        assertEquals(LocalDate.of(2028, 2, 1), holiday.end)
        assertEquals(2, holiday.makeupWorkdays.size)
        assertEquals(HolidaySource.IMPORTED, holiday.source)
    }

    @Test
    fun decode_rejectsForeignFormatAndMissingYears() {
        assertThrows(HolidayPackFormatException::class.java) {
            HolidayUpdatePackCodec.decode(
                JSONObject().put("format", "other").put("schemaVersion", 1).toString(),
            )
        }
        assertThrows(HolidayPackFormatException::class.java) {
            HolidayUpdatePackCodec.decode(
                JSONObject()
                    .put("format", HolidayUpdatePackCodec.FORMAT)
                    .put("schemaVersion", 1)
                    .toString(),
            )
        }
    }

    @Test
    fun decode_rejectsReversedRangeAndDuplicateNames() {
        val reversed = packJson(
            """
            {"year":2028,"holidays":[
              {"name":"春节","start":"2028-02-02","end":"2028-02-01"}
            ]}
            """,
        )
        assertThrows(HolidayPackFormatException::class.java) {
            HolidayUpdatePackCodec.decode(reversed)
        }

        val duplicate = packJson(
            """
            {"year":2028,"holidays":[
              {"name":"春节","start":"2028-01-26","end":"2028-02-01"},
              {"name":"春节","start":"2028-02-02","end":"2028-02-03"}
            ]}
            """,
        )
        assertThrows(HolidayPackFormatException::class.java) {
            HolidayUpdatePackCodec.decode(duplicate)
        }
    }

    @Test
    fun decode_rejectsOutOfRangeYearAndInvalidMakeupDate() {
        assertThrows(HolidayPackFormatException::class.java) {
            HolidayUpdatePackCodec.decode(
                packJson("""{"year":1999,"holidays":[{"name":"元旦","start":"1999-01-01","end":"1999-01-01"}]}"""),
            )
        }
        assertThrows(HolidayPackFormatException::class.java) {
            HolidayUpdatePackCodec.decode(
                packJson(
                    """
                    {"year":2028,"holidays":[
                      {"name":"元旦","start":"2028-01-01","end":"2028-01-03",
                       "makeupWorkdays":["2028-13-01"]}
                    ]}
                    """,
                ),
            )
        }
    }

    @Test
    fun decode_isLenientAboutMissingMakeupArray() {
        val decoded = HolidayUpdatePackCodec.decode(
            packJson("""{"year":2028,"holidays":[{"name":"元旦","start":"2028-01-01","end":"2028-01-03"}]}"""),
        )

        val holiday = decoded.years.single().holidays.single()
        assertTrue(holiday.makeupWorkdays.isEmpty())
        assertTrue(holiday.isConfirmed)
    }

    private fun packJson(yearBody: String): String = """
        {
          "format": "${HolidayUpdatePackCodec.FORMAT}",
          "schemaVersion": ${HolidayUpdatePackCodec.SCHEMA_VERSION},
          "source": "测试数据",
          "years": [$yearBody]
        }
    """.trimIndent()
}

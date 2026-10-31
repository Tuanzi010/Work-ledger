package com.workledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.HolidaySource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: CalendarRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CalendarRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveOverride_replacesDateAndPreservesCreatedAt() = runBlocking {
        val date = LocalDate.of(2026, 12, 31)
        repository.saveOverride(
            date = date,
            type = CalendarOverrideType.REST,
            label = "  年末休息  ",
            note = "  家庭安排  ",
            timestamp = 100,
        )
        repository.saveOverride(
            date = date,
            type = CalendarOverrideType.MAKEUP_WORK,
            label = "项目上线",
            note = "临时补班",
            timestamp = 200,
        )

        val saved = repository.overrides.first().single()
        assertEquals(date, saved.date)
        assertEquals(CalendarOverrideType.MAKEUP_WORK, saved.type)
        assertEquals("项目上线", saved.label)
        assertEquals("临时补班", saved.note)
        assertEquals(100L, saved.createdAt)
        assertEquals(200L, saved.updatedAt)
        assertEquals(1, database.calendarOverrideDao().getAll().size)
    }

    @Test
    fun removeOverride_removesOnlyRequestedDate() = runBlocking {
        repository.saveOverride(
            LocalDate.of(2026, 12, 30),
            CalendarOverrideType.COMPANY_HOLIDAY,
        )
        repository.saveOverride(
            LocalDate.of(2026, 12, 31),
            CalendarOverrideType.REST,
        )

        repository.removeOverride(LocalDate.of(2026, 12, 30))

        val remaining = repository.snapshotOverrides()
        assertEquals(1, remaining.size)
        assertEquals(LocalDate.of(2026, 12, 31), remaining.single().date)
    }

    @Test
    fun applyUpdatePack_replacesTargetYearsAndLeavesOtherImportsUntouched() = runBlocking {
        repository.applyUpdatePack(
            HolidayUpdatePack(
                source = "旧数据",
                years = listOf(
                    packYear(
                        year = 2027,
                        holiday = holiday(
                            name = "旧春节",
                            start = LocalDate.of(2027, 2, 1),
                            end = LocalDate.of(2027, 2, 1),
                        ),
                    ),
                    packYear(
                        year = 2028,
                        holiday = holiday(
                            name = "元旦",
                            start = LocalDate.of(2028, 1, 1),
                            end = LocalDate.of(2028, 1, 3),
                        ),
                    ),
                ),
            ),
        )

        val importedCount = repository.applyUpdatePack(
            HolidayUpdatePack(
                source = "新数据",
                years = listOf(
                    packYear(
                        year = 2027,
                        holiday = holiday(
                            name = "春节",
                            start = LocalDate.of(2027, 2, 5),
                            end = LocalDate.of(2027, 2, 11),
                            makeup = setOf(LocalDate.of(2027, 2, 13)),
                        ),
                    ),
                ),
            ),
        )

        assertEquals(1, importedCount)
        val holidays = repository.snapshotHolidays()
        assertEquals(2, holidays.size)
        assertFalse(holidays.any { it.name == "旧春节" })
        assertEquals(
            setOf(LocalDate.of(2027, 2, 13)),
            holidays.first { it.start.year == 2027 }.makeupWorkdays,
        )
        assertTrue(holidays.any { it.name == "元旦" && it.start.year == 2028 })
        assertTrue(repository.catalog().isMakeupWorkday(LocalDate.of(2027, 2, 13)))
    }

    @Test
    fun removeImportedYear_andRestoreForBackup_areCompleteReplacements() = runBlocking {
        repository.applyUpdatePack(
            HolidayUpdatePack(
                source = "测试",
                years = listOf(
                    packYear(
                        year = 2027,
                        holiday = holiday(
                            name = "春节",
                            start = LocalDate.of(2027, 2, 5),
                            end = LocalDate.of(2027, 2, 11),
                        ),
                    ),
                    packYear(
                        year = 2028,
                        holiday = holiday(
                            name = "元旦",
                            start = LocalDate.of(2028, 1, 1),
                            end = LocalDate.of(2028, 1, 3),
                        ),
                    ),
                ),
            ),
        )
        repository.removeImportedYear(2027)
        assertEquals(listOf(2028), repository.snapshotHolidays().map { it.start.year })

        val restoredOverride = CalendarOverride(
            date = LocalDate.of(2027, 2, 13),
            type = CalendarOverrideType.MAKEUP_WORK,
            label = "补班",
            note = "春节调休",
            createdAt = 10,
            updatedAt = 20,
        )
        val restoredHoliday = holiday(
            name = "春节",
            start = LocalDate.of(2027, 2, 5),
            end = LocalDate.of(2027, 2, 11),
            makeup = setOf(LocalDate.of(2027, 2, 13)),
        )

        repository.restoreForBackup(
            overrides = listOf(restoredOverride),
            holidays = listOf(restoredHoliday),
        )

        assertEquals(listOf(restoredOverride), repository.snapshotOverrides())
        assertEquals(1, repository.snapshotHolidays().size)
        assertNull(repository.snapshotHolidays().firstOrNull { it.start.year == 2028 })
        assertEquals(HolidaySource.IMPORTED, repository.snapshotHolidays().single().source)
    }

    private fun packYear(year: Int, holiday: ChinaHoliday): HolidayPackYear =
        HolidayPackYear(year = year, holidays = listOf(holiday))

    private fun holiday(
        name: String,
        start: LocalDate,
        end: LocalDate,
        makeup: Set<LocalDate> = emptySet(),
    ): ChinaHoliday = ChinaHoliday(
        name = name,
        start = start,
        end = end,
        makeupWorkdays = makeup,
        isConfirmed = true,
    )
}

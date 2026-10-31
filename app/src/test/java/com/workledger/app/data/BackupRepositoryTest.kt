package com.workledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.CalendarOverride
import com.workledger.app.domain.CalendarOverrideType
import com.workledger.app.domain.ChinaHoliday
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.HolidaySource
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.IncomeAdjustmentType
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var backupRepository: BackupRepository
    private lateinit var workDayRepository: WorkDayRepository
    private lateinit var templateRepository: ShiftTemplateRepository
    private lateinit var adjustmentRepository: IncomeAdjustmentRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        backupRepository = BackupRepository(database)
        workDayRepository = WorkDayRepository(database.workDayDao())
        templateRepository = ShiftTemplateRepository(database.shiftTemplateDao())
        adjustmentRepository = IncomeAdjustmentRepository(database.incomeAdjustmentDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun replaceAll_swapsEveryRecordAndTemplateInOneTransaction() = runBlocking {
        workDayRepository.save(
            workDay(LocalDate.of(2026, 10, 1), totalMinutes = 480),
        )
        templateRepository.save(customTemplate("old-template", "旧班"))
        adjustmentRepository.save(adjustment(amountCents = 10_000))
        val calendarRepository = CalendarRepository(database)
        calendarRepository.saveOverride(
            date = LocalDate.of(2026, 10, 1),
            type = CalendarOverrideType.REST,
            label = "旧标记",
            timestamp = 1,
        )
        calendarRepository.applyUpdatePack(
            HolidayUpdatePack(
                source = "旧数据",
                years = listOf(
                    HolidayPackYear(
                        year = 2027,
                        holidays = listOf(holiday("旧春节", LocalDate.of(2027, 2, 1))),
                    ),
                ),
            ),
        )

        val restoredTemplate = customTemplate("new-template", "新班")
        val restoredOverride = CalendarOverride(
            date = LocalDate.of(2026, 10, 31),
            type = CalendarOverrideType.COMPANY_HOLIDAY,
            label = "公司假",
            note = "周年庆",
            createdAt = 10,
            updatedAt = 20,
        )
        val restoredHoliday = holiday("春节", LocalDate.of(2027, 2, 5))
        val restoredAdjustment = adjustment(
            amountCents = 50_000,
            note = "恢复的奖金",
        )
        val restoredLeave = WorkDay(
            date = LocalDate.of(2026, 10, 30),
            status = DayStatus.LEAVE,
            shift = ShiftType.DAY,
            totalMinutes = 0,
            regularMinutes = null,
            overtimeMinutes = null,
            leaveType = LeaveType.COMP_TIME,
            leavePortion = LeavePortion.AFTERNOON,
            leavePaid = true,
        )
        backupRepository.replaceAll(
            StoredLedgerData(
                records = listOf(
                    workDay(LocalDate.of(2026, 10, 29), totalMinutes = 540),
                    restoredLeave,
                ),
                shiftTemplates = listOf(restoredTemplate),
                calendarOverrides = listOf(restoredOverride),
                holidayEntries = listOf(restoredHoliday),
                incomeAdjustments = listOf(restoredAdjustment),
            ),
        )

        val records = workDayRepository.getAll()
        val templates = templateRepository.getAll()
        assertEquals(2, records.size)
        assertEquals(LocalDate.of(2026, 10, 29), records.first().date)
        assertEquals(540, records.first().totalMinutes)
        assertEquals(restoredLeave.copy(id = 0), records.last().copy(id = 0))
        assertFalse(templates.any { it.id == "old-template" })
        assertTrue(templates.any { it.id == "new-template" })
        assertTrue(templates.any { it.id == "builtin-day" })
        assertTrue(templates.any { it.id == "builtin-night" })
        assertEquals(listOf(restoredOverride), calendarRepository.snapshotOverrides())
        val holidays = calendarRepository.snapshotHolidays()
        assertEquals(1, holidays.size)
        assertEquals("春节", holidays.single().name)
        assertEquals(LocalDate.of(2027, 2, 5), holidays.single().start)
        assertEquals(records, backupRepository.snapshot().records)
        assertEquals(listOf(restoredOverride), backupRepository.snapshot().calendarOverrides)
        assertEquals(listOf(restoredHoliday), backupRepository.snapshot().holidayEntries)
        assertEquals(
            listOf(restoredAdjustment.copy(id = 0)),
            backupRepository.snapshot().incomeAdjustments.map {
                it.copy(id = 0)
            },
        )
    }

    private fun workDay(date: LocalDate, totalMinutes: Int): WorkDay = WorkDay(
        date = date,
        status = DayStatus.WORKING,
        shift = ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = null,
        overtimeMinutes = null,
    )

    private fun customTemplate(id: String, name: String): ShiftTemplate = ShiftTemplate(
        id = id,
        name = name,
        shortLabel = name.take(1),
        colorKey = ShiftColorKey.TEAL,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 18 * 60,
        breakMinutes = 60,
        timeRoundingMinutes = 5,
        sortOrder = 2,
        createdAt = 10,
        updatedAt = 10,
    )

    private fun holiday(name: String, start: LocalDate): ChinaHoliday = ChinaHoliday(
        name = name,
        start = start,
        end = start.plusDays(6),
        makeupWorkdays = setOf(start.plusDays(8)),
        isConfirmed = true,
        source = HolidaySource.IMPORTED,
    )

    private fun adjustment(
        amountCents: Long,
        note: String = "旧奖金",
    ): IncomeAdjustment = IncomeAdjustment(
        cycleStart = LocalDate.of(2026, 10, 26),
        cycleEnd = LocalDate.of(2026, 11, 25),
        type = IncomeAdjustmentType.BONUS,
        amountCents = amountCents,
        note = note,
        createdAt = 1,
        updatedAt = 2,
    )
}

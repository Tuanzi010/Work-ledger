package com.workledger.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.data.AppDatabase
import com.workledger.app.data.WorkDayRepository
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkDayRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: WorkDayRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WorkDayRepository(database.workDayDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun sameDateCanExistInTwoProfilesWithoutOverwriting() = runBlocking {
        val date = LocalDate.of(2026, 10, 29)
        repository.save(
            baseDay(date).copy(
                profileId = "default",
                totalMinutes = 480,
                note = "白天工作",
            ),
        )
        repository.save(
            baseDay(date).copy(
                profileId = "work-night",
                totalMinutes = 300,
                note = "晚间兼职",
            ),
        )

        assertEquals(1, database.workDayDao().countForProfile("default"))
        assertEquals(1, database.workDayDao().countForProfile("work-night"))
        assertEquals(480, repository.findByDate(date, "default")?.totalMinutes)
        assertEquals(300, repository.findByDate(date, "work-night")?.totalMinutes)

        repository.delete(date, "work-night")
        assertEquals(480, repository.findByDate(date, "default")?.totalMinutes)
        assertNull(repository.findByDate(date, "work-night"))
    }

    @Test
    fun observeAllProfilesReturnsEveryProfileForDataHealth() = runBlocking {
        val date = LocalDate.of(2026, 10, 29)
        repository.save(baseDay(date).copy(profileId = "default", totalMinutes = 480))
        repository.save(baseDay(date).copy(profileId = "work-night", totalMinutes = 300))

        val all = repository.observeAllProfiles().first()

        assertEquals(2, all.size)
        assertEquals(setOf("default", "work-night"), all.map(WorkDay::profileId).toSet())
    }

    @Test
    fun saveOnSameDateUpdatesRecordWithoutDuplicating() = runBlocking {
        val date = LocalDate.of(2026, 10, 29)
        repository.save(baseDay(date).copy(totalMinutes = 480, createdAt = 100, updatedAt = 100))
        val first = database.workDayDao().findByDate(date.toString())!!

        repository.save(baseDay(date).copy(totalMinutes = 600, createdAt = 999, updatedAt = 200))
        val updated = database.workDayDao().findByDate(date.toString())!!

        assertEquals(1, database.workDayDao().count())
        assertEquals(first.id, updated.id)
        assertEquals(100L, updated.createdAt)
        assertEquals(600, updated.totalMinutes)
    }

    @Test
    fun deleteRemovesTheDay() = runBlocking {
        val date = LocalDate.of(2026, 10, 29)
        repository.save(baseDay(date))

        repository.delete(date)

        assertEquals(0, database.workDayDao().count())
        assertNull(repository.findByDate(date))
    }

    @Test
    fun saveAll_mergesByDateAndPreservesExistingIdentity() = runBlocking {
        val firstDate = LocalDate.of(2026, 10, 28)
        val secondDate = LocalDate.of(2026, 10, 29)
        repository.save(
            baseDay(firstDate).copy(totalMinutes = 480, createdAt = 100, updatedAt = 100),
        )
        val first = database.workDayDao().findByDate(firstDate.toString())!!

        repository.saveAll(
            listOf(
                baseDay(firstDate).copy(totalMinutes = 540, updatedAt = 200),
                baseDay(secondDate).copy(totalMinutes = 600, updatedAt = 200),
            ),
        )

        val merged = database.workDayDao().findByDate(firstDate.toString())!!
        assertEquals(2, database.workDayDao().count())
        assertEquals(first.id, merged.id)
        assertEquals(100L, merged.createdAt)
        assertEquals(540, merged.totalMinutes)
    }

    @Test
    fun saveAll_100RecordsPreservesExistingIdentityAndKeepsUniqueDates() = runBlocking {
        val dates = (0 until 100).map { offset ->
            LocalDate.of(2026, 1, 1).plusDays(offset.toLong())
        }
        val existingDates = dates.take(12)
        repository.saveAll(
            existingDates.mapIndexed { index, date ->
                baseDay(date).copy(
                    totalMinutes = 300 + index,
                    createdAt = 1_000L + index,
                    updatedAt = 1_000L + index,
                )
            },
        )
        val existingIds = existingDates.associateWith { date ->
            database.workDayDao().findByDate(date.toString())!!.id
        }

        repository.saveAll(
            dates.mapIndexed { index, date ->
                baseDay(date).copy(
                    totalMinutes = 480 + index,
                    createdAt = 9_000L + index,
                    updatedAt = 9_000L + index,
                )
            },
        )

        assertEquals(100, database.workDayDao().count())
        existingDates.forEachIndexed { index, date ->
            val stored = database.workDayDao().findByDate(date.toString())!!
            assertEquals(existingIds.getValue(date), stored.id)
            assertEquals(1_000L + index, stored.createdAt)
            assertEquals(480 + index, stored.totalMinutes)
        }
    }

    @Test
    fun saveAll_duplicateDatesInOneBatchKeepTheLastValueOnce() = runBlocking {
        val date = LocalDate.of(2026, 10, 29)

        repository.saveAll(
            listOf(
                baseDay(date).copy(totalMinutes = 300, note = "中间值"),
                baseDay(date).copy(totalMinutes = 600, note = "最终值"),
            ),
        )

        assertEquals(1, database.workDayDao().count())
        val stored = requireNotNull(database.workDayDao().findByDate(date.toString()))
        assertEquals(600, stored.totalMinutes)
        assertEquals("最终值", stored.note)
    }

    @Test
    fun observeAll_returnsCrossMonthRecordsInDateOrder() = runBlocking {
        repository.save(baseDay(LocalDate.of(2026, 10, 29)))
        repository.save(baseDay(LocalDate.of(2026, 9, 30)))
        repository.save(baseDay(LocalDate.of(2026, 11, 1)))

        val records = repository.observeAll().first()

        assertEquals(
            listOf(
                LocalDate.of(2026, 9, 30),
                LocalDate.of(2026, 10, 29),
                LocalDate.of(2026, 11, 1),
            ),
            records.map(WorkDay::date),
        )
    }

    @Test
    fun deleteAll_andRestoreAcrossMonths_keepCompleteSnapshots() = runBlocking {
        val september = baseDay(LocalDate.of(2026, 9, 30)).copy(
            status = DayStatus.WORKING,
            totalMinutes = 540,
            overtimeMinutes = 60,
            note = "月末收尾",
            createdAt = 100,
            updatedAt = 100,
        )
        val october = baseDay(LocalDate.of(2026, 10, 29)).copy(
            status = DayStatus.LEAVE,
            totalMinutes = 0,
            note = "家中有事",
            createdAt = 200,
            updatedAt = 200,
        )
        repository.save(september)
        repository.save(october)

        val deleted = repository.deleteAll(
            setOf(september.date, october.date),
        )

        assertEquals(2, deleted.size)
        assertEquals(0, database.workDayDao().count())
        repository.restoreAllIfAbsent(deleted)
        val restored = repository.getAll()
        assertEquals(listOf(september.date, october.date), restored.map(WorkDay::date))
        assertEquals("月末收尾", restored[0].note)
        assertEquals(540, restored[0].totalMinutes)
        assertEquals(DayStatus.LEAVE, restored[1].status)
        assertEquals(100L, restored[0].createdAt)
        assertEquals(200L, restored[1].createdAt)
    }

    @Test
    fun restoreAllIfAbsent_rejectsWholeBatchWhenAnyDateHasNewerRecord() = runBlocking {
        val first = baseDay(LocalDate.of(2026, 9, 30)).copy(note = "旧记录一")
        val second = baseDay(LocalDate.of(2026, 10, 29)).copy(note = "旧记录二")
        repository.save(first)
        repository.save(second)
        val deleted = repository.deleteAll(setOf(first.date, second.date))
        repository.save(baseDay(second.date).copy(note = "删除后新记录"))

        val error = runCatching {
            repository.restoreAllIfAbsent(deleted)
        }.exceptionOrNull()

        assertEquals(IllegalStateException::class.java, error?.javaClass)
        assertEquals(1, database.workDayDao().count())
        assertEquals(
            "删除后新记录",
            database.workDayDao().findByDate(second.date.toString())?.note,
        )
        assertNull(database.workDayDao().findByDate(first.date.toString()))
    }

    @Test
    fun deleteIfUnchanged_removesOnlyPristineCreatedRecords() = runBlocking {
        val first = baseDay(LocalDate.of(2026, 11, 2)).copy(
            status = DayStatus.REST,
            totalMinutes = 0,
            note = "批量确认",
            updatedAt = 100,
        )
        val second = baseDay(LocalDate.of(2026, 11, 3)).copy(
            status = DayStatus.REST,
            totalMinutes = 0,
            note = "批量确认",
            updatedAt = 100,
        )
        repository.saveAll(listOf(first, second))
        val saved = repository.getByDates(setOf(first.date, second.date))
        repository.save(second.copy(status = DayStatus.WORKING, totalMinutes = 480))

        val error = runCatching {
            repository.deleteIfUnchanged(saved)
        }.exceptionOrNull()

        assertEquals(IllegalStateException::class.java, error?.javaClass)
        assertEquals(2, database.workDayDao().count())
    }

    @Test
    fun deleteIfUnchanged_removesWholeUnmodifiedBatchAtomically() = runBlocking {
        val dates = setOf(
            LocalDate.of(2026, 11, 2),
            LocalDate.of(2026, 11, 3),
        )
        repository.saveAll(
            dates.map { date ->
                baseDay(date).copy(
                    status = DayStatus.REST,
                    totalMinutes = 0,
                    note = "批量确认",
                )
            },
        )
        val saved = repository.getByDates(dates)

        val deleted = repository.deleteIfUnchanged(saved)

        assertEquals(2, deleted)
        assertEquals(0, database.workDayDao().count())
    }

    private fun baseDay(date: LocalDate): WorkDay {
        return WorkDay(
            date = date,
            status = DayStatus.WORKING,
            shift = ShiftType.DAY,
            totalMinutes = 480,
            regularMinutes = null,
            overtimeMinutes = null,
        )
    }
}

package com.workledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.IncomeAdjustmentType
import kotlinx.coroutines.flow.first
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
class IncomeAdjustmentRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: IncomeAdjustmentRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = IncomeAdjustmentRepository(database.incomeAdjustmentDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveUpdateAndDelete_preservesCreatedTimestampAndCycle() = runBlocking {
        val id = repository.save(adjustment(amountCents = 30_000))
        val saved = repository.findById(id)!!

        repository.save(
            saved.copy(
                amountCents = 45_000,
                note = "修改后的奖金",
                createdAt = 999,
                updatedAt = 1_000,
            ),
        )

        val updated = repository.findById(id)!!
        assertEquals(45_000L, updated.amountCents)
        assertEquals("修改后的奖金", updated.note)
        assertEquals(saved.createdAt, updated.createdAt)
        assertEquals(1_000L, updated.updatedAt)
        assertTrue(repository.delete(id))
        assertFalse(repository.delete(id))
        assertTrue(repository.getAll().isEmpty())
    }

    @Test
    fun profilesAreIsolatedAndClearOnlyTargetsOneProfile() = runBlocking {
        repository.save(adjustment(amountCents = 10_000, profileId = "default"))
        repository.save(adjustment(amountCents = 20_000, profileId = "night"))

        assertEquals(
            1,
            repository.observeAll("default").first().size,
        )
        assertEquals(
            1,
            repository.observeAll("night").first().size,
        )
        assertEquals(2, repository.getAll().size)

        repository.clearProfile("default")

        assertTrue(repository.observeAll("default").first().isEmpty())
        assertEquals(
            20_000L,
            repository.observeAll("night").first().single().amountCents,
        )
    }

    @Test
    fun rawInsertFromBackupStripsIdsAndKeepsAllRows() = runBlocking {
        repository.insertAll(
            listOf(
                adjustment(amountCents = 10_000, id = 8),
                adjustment(amountCents = 20_000, id = 9, type = IncomeAdjustmentType.BACK_PAY),
            ),
        )

        val rows = repository.getAll()
        assertEquals(2, rows.size)
        assertTrue(rows.none { it.id == 8L || it.id == 9L })
    }

    private fun adjustment(
        amountCents: Long,
        profileId: String = "default",
        id: Long = 0,
        type: IncomeAdjustmentType = IncomeAdjustmentType.BONUS,
    ): IncomeAdjustment = IncomeAdjustment(
        id = id,
        profileId = profileId,
        cycleStart = LocalDate.of(2026, 10, 26),
        cycleEnd = LocalDate.of(2026, 11, 25),
        type = type,
        amountCents = amountCents,
        note = "奖金",
        createdAt = 100,
        updatedAt = 200,
    )
}

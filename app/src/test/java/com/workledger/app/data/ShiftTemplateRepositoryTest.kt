package com.workledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShiftTemplateRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: ShiftTemplateRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ShiftTemplateRepository(database.shiftTemplateDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveUpdateAndDelete_roundTripsTemplate() = runBlocking {
        val template = ShiftTemplate(
            id = "custom-a",
            name = "A 班",
            shortLabel = "A",
            colorKey = ShiftColorKey.TEAL,
            startMinuteOfDay = 7 * 60,
            endMinuteOfDay = 15 * 60 + 30,
            breakMinutes = 30,
            timeRoundingMinutes = 15,
            sortOrder = 4,
            createdAt = 10,
            updatedAt = 10,
        )

        repository.save(template)
        assertEquals(template, repository.findById("custom-a"))
        assertEquals(listOf(template), repository.observeAll().first())

        repository.save(
            template.copy(
                name = "A 班调整",
                colorKey = ShiftColorKey.ORANGE,
                updatedAt = 20,
            ),
        )
        assertEquals("A 班调整", repository.findById("custom-a")?.name)
        assertEquals(ShiftColorKey.ORANGE, repository.findById("custom-a")?.colorKey)

        repository.delete(template)
        assertNull(repository.findById("custom-a"))
        assertEquals(emptyList<ShiftTemplate>(), repository.getAll())
    }
}

package com.workledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.CloseoutStatus
import com.workledger.app.domain.CycleCloseout
import com.workledger.app.domain.PayrollSettlementLine
import com.workledger.app.domain.PayrollSettlementLineCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CycleCloseoutRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: CycleCloseoutRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CycleCloseoutRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savingSameFingerprintTwiceIsIdempotentAndNewFingerprintVersions() =
        runBlocking {
            val draft = closeout(fingerprint = "same")

            val first = repository.save(draft)
            val duplicate = repository.save(draft)

            assertEquals(1, first.version)
            assertEquals(first.id, duplicate.id)
            assertEquals(1, repository.all("default", CYCLE_START).size)

            val secondVersion = repository.save(
                draft.copy(
                    fingerprint = "changed",
                    expectedPayCents = 200L,
                    lines = listOf(line(amountCents = 200L)),
                ),
            )

            assertEquals(2, secondVersion.version)
            assertEquals(
                listOf(2, 1),
                repository.observe("default", CYCLE_START).first()
                    .map(CycleCloseout::version),
            )
        }

    @Test
    fun reopenAndActualPayUpdateDoNotRewriteFrozenExpectedAmount() = runBlocking {
        val saved = repository.save(closeout(fingerprint = "first"))

        repository.updateActual(
            id = saved.id,
            actualPayCents = 90L,
            paidDate = CYCLE_END.plusDays(1),
            note = "到账",
        )
        repository.reopen(
            id = saved.id,
            atEpochMillis = 2_000L,
        )

        val reopened = repository.latest("default", CYCLE_START)!!
        assertEquals(CloseoutStatus.REOPENED, reopened.status)
        assertEquals(100L, reopened.expectedPayCents)
        assertEquals(90L, reopened.actualPayCents)
        assertEquals(CYCLE_END.plusDays(1), reopened.paidDate)
        assertEquals(2_000L, reopened.reopenedAt)
    }

    @Test
    fun reopeningThenSavingSameFingerprintCreatesNextVersion() = runBlocking {
        val first = repository.save(closeout(fingerprint = "same"))

        repository.reopen(first.id, atEpochMillis = 2_000L)
        val second = repository.save(closeout(fingerprint = "same"))

        assertEquals(2, second.version)
        assertTrue(second.id != first.id)
        assertEquals(
            listOf(2, 1),
            repository.all("default", CYCLE_START).map(CycleCloseout::version),
        )
    }

    @Test
    fun deleteForProfileOnlyRemovesThatProfilesCloseouts() = runBlocking {
        repository.save(closeout(profileId = "default", fingerprint = "a"))
        repository.save(closeout(profileId = "night", fingerprint = "b"))

        repository.deleteForProfile("default")

        assertTrue(repository.all("default", CYCLE_START).isEmpty())
        assertEquals(1, repository.all("night", CYCLE_START).size)
    }

    private fun closeout(
        profileId: String = "default",
        fingerprint: String,
    ): CycleCloseout = CycleCloseout(
        profileId = profileId,
        cycleStart = CYCLE_START,
        cycleEnd = CYCLE_END,
        version = 0,
        expectedPayCents = 100L,
        actualPayCents = null,
        paidDate = null,
        note = "",
        lines = listOf(line(amountCents = 100L)),
        fingerprint = fingerprint,
        engineVersion = 1,
        status = CloseoutStatus.CLOSED,
        closedAt = 1_000L,
        sourceRecordHashes = mapOf(CYCLE_START to "record-hash"),
        sourceSettingsHash = "settings-hash",
        sourceAdjustmentsHash = "adjustments-hash",
    )

    private fun line(amountCents: Long): PayrollSettlementLine =
        PayrollSettlementLine(
            label = "正常收入",
            amountCents = amountCents,
            detail = "",
            category = PayrollSettlementLineCategory.REGULAR,
        )

    private companion object {
        val CYCLE_START: LocalDate = LocalDate.of(2026, 10, 1)
        val CYCLE_END: LocalDate = LocalDate.of(2026, 10, 31)
    }
}

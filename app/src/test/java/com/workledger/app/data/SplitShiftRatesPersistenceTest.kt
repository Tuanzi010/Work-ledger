package com.workledger.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.domain.IncomeMode
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkLedgerMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

/** v1.2.8 分班次工价的持久化与备份往返。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SplitShiftRatesPersistenceTest {

    private fun withStore(
        block: suspend (SettingsRepository) -> Unit,
    ) = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "settings-split-shift-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            block(SettingsRepository(store))
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    @Test
    fun splitShiftRatesPersistThroughSaveIncomeSettings() = withStore { repository ->
        repository.saveIncomeSettings(
            mode = IncomeMode.HOURLY,
            hourlyRateCents = 2_500,
            monthlySalaryCents = 0,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
            fixedAllowanceCents = 0,
            attendanceBonusCents = 0,
            mealAllowanceCents = 0,
            transportAllowanceCents = 0,
            deductionCents = 0,
            monthlyIncomeTargetCents = 0,
            monthlyTargetMinutes = 0,
            payCycleStartDay = 1,
            payCycleEndDay = 31,
            splitShiftRatesEnabled = true,
            dayShiftHourlyRateCents = 3_000,
            nightShiftHourlyRateCents = 3_500,
        )

        val saved = repository.settings.first()
        assertTrue(saved.splitShiftRatesEnabled)
        assertEquals(3_000, saved.dayShiftHourlyRateCents)
        assertEquals(3_500, saved.nightShiftHourlyRateCents)
    }

    @Test
    fun splitShiftRatesDefaultToOffWhenKeysAreAbsent() = withStore { repository ->
        val settings = repository.settings.first()

        assertFalse(settings.splitShiftRatesEnabled)
        assertEquals(0, settings.dayShiftHourlyRateCents)
        assertEquals(0, settings.nightShiftHourlyRateCents)
    }

    @Test
    fun splitShiftRatesAreClampedToValidRange() = withStore { repository ->
        repository.saveIncomeSettings(
            mode = IncomeMode.HOURLY,
            hourlyRateCents = 2_500,
            monthlySalaryCents = 0,
            workdayOvertimeMultiplierBp = 150,
            offdayOvertimeMultiplierBp = 200,
            fixedAllowanceCents = 0,
            attendanceBonusCents = 0,
            mealAllowanceCents = 0,
            transportAllowanceCents = 0,
            deductionCents = 0,
            monthlyIncomeTargetCents = 0,
            monthlyTargetMinutes = 0,
            payCycleStartDay = 1,
            payCycleEndDay = 31,
            splitShiftRatesEnabled = true,
            dayShiftHourlyRateCents = -500,
            nightShiftHourlyRateCents = WorkLedgerMath.MAX_HOURLY_RATE_CENTS + 1,
        )

        val saved = repository.settings.first()
        assertEquals(0, saved.dayShiftHourlyRateCents)
        assertEquals(
            WorkLedgerMath.MAX_HOURLY_RATE_CENTS,
            saved.nightShiftHourlyRateCents,
        )
    }

    // ---------- 备份往返 ----------

    private fun backup(settings: UserSettings) = WorkLedgerBackup(
        appVersion = "1.2.8",
        exportedAt = "2026-12-13T09:30:00Z",
        records = emptyList(),
        shiftTemplates = emptyList(),
        settings = settings,
    )

    @Test
    fun backupRoundTripKeepsSplitShiftRates() {
        val settings = UserSettings(
            incomeMode = IncomeMode.HOURLY,
            hourlyRateCents = 2_500,
            splitShiftRatesEnabled = true,
            dayShiftHourlyRateCents = 3_000,
            nightShiftHourlyRateCents = 3_500,
        )

        val encoded = BackupCodec.encode(backup(settings))
        val decoded = BackupCodec.decode(encoded)

        assertTrue(decoded.settings.splitShiftRatesEnabled)
        assertEquals(3_000, decoded.settings.dayShiftHourlyRateCents)
        assertEquals(3_500, decoded.settings.nightShiftHourlyRateCents)
    }

    @Test
    fun oldBackupWithoutSplitShiftKeysFallsBackToDefaults() {
        val encoded = BackupCodec.encode(
            backup(
                UserSettings(
                    incomeMode = IncomeMode.HOURLY,
                    hourlyRateCents = 2_500,
                ),
            ),
        )
        // 模拟旧备份：抹掉 v1.2.8 新增的 3 个 key
        val stripped = org.json.JSONObject(encoded)
            .getJSONObject("settings")
            .apply {
                remove("splitShiftRatesEnabled")
                remove("dayShiftHourlyRateCents")
                remove("nightShiftHourlyRateCents")
            }
        val legacy = org.json.JSONObject(encoded)
            .put("settings", stripped)
            .toString()

        val decoded = BackupCodec.decode(legacy)

        assertFalse(decoded.settings.splitShiftRatesEnabled)
        assertEquals(0, decoded.settings.dayShiftHourlyRateCents)
        assertEquals(0, decoded.settings.nightShiftHourlyRateCents)
        assertTrue(
            decoded.defaultedFields.containsAll(
                listOf("分班次工价", "白班工价", "夜班工价"),
            ),
        )
    }

    @Test
    fun backupWithOutOfRangeShiftRateIsRejected() {
        val encoded = BackupCodec.encode(backup(UserSettings(incomeMode = IncomeMode.HOURLY)))
        val tampered = org.json.JSONObject(encoded)
            .getJSONObject("settings")
            .put(
                "nightShiftHourlyRateCents",
                WorkLedgerMath.MAX_HOURLY_RATE_CENTS + 1,
            )
        val json = org.json.JSONObject(encoded)
            .put("settings", tampered)
            .toString()

        val failure = runCatching { BackupCodec.decode(json) }.exceptionOrNull()

        assertTrue(failure is BackupFormatException)
        assertTrue(
            failure?.message?.contains("班次工价超出范围") == true,
        )
    }
}

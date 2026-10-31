package com.workledger.app

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workledger.app.data.AppDatabase
import com.workledger.app.data.SettingsRepository
import com.workledger.app.data.WorkDayRepository
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.RecordSearch
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkLedgerMath
import com.workledger.app.ui.liquidGlassTopBarBrush
import com.workledger.app.ui.resistedTrendOffset
import com.workledger.app.ui.trendPreviewMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlin.math.sin
import kotlin.system.measureNanoTime

/**
 * These are deterministic workload baselines, not vendor-device frame-time
 * claims. Measurements are printed into the JUnit XML so pre/post changes can
 * be compared on the same host.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PerformanceBaselineTest {
    @Test
    fun roomAndCalculationWorkloadsFor100RecordsAnd24Months() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = WorkDayRepository(database.workDayDao())
        val records = (0 until 100).map { index ->
            WorkDay(
                date = LocalDate.of(2024, 1, 1).plusDays(index * 7L),
                status = DayStatus.WORKING,
                shift = ShiftType.DAY,
                totalMinutes = 480 + (index % 5) * 30,
                regularMinutes = 480,
                overtimeMinutes = (index % 5) * 30,
                note = "压力记录 $index",
            )
        }
        val settings = UserSettings(
            onboardingComplete = true,
            incomeMode = com.workledger.app.domain.IncomeMode.HOURLY,
            hourlyRateCents = 3_000,
        )
        try {
            val batchWriteNanos = measureNanoTime {
                repository.saveAll(records)
            }
            val monthQueryNanos = measureNanoTime {
                repeat(20) {
                    repository.getBetween(
                        start = LocalDate.of(2024, 1, 1),
                        end = LocalDate.of(2025, 12, 31),
                    )
                }
            }
            val searchNanos = measureNanoTime {
                repeat(20) {
                    RecordSearch.filter(
                        records = records,
                        filter = com.workledger.app.domain.RecordFilter(
                            noteQuery = "压力",
                        ),
                    )
                }
            }
            val insightNanos = measureNanoTime {
                repeat(5) {
                    (0 until 24).forEach { offset ->
                        WorkLedgerMath.buildMonthlyInsight(
                            month = YearMonth.of(2024, 1).plusMonths(offset.toLong()),
                            days = records,
                            settings = settings,
                            adjustments = emptyList(),
                        )
                    }
                }
            }

            assertEquals(100, repository.getAll().size)
            assertEquals(100, RecordSearch.filter(records, com.workledger.app.domain.RecordFilter()).size)
            printMetric("room_batch_upsert_100_ms", batchWriteNanos)
            printMetric("room_full_window_query_20x_ms", monthQueryNanos)
            printMetric("record_search_100x20_ms", searchNanos)
            printMetric("build_24_month_insights_5x_ms", insightNanos)
        } finally {
            database.close()
        }
    }

    @Test
    fun chartDragFor60SecondsAt60And120Hz() {
        listOf(60, 90, 120).forEach { refreshRate ->
            var month = YearMonth.of(2026, 1)
            var selectedChanges = 0
            val frames = refreshRate * 60
            val elapsed = measureNanoTime {
                repeat(frames) { frame ->
                    val phase = frame.toDouble() / refreshRate
                    val rawOffset = (sin(phase * 2.0) * 90.0).toFloat()
                    val resisted = resistedTrendOffset(rawOffset, cellWidthPx = 60f)
                    val preview = trendPreviewMonth(
                        selectedMonth = month,
                        dragOffsetPx = resisted,
                        thresholdPx = 24f,
                    )
                    if (preview != month) {
                        month = preview
                        selectedChanges++
                    }
                }
            }
            printMetric("chart_drag_60s_${refreshRate}hz_ms", elapsed)
            println("PERF_BASELINE chart_drag_60s_${refreshRate}hz_frames=$frames")
            println(
                "PERF_BASELINE chart_drag_60s_${refreshRate}hz_preview_changes=$selectedChanges",
            )
        }
    }

    @Test
    fun glassBrushConstructionForStandardRenderer() {
        val elapsed = measureNanoTime {
            repeat(20_000) { index ->
                liquidGlassTopBarBrush(
                    progress = (index % 100) / 100f,
                    intensity = 0.82f,
                )
            }
        }
        printMetric("glass_standard_brush_20000_ms", elapsed)
    }

    @Test
    fun dataStoreWritesForThirtySliderValues() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(
            context.cacheDir,
            "performance-settings-${UUID.randomUUID()}.preferences_pb",
        )
        val store = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file },
        )
        try {
            val repository = SettingsRepository(store)
            val elapsed = measureNanoTime {
                repeat(30) { value ->
                    repository.saveTopBarBackgroundOpacity(40 + value)
                }
            }
            printMetric("datastore_30_slider_writes_ms", elapsed)
        } finally {
            scope.cancel()
            file.delete()
        }
    }

    private fun printMetric(name: String, nanos: Long) {
        println("PERF_BASELINE $name=${nanos / 1_000_000.0}")
    }
}

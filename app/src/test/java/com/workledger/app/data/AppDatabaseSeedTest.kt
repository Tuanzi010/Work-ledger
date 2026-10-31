package com.workledger.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 全新安装必须从第一天就拥有默认工作与两套内置班次。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseSeedTest {
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.SEED_CALLBACK)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun freshDatabase_hasDefaultProfileAndBuiltInTemplates() = runBlocking {
        val profiles = database.workProfileDao().getAll()
        assertEquals(1, profiles.size)
        assertEquals("default", profiles.single().id)
        assertEquals("我的工作", profiles.single().name)

        val templates = database.shiftTemplateDao().getAll()
            .filter { it.profileId == "default" }
        assertEquals(listOf("builtin-day", "builtin-night"), templates.map { it.id })
        assertTrue(templates.all { it.builtIn })
    }
}

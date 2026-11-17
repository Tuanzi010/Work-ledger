package com.workledger.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    @Test
    fun blankQueryKeepsEveryEntryInStableOrder() {
        assertEquals(SettingsSearch.entries, SettingsSearch.search("  "))
    }

    @Test
    fun chineseAndEnglishKeywordsMatchRelevantEntries() {
        val backup = SettingsSearch.search("备份 密码")
        val english = SettingsSearch.search("miuix")

        assertEquals(
            listOf(SettingsSearchId.ENCRYPTED_BACKUP),
            backup.map(SettingsSearchEntry::id),
        )
        assertEquals(
            listOf(SettingsSearchId.EXPERIMENTAL),
            english.map(SettingsSearchEntry::id),
        )
    }

    @Test
    fun allTermsMustMatchAndUnknownTermsReturnEmpty() {
        assertEquals(
            listOf(SettingsSearchId.ENCRYPTED_BACKUP, SettingsSearchId.RESTORE_BACKUP),
            SettingsSearch.search("恢复 JSON").map(SettingsSearchEntry::id),
        )
        assertTrue(SettingsSearch.search("完全不存在的配置").isEmpty())
    }

    @Test
    fun autoBackupCanBeFoundByLocalSafAndRotationTerms() {
        assertEquals(
            listOf(SettingsSearchId.AUTO_BACKUP),
            SettingsSearch.search("SAF 轮换").map(SettingsSearchEntry::id),
        )
    }

    @Test
    fun quickEntryFeaturesCanBeFoundAndShareTheirSection() {
        assertEquals(
            listOf(
                SettingsSearchId.RECORD_TEMPLATES,
                SettingsSearchId.SHIFT_TEMPLATE_APPLY,
            ),
            SettingsSearch.search("快捷录入").map(SettingsSearchEntry::id),
        )
        assertEquals(
            listOf(SettingsSearchId.SHIFT_TEMPLATE_APPLY),
            SettingsSearch.search("套用班次").map(SettingsSearchEntry::id),
        )
    }

    @Test
    fun globalSearchHasItsOwnSettingsEntry() {
        assertEquals(
            listOf(SettingsSearchId.GLOBAL_SEARCH),
            SettingsSearch.search("全库搜索").map(SettingsSearchEntry::id),
        )
    }
}

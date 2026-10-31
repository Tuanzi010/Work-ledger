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
}

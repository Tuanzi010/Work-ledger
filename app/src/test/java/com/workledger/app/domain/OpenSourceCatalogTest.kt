package com.workledger.app.domain

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenSourceCatalogTest {
    @Test
    fun everyGroupHasUniqueEntriesAndSearchableMetadata() {
        assertEquals(
            OpenSourceCatalog.entries.size,
            OpenSourceCatalog.entries.map { it.id }.toSet().size,
        )
        OpenSourceGroup.entries.forEach { group ->
            assertTrue(group.name, OpenSourceCatalog.entries.any { it.group == group })
        }
        assertEquals(
            listOf("miuix"),
            OpenSourceCatalog.search("Miuix").map { it.id },
        )
        assertNotNull(OpenSourceCatalog.entry("miuix"))
        assertTrue(OpenSourceCatalog.search("not-a-real-library").isEmpty())
    }

    @Test
    fun everyCatalogEntryHasNonEmptyLocalLicenseText() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        OpenSourceCatalog.entries.forEach { entry ->
            val text = context.resources.openRawResource(entry.licenseTextRes)
                .bufferedReader()
                .use { it.readText() }
            assertFalse(entry.id, text.isBlank())
            assertTrue(entry.id, text.contains("License", ignoreCase = true))
            assertTrue(entry.projectUrl.startsWith("https://"))
        }
    }
}

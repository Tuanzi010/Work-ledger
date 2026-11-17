package com.workledger.app.data

import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.UserSettings
import com.workledger.app.domain.WorkDay
import com.workledger.app.domain.WorkProfile
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileArchiveCodecTest {
    @Test
    fun roundTripKeepsOneProfileAndRemapsNoSourceReferences() {
        val source = sampleArchive()
        val encoded = ProfileArchiveCodec.encode(source)
        val decoded = ProfileArchiveCodec.decode(encoded)

        assertEquals(source.profile.id, decoded.profile.id)
        assertEquals(source.records.size, decoded.records.size)
        assertTrue(decoded.records.all { it.profileId == source.profile.id })
        assertTrue(decoded.shiftTemplates.all { it.profileId == source.profile.id })
        assertEquals("带备注的一天", decoded.records.single().note)
    }

    @Test
    fun archiveDoesNotContainSecurityCredentialsOrOtherProfiles() {
        val encoded = ProfileArchiveCodec.encode(sampleArchive())
        val lower = encoded.lowercase()
        assertFalse(lower.contains("pinhash"))
        assertFalse(lower.contains("pincode"))
        assertFalse(lower.contains("applock"))
        assertFalse(lower.contains("biometric"))
        assertFalse(lower.contains("recoverycode"))
        assertFalse(lower.contains("other-profile"))
    }

    @Test(expected = ProfileArchiveFormatException::class)
    fun tamperedPayloadIsRejected() {
        val root = JSONObject(ProfileArchiveCodec.encode(sampleArchive()))
        root.getJSONObject("payload").put("appVersion", "tampered")
        ProfileArchiveCodec.decode(root.toString())
    }

    private fun sampleArchive(): ProfileArchive = ProfileArchive(
        appVersion = "1.1.7",
        exportedAt = "2026-11-12T12:00:00Z",
        profile = WorkProfile(
            id = "work-source",
            name = "夜班兼职",
            colorKey = ShiftColorKey.INDIGO,
            sortOrder = 2,
            createdAt = 1L,
            updatedAt = 2L,
        ),
        settings = UserSettings(
            onboardingComplete = true,
            hourlyRateCents = 2500,
            payCycleStartDay = 5,
        ),
        records = listOf(
            WorkDay(
                date = LocalDate.of(2026, 11, 12),
                status = DayStatus.WORKING,
                shift = ShiftType.NIGHT,
                totalMinutes = 480,
                regularMinutes = 480,
                overtimeMinutes = 0,
                note = "带备注的一天",
                createdAt = 3L,
                updatedAt = 4L,
            ),
        ),
        shiftTemplates = listOf(
            ShiftTemplate(
                id = "custom-night",
                profileId = "work-source",
                name = "深夜班",
                shortLabel = "深",
                colorKey = ShiftColorKey.INDIGO,
                startMinuteOfDay = 1320,
                endMinuteOfDay = 390,
                breakMinutes = 30,
                timeRoundingMinutes = 5,
                sortOrder = 3,
            ),
        ),
    )
}

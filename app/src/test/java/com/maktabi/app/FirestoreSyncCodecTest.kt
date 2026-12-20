package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class FirestoreSyncCodecTest {
    @Test
    fun roundTripsSupportedPreferencesAndExcludesDeviceOnlyValues() {
        val input = mapOf(
            "cases" to "[{\"number\":\"1\"}]",
            "enabled" to true,
            "count" to 28,
            "interval" to 9000L,
            "textScale" to 1.25f,
            "labels" to setOf("z", "a"),
            "email" to "local@example.com",
            "scheduledNotificationAlarmIds" to "[\"device-only\"]",
            "syncFileMap" to """{"internal://file.pdf":"maktabi-storage://user/file.pdf"}"""
        )

        val encoded = FirestoreSyncCodec.encode(input)
        val decoded = FirestoreSyncCodec.decode(encoded)

        assertEquals(
            mapOf(
                "cases" to "[{\"number\":\"1\"}]",
                "enabled" to true,
                "count" to 28,
                "interval" to 9000L,
                "textScale" to 1.25f,
                "labels" to setOf("a", "z")
            ),
            decoded
        )
        assertFalse(encoded.containsKey("email"))
        assertFalse(encoded.containsKey("scheduledNotificationAlarmIds"))
        assertFalse(encoded.containsKey("syncFileMap"))
    }

    @Test
    fun neverUploadsOrRestoresDigitalPlatformPasswords() {
        val encoded = FirestoreSyncCodec.encode(
            mapOf(
                "digitalPlatformUsername" to "lawyer@example.com",
                "digitalPlatformPassword" to "legacy-plaintext"
            )
        )
        val decoded = FirestoreSyncCodec.decode(
            encoded + (
                "digitalPlatformPassword" to mapOf(
                    "type" to "string",
                    "value" to "legacy-plaintext"
                )
            )
        )

        assertEquals(
            mapOf("digitalPlatformUsername" to "lawyer@example.com"),
            decoded
        )
        assertFalse(encoded.containsKey("digitalPlatformPassword"))
    }

    @Test
    fun rejectsUnsupportedPreferenceValues() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            FirestoreSyncCodec.encode(mapOf("unexpected" to byteArrayOf(1, 2, 3)))
        }

        assertEquals("Saved preference 'unexpected' has an unsupported value type.", error.message)
    }

    @Test
    fun rejectsMalformedCloudValuesInsteadOfApplyingThem() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            FirestoreSyncCodec.decode(mapOf("cases" to mapOf("type" to "int", "value" to "not-an-int")))
        }

        assertEquals("A cloud integer preference is invalid.", error.message)
    }

    @Test
    fun identifiesMalformedCloudPreferenceValues() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            FirestoreSyncCodec.decode(mapOf("cases" to "not-encoded"))
        }

        assertEquals("The cloud account contains an invalid preference 'cases'.", error.message)
    }

    @Test
    fun pausesFileBackedPreferencesWithoutBlockingOtherAccountData() {
        val decoded = FirestoreSyncCodec.decode(
            FirestoreSyncCodec.encode(
                mapOf(
                    "caseAttachments" to """[{"uri":"internal://attachment.pdf"}]""",
                    "caseNotes" to """{"1-26":"Saved note"}"""
                )
            )
        )

        assertEquals(mapOf("caseNotes" to """{"1-26":"Saved note"}"""), decoded)
    }

    @Test
    fun ignoresPreviouslySyncedFileMetadataWhenFileSyncIsPaused() {
        val decoded = FirestoreSyncCodec.decode(
            mapOf(
                "caseAttachments" to mapOf(
                    "type" to "string",
                    "value" to """{"1-26":[{"uri":"maktabi-storage://maktabiUsers/user1/sync_files/device1/attachment.pdf"}]}"""
                ),
                "caseNotes" to mapOf("type" to "string", "value" to """{"1-26":"Saved note"}""")
            )
        )

        assertEquals(mapOf("caseNotes" to """{"1-26":"Saved note"}"""), decoded)
    }

    @Test
    fun acceptsSupportedAccountPreferencesWhileFileSyncIsPaused() {
        val input = mapOf(
            "activityReminders" to """[{"id":"reminder-1"}]""",
            "demandes" to """[{"text":"Request","date":"2026-12-13"}]""",
            "tribunalSchedule" to """{"Monday":{"entries": []}}""",
            "payments" to """[{"caseNumber":"5007","amount":1000}]""",
            "complaints" to """[{"number":"22","year":"26"}]""",
            "clientNumbers" to """{"Client":"0550000000"}""",
            "digitalPlatformUsername" to "lawyer@example.com"
        )

        assertEquals(input, FirestoreSyncCodec.decode(FirestoreSyncCodec.encode(input)))
    }
}

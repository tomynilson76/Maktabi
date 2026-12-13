package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationPhoneLinksTest {
    @Test
    fun linksInternationalAndLocalAlgerianNumbers() {
        val links = NotificationPhoneLinks.find("Call +213 555-123-4567 or 0555 123 456.")

        assertEquals(
            listOf("tel:+2135551234567", "tel:0555123456"),
            links.map { it.dialUri }
        )
    }

    @Test
    fun rejectsNumbersWithInvalidLengthsAndNonAlgerianPrefixes() {
        assertEquals(
            emptyList<NotificationPhoneLink>(),
            NotificationPhoneLinks.find("+213123456789 05512345678 +33123456789")
        )
    }
}

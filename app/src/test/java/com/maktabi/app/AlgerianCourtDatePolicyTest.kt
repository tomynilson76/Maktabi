package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AlgerianCourtDatePolicyTest {
    @Test
    fun fridayAndSaturdayAreNotCourtDaysButSundayIsAllowed() {
        assertTrue(AlgerianCourtDatePolicy.isWeekend(2026, Calendar.DECEMBER, 18))
        assertTrue(AlgerianCourtDatePolicy.isWeekend(2026, Calendar.DECEMBER, 19))
        assertFalse(AlgerianCourtDatePolicy.isWeekend(2026, Calendar.DECEMBER, 20))
    }
}

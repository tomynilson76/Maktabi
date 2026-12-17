package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class DeadlineDisplayRulesTest {
    private val dayMillis = 24L * 60L * 60L * 1000L

    @Test
    fun showsAlertAtTenDaysSoonAtFiveAndVerySoonAtOne() {
        assertEquals(DeadlinePhase.BEFORE_ALERT, DeadlineDisplayRules.phase(11 * dayMillis))
        assertEquals(DeadlinePhase.ALERT, DeadlineDisplayRules.phase(10 * dayMillis))
        assertEquals(DeadlinePhase.ALERT, DeadlineDisplayRules.phase(6 * dayMillis))
        assertEquals(DeadlinePhase.SOON, DeadlineDisplayRules.phase(5 * dayMillis))
        assertEquals(DeadlinePhase.SOON, DeadlineDisplayRules.phase(2 * dayMillis))
        assertEquals(DeadlinePhase.VERY_SOON, DeadlineDisplayRules.phase(dayMillis))
        assertEquals(DeadlinePhase.VERY_SOON, DeadlineDisplayRules.phase(1))
        assertEquals(DeadlinePhase.EXPIRED, DeadlineDisplayRules.phase(0))
        assertEquals(DeadlinePhase.EXPIRED, DeadlineDisplayRules.phase(-1))
    }

}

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

    @Test
    fun ordersCountdownCardsByUrgencyBeforeExpiredPendingAndAbsent() {
        assertEquals(0, DeadlineDisplayRules.cardOrder(dayMillis))
        assertEquals(1, DeadlineDisplayRules.cardOrder(2 * dayMillis))
        assertEquals(2, DeadlineDisplayRules.cardOrder(6 * dayMillis))
        assertEquals(3, DeadlineDisplayRules.cardOrder(0))
        assertEquals(4, DeadlineDisplayRules.cardOrder(null, awaitingSchedule = true))
        assertEquals(5, DeadlineDisplayRules.cardOrder(null, absent = true))
        assertEquals(5, DeadlineDisplayRules.cardOrder(1, awaitingSchedule = true, absent = true))
    }

}

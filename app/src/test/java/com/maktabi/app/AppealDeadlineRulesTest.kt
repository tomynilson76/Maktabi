package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppealDeadlineRulesTest {
    @Test
    fun civilCasesKeepThirtyDayDeadlineAtBothCourtLevels() {
        assertEquals(
            30,
            AppealDeadlineRules.deadlineDays("Civil    مدني", "Tribunal    محكمة", 10)
        )
        assertEquals(
            30,
            AppealDeadlineRules.deadlineDays("Civil    مدني", "Cour    مجلس", 8)
        )
    }

    @Test
    fun nonCivilCasesKeepTheirJurisdictionDeadline() {
        assertEquals(
            10,
            AppealDeadlineRules.deadlineDays("Délits    جنح", "Tribunal    محكمة", 10)
        )
        assertEquals(
            8,
            AppealDeadlineRules.deadlineDays("Délits    جنح", "Cour    مجلس", 8)
        )
    }

    @Test
    fun civilCase509UsesThirtyDaysFromItsDeliberationDate() {
        val days = AppealDeadlineRules.deadlineDays(
            "Civil    مدني",
            "Tribunal    محكمة",
            10
        )
        val deadline = AppealDeadlineRules.deadline("18/05/2026", null, false, days)

        assertEquals("17/06/2026", AppealDeadlineRules.formatDate(deadline!!))
    }

    @Test
    fun recoursFollowUpDeadlineIsSixtyDaysAfterRegistration() {
        val deadline = AppealDeadlineRules.followUpDeadline("01/01/2026")

        assertEquals("02/03/2026", AppealDeadlineRules.formatDate(deadline!!))
    }

    @Test
    fun recoursFollowUpDeadlineRejectsInvalidRegistrationDates() {
        assertEquals(null, AppealDeadlineRules.followUpDeadline("31/02/2026"))
    }
}

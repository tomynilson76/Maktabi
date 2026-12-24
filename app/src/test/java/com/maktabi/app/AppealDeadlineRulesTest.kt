package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppealDeadlineRulesTest {
    @Test
    fun nonCriminalCasesKeepThirtyDayDeadlineAtBothCourtLevels() {
        assertEquals(
            30,
            AppealDeadlineRules.deadlineDays("Civil    مدني", "Tribunal    محكمة", 10)
        )
        assertEquals(
            30,
            AppealDeadlineRules.deadlineDays("Civil    مدني", "Cour    مجلس", 8)
        )
        assertEquals(
            30,
            AppealDeadlineRules.deadlineDays("Commercial    تجاري", "Tribunal    محكمة", 10)
        )
        assertEquals(
            30,
            AppealDeadlineRules.deadlineDays("Other    غير ذلك", "Cour    مجلس", 8)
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
        assertEquals(
            10,
            AppealDeadlineRules.deadlineDays("Mineurs    أحداث", "Tribunal    محكمة", 10)
        )
        assertEquals(
            8,
            AppealDeadlineRules.deadlineDays("Criminal    جنايات", "Cour    مجلس", 8)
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
    fun absentCriminalCasesStartTheTenOrEightDayPeriodAtNotification() {
        val tribunalDays = AppealDeadlineRules.deadlineDays("Mineurs    أحداث", "محكمة", 10)
        val councilDays = AppealDeadlineRules.deadlineDays("Criminel    جنايات", "مجلس", 8)

        assertEquals(
            "15/01/2026",
            AppealDeadlineRules.formatDate(
                AppealDeadlineRules.deadline("01/01/2026", "05/01/2026", true, tribunalDays)!!
            )
        )
        assertEquals(
            "13/01/2026",
            AppealDeadlineRules.formatDate(
                AppealDeadlineRules.deadline("01/01/2026", "05/01/2026", true, councilDays)!!
            )
        )
    }

    @Test
    fun absentNonCriminalCasesUseThirtyDaysFromNotification() {
        val days = AppealDeadlineRules.deadlineDays("Commercial    تجاري", "مجلس", 8)
        val deadline = AppealDeadlineRules.deadline("01/01/2026", "05/01/2026", true, days)

        assertEquals("04/02/2026", AppealDeadlineRules.formatDate(deadline!!))
    }

    @Test
    fun oppositionDeadlineIsTenDaysFromNotification() {
        val deadline = AppealDeadlineRules.oppositionDeadline("01/01/2026")

        assertEquals("11/01/2026", AppealDeadlineRules.formatDate(deadline!!))
        assertEquals(null, AppealDeadlineRules.oppositionDeadline("31/02/2026"))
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

    @Test
    fun responseMemorandumDeadlineIsThirtyDaysAfterAppealFiling() {
        val deadline = AppealDeadlineRules.followUpAnswerDeadline("01/01/2026")

        assertEquals("31/01/2026", AppealDeadlineRules.formatDate(deadline!!))
        assertEquals(null, AppealDeadlineRules.followUpAnswerDeadline("31/02/2026"))
    }
}

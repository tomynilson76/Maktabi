package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoursJurisdictionRulesTest {
    @Test
    fun ordinaryCourCouncilIsNotMistakenForCouncilOfState() {
        assertFalse(RecoursJurisdictionRules.isUpperRecoursJurisdiction("Cour    مجلس"))
        assertTrue(RecoursJurisdictionRules.isUpperRecoursJurisdiction("مجلس الدولة"))
        assertTrue(RecoursJurisdictionRules.isUpperRecoursJurisdiction("Cour suprême    المحكمة العليا"))
    }

    @Test
    fun recognizesCouncilMisdemeanorForEightDayDeadline() {
        assertTrue(
            RecoursJurisdictionRules.isCourtMisdemeanorAppealCase(
                "Cour    مجلس",
                "Délits    جنح"
            )
        )
        assertTrue(
            RecoursJurisdictionRules.isCourtMisdemeanorAppealCase(
                "Cour    مجلس",
                "مخالفات"
            )
        )
        assertFalse(
            RecoursJurisdictionRules.isCourtMisdemeanorAppealCase(
                "مجلس الدولة",
                "جنح"
            )
        )
        assertFalse(
            RecoursJurisdictionRules.isCourtMisdemeanorAppealCase(
                "محكمة    Tribunal",
                "جنح"
            )
        )
    }

    @Test
    fun routesFirstInstanceCourtsToAppealAndAppealLevelCourtsToRecours() {
        listOf(
            "Tribunal    محكمة",
            "محكمة إدارية",
            "Tribunal Administratif    محكمة إدارية",
            "محكمة الجنايات الإبتدائية"
        ).forEach { jurisdiction ->
            assertTrue(
                "$jurisdiction should route to appeals",
                RecoursJurisdictionRules.closedCaseDeadlineProcedure(jurisdiction) ==
                    ClosedCaseDeadlineProcedure.APPEAL
            )
        }

        listOf(
            "مجلس",
            "Cour    مجلس",
            "محكمة إدارية استئنافية",
            "محكمة الجنايات الاستئنافية",
            "Cour suprême    المحكمة العليا"
        ).forEach { jurisdiction ->
            assertTrue(
                "$jurisdiction should route to recours",
                RecoursJurisdictionRules.closedCaseDeadlineProcedure(jurisdiction) ==
                    ClosedCaseDeadlineProcedure.RECOURS
            )
        }
    }

    @Test
    fun doesNotClassifyUnrecognizedJurisdictionsForClosedDeadlines() {
        assertNull(RecoursJurisdictionRules.closedCaseDeadlineProcedure("Unknown"))
    }
}

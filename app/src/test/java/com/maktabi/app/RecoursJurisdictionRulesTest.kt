package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoursJurisdictionRulesTest {
    @Test
    fun separatesAppealAndRecoursSourceCourtSelections() {
        listOf(
            "Tribunal    محكمة",
            "Tribunal Administratif    محكمة إدارية",
            "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية"
        ).forEach { jurisdiction ->
            assertTrue(
                "$jurisdiction should be selectable for appeal",
                RecoursJurisdictionRules.isAppealSourceJurisdiction(jurisdiction)
            )
        }
        assertFalse(
            RecoursJurisdictionRules.isAppealSourceJurisdiction("Cour administrative d'appel    محكمة إدارية استئنافية")
        )

        listOf(
            "Cour    مجلس",
            "Cour administrative d'appel    محكمة إدارية استئنافية",
            "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية"
        ).forEach { jurisdiction ->
            assertTrue(
                "$jurisdiction should be selectable for recours",
                RecoursJurisdictionRules.isRecoursSourceJurisdiction(jurisdiction)
            )
        }
        assertFalse(RecoursJurisdictionRules.isRecoursSourceJurisdiction("محكمة إدارية"))
    }

    @Test
    fun ordinaryCourCouncilIsNotMistakenForCouncilOfState() {
        assertFalse(RecoursJurisdictionRules.isUpperRecoursJurisdiction("Cour    مجلس"))
        assertTrue(RecoursJurisdictionRules.isUpperRecoursJurisdiction("مجلس الدولة"))
        assertTrue(RecoursJurisdictionRules.isUpperRecoursJurisdiction("Cour suprême    المحكمة العليا"))
    }

    @Test
    fun recognizesCouncilMisdemeanorForEightDayDeadline() {
        assertTrue(
            RecoursJurisdictionRules.isCourtCriminalAppealCase(
                "Cour    مجلس",
                "Délits    جنح"
            )
        )
        assertTrue(
            RecoursJurisdictionRules.isCourtCriminalAppealCase(
                "Cour    مجلس",
                "مخالفات"
            )
        )
        assertFalse(
            RecoursJurisdictionRules.isCourtCriminalAppealCase(
                "مجلس الدولة",
                "جنح"
            )
        )
        assertFalse(
            RecoursJurisdictionRules.isCourtCriminalAppealCase(
                "محكمة    Tribunal",
                "جنح"
            )
        )
        listOf("أحداث", "جنايات").forEach { type ->
            assertTrue(
                RecoursJurisdictionRules.isCourtCriminalAppealCase("Cour    مجلس", type)
            )
        }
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

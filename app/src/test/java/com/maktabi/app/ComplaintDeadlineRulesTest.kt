package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComplaintDeadlineRulesTest {
    @Test
    fun filingProcedureDateOverridesComplaintCreationDate() {
        val filingDate = ComplaintDeadlineRules.filingDate(
            "18/12/2026",
            listOf(
                ComplaintDeadlineRules.Procedure("إيداع", "11/09/2025"),
                ComplaintDeadlineRules.Procedure("في الدراسة", "15/09/2025")
            )
        )

        assertEquals("11/09/2025", filingDate)
        assertEquals(
            "12/01/2026",
            ComplaintDeadlineRules.formatDate(ComplaintDeadlineRules.deadline(filingDate!!)!!)
        )
    }

    @Test
    fun missingOrInvalidFilingDateDoesNotStartDeadline() {
        assertNull(ComplaintDeadlineRules.filingDate(null, emptyList()))
        assertNull(
            ComplaintDeadlineRules.filingDate(
                "",
                listOf(ComplaintDeadlineRules.Procedure("Dépôt", "31/02/2025"))
            )
        )
        assertNull(ComplaintDeadlineRules.deadline("31/02/2025"))
    }

    @Test
    fun manuallyEnteredFilingDateIsUsedWhenNoFilingProcedureExists() {
        assertEquals(
            "11/09/2025",
            ComplaintDeadlineRules.filingDate("11/09/2025", emptyList())
        )
    }
}

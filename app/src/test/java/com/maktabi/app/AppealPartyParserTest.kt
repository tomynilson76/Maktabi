package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppealPartyParserTest {
    @Test
    fun recognizesAllAppealAndRecoursRolesIncludingProsecutionForms() {
        val parties = AppealPartyParser.parse(
            "النيابة (مستأنفة) || طرف (مستأنف ضدها) || طاعنة (طاعنة) || خصم (مطعون ضدها)",
            "appellant"
        )

        assertEquals(
            listOf(
                AppealParty("النيابة", "appellant"),
                AppealParty("طرف", "respondent"),
                AppealParty("طاعنة", "appellant"),
                AppealParty("خصم", "respondent")
            ),
            parties
        )
    }
}

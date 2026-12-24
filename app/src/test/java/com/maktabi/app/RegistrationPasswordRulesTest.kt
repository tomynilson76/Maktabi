package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationPasswordRulesTest {
    @Test
    fun requiresLengthUppercaseLowercaseNumberAndSymbol() {
        assertTrue(RegistrationPasswordRules.isValid("Maktabi1!"))
        listOf(
            "Mak1!",
            "maktabi1!",
            "MAKTABI1!",
            "Maktabi!!",
            "Maktabi11"
        ).forEach { password ->
            assertFalse(password, RegistrationPasswordRules.isValid(password))
        }
    }
}

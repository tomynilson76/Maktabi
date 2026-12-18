package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcedureCaseNumberMatcherTest {
    @Test
    fun matchesExactNumbersWithDifferentSpacingButNotPartialNumbers() {
        val knownNumbers = listOf("3527/26", "IDX 18/26")

        assertTrue(ProcedureCaseNumberMatcher.matches(" 3527 / 26 ", knownNumbers))
        assertTrue(ProcedureCaseNumberMatcher.matches("idx18/26", knownNumbers))
        assertFalse(ProcedureCaseNumberMatcher.matches("3527", listOf("35270/26")))
        assertFalse(ProcedureCaseNumberMatcher.matches(" ", knownNumbers))
    }
}

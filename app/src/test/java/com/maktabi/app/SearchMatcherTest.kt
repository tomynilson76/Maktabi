package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMatcherTest {
    @Test
    fun matchesPartialClientNumbersAndCaseNumbers() {
        assertTrue(SearchMatcher.matches("12", "Client 012", "case 541/26"))
        assertTrue(SearchMatcher.matches("41/2", "541/26"))
    }

    @Test
    fun matchesNamesWithoutAccentsAndArabicIndicDigits() {
        assertTrue(SearchMatcher.matches("deja", "Déjà Vu"))
        assertTrue(SearchMatcher.matches("١٢", "client 012"))
    }

    @Test
    fun blankQueryMatchesAndUnrelatedQueryDoesNot() {
        assertTrue(SearchMatcher.matches("  ", "Client 012"))
        assertFalse(SearchMatcher.matches("999", "Client 012", "case 541/26"))
    }
}

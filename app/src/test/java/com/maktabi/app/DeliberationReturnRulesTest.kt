package com.maktabi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliberationReturnRulesTest {
    @Test
    fun detectsInvestigationExpertAndMedicalDeliberations() {
        listOf(
            "إجراء تحقيق تكميلي",
            "تعيين خبير فلاحي",
            "تعيين طبيب",
            "إجراء خبرة طبية",
            "إجراء فحص طبي"
        ).forEach { reason ->
            assertTrue(reason, DeliberationReturnRules.requiresReturn(reason))
        }
    }

    @Test
    fun doesNotMatchOrdinaryDeliberationReasons() {
        listOf("", "للمداولة", "تأجيل للفصل في الدعوى", "طبيعة النزاع").forEach { reason ->
            assertFalse(reason, DeliberationReturnRules.requiresReturn(reason))
        }
    }
}

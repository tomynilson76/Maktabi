package com.maktabi.app

import java.text.Normalizer
import java.util.Locale

internal object DeliberationReturnRules {
    private val returnKeywords = listOf(
        "تحقيق",
        "خبير",
        "خبراء",
        "خبرة",
        "طبيب",
        "طبيبة",
        "أطباء"
    ).map(::normalize)
    private val standaloneMedicalAdjective = Regex("(?<![\\p{L}])طبي(?![\\p{L}])")

    fun requiresReturn(reason: String): Boolean {
        val normalized = normalize(reason)
        return returnKeywords.any(normalized::contains) ||
            standaloneMedicalAdjective.containsMatchIn(normalized)
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[إأآ]"), "ا")
            .replace("ى", "ي")
            .lowercase(Locale.ROOT)
}

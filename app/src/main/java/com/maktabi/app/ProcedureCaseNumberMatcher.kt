package com.maktabi.app

import java.util.Locale

internal object ProcedureCaseNumberMatcher {
    fun matches(input: String, candidates: Iterable<String>): Boolean {
        val normalizedInput = normalize(input)
        return normalizedInput.isNotEmpty() &&
            candidates.any { normalize(it) == normalizedInput }
    }

    private fun normalize(value: String): String =
        value.trim().replace(Regex("\\s+"), "").lowercase(Locale.ROOT)
}

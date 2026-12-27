package com.maktabi.app

import java.text.Normalizer
import java.util.Locale

internal object SearchMatcher {
    fun matches(query: String, fields: Iterable<String>): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isBlank()) return true
        return fields.any { field ->
            val normalizedField = normalize(field)
            normalizedField.contains(normalizedQuery) ||
                normalizedField.split(Regex("\\s+")).any { it.startsWith(normalizedQuery) } ||
                normalizedField.replace(" ", "").contains(normalizedQuery.replace(" ", ""))
        }
    }

    fun matches(query: String, vararg fields: String): Boolean =
        matches(query, fields.asIterable())

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .map { char ->
                when (char) {
                    in '\u0660'..'\u0669' -> '0' + (char - '\u0660')
                    in '\u06f0'..'\u06f9' -> '0' + (char - '\u06f0')
                    else -> char
                }
            }
            .joinToString("")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
}

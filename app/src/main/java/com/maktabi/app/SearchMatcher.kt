package com.maktabi.app

import java.text.Normalizer
import java.util.LinkedHashMap
import java.util.Locale

internal object SearchMatcher {
    private const val MAX_CACHED_CHARACTERS = 262_144
    private const val MAX_CACHED_ENTRY_CHARACTERS = 4_096
    private val combiningMarks = Regex("\\p{M}+")
    private val nonWordCharacters = Regex("[^\\p{L}\\p{N}]+")
    private val normalizedValues = LinkedHashMap<String, String>(128, 0.75f, true)
    private var cachedCharacters = 0

    fun matches(query: String, fields: Iterable<String>): Boolean {
        val normalizedQuery = normalizeCached(query)
        if (normalizedQuery.isBlank()) return true
        val compactQuery = normalizedQuery.replace(" ", "")
        return fields.any { field ->
            val normalizedField = normalizeCached(field)
            normalizedField.contains(normalizedQuery) ||
                hasTokenPrefix(normalizedField, normalizedQuery) ||
                containsIgnoringSpaces(normalizedField, compactQuery)
        }
    }

    fun matches(query: String, vararg fields: String): Boolean =
        matches(query, fields.asIterable())

    private fun normalizeCached(value: String): String {
        synchronized(normalizedValues) {
            normalizedValues[value]?.let { return it }
        }

        val normalized = normalize(value)
        val entryCharacters = value.length + normalized.length
        if (entryCharacters > MAX_CACHED_ENTRY_CHARACTERS) return normalized

        synchronized(normalizedValues) {
            val previous = normalizedValues.put(value, normalized)
            if (previous != null) cachedCharacters -= value.length + previous.length
            cachedCharacters += entryCharacters

            val iterator = normalizedValues.entries.iterator()
            while (cachedCharacters > MAX_CACHED_CHARACTERS && iterator.hasNext()) {
                val eldest = iterator.next()
                cachedCharacters -= eldest.key.length + eldest.value.length
                iterator.remove()
            }
        }
        return normalized
    }

    private fun hasTokenPrefix(value: String, query: String): Boolean {
        if (query.indexOf(' ') >= 0) return false
        var tokenStart = 0
        while (tokenStart < value.length) {
            if (tokenStart == 0 || value[tokenStart - 1] == ' ') {
                if (value.regionMatches(tokenStart, query, 0, query.length)) return true
            }
            tokenStart++
        }
        return false
    }

    private fun containsIgnoringSpaces(value: String, query: String): Boolean {
        var start = 0
        while (start < value.length) {
            while (start < value.length && value[start] == ' ') start++
            var valueIndex = start
            var queryIndex = 0
            while (valueIndex < value.length && queryIndex < query.length) {
                if (value[valueIndex] == ' ') {
                    valueIndex++
                } else if (value[valueIndex] == query[queryIndex]) {
                    valueIndex++
                    queryIndex++
                } else {
                    break
                }
            }
            if (queryIndex == query.length) return true
            start++
        }
        return false
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .lowercase(Locale.ROOT)
            .let { decomposed ->
                buildString(decomposed.length) {
                    decomposed.forEach { char ->
                        append(
                            when (char) {
                                in '\u0660'..'\u0669' -> '0' + (char - '\u0660')
                                in '\u06f0'..'\u06f9' -> '0' + (char - '\u06f0')
                                else -> char
                            }
                        )
                    }
                }
            }
            .replace(nonWordCharacters, " ")
            .trim()
}

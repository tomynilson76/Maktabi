package com.maktabi.app

import java.text.Normalizer
import java.util.Locale

internal data class AppealParty(val name: String, val role: String)

internal data class AppealPartyGroups(val appellants: List<String>, val respondents: List<String>)

internal object AppealPartyParser {
    private val roleSuffix = Regex("""\s*\(([^()]*)\)\s*$""")

    fun parse(value: String, defaultRole: String): List<AppealParty> =
        value.split(" || ").mapNotNull { rawParty ->
            val party = rawParty.trim()
            if (party.isBlank()) return@mapNotNull null

            val match = roleSuffix.find(party) ?: return@mapNotNull AppealParty(party, defaultRole)
            val role = normalizeRole(match.groupValues[1])
            if (role == null) {
                AppealParty(party, defaultRole)
            } else {
                AppealParty(party.removeRange(match.range).trim(), role)
            }
        }

    fun groupByRole(
        parties: List<AppealParty>,
        appellantLabel: String,
        respondentLabel: String
    ): AppealPartyGroups = AppealPartyGroups(
        appellants = parties.filter { it.role == "appellant" }
            .map { "${it.name} ($appellantLabel)" },
        respondents = parties.filter { it.role == "respondent" }
            .map { "${it.name} ($respondentLabel)" }
    )

    private fun normalizeRole(value: String): String? {
        val normalized = normalize(value)
        val appellantRoles = listOf("Appelant", "Appelante", "مستأنف", "مستأنفة", "طاعن", "طاعنة").map(::normalize)
        val respondentRoles = listOf(
            "Intimé",
            "Intimée",
            "مستأنف ضده",
            "مستأنف ضدها",
            "مطعون ضده",
            "مطعون ضدها"
        ).map(::normalize)
        return when {
            normalized in appellantRoles -> "appellant"
            normalized in respondentRoles -> "respondent"
            else -> null
        }
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .filter(Char::isLetterOrDigit)
}

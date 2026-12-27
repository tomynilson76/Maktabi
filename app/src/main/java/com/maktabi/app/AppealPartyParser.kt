package com.maktabi.app

import java.text.Normalizer
import java.util.Locale

internal data class AppealParty(
    val name: String,
    val role: String,
    val position: String = ""
)

internal data class AppealPartyGroups(val appellants: List<String>, val respondents: List<String>)

internal object AppealPartyParser {
    private val roleSuffix = Regex("""\s*\(([^()]*)\)\s*$""")

    fun parse(value: String, defaultRole: String): List<AppealParty> =
        value.split(" || ").mapNotNull { rawParty ->
            val party = rawParty.trim()
            if (party.isBlank()) return@mapNotNull null

            val match = roleSuffix.find(party) ?: return@mapNotNull AppealParty(party, defaultRole)
            val roleParts = match.groupValues[1].split(" · ", limit = 2)
            val role = normalizeRole(roleParts.first())
            if (role == null) {
                AppealParty(party, defaultRole)
            } else {
                AppealParty(
                    party.removeRange(match.range).trim(),
                    role,
                    roleParts.getOrNull(1).orEmpty().trim()
                )
            }
        }

    fun groupByRole(
        parties: List<AppealParty>,
        appellantLabel: String,
        respondentLabel: String
    ): AppealPartyGroups = AppealPartyGroups(
        appellants = parties.filter { it.role == "appellant" }
            .map { format(it, appellantLabel) },
        respondents = parties.filter { it.role == "respondent" }
            .map { format(it, respondentLabel) }
    )

    private fun format(party: AppealParty, roleLabel: String): String {
        val position = party.position.takeIf(String::isNotBlank)?.let { " · $it" }.orEmpty()
        return "${party.name} ($roleLabel$position)"
    }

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

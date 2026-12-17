package com.maktabi.app

import java.text.Normalizer
import java.util.Locale

internal enum class ClosedCaseDeadlineProcedure {
    APPEAL,
    RECOURS
}

internal object RecoursJurisdictionRules {
    fun closedCaseDeadlineProcedure(jurisdiction: String): ClosedCaseDeadlineProcedure? {
        val normalized = normalize(jurisdiction)
        if (normalized.isBlank()) return null

        val isAppealLevel = listOf(
            "استئناف",
            "استئنافي",
            "d'appel",
            "d appel",
            "appeal"
        ).map(::normalize).any(normalized::contains)
        val isCourOrCouncil = normalized.contains("cour") || normalized.contains("مجلس")
        if (isAppealLevel || isCourOrCouncil || isUpperRecoursJurisdiction(jurisdiction)) {
            return ClosedCaseDeadlineProcedure.RECOURS
        }

        return if (normalized.contains("tribunal") || normalized.contains("محكمة")) {
            ClosedCaseDeadlineProcedure.APPEAL
        } else {
            null
        }
    }

    fun isUpperRecoursJurisdiction(jurisdiction: String): Boolean {
        val normalized = normalize(jurisdiction)
        return normalized.contains("cour supreme") ||
            normalized.contains("محكمة عليا") ||
            normalized.contains("conseil d") ||
            normalized.contains("مجلس الدولة") ||
            normalized.contains("cour administr") ||
            normalized.contains("cour administrative") ||
            normalized.contains("cour d'appel") ||
            normalized.contains("المحكمة الادارية الاستئنافية") ||
            normalized.contains("محكمة ادارية استئنافية") ||
            normalized.contains("محكمة الاستئناف") ||
            normalized.contains("محكمة الجنايات الاستئنافية") ||
            normalized.contains("court") && normalized.contains("appeal")
    }

    fun isCourtMisdemeanorAppealCase(jurisdiction: String, type: String): Boolean {
        val normalizedJurisdiction = normalize(jurisdiction)
        val normalizedType = normalize(type)
        val isCourt = normalizedJurisdiction.contains("cour") ||
            normalizedJurisdiction.contains("مجلس")
        val isExcludedCourt = normalizedJurisdiction.contains("administratif") ||
            normalizedJurisdiction.contains("اداري") ||
            isUpperRecoursJurisdiction(jurisdiction)
        val isMisdemeanorOrContravention =
            normalizedType.contains("جنح") ||
                normalizedType.contains("مخالفات") ||
                normalizedType.contains("delit") ||
                normalizedType.contains("contravention")
        return isCourt && !isExcludedCourt && isMisdemeanorOrContravention
    }

    private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[إأآ]"), "ا")
        .replace(Regex("\\s+"), " ")
        .trim()
}

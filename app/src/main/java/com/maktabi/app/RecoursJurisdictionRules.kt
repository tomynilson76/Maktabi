package com.maktabi.app

import java.text.Normalizer
import java.util.Locale

internal enum class ClosedCaseDeadlineProcedure {
    APPEAL,
    RECOURS
}

internal object RecoursJurisdictionRules {
    fun isAppealSourceJurisdiction(jurisdiction: String): Boolean {
        val normalized = normalize(jurisdiction)
        val criminalAppealCourt = normalized.contains("محكمة الجنايات الاستئنافية") ||
            normalized.contains("tribunal criminel d'appel") ||
            normalized.contains("tribunal criminel d appel") ||
            normalized.contains("criminal court of appeal")
        if (criminalAppealCourt) return true

        val isAdministrativeAppealCourt =
            normalized.contains("محكمة ادارية استئنافية") ||
                normalized.contains("cour administrative d'appel") ||
                normalized.contains("cour administrative d appel") ||
                normalized.contains("cour administrative appeal")
        val isSupremeOrCouncil = normalized.contains("محكمة عليا") ||
            normalized.contains("cour supreme") ||
            normalized.contains("مجلس")
        val isAppealLevel = normalized.contains("استئناف") ||
            normalized.contains("استئنافي") ||
            normalized.contains("d'appel") ||
            normalized.contains("d appel") ||
            normalized.contains("appeal")
        return (normalized.contains("محكمة") || normalized.contains("tribunal")) &&
            !isAdministrativeAppealCourt && !isSupremeOrCouncil && !isAppealLevel
    }

    fun isRecoursSourceJurisdiction(jurisdiction: String): Boolean {
        val normalized = normalize(jurisdiction)
        val council = normalized.contains("مجلس") && !normalized.contains("مجلس الدولة")
        val administrativeAppealCourt =
            normalized.contains("محكمة ادارية استئنافية") ||
                normalized.contains("cour administrative d'appel") ||
                normalized.contains("cour administrative d appel") ||
                normalized.contains("cour administrative appeal")
        val criminalAppealCourt = normalized.contains("محكمة الجنايات الاستئنافية") ||
            normalized.contains("tribunal criminel d'appel") ||
            normalized.contains("tribunal criminel d appel") ||
            normalized.contains("criminal court of appeal")
        return council || administrativeAppealCourt || criminalAppealCourt
    }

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

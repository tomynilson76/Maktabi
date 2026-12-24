package com.maktabi.app

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal object AppealDeadlineRules {
    private val criminalCaseTypes = listOf(
        "جنح", "مخالفات", "احداث", "جنايات",
        "delit", "contravention", "mineur", "criminel"
    ).map(::normalize)

    fun isCivilAppealCase(type: String, jurisdiction: String): Boolean {
        val normalizedJurisdiction = normalize(jurisdiction)
        val isCourt = listOf("محكمة", "مجلس", "tribunal", "cour")
            .any(normalizedJurisdiction::contains)
        val isHighestCourt = listOf("محكمة عليا", "مجلس الدولة", "cour supreme", "conseil d")
            .any(normalizedJurisdiction::contains)
        return !isCriminalProcedureType(type) && isCourt && !isHighestCourt
    }

    fun deadlineDays(type: String, jurisdiction: String, jurisdictionDays: Int): Int =
        if (isCriminalProcedureType(type)) jurisdictionDays else 30

    fun isCriminalProcedureType(type: String): Boolean {
        val normalizedType = normalize(type)
        return criminalCaseTypes.any(normalizedType::contains)
    }

    fun countdownStartDate(
        closureDate: String?,
        notificationDate: String?,
        isAbsentJudgment: Boolean
    ): String? = if (isAbsentJudgment) {
        notificationDate?.takeIf { it.isNotBlank() }
    } else {
        closureDate?.takeIf { it.isNotBlank() }
    }

    fun deadline(
        closureDate: String?,
        notificationDate: String?,
        isAbsentJudgment: Boolean,
        days: Int
    ): Long? {
        val startDate = countdownStartDate(closureDate, notificationDate, isAbsentJudgment) ?: return null
        val parsed = runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(startDate)
        }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, days)
            when (get(Calendar.DAY_OF_WEEK)) {
                Calendar.FRIDAY, Calendar.SATURDAY -> add(Calendar.DAY_OF_MONTH, 2)
            }
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun oppositionDeadline(notificationDate: String): Long? =
        deadline(null, notificationDate, isAbsentJudgment = true, days = 10)

    fun followUpDeadline(startDate: String): Long? =
        followUpDeadline(startDate, 60)

    fun followUpAnswerDeadline(startDate: String): Long? =
        followUpDeadline(startDate, 30)

    private fun followUpDeadline(startDate: String, days: Int): Long? {
        val parsed = runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(startDate)
        }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, days)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun formatDate(timestamp: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(timestamp))

    private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[إأآ]"), "ا")
        .replace(Regex("\\s+"), " ")
        .trim()
}

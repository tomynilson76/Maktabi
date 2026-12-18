package com.maktabi.app

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal object ComplaintDeadlineRules {
    data class Procedure(val status: String, val date: String)

    fun filingDate(recordDate: String?, procedures: List<Procedure>): String? =
        procedures.lastOrNull { isFilingStatus(it.status) && parseDate(it.date) != null }?.date
            ?: recordDate?.takeIf { parseDate(it) != null }

    fun isFilingStatus(status: String): Boolean {
        val normalized = Normalizer.normalize(status, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .trim()
        return normalized == "ايداع" || normalized == "depot"
    }

    fun deadline(filingDate: String): Long? {
        val deposited = parseDate(filingDate) ?: return null
        return Calendar.getInstance().apply {
            time = deposited
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 4)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun formatDate(timestamp: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(timestamp))

    private fun parseDate(value: String): java.util.Date? = runCatching {
        SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(value)
    }.getOrNull()
}

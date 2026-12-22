package com.maktabi.app

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale

internal object ScheduleInfoMatcher {
    fun isTiaretWilaya(value: String): Boolean {
        val compact = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .filter(Char::isLetterOrDigit)
        return compact.contains("tiaret") || compact.contains("تيارت")
    }

    fun usesLocalEmploymentSchedule(wilaya: String): Boolean =
        wilaya.isBlank() || isTiaretWilaya(wilaya)

    fun judgeNamesForWilaya(
        wilaya: String,
        scheduleJudges: List<String>,
        manualJudgeNames: String
    ): String {
        val manualNames = manualJudgeNames.trim()
        if (!usesLocalEmploymentSchedule(wilaya)) return manualNames
        return scheduleJudges.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { manualNames }
    }

    fun currentHearingDate(hearingDate: String, updateDates: List<String>): String? =
        updateDates.asReversed().firstNotNullOfOrNull(::normalizeDateForSchedule)
            ?: normalizeDateForSchedule(hearingDate)

    fun isDeliberationStatus(status: String): Boolean =
        status.startsWith("Délibération", ignoreCase = true) ||
            status.startsWith("مداولة")

    fun normalizeDateForSchedule(value: String): String? {
        val dateValue = Regex("\\d{2}/\\d{2}/\\d{4}|\\d{4}-\\d{2}-\\d{2}").find(value)?.value ?: return null
        for (pattern in listOf("dd/MM/yyyy", "yyyy-MM-dd")) {
            val date = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(dateValue)
            }.getOrNull()
            if (date != null) return SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date)
        }
        return null
    }

    fun typeKey(value: String): String {
        val selected = value.trim().split(Regex("\\s{2,}")).lastOrNull().orEmpty()
        val normalized = Normalizer.normalize(selected, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
        val branchMatch = Regex("\\s*(?:branche|branch|فرع|قرع)?\\s*(0?[1-4])$").find(normalized)
        val branch = branchMatch?.groupValues?.get(1)?.toIntOrNull()?.toString().orEmpty()
        val base = branchMatch?.let { normalized.removeRange(it.range) } ?: normalized
        val compactBase = base.filter { it.isLetterOrDigit() }
        val personalStatusAlias =
            compactBase in setOf("statutpersonnel", "etatcivil", "affairesfamiliales", "familyaffairs") ||
                (compactBase.startsWith("احوال") && compactBase.contains("شخصية")) ||
                (!compactBase.startsWith("استعجالي") && compactBase.contains("اسرة") &&
                    (compactBase.contains("شوون") || compactBase.contains("شؤون")))
        val canonicalBase = if (personalStatusAlias) "personalstatus" else when (compactBase) {
            "شؤونالاسرة", "شوونالاسرة" -> "احوالالشخصية"
            "refereordinaire", "referesordinaire", "استعجاليعادي" -> "استعجالي"
            "referefamilial", "referesfamiliaux", "استعجاليشؤونالاسرة", "استعجاليشوونالاسرة" -> "استعجاليشؤونالاسرة"
            "referecommercial", "استعجاليتجاري" -> "استعجاليتجاري"
            "referesocial", "استعجالياجتماعي" -> "استعجالياجتماعي"
            "civil", "مدني" -> "مدني"
            "fonciere", "immobilier", "عقاري", "عقاريفرع" -> "عقاري"
            "statutpersonnel", "etatcivil", "احوالالشخصية", "احوالشخصية" -> "احوالشخصية"
            "sociale", "social", "اجتماعي" -> "اجتماعي"
            "refere", "referes", "استعجالي" -> "استعجالي"
            "contravention", "contraventions", "مخالفات" -> "مخالفات"
            "delit", "delits", "جنح" -> "جنح"
            "criminel", "جنايات" -> "جنايات"
            "mineur", "mineurs", "احداث" -> "احداث"
            "administratif", "اداري" -> "اداري"
            "commercial", "تجاري" -> "تجاري"
            "difficultesexecution", "اشكالاتالتنفيذ" -> "اشكالاتالتنفيذ"
            "ventesimmobilieres", "بيوععقارية" -> "بيوععقارية"
            "applicationdespeines", "تطبيقالعقوبات", "غرفةتطبيقالعقوبات" -> "تطبيقالعقوبات"
            "chambredaccusation", "غرفةالاتهام" -> "غرفةالاتهام"
            "maritime", "بحري" -> "بحري"
            "convocationdirecte", "citationdirecte", "استدعاءمباشر" -> "استدعاءمباشر"
            "comparutionimmediate", "مثولفوري" -> "مثولفوري"
            "instruction", "تحقيق" -> "تحقيق"
            "autre", "autres", "غيرذلك" -> "غيرذلك"
            else -> compactBase
        }
        return canonicalBase + branch
    }

    fun matchingEntryIndices(day: ScheduleDay, caseType: String): List<Int> {
        val normalizedTypeKey = typeKey(caseType)
        val exactMatches = day.entries.indices.filter { index ->
            val entry = day.entries[index]
            normalizedTypeKey.isNotBlank() && listOf(entry.section, entry.section2, entry.section3, entry.section4)
                .any { section -> section.isNotBlank() && typeKey(section) == normalizedTypeKey }
        }
        if (exactMatches.isNotEmpty()) return exactMatches

        if (normalizedTypeKey.isNotBlank() && normalizedTypeKey.lastOrNull() !in '1'..'4') {
            val branchMatches = day.entries.indices.filter { index ->
                val entry = day.entries[index]
                listOf(entry.section, entry.section2, entry.section3, entry.section4).any { section ->
                    val sectionKey = typeKey(section)
                    sectionKey.length == normalizedTypeKey.length + 1 &&
                        sectionKey.dropLast(1) == normalizedTypeKey &&
                        sectionKey.lastOrNull() in '1'..'4'
                }
            }
            if (branchMatches.isNotEmpty()) return branchMatches
        }

        val populatedEntries = day.entries.indices.filter { index ->
            val entry = day.entries[index]
            listOf(
                entry.time, entry.timeMode, entry.clockTime, entry.room,
                entry.panel, entry.panel2, entry.panel3, entry.substituteHead, entry.substitute
            ).any(String::isNotBlank) ||
                (index == 0 && listOf(day.panel, day.panel2, day.panel3, day.substituteHead, day.substitute)
                    .any(String::isNotBlank))
        }
        return populatedEntries.takeIf { it.size == 1 }.orEmpty()
    }
}

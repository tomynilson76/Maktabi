package com.maktabi.app

internal data class NotificationPhoneLink(val start: Int, val endExclusive: Int, val dialUri: String)

internal object NotificationPhoneLinks {
    private val phonePattern = Regex("(?<![+\\d])(?:\\+213(?:[\\s().-]*\\d){10}|0(?:[\\s().-]*\\d){9})(?!\\d)")

    fun find(text: String): List<NotificationPhoneLink> =
        phonePattern.findAll(text).map { match ->
            val digits = match.value.filter(Char::isDigit)
            NotificationPhoneLink(
                start = match.range.first,
                endExclusive = match.range.last + 1,
                dialUri = "tel:${if (match.value.startsWith("+")) "+$digits" else digits}"
            )
        }.toList()
}

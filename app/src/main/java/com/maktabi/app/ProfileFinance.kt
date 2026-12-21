package com.maktabi.app

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal data class ProfileExpensePaymentState(
    val paidPeriods: Set<String> = emptySet(),
    val otherPayments: List<Double> = emptyList()
)

internal data class ProfileTrendEntry(val date: String, val paidAmounts: List<Long>)

internal data class ProfileTrendPoint(val label: String, val amount: Long)

internal data class ProfileTrendComparison(
    val currentLabel: String,
    val previousLabel: String,
    val currentAmount: Long,
    val previousAmount: Long
) {
    val direction: Int
        get() = currentAmount.compareTo(previousAmount)
}

internal object ProfileFinance {
    fun isYearlyExpense(key: String): Boolean =
        key == "casnos" || key == "impots" || key == "subscriptions"

    fun parseDate(value: String): Date? {
        val trimmed = value.trim()
        val pattern = if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(trimmed)) "yyyy-MM-dd" else "dd/MM/yyyy"
        val format = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
        val parsed = try {
            format.parse(trimmed)
        } catch (_: ParseException) {
            null
        } ?: return null
        return parsed.takeIf { format.format(it) == trimmed }
    }

    fun periodKeys(key: String, startDate: String, throughDate: Date = Date()): List<String> {
        val start = parseDate(startDate) ?: return emptyList()
        if (start.after(throughDate)) return emptyList()
        val first = Calendar.getInstance().apply {
            time = start
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = Calendar.getInstance().apply {
            time = throughDate
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val yearly = isYearlyExpense(key)
        val periods = mutableListOf<String>()
        while (first <= end) {
            periods.add(
                if (yearly) {
                    first.get(Calendar.YEAR).toString()
                } else {
                    "%04d-%02d".format(
                        Locale.US,
                        first.get(Calendar.YEAR),
                        first.get(Calendar.MONTH) + 1
                    )
                }
            )
            first.add(if (yearly) Calendar.YEAR else Calendar.MONTH, 1)
        }
        return periods
    }

    fun balance(
        key: String,
        amountValue: String,
        startDate: String,
        paymentState: ProfileExpensePaymentState,
        throughDate: Date = Date()
    ): Double? {
        val amount = amountValue.trim().replace(",", "").toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 } ?: return null
        val periods = periodKeys(key, startDate, throughDate)
        if (periods.isEmpty()) return null
        val paidCount = paymentState.paidPeriods.count { it in periods }
        val additionalPayments = paymentState.otherPayments
            .filter { it.isFinite() && it > 0.0 }
            .sum()
        return (periods.size - paidCount) * amount - additionalPayments
    }

    fun trendPoints(
        entries: List<ProfileTrendEntry>,
        yearly: Boolean,
        selectedDate: Date,
        locale: Locale,
        daily: Boolean = false
    ): List<ProfileTrendPoint> {
        val selected = Calendar.getInstance().apply { time = selectedDate }
        if (daily) {
            val first = Calendar.getInstance().apply {
                time = selectedDate
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
            return (1..daysInMonth).map { day ->
                val start = first.clone() as Calendar
                start.set(Calendar.DAY_OF_MONTH, day)
                val end = start.clone() as Calendar
                end.add(Calendar.DAY_OF_MONTH, 1)
                ProfileTrendPoint(day.toString(), totalBetween(entries, start.time, end.time))
            }
        }
        if (yearly) {
            val selectedYear = selected.get(Calendar.YEAR)
            return (selectedYear - 4..selectedYear).map { year ->
                val start = Calendar.getInstance().apply {
                    clear()
                    set(year, Calendar.JANUARY, 1)
                }
                val end = Calendar.getInstance().apply {
                    clear()
                    set(year + 1, Calendar.JANUARY, 1)
                }
                ProfileTrendPoint(year.toString(), totalBetween(entries, start.time, end.time))
            }
        }

        val year = selected.get(Calendar.YEAR)
        return (Calendar.JANUARY..Calendar.DECEMBER).map { month ->
            val start = Calendar.getInstance().apply {
                clear()
                set(year, month, 1)
            }
            val end = Calendar.getInstance().apply {
                clear()
                set(year, month + 1, 1)
            }
            ProfileTrendPoint(
                SimpleDateFormat("MMM", locale).format(start.time),
                totalBetween(entries, start.time, end.time)
            )
        }
    }

    fun comparison(
        entries: List<ProfileTrendEntry>,
        yearly: Boolean,
        selectedDate: Date,
        locale: Locale,
        daily: Boolean = false
    ): ProfileTrendComparison {
        val currentStart = Calendar.getInstance().apply {
            time = selectedDate
            if (!daily) set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (yearly && !daily) set(Calendar.MONTH, Calendar.JANUARY)
        }
        val previousStart = currentStart.clone() as Calendar
        val periodField = when {
            daily -> Calendar.DAY_OF_MONTH
            yearly -> Calendar.YEAR
            else -> Calendar.MONTH
        }
        previousStart.add(periodField, -1)
        val currentEnd = currentStart.clone() as Calendar
        currentEnd.add(periodField, 1)
        val previousEnd = previousStart.clone() as Calendar
        previousEnd.add(periodField, 1)
        val labelFormat = SimpleDateFormat(
            when {
                daily -> "dd MMMM yyyy"
                yearly -> "yyyy"
                else -> "MMMM yyyy"
            },
            locale
        )
        return ProfileTrendComparison(
            labelFormat.format(currentStart.time),
            labelFormat.format(previousStart.time),
            totalBetween(entries, currentStart.time, currentEnd.time),
            totalBetween(entries, previousStart.time, previousEnd.time)
        )
    }

    private fun totalBetween(entries: List<ProfileTrendEntry>, start: Date, end: Date): Long =
        entries.fold(0L) { total, entry ->
            val date = parseDate(entry.date)
            if (date == null || date.before(start) || !date.before(end)) {
                total
            } else {
                total + entry.paidAmounts.sum()
            }
        }
}

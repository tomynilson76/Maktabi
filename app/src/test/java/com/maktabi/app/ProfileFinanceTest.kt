package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ProfileFinanceTest {
    @Test
    fun comparesSelectedMonthWithPreviousMonth() {
        val entries = listOf(
            ProfileTrendEntry("14/12/2026", listOf(40_000)),
            ProfileTrendEntry("15/11/2026", listOf(15_000)),
            ProfileTrendEntry("02/12/2026", listOf(5_000))
        )
        val selectedDate = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 14) }.time

        val comparison = ProfileFinance.comparison(entries, false, selectedDate, Locale.US)

        assertEquals(45_000L, comparison.currentAmount)
        assertEquals(15_000L, comparison.previousAmount)
        assertEquals(1, comparison.direction)
    }

    @Test
    fun comparesSelectedYearWithPreviousYear() {
        val entries = listOf(
            ProfileTrendEntry("01/02/2026", listOf(70_000)),
            ProfileTrendEntry("31/12/2025", listOf(45_000))
        )
        val selectedDate = Calendar.getInstance().apply { set(2026, Calendar.JULY, 8) }.time

        val comparison = ProfileFinance.comparison(entries, true, selectedDate, Locale.US)

        assertEquals(70_000L, comparison.currentAmount)
        assertEquals(45_000L, comparison.previousAmount)
        assertEquals(1, comparison.direction)
    }

    @Test
    fun comparesSelectedDayWithPreviousDayAndBuildsDailyTotals() {
        val entries = listOf(
            ProfileTrendEntry("14/12/2026", listOf(4_000)),
            ProfileTrendEntry("15/12/2026", listOf(2_500, 1_500)),
            ProfileTrendEntry("15/11/2026", listOf(20_000))
        )
        val selectedDate = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15) }.time

        val comparison = ProfileFinance.comparison(entries, false, selectedDate, Locale.US, daily = true)
        val points = ProfileFinance.trendPoints(entries, false, selectedDate, Locale.US, daily = true)

        assertEquals(4_000L, comparison.previousAmount)
        assertEquals(4_000L, comparison.currentAmount)
        assertEquals(31, points.size)
        assertEquals(4_000L, points[14].amount)
        assertEquals("15", points[14].label)
    }

    @Test
    fun dailyTrendUsesCorrectNumberOfDaysForLeapFebruary() {
        val selectedDate = Calendar.getInstance().apply { set(2024, Calendar.FEBRUARY, 10) }.time

        val points = ProfileFinance.trendPoints(emptyList(), false, selectedDate, Locale.US, daily = true)

        assertEquals(29, points.size)
        assertEquals("29", points.last().label)
    }

    @Test
    fun usesAnnualPeriodsForStatutoryExpensesAndMonthlyPeriodsForRent() {
        val throughDate = ProfileFinance.parseDate("2026-03-15")!!

        assertEquals(
            listOf("2025", "2026"),
            ProfileFinance.periodKeys("casnos", "2025-02-11", throughDate)
        )
        assertEquals(
            listOf("2025", "2026"),
            ProfileFinance.periodKeys("impots", "2025-02-11", throughDate)
        )
        assertEquals(
            listOf("2025", "2026"),
            ProfileFinance.periodKeys("subscriptions", "2025-02-11", throughDate)
        )
        assertEquals(
            listOf("2026-01", "2026-02", "2026-03"),
            ProfileFinance.periodKeys("rent", "2026-01-20", throughDate)
        )
    }

    @Test
    fun subtractsPaidPeriodsAndAdditionalPaymentsFromExpenseBalance() {
        val throughDate = ProfileFinance.parseDate("2026-07-01")!!
        val balance = ProfileFinance.balance(
            "casnos",
            "12500",
            "2024-01-01",
            ProfileExpensePaymentState(
                paidPeriods = setOf("2024"),
                otherPayments = listOf(1_000.0)
            ),
            throughDate
        )

        assertEquals(24_000.0, balance!!, 0.0)
    }
}

package com.maktabi.app

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class AppealDeadlineNotificationTimesTest {
    @Test
    fun schedulesTwoDayAndOneDayRemindersThenHourlyThroughThreePm() {
        val deadline = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 15, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val times = AppealDeadlineNotificationTimes.forDeadline(deadline)

        assertEquals(10, times.size)
        assertNotificationTime(times[0], "two-days", 13, 8)
        assertNotificationTime(times[1], "one-day", 14, 8)
        for (hour in 8..15) {
            assertNotificationTime(times[hour - 6], "last-day-$hour", 15, hour)
        }
    }

    private fun assertNotificationTime(
        notification: Pair<String, Long>,
        expectedIdentity: String,
        expectedDay: Int,
        expectedHour: Int
    ) {
        assertEquals(expectedIdentity, notification.first)
        val actual = Calendar.getInstance().apply { timeInMillis = notification.second }
        assertEquals(expectedDay, actual.get(Calendar.DAY_OF_MONTH))
        assertEquals(expectedHour, actual.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, actual.get(Calendar.MINUTE))
        assertEquals(0, actual.get(Calendar.SECOND))
        assertEquals(0, actual.get(Calendar.MILLISECOND))
    }
}

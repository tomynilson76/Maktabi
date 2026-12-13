package com.maktabi.app

import java.util.Calendar

internal object AppealDeadlineNotificationTimes {
    fun forDeadline(deadline: Long): List<Pair<String, Long>> {
        val lastDay = Calendar.getInstance().apply {
            timeInMillis = deadline
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun at(dayOffset: Int, hour: Int): Long =
            (lastDay.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, dayOffset)
                set(Calendar.HOUR_OF_DAY, hour)
            }.timeInMillis

        return buildList {
            add("two-days" to at(-2, 8))
            add("one-day" to at(-1, 8))
            for (hour in 8..15) add("last-day-$hour" to at(0, hour))
        }
    }
}

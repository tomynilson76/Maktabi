package com.maktabi.app

import java.util.Calendar

object AlgerianCourtDatePolicy {
    fun isWeekend(year: Int, month: Int, day: Int): Boolean {
        val calendar = Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }
        return calendar.get(Calendar.DAY_OF_WEEK) in setOf(Calendar.FRIDAY, Calendar.SATURDAY)
    }
}

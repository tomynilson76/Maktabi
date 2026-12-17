package com.maktabi.app

internal enum class DeadlinePhase {
    BEFORE_ALERT,
    ALERT,
    SOON,
    VERY_SOON,
    EXPIRED
}

internal object DeadlineDisplayRules {
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    private const val ALERT_DAYS = 10
    private const val SOON_DAYS = 5
    private const val VERY_SOON_DAYS = 1

    fun phase(remainingMillis: Long): DeadlinePhase =
        when {
            remainingMillis <= 0L -> DeadlinePhase.EXPIRED
            remainingMillis <= VERY_SOON_DAYS * DAY_MILLIS -> DeadlinePhase.VERY_SOON
            remainingMillis <= SOON_DAYS * DAY_MILLIS -> DeadlinePhase.SOON
            remainingMillis <= ALERT_DAYS * DAY_MILLIS -> DeadlinePhase.ALERT
            else -> DeadlinePhase.BEFORE_ALERT
        }
}

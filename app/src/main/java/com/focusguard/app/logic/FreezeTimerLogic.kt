package com.focusguard.app.logic

/**
 * Pure Kotlin helper for session limit and freeze/cooldown timer math.
 */
object FreezeTimerLogic {

    const val MILLIS_PER_MINUTE = 60_000L
    const val MILLIS_PER_SECOND = 1_000L

    fun minutesToMillis(minutes: Int): Long {
        return minutes.coerceAtLeast(0) * MILLIS_PER_MINUTE
    }

    fun calculateFreezeUntil(nowMillis: Long, freezeDurationMinutes: Int): Long {
        return nowMillis + minutesToMillis(freezeDurationMinutes)
    }

    fun getRemainingFreezeMillis(freezeUntilMillis: Long, nowMillis: Long): Long {
        if (freezeUntilMillis <= 0L) return 0L
        return (freezeUntilMillis - nowMillis).coerceAtLeast(0L)
    }

    fun isFrozen(freezeUntilMillis: Long, nowMillis: Long): Boolean {
        return getRemainingFreezeMillis(freezeUntilMillis, nowMillis) > 0L
    }

    fun getRemainingSessionMillis(
        sessionStartMillis: Long,
        nowMillis: Long,
        sessionLimitMinutes: Int
    ): Long {
        val elapsed = (nowMillis - sessionStartMillis).coerceAtLeast(0L)
        return (minutesToMillis(sessionLimitMinutes) - elapsed).coerceAtLeast(0L)
    }

    fun hasSessionExpired(
        sessionStartMillis: Long,
        nowMillis: Long,
        sessionLimitMinutes: Int
    ): Boolean {
        return getRemainingSessionMillis(sessionStartMillis, nowMillis, sessionLimitMinutes) == 0L
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / MILLIS_PER_SECOND).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format("%02d:%02d", minutes, seconds)
    }

    fun getGreetingForHour(hourOfDay: Int): String {
        return when (hourOfDay) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }
}

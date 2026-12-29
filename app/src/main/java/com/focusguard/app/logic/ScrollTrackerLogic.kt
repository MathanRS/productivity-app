package com.focusguard.app.logic

import java.util.Locale

data class ScrollWindowState(
    val count: Int,
    val seconds: Long,
    val windowStartTimestampMs: Long
)

object ScrollTrackerLogic {

    const val TWENTY_FOUR_HOURS_MS = 86_400_000L
    const val SWIPE_DEBOUNCE_MS = 900L

    /**
     * Resolves the 24-hour scroll tracking window.
     *
     * Resets count and seconds to 0 ONLY when no window has started yet or when
     * `nowMs - windowStartTimestampMs >= 24 hours` (86,400,000 ms).
     */
    fun resolveWindowState(
        count: Int,
        seconds: Long,
        windowStartTimestampMs: Long,
        nowMs: Long
    ): ScrollWindowState {
        if (windowStartTimestampMs <= 0L || (nowMs - windowStartTimestampMs) >= TWENTY_FOUR_HOURS_MS) {
            return ScrollWindowState(
                count = 0,
                seconds = 0L,
                windowStartTimestampMs = nowMs
            )
        }
        return ScrollWindowState(
            count = count.coerceAtLeast(0),
            seconds = seconds.coerceAtLeast(0L),
            windowStartTimestampMs = windowStartTimestampMs
        )
    }

    /**
     * Returns true when enough time has elapsed since the previous swipe event
     * so one swipe maps to +1 without duplicate accessibility scroll callbacks.
     */
    fun shouldCountSwipe(
        lastSwipeElapsedMs: Long,
        nowElapsedMs: Long,
        debounceMs: Long = SWIPE_DEBOUNCE_MS
    ): Boolean {
        if (lastSwipeElapsedMs < 0L) return true
        return (nowElapsedMs - lastSwipeElapsedMs) >= debounceMs
    }

    /**
     * Formats accumulated seconds into `MM:SS` (e.g., 0 -> "00:00", 600 -> "10:00").
     */
    fun formatDurationSeconds(totalSeconds: Long): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0L)
        val minutes = safeSeconds / 60L
        val seconds = safeSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

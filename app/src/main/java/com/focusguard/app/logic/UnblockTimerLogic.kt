package com.focusguard.app.logic

/**
 * Pure Kotlin helper for friction-based unblock countdown and zero-battery
 * timestamp auto-relock logic.
 */
object UnblockTimerLogic {

    const val FRICTION_COUNTDOWN_SECONDS = 10
    val ALLOWED_PASS_MINUTES = listOf(2, 5, 10)

    fun computeUnblockUntilMs(nowMs: Long, durationMinutes: Int): Long {
        val validMinutes = durationMinutes.coerceIn(1, 60)
        return nowMs + (validMinutes * 60_000L)
    }

    fun isTemporarilyUnblocked(unblockUntilMs: Long, nowMs: Long): Boolean {
        return unblockUntilMs > 0L && nowMs < unblockUntilMs
    }

    fun shouldAutoRelock(unblockUntilMs: Long, nowMs: Long): Boolean {
        return unblockUntilMs > 0L && nowMs >= unblockUntilMs
    }

    fun getRemainingUnblockMs(unblockUntilMs: Long, nowMs: Long): Long {
        if (unblockUntilMs <= 0L) return 0L
        return (unblockUntilMs - nowMs).coerceAtLeast(0L)
    }

    fun nextCountdownTick(remainingSeconds: Int): Int {
        return (remainingSeconds - 1).coerceAtLeast(0)
    }

    fun formatRelockBadge(remainingMs: Long): String {
        val totalSeconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1_000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return if (minutes > 0L) {
            "Relocks in ${minutes}m ${seconds}s"
        } else {
            "Relocks in ${seconds}s"
        }
    }
}

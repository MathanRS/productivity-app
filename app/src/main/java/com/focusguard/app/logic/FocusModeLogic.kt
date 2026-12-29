package com.focusguard.app.logic

enum class FocusModeType(val displayTitle: String) {
    NONE("Focus"),
    POMODORO("Pomodoro"),
    QUICK_SPRINT("Quick Sprint"),
    STUDY_TIME("Study Time");

    companion object {
        fun fromName(name: String?): FocusModeType {
            return entries.firstOrNull { it.name == name } ?: NONE
        }
    }
}

object FocusModeLogic {

    const val DEFAULT_DAILY_FOCUS_TARGET_MINUTES = 120

    val LOCKED_SOCIAL_PACKAGES = setOf(
        "com.instagram.android",
        "com.twitter.android",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.instagram.barcelona"
    )

    /**
     * Formats completed focus seconds into `"0m"`, `"45m"`, or `"1h 40m"`.
     */
    fun formatFocusDuration(totalSeconds: Long): String {
        val safeMinutes = (totalSeconds.coerceAtLeast(0L) / 60L)
        val hours = safeMinutes / 60L
        val minutes = safeMinutes % 60L
        return if (hours > 0L) {
            String.format("%dh %02dm", hours, minutes)
        } else {
            "${safeMinutes}m"
        }
    }

    /**
     * Computes clamped [0f, 1f] progress toward the daily focus target.
     */
    fun computeFocusProgress(
        totalSeconds: Long,
        targetMinutes: Int = DEFAULT_DAILY_FOCUS_TARGET_MINUTES
    ): Float {
        if (targetMinutes <= 0) return 0f
        val targetSeconds = targetMinutes * 60f
        return (totalSeconds.coerceAtLeast(0L).toFloat() / targetSeconds).coerceIn(0f, 1f)
    }

    /**
     * Returns true if opening [packageName] should be immediately blocked via
     * GLOBAL_ACTION_HOME while [mode] is active (`nowMs < endsAtMs`).
     *
     * Regular YouTube (`com.google.android.youtube`) is intentionally NOT locked
     * during Study Time so study videos remain accessible while Shorts stay blocked.
     */
    fun shouldLockAppForActiveMode(
        mode: FocusModeType,
        packageName: String,
        nowMs: Long,
        endsAtMs: Long
    ): Boolean {
        if (mode != FocusModeType.QUICK_SPRINT && mode != FocusModeType.STUDY_TIME) {
            return false
        }
        if (endsAtMs <= 0L || nowMs >= endsAtMs) {
            return false
        }
        return packageName in LOCKED_SOCIAL_PACKAGES
    }
}

package com.focusguard.app.data

import android.content.Context
import android.content.SharedPreferences

class FocusPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("focusguard_prefs", Context.MODE_PRIVATE)

    var blockIgReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_REELS, value).apply()

    var blockYtShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_YT_SHORTS, value).apply()

    var monitoredPackages: Set<String>
        get() = prefs.getStringSet(KEY_MONITORED_PACKAGES, DEFAULT_MONITORED_PACKAGES)
            ?: DEFAULT_MONITORED_PACKAGES
        set(value) = prefs.edit().putStringSet(KEY_MONITORED_PACKAGES, value).apply()

    var sessionLimitMinutes: Int
        get() = prefs.getInt(KEY_SESSION_LIMIT_MINUTES, 10).coerceIn(1, 120)
        set(value) = prefs.edit().putInt(KEY_SESSION_LIMIT_MINUTES, value.coerceIn(1, 120)).apply()

    var freezeDurationMinutes: Int
        get() = prefs.getInt(KEY_FREEZE_DURATION_MINUTES, 20).coerceIn(1, 180)
        set(value) = prefs.edit().putInt(KEY_FREEZE_DURATION_MINUTES, value.coerceIn(1, 180)).apply()

    var pomodoroFocusMinutes: Int
        get() = prefs.getInt(KEY_POMODORO_FOCUS_MINUTES, 25).coerceIn(1, 120)
        set(value) = prefs.edit().putInt(KEY_POMODORO_FOCUS_MINUTES, value.coerceIn(1, 120)).apply()

    var pomodoroBreakMinutes: Int
        get() = prefs.getInt(KEY_POMODORO_BREAK_MINUTES, 5).coerceIn(1, 60)
        set(value) = prefs.edit().putInt(KEY_POMODORO_BREAK_MINUTES, value.coerceIn(1, 60)).apply()

    fun getFreezeUntilTimestamp(packageName: String): Long {
        return prefs.getLong(KEY_FREEZE_PREFIX + packageName, 0L)
    }

    fun getRemainingFreezeMillis(packageName: String): Long {
        val freezeUntil = getFreezeUntilTimestamp(packageName)
        val remaining = freezeUntil - System.currentTimeMillis()
        if (remaining <= 0L && freezeUntil > 0L) {
            prefs.edit().remove(KEY_FREEZE_PREFIX + packageName).apply()
            return 0L
        }
        return remaining.coerceAtLeast(0L)
    }

    fun setPackageFrozen(packageName: String, durationMillis: Long): Long {
        val freezeUntil = System.currentTimeMillis() + durationMillis
        prefs.edit().putLong(KEY_FREEZE_PREFIX + packageName, freezeUntil).apply()
        return freezeUntil
    }

    companion object {
        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_MONITORED_PACKAGES = "monitored_packages"
        private const val KEY_SESSION_LIMIT_MINUTES = "session_limit_minutes"
        private const val KEY_FREEZE_DURATION_MINUTES = "freeze_duration_minutes"
        private const val KEY_POMODORO_FOCUS_MINUTES = "pomodoro_focus_minutes"
        private const val KEY_POMODORO_BREAK_MINUTES = "pomodoro_break_minutes"
        private const val KEY_FREEZE_PREFIX = "freeze_until_"

        val DEFAULT_MONITORED_PACKAGES = setOf(
            "com.twitter.android",
            "com.instagram.android",
            "com.google.android.youtube"
        )
    }
}

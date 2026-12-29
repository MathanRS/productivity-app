package com.focusguard.app.data

import android.content.Context
import android.content.SharedPreferences
import com.focusguard.app.logic.FreezeTimerLogic

class FocusPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("focusguard_prefs", Context.MODE_PRIVATE)

    var blockInstagramReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_REELS, value).apply()

    var blockInstagramStories: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_STORIES, false)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_STORIES, value).apply()

    var blockYouTubeShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_YT_SHORTS, value).apply()

    var monitoredPackages: Set<String>
        get() = prefs.getStringSet(KEY_MONITORED_PACKAGES, DEFAULT_MONITORED_PACKAGES)
            ?.toSet() ?: DEFAULT_MONITORED_PACKAGES
        set(value) = prefs.edit().putStringSet(KEY_MONITORED_PACKAGES, value.toSet()).apply()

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

    fun isPackageMonitored(packageName: String): Boolean {
        return packageName in monitoredPackages
    }

    fun setPackageMonitored(packageName: String, enabled: Boolean) {
        val updated = monitoredPackages.toMutableSet()
        if (enabled) updated.add(packageName) else updated.remove(packageName)
        monitoredPackages = updated
    }

    fun getFreezeUntilTimestamp(packageName: String): Long {
        return prefs.getLong(KEY_FREEZE_PREFIX + packageName, 0L)
    }

    fun getRemainingFreezeMillis(packageName: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val freezeUntil = getFreezeUntilTimestamp(packageName)
        val remaining = FreezeTimerLogic.getRemainingFreezeMillis(freezeUntil, nowMillis)
        if (remaining == 0L && freezeUntil > 0L) {
            prefs.edit().remove(KEY_FREEZE_PREFIX + packageName).apply()
        }
        return remaining
    }

    fun setPackageFrozen(
        packageName: String,
        freezeDurationMinutes: Int = this.freezeDurationMinutes,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val freezeUntil = FreezeTimerLogic.calculateFreezeUntil(nowMillis, freezeDurationMinutes)
        prefs.edit().putLong(KEY_FREEZE_PREFIX + packageName, freezeUntil).apply()
        return freezeUntil
    }

    fun getActiveFreezes(nowMillis: Long = System.currentTimeMillis()): Map<String, Long> {
        val active = mutableMapOf<String, Long>()
        val expiredKeys = mutableListOf<String>()
        for ((key, value) in prefs.all) {
            if (key.startsWith(KEY_FREEZE_PREFIX) && value is Long) {
                val pkg = key.removePrefix(KEY_FREEZE_PREFIX)
                if (FreezeTimerLogic.isFrozen(value, nowMillis)) {
                    active[pkg] = value
                } else {
                    expiredKeys.add(key)
                }
            }
        }
        if (expiredKeys.isNotEmpty()) {
            val editor = prefs.edit()
            expiredKeys.forEach { editor.remove(it) }
            editor.apply()
        }
        return active
    }

    companion object {
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_YOUTUBE = "com.google.android.youtube"
        const val PKG_X = "com.twitter.android"
        const val PKG_WHATSAPP = "com.whatsapp"

        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_IG_STORIES = "block_ig_stories"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_MONITORED_PACKAGES = "monitored_packages"
        private const val KEY_SESSION_LIMIT_MINUTES = "session_limit_minutes"
        private const val KEY_FREEZE_DURATION_MINUTES = "freeze_duration_minutes"
        private const val KEY_POMODORO_FOCUS_MINUTES = "pomodoro_focus_minutes"
        private const val KEY_POMODORO_BREAK_MINUTES = "pomodoro_break_minutes"
        private const val KEY_FREEZE_PREFIX = "freeze_until_"

        val DEFAULT_MONITORED_PACKAGES = setOf(
            PKG_X,
            PKG_INSTAGRAM,
            PKG_YOUTUBE
        )

        val FEATURED_PACKAGES = setOf(
            PKG_INSTAGRAM,
            PKG_YOUTUBE,
            PKG_X,
            PKG_WHATSAPP
        )
    }
}

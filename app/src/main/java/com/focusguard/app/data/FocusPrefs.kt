package com.focusguard.app.data

import android.content.Context
import android.content.SharedPreferences
import com.focusguard.app.logic.ScrollTrackerLogic
import com.focusguard.app.logic.ScrollWindowState

class FocusPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("focusguard_prefs", Context.MODE_PRIVATE)

    var blockInstagramReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_REELS, value).apply()

    var blockYouTubeShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_YT_SHORTS, value).apply()

    var pomodoroFocusMinutes: Int
        get() = prefs.getInt(KEY_POMODORO_FOCUS_MINUTES, 25).coerceIn(1, 120)
        set(value) = prefs.edit().putInt(KEY_POMODORO_FOCUS_MINUTES, value.coerceIn(1, 120)).apply()

    var pomodoroBreakMinutes: Int
        get() = prefs.getInt(KEY_POMODORO_BREAK_MINUTES, 5).coerceIn(1, 60)
        set(value) = prefs.edit().putInt(KEY_POMODORO_BREAK_MINUTES, value.coerceIn(1, 60)).apply()

    var dailyShortCount: Int
        get() = prefs.getInt(KEY_DAILY_SHORT_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_DAILY_SHORT_COUNT, value.coerceAtLeast(0)).apply()

    var dailyShortSeconds: Long
        get() = prefs.getLong(KEY_DAILY_SHORT_SECONDS, 0L)
        set(value) = prefs.edit().putLong(KEY_DAILY_SHORT_SECONDS, value.coerceAtLeast(0L)).apply()

    var windowStartTimestampMs: Long
        get() = prefs.getLong(KEY_WINDOW_START_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_WINDOW_START_MS, value).apply()

    fun getActiveScrollState(nowMs: Long = System.currentTimeMillis()): ScrollWindowState {
        val currentStart = windowStartTimestampMs
        val resolved = ScrollTrackerLogic.resolveWindowState(
            count = dailyShortCount,
            seconds = dailyShortSeconds,
            windowStartTimestampMs = currentStart,
            nowMs = nowMs
        )
        if (resolved.windowStartTimestampMs != currentStart) {
            saveScrollStats(resolved.count, resolved.seconds, resolved.windowStartTimestampMs)
        }
        return resolved
    }

    fun saveScrollStats(count: Int, seconds: Long, windowStartMs: Long) {
        prefs.edit()
            .putInt(KEY_DAILY_SHORT_COUNT, count.coerceAtLeast(0))
            .putLong(KEY_DAILY_SHORT_SECONDS, seconds.coerceAtLeast(0L))
            .putLong(KEY_WINDOW_START_MS, windowStartMs)
            .apply()
    }

    companion object {
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_YOUTUBE = "com.google.android.youtube"

        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_POMODORO_FOCUS_MINUTES = "pomodoro_focus_minutes"
        private const val KEY_POMODORO_BREAK_MINUTES = "pomodoro_break_minutes"
        private const val KEY_DAILY_SHORT_COUNT = "daily_short_count"
        private const val KEY_DAILY_SHORT_SECONDS = "daily_short_seconds"
        private const val KEY_WINDOW_START_MS = "window_start_timestamp_ms"
    }
}

package com.focusguard.app.data

import android.content.Context
import android.content.SharedPreferences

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

    companion object {
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_YOUTUBE = "com.google.android.youtube"

        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_POMODORO_FOCUS_MINUTES = "pomodoro_focus_minutes"
        private const val KEY_POMODORO_BREAK_MINUTES = "pomodoro_break_minutes"
    }
}

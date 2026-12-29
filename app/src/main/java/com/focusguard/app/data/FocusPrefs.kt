package com.focusguard.app.data

import android.content.Context
import android.content.SharedPreferences
import com.focusguard.app.logic.LedgerEntry
import com.focusguard.app.logic.ScrollTrackerLogic
import com.focusguard.app.logic.ScrollWindowState
import com.focusguard.app.logic.UnblockTimerLogic
import com.focusguard.app.logic.UsageLedgerLogic

class FocusPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("focusguard_prefs", Context.MODE_PRIVATE)

    var blockInstagramReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_IG_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_IG_REELS, value).apply()

    var blockYouTubeShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_YT_SHORTS, value).apply()

    var instagramUnblockUntilMs: Long
        get() = prefs.getLong(KEY_IG_UNBLOCK_UNTIL_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_IG_UNBLOCK_UNTIL_MS, value).apply()

    var youtubeUnblockUntilMs: Long
        get() = prefs.getLong(KEY_YT_UNBLOCK_UNTIL_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_YT_UNBLOCK_UNTIL_MS, value).apply()

    var installDate: String?
        get() = prefs.getString(KEY_INSTALL_DATE, null)
        private set(value) = prefs.edit().putString(KEY_INSTALL_DATE, value).apply()

    var pendingAccessibilityReturn: Boolean
        get() = prefs.getBoolean(KEY_PENDING_A11Y_RETURN, false)
        set(value) = prefs.edit().putBoolean(KEY_PENDING_A11Y_RETURN, value).apply()

    var pomodoroFocusMinutes: Int
        get() = prefs.getInt(KEY_POMODORO_FOCUS_MINUTES, 25).coerceIn(1, 120)
        set(value) = prefs.edit().putInt(KEY_POMODORO_FOCUS_MINUTES, value.coerceIn(1, 120)).apply()

    var pomodoroBreakMinutes: Int
        get() = prefs.getInt(KEY_POMODORO_BREAK_MINUTES, 5).coerceIn(1, 60)
        set(value) = prefs.edit().putInt(KEY_POMODORO_BREAK_MINUTES, value.coerceIn(1, 60)).apply()

    var quickSprintMinutes: Int
        get() = prefs.getInt(KEY_QUICK_SPRINT_MINUTES, 15).coerceIn(15, 20)
        set(value) = prefs.edit().putInt(KEY_QUICK_SPRINT_MINUTES, value.coerceIn(15, 20)).apply()

    var studyTimeMinutes: Int
        get() = prefs.getInt(KEY_STUDY_TIME_MINUTES, 45).coerceIn(15, 180)
        set(value) = prefs.edit().putInt(KEY_STUDY_TIME_MINUTES, value.coerceIn(15, 180)).apply()

    var activeFocusMode: String
        get() = prefs.getString(KEY_ACTIVE_FOCUS_MODE, "NONE") ?: "NONE"
        set(value) = prefs.edit().putString(KEY_ACTIVE_FOCUS_MODE, value).apply()

    var activeFocusEndsAtMs: Long
        get() = prefs.getLong(KEY_ACTIVE_FOCUS_ENDS_AT_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_ACTIVE_FOCUS_ENDS_AT_MS, value).apply()

    val dndSavedValid: Boolean
        get() = prefs.getBoolean(KEY_DND_SAVED_VALID, false)

    val dndPrevFilter: Int
        get() = prefs.getInt(KEY_DND_PREV_FILTER, 1)

    val dndPrevCategories: Int
        get() = prefs.getInt(KEY_DND_PREV_CATEGORIES, 0)

    val dndPrevCallSenders: Int
        get() = prefs.getInt(KEY_DND_PREV_CALL_SENDERS, 0)

    val dndPrevMessageSenders: Int
        get() = prefs.getInt(KEY_DND_PREV_MSG_SENDERS, 0)

    val dndPrevSuppressedEffects: Int
        get() = prefs.getInt(KEY_DND_PREV_SUPPRESSED, 0)

    fun saveDndBackup(
        filter: Int,
        categories: Int,
        callSenders: Int,
        messageSenders: Int,
        suppressedVisualEffects: Int
    ) {
        prefs.edit()
            .putBoolean(KEY_DND_SAVED_VALID, true)
            .putInt(KEY_DND_PREV_FILTER, filter)
            .putInt(KEY_DND_PREV_CATEGORIES, categories)
            .putInt(KEY_DND_PREV_CALL_SENDERS, callSenders)
            .putInt(KEY_DND_PREV_MSG_SENDERS, messageSenders)
            .putInt(KEY_DND_PREV_SUPPRESSED, suppressedVisualEffects)
            .apply()
    }

    fun clearDndBackup() {
        prefs.edit().putBoolean(KEY_DND_SAVED_VALID, false).apply()
    }

    fun clearActiveFocusMode() {
        prefs.edit()
            .putString(KEY_ACTIVE_FOCUS_MODE, "NONE")
            .putLong(KEY_ACTIVE_FOCUS_ENDS_AT_MS, 0L)
            .apply()
    }

    fun getTodayFocusSeconds(todayDateKey: String = UsageStatsRepository.formatDateKey(System.currentTimeMillis())): Long {
        val storedDate = prefs.getString(KEY_TODAY_FOCUS_DATE, null)
        if (storedDate != todayDateKey) {
            prefs.edit()
                .putString(KEY_TODAY_FOCUS_DATE, todayDateKey)
                .putLong(KEY_TODAY_FOCUS_SECONDS, 0L)
                .apply()
            return 0L
        }
        return prefs.getLong(KEY_TODAY_FOCUS_SECONDS, 0L).coerceAtLeast(0L)
    }

    fun addFocusSeconds(
        deltaSeconds: Long,
        todayDateKey: String = UsageStatsRepository.formatDateKey(System.currentTimeMillis())
    ): Long {
        if (deltaSeconds <= 0L) return getTodayFocusSeconds(todayDateKey)
        val current = getTodayFocusSeconds(todayDateKey)
        val updated = current + deltaSeconds
        prefs.edit()
            .putString(KEY_TODAY_FOCUS_DATE, todayDateKey)
            .putLong(KEY_TODAY_FOCUS_SECONDS, updated)
            .apply()
        return updated
    }

    var dailyShortCount: Int
        get() = prefs.getInt(KEY_DAILY_SHORT_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_DAILY_SHORT_COUNT, value.coerceAtLeast(0)).apply()

    var windowStartTimestampMs: Long
        get() = prefs.getLong(KEY_WINDOW_START_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_WINDOW_START_MS, value).apply()

    fun ensureInstallDate(todayDateKey: String): String {
        val existing = installDate
        if (!existing.isNullOrBlank()) return existing
        installDate = todayDateKey
        return todayDateKey
    }

    fun isInstagramReelsBlockedNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = instagramUnblockUntilMs
        if (until > 0L) {
            if (UnblockTimerLogic.shouldAutoRelock(until, nowMs)) {
                prefs.edit()
                    .putLong(KEY_IG_UNBLOCK_UNTIL_MS, 0L)
                    .putBoolean(KEY_BLOCK_IG_REELS, true)
                    .apply()
                return true
            }
            return false
        }
        return blockInstagramReels
    }

    fun isYouTubeShortsBlockedNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = youtubeUnblockUntilMs
        if (until > 0L) {
            if (UnblockTimerLogic.shouldAutoRelock(until, nowMs)) {
                prefs.edit()
                    .putLong(KEY_YT_UNBLOCK_UNTIL_MS, 0L)
                    .putBoolean(KEY_BLOCK_YT_SHORTS, true)
                    .apply()
                return true
            }
            return false
        }
        return blockYouTubeShorts
    }

    fun activateTemporaryUnblock(
        pkg: String,
        durationMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val until = UnblockTimerLogic.computeUnblockUntilMs(nowMs, durationMinutes)
        when (pkg) {
            PKG_INSTAGRAM -> prefs.edit()
                .putLong(KEY_IG_UNBLOCK_UNTIL_MS, until)
                .putBoolean(KEY_BLOCK_IG_REELS, false)
                .apply()

            PKG_YOUTUBE -> prefs.edit()
                .putLong(KEY_YT_UNBLOCK_UNTIL_MS, until)
                .putBoolean(KEY_BLOCK_YT_SHORTS, false)
                .apply()
        }
    }

    fun relockImmediately(pkg: String) {
        when (pkg) {
            PKG_INSTAGRAM -> prefs.edit()
                .putLong(KEY_IG_UNBLOCK_UNTIL_MS, 0L)
                .putBoolean(KEY_BLOCK_IG_REELS, true)
                .apply()

            PKG_YOUTUBE -> prefs.edit()
                .putLong(KEY_YT_UNBLOCK_UNTIL_MS, 0L)
                .putBoolean(KEY_BLOCK_YT_SHORTS, true)
                .apply()
        }
    }

    fun getActiveScrollState(nowMs: Long = System.currentTimeMillis()): ScrollWindowState {
        val currentStart = windowStartTimestampMs
        val resolved = ScrollTrackerLogic.resolveWindowState(
            count = dailyShortCount,
            windowStartTimestampMs = currentStart,
            nowMs = nowMs
        )
        if (resolved.windowStartTimestampMs != currentStart) {
            saveScrollCount(resolved.count, resolved.windowStartTimestampMs)
        }
        return resolved
    }

    fun saveScrollCount(count: Int, windowStartMs: Long) {
        prefs.edit()
            .putInt(KEY_DAILY_SHORT_COUNT, count.coerceAtLeast(0))
            .putLong(KEY_WINDOW_START_MS, windowStartMs)
            .apply()
    }

    /**
     * Reconciles today's per-package system usage into the uninstall-proof local
     * ledger keyed by `YYYY-MM-DD` and returns total milliseconds per package.
     */
    fun reconcileDailyUsage(
        dateKey: String,
        systemUsageMsByPackage: Map<String, Long>
    ): Map<String, Long> {
        val editor = prefs.edit()
        val storedDate = prefs.getString(KEY_LEDGER_DATE, null)
        val existingPackages = mutableSetOf<String>()

        if (storedDate != dateKey) {
            for (key in prefs.all.keys) {
                if (key.startsWith(KEY_LEDGER_OFFSET_PREFIX) ||
                    key.startsWith(KEY_LEDGER_LAST_PREFIX)
                ) {
                    editor.remove(key)
                }
            }
            editor.putString(KEY_LEDGER_DATE, dateKey)
        } else {
            for (key in prefs.all.keys) {
                when {
                    key.startsWith(KEY_LEDGER_OFFSET_PREFIX) ->
                        existingPackages.add(key.removePrefix(KEY_LEDGER_OFFSET_PREFIX))
                    key.startsWith(KEY_LEDGER_LAST_PREFIX) ->
                        existingPackages.add(key.removePrefix(KEY_LEDGER_LAST_PREFIX))
                }
            }
        }

        val allPackages = existingPackages + systemUsageMsByPackage.keys
        val totals = mutableMapOf<String, Long>()

        for (pkg in allPackages) {
            val currentEntry = if (storedDate == dateKey) {
                LedgerEntry(
                    archivedOffsetMs = prefs.getLong(KEY_LEDGER_OFFSET_PREFIX + pkg, 0L),
                    lastSystemMs = prefs.getLong(KEY_LEDGER_LAST_PREFIX + pkg, 0L)
                )
            } else {
                LedgerEntry()
            }
            val newSystemMs = systemUsageMsByPackage[pkg] ?: 0L
            val updated = UsageLedgerLogic.reconcileUsage(currentEntry, newSystemMs)
            editor.putLong(KEY_LEDGER_OFFSET_PREFIX + pkg, updated.archivedOffsetMs)
            editor.putLong(KEY_LEDGER_LAST_PREFIX + pkg, updated.lastSystemMs)
            if (updated.totalMs > 0L) {
                totals[pkg] = updated.totalMs
            }
        }

        editor.apply()
        return totals
    }

    fun getCachedAppLabel(packageName: String): String? {
        return prefs.getString(KEY_APP_LABEL_PREFIX + packageName, null)
    }

    fun cacheAppLabel(packageName: String, label: String) {
        if (prefs.getString(KEY_APP_LABEL_PREFIX + packageName, null) != label) {
            prefs.edit().putString(KEY_APP_LABEL_PREFIX + packageName, label).apply()
        }
    }

    companion object {
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_YOUTUBE = "com.google.android.youtube"

        private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
        private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
        private const val KEY_IG_UNBLOCK_UNTIL_MS = "ig_unblock_until_ms"
        private const val KEY_YT_UNBLOCK_UNTIL_MS = "yt_unblock_until_ms"
        private const val KEY_INSTALL_DATE = "install_date"
        private const val KEY_PENDING_A11Y_RETURN = "pending_accessibility_return"
        private const val KEY_POMODORO_FOCUS_MINUTES = "pomodoro_focus_minutes"
        private const val KEY_POMODORO_BREAK_MINUTES = "pomodoro_break_minutes"
        private const val KEY_QUICK_SPRINT_MINUTES = "quick_sprint_minutes"
        private const val KEY_STUDY_TIME_MINUTES = "study_time_minutes"
        private const val KEY_ACTIVE_FOCUS_MODE = "active_focus_mode"
        private const val KEY_ACTIVE_FOCUS_ENDS_AT_MS = "active_focus_ends_at_ms"
        private const val KEY_TODAY_FOCUS_SECONDS = "today_focus_seconds"
        private const val KEY_TODAY_FOCUS_DATE = "today_focus_date"
        private const val KEY_DND_SAVED_VALID = "dnd_saved_valid"
        private const val KEY_DND_PREV_FILTER = "dnd_prev_filter"
        private const val KEY_DND_PREV_CATEGORIES = "dnd_prev_categories"
        private const val KEY_DND_PREV_CALL_SENDERS = "dnd_prev_call_senders"
        private const val KEY_DND_PREV_MSG_SENDERS = "dnd_prev_msg_senders"
        private const val KEY_DND_PREV_SUPPRESSED = "dnd_prev_suppressed"
        private const val KEY_DAILY_SHORT_COUNT = "daily_short_count"
        private const val KEY_WINDOW_START_MS = "window_start_timestamp_ms"

        private const val KEY_LEDGER_DATE = "usage_ledger_date"
        private const val KEY_LEDGER_OFFSET_PREFIX = "ledger_offset_"
        private const val KEY_LEDGER_LAST_PREFIX = "ledger_last_"
        private const val KEY_APP_LABEL_PREFIX = "app_label_"
    }
}

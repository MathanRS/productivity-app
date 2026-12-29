package com.focusguard.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.focusguard.app.logic.BedtimeStreakLogic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val durationMs: Long
)

data class DailyUsageSummary(
    val totalMs: Long,
    val apps: List<AppUsageItem>
)

object UsageStatsRepository {

    @Suppress("DEPRECATION")
    fun hasUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTodayUsageSummary(
        context: Context,
        prefs: FocusPrefs,
        nowMs: Long = System.currentTimeMillis()
    ): DailyUsageSummary {
        val midnightMs = startOfDayMillis(nowMs)
        val rawMap = queryUsageInWindow(context, midnightMs, nowMs)
        val dateKey = formatDateKey(nowMs)
        val ledgerTotals = prefs.reconcileDailyUsage(dateKey, rawMap)

        val pm = context.packageManager
        val items = ledgerTotals.entries
            .map { (pkg, durationMs) ->
                AppUsageItem(
                    packageName = pkg,
                    appName = resolveAppLabel(pm, prefs, pkg),
                    durationMs = durationMs
                )
            }
            .filter { it.durationMs >= 60_000L }
            .sortedByDescending { it.durationMs }

        return DailyUsageSummary(
            totalMs = items.sumOf { it.durationMs },
            apps = items
        )
    }

    fun captureQuickSnapshot(
        context: Context,
        prefs: FocusPrefs,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (!hasUsagePermission(context)) return
        val midnightMs = startOfDayMillis(nowMs)
        val rawMap = queryUsageInWindow(context, midnightMs, nowMs)
        val dateKey = formatDateKey(nowMs)
        prefs.reconcileDailyUsage(dateKey, rawMap)
    }

    /**
     * Persists today's uninstall-proof usage totals into SQLite, evaluates any
     * completed 10 PM – 4 AM bedtime nights since [FocusPrefs.installDate],
     * and prunes records older than 365 days.
     */
    fun syncTodayAndRecentHistory(
        context: Context,
        prefs: FocusPrefs,
        dbHelper: FocusHistoryDbHelper,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val todayKey = formatDateKey(nowMs)
        val installDateKey = prefs.ensureInstallDate(todayKey)
        if (!hasUsagePermission(context)) return

        val todaySummary = getTodayUsageSummary(context, prefs, nowMs)
        dbHelper.upsertDailyUsage(todayKey, todaySummary.apps)

        // Evaluate completed bedtime nights from max(installDate, today - 7d) up to yesterday
        val lookbackCal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMs)
            add(Calendar.DAY_OF_YEAR, -7)
        }
        val installCal = parseDateKey(installDateKey)
        val evalCal = if (installCal != null && installCal.after(lookbackCal)) {
            installCal
        } else {
            lookbackCal
        }

        val todayStartMs = startOfDayMillis(nowMs)
        while (evalCal.timeInMillis < todayStartMs) {
            val nightDateKey = formatDateKey(evalCal.timeInMillis)
            val nightStartCal = (evalCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 22)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val nightEndCal = (evalCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 4)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (nowMs >= nightEndCal.timeInMillis) {
                val nightUsage = queryUsageInWindow(
                    context = context,
                    startMs = nightStartCal.timeInMillis,
                    endMs = nightEndCal.timeInMillis
                )
                val (status, distractingMs) = BedtimeStreakLogic.evaluateNight(
                    usageByPackageMs = nightUsage,
                    focusGuardPackage = context.packageName
                )
                dbHelper.upsertBedtimeStreak(nightDateKey, status, distractingMs)
            }

            evalCal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val cutoffCal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMs)
            add(Calendar.DAY_OF_YEAR, -365)
        }
        dbHelper.pruneOlderThan(formatDateKey(cutoffCal.timeInMillis))
    }

    @Suppress("DEPRECATION")
    fun queryUsageInWindow(
        context: Context,
        startMs: Long,
        endMs: Long
    ): Map<String, Long> {
        if (endMs <= startMs) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()

        val events = usm.queryEvents(startMs, endMs) ?: return emptyMap()
        val event = UsageEvents.Event()
        val openSessions = mutableMapOf<String, Long>()
        val totals = mutableMapOf<String, Long>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    openSessions[pkg] = event.timeStamp
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val start = openSessions.remove(pkg)
                    if (start != null && event.timeStamp > start) {
                        totals[pkg] = (totals[pkg] ?: 0L) + (event.timeStamp - start)
                    }
                }
            }
        }

        for ((pkg, start) in openSessions) {
            if (endMs > start) {
                totals[pkg] = (totals[pkg] ?: 0L) + (endMs - start)
            }
        }

        return totals
    }

    private fun resolveAppLabel(
        pm: android.content.pm.PackageManager,
        prefs: FocusPrefs,
        pkg: String
    ): String {
        return try {
            val appInfo = pm.getApplicationInfo(pkg, 0)
            val label = pm.getApplicationLabel(appInfo).toString()
            prefs.cacheAppLabel(pkg, label)
            label
        } catch (_: Exception) {
            prefs.getCachedAppLabel(pkg)
                ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun startOfDayMillis(timeMs: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timeMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatDateKey(timeMs: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMs))
    }

    fun parseDateKey(dateKey: String): Calendar? {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) ?: return null
            Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }
}

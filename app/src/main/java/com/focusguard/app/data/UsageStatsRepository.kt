package com.focusguard.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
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
        val rawMap = queryTodaySystemUsage(context, nowMs)
        val dateKey = formatDateKey(nowMs)
        val ledgerTotals = prefs.reconcileDailyUsage(dateKey, rawMap)

        val pm = context.packageManager
        val items = ledgerTotals.entries
            .map { (pkg, durationMs) ->
                val label = resolveAppLabel(pm, prefs, pkg)
                AppUsageItem(
                    packageName = pkg,
                    appName = label,
                    durationMs = durationMs
                )
            }
            .filter { it.durationMs >= 60_000L } // show apps with at least 1 minute
            .sortedByDescending { it.durationMs }

        val totalMs = items.sumOf { it.durationMs }
        return DailyUsageSummary(totalMs = totalMs, apps = items)
    }

    fun captureQuickSnapshot(
        context: Context,
        prefs: FocusPrefs,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (!hasUsagePermission(context)) return
        val rawMap = queryTodaySystemUsage(context, nowMs)
        val dateKey = formatDateKey(nowMs)
        prefs.reconcileDailyUsage(dateKey, rawMap)
    }

    @Suppress("DEPRECATION")
    private fun queryTodaySystemUsage(context: Context, nowMs: Long): Map<String, Long> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()

        val midnightMs = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val events = usm.queryEvents(midnightMs, nowMs) ?: return emptyMap()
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

        // Close any currently active foreground session up to nowMs
        for ((pkg, start) in openSessions) {
            if (nowMs > start) {
                totals[pkg] = (totals[pkg] ?: 0L) + (nowMs - start)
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
            // App may have been uninstalled—use cached label or clean fallback
            prefs.getCachedAppLabel(pkg)
                ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private fun formatDateKey(timeMs: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMs))
    }
}

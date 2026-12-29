package com.focusguard.app.logic

/**
 * Pure Kotlin uninstall-proof screen time ledger logic.
 *
 * Stores per-package daily totals as `(archivedOffsetMs, lastSystemMs)` keyed by
 * calendar date (`YYYY-MM-DD`). If Android's system usage drops because an app was
 * uninstalled and reinstalled on the same day, the prior `lastSystemMs` is locked
 * into `archivedOffsetMs` so zero usage time is lost.
 */
data class LedgerEntry(
    val archivedOffsetMs: Long = 0L,
    val lastSystemMs: Long = 0L
) {
    val totalMs: Long
        get() = archivedOffsetMs + lastSystemMs
}

object UsageLedgerLogic {

    /**
     * Updates a package's ledger entry for the active calendar day with a new
     * reading [newSystemMs] from Android's UsageStatsManager.
     */
    fun reconcileUsage(
        current: LedgerEntry,
        newSystemMs: Long
    ): LedgerEntry {
        val safeNew = newSystemMs.coerceAtLeast(0L)
        return if (safeNew >= current.lastSystemMs) {
            current.copy(lastSystemMs = safeNew)
        } else {
            // System counter dropped (e.g. app was uninstalled & reinstalled) -> archive prior usage
            LedgerEntry(
                archivedOffsetMs = current.archivedOffsetMs + current.lastSystemMs,
                lastSystemMs = safeNew
            )
        }
    }

    /**
     * Formats milliseconds into clean screen-time display (`3h 15m`, `42m`, or `<1m`).
     */
    fun formatScreenTime(durationMs: Long): String {
        val totalMinutes = (durationMs.coerceAtLeast(0L) / 60_000L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> String.format("%dh %02dm", hours, minutes)
            totalMinutes > 0L -> "${minutes}m"
            durationMs > 0L -> "<1m"
            else -> "0m"
        }
    }
}

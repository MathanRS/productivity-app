package com.focusguard.app

import com.focusguard.app.logic.LedgerEntry
import com.focusguard.app.logic.UsageLedgerLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageLedgerLogicTest {

    private val hourMs = 3_600_000L

    @Test
    fun normalUsageGrowth_updatesSystemTotalWithoutArchiving() {
        val initial = LedgerEntry()
        val after1h = UsageLedgerLogic.reconcileUsage(initial, 1 * hourMs)
        assertEquals(1 * hourMs, after1h.totalMs)
        assertEquals(0L, after1h.archivedOffsetMs)

        val after3h = UsageLedgerLogic.reconcileUsage(after1h, 3 * hourMs)
        assertEquals(3 * hourMs, after3h.totalMs)
        assertEquals(0L, after3h.archivedOffsetMs)
        assertEquals("3h 00m", UsageLedgerLogic.formatScreenTime(after3h.totalMs))
    }

    @Test
    fun uninstallAndReinstall_archivesPriorUsageAndAddsNewUsage() {
        // User uses Instagram for 3 hours
        val beforeUninstall = UsageLedgerLogic.reconcileUsage(LedgerEntry(), 3 * hourMs)
        assertEquals(3 * hourMs, beforeUninstall.totalMs)

        // User uninstalls -> reinstalls and uses 1 hour (Android reports 1h)
        val afterReinstall = UsageLedgerLogic.reconcileUsage(beforeUninstall, 1 * hourMs)
        assertEquals(3 * hourMs, afterReinstall.archivedOffsetMs)
        assertEquals(1 * hourMs, afterReinstall.lastSystemMs)
        assertEquals(4 * hourMs, afterReinstall.totalMs)
        assertEquals("4h 00m", UsageLedgerLogic.formatScreenTime(afterReinstall.totalMs))
    }

    @Test
    fun multipleUninstallsInSameDay_preserveAllPriorTime() {
        var entry = UsageLedgerLogic.reconcileUsage(LedgerEntry(), 2 * hourMs) // 2h
        entry = UsageLedgerLogic.reconcileUsage(entry, 0L) // uninstalled -> archives 2h
        assertEquals(2 * hourMs, entry.totalMs)

        entry = UsageLedgerLogic.reconcileUsage(entry, 1 * hourMs) // reinstalled, +1h -> 3h
        assertEquals(3 * hourMs, entry.totalMs)

        entry = UsageLedgerLogic.reconcileUsage(entry, 30 * 60_000L) // uninstalled & reinstalled again, +30m -> 3h 30m
        assertEquals(3 * hourMs + 30 * 60_000L, entry.totalMs)
        assertEquals("3h 30m", UsageLedgerLogic.formatScreenTime(entry.totalMs))
    }

    @Test
    fun newCalendarDay_startsFreshLedgerEntry() {
        val yesterdayEntry = UsageLedgerLogic.reconcileUsage(LedgerEntry(), 4 * hourMs)
        assertEquals(4 * hourMs, yesterdayEntry.totalMs)

        // On a new calendar day FocusPrefs creates a fresh LedgerEntry()
        val todayEntry = UsageLedgerLogic.reconcileUsage(LedgerEntry(), 45 * 60_000L)
        assertEquals(45 * 60_000L, todayEntry.totalMs)
        assertEquals("45m", UsageLedgerLogic.formatScreenTime(todayEntry.totalMs))
    }
}

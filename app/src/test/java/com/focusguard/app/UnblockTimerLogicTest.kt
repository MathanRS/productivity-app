package com.focusguard.app

import com.focusguard.app.logic.UnblockTimerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnblockTimerLogicTest {

    @Test
    fun tenSecondWall_countsDownToZeroAndClamps() {
        var remaining = UnblockTimerLogic.FRICTION_COUNTDOWN_SECONDS
        assertEquals(10, remaining)

        repeat(10) {
            remaining = UnblockTimerLogic.nextCountdownTick(remaining)
        }
        assertEquals(0, remaining)

        // Clamps at 0 even if ticked further
        assertEquals(0, UnblockTimerLogic.nextCountdownTick(remaining))
    }

    @Test
    fun timedPasses_twoFiveTenMinutes_expireAndAutoRelock() {
        val now = 1_000_000L

        for (minutes in listOf(2, 5, 10)) {
            val unblockUntil = UnblockTimerLogic.computeUnblockUntilMs(now, minutes)
            assertEquals(now + minutes * 60_000L, unblockUntil)

            // Active right before expiration
            val justBefore = unblockUntil - 1_000L
            assertTrue(UnblockTimerLogic.isTemporarilyUnblocked(unblockUntil, justBefore))
            assertFalse(UnblockTimerLogic.shouldAutoRelock(unblockUntil, justBefore))
            assertEquals(1_000L, UnblockTimerLogic.getRemainingUnblockMs(unblockUntil, justBefore))

            // Auto-relocks at and after unblockUntilMs
            assertFalse(UnblockTimerLogic.isTemporarilyUnblocked(unblockUntil, unblockUntil))
            assertTrue(UnblockTimerLogic.shouldAutoRelock(unblockUntil, unblockUntil))
            assertTrue(UnblockTimerLogic.shouldAutoRelock(unblockUntil, unblockUntil + 30_000L))
            assertEquals(0L, UnblockTimerLogic.getRemainingUnblockMs(unblockUntil, unblockUntil))
        }
    }

    @Test
    fun relockBadge_formatsMinutesAndSecondsCleanly() {
        assertEquals("Relocks in 4m 12s", UnblockTimerLogic.formatRelockBadge((4 * 60_000L) + 12_000L))
        assertEquals("Relocks in 45s", UnblockTimerLogic.formatRelockBadge(45_000L))
    }
}

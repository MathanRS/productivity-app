package com.focusguard.app

import com.focusguard.app.logic.FreezeTimerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreezeTimerLogicTest {

    @Test
    fun tenMinuteSession_triggersTwentyMinuteFreeze_andUnlocksAfterTwentyMinutes() {
        val startMs = 1_000_000L
        val sessionLimitMin = 10
        val freezeDurationMin = 20

        // At 9m59s session is still active
        val beforeExpiry = startMs + (9 * 60_000L) + 59_000L
        assertFalse(FreezeTimerLogic.hasSessionExpired(startMs, beforeExpiry, sessionLimitMin))
        assertEquals(1_000L, FreezeTimerLogic.getRemainingSessionMillis(startMs, beforeExpiry, sessionLimitMin))

        // At exactly 10m session expires and triggers 20m freeze
        val atExpiry = startMs + (10 * 60_000L)
        assertTrue(FreezeTimerLogic.hasSessionExpired(startMs, atExpiry, sessionLimitMin))

        val freezeUntil = FreezeTimerLogic.calculateFreezeUntil(atExpiry, freezeDurationMin)
        assertEquals(atExpiry + 20 * 60_000L, freezeUntil)

        // During the 20m cooldown the app remains frozen
        assertTrue(FreezeTimerLogic.isFrozen(freezeUntil, atExpiry))
        assertEquals(20 * 60_000L, FreezeTimerLogic.getRemainingFreezeMillis(freezeUntil, atExpiry))

        val halfway = atExpiry + 10 * 60_000L
        assertTrue(FreezeTimerLogic.isFrozen(freezeUntil, halfway))
        assertEquals(10 * 60_000L, FreezeTimerLogic.getRemainingFreezeMillis(freezeUntil, halfway))

        // At 20m the app unlocks automatically
        val afterFreeze = atExpiry + 20 * 60_000L
        assertFalse(FreezeTimerLogic.isFrozen(freezeUntil, afterFreeze))
        assertEquals(0L, FreezeTimerLogic.getRemainingFreezeMillis(freezeUntil, afterFreeze))

        // Well after freeze ends it stays unlocked and clamped to 0
        assertFalse(FreezeTimerLogic.isFrozen(freezeUntil, afterFreeze + 60_000L))
        assertEquals(0L, FreezeTimerLogic.getRemainingFreezeMillis(freezeUntil, afterFreeze + 60_000L))
    }

    @Test
    fun formatCountdown_formatsMinutesAndSecondsProperly() {
        assertEquals("20:00", FreezeTimerLogic.formatCountdown(20 * 60_000L))
        assertEquals("09:05", FreezeTimerLogic.formatCountdown((9 * 60_000L) + 5_000L))
        assertEquals("00:00", FreezeTimerLogic.formatCountdown(0L))
        assertEquals("00:00", FreezeTimerLogic.formatCountdown(-5000L))
    }

    @Test
    fun getGreetingForHour_returnsExpectedPeriodGreeting() {
        assertEquals("Good Morning", FreezeTimerLogic.getGreetingForHour(8))
        assertEquals("Good Afternoon", FreezeTimerLogic.getGreetingForHour(14))
        assertEquals("Good Evening", FreezeTimerLogic.getGreetingForHour(20))
        assertEquals("Good Evening", FreezeTimerLogic.getGreetingForHour(2))
    }
}

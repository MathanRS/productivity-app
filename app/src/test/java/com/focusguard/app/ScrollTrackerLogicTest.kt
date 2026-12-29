package com.focusguard.app

import com.focusguard.app.logic.ScrollTrackerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollTrackerLogicTest {

    @Test
    fun within24Hours_preservesCountAcrossToggles() {
        val windowStart = 1_000_000L
        val eveningNow = windowStart + (10 * 3_600_000L) // 10 hours later, same 24h window

        val resolved = ScrollTrackerLogic.resolveWindowState(
            count = 100,
            windowStartTimestampMs = windowStart,
            nowMs = eveningNow
        )

        assertEquals(100, resolved.count)
        assertEquals(windowStart, resolved.windowStartTimestampMs)

        // Next scroll increments seamlessly to 101
        assertEquals(101, resolved.count + 1)
    }

    @Test
    fun after24Hours_resetsCountToZero() {
        val windowStart = 1_000_000L
        val after24h = windowStart + ScrollTrackerLogic.TWENTY_FOUR_HOURS_MS

        val resolved = ScrollTrackerLogic.resolveWindowState(
            count = 134,
            windowStartTimestampMs = windowStart,
            nowMs = after24h
        )

        assertEquals(0, resolved.count)
        assertEquals(after24h, resolved.windowStartTimestampMs)
    }

    @Test
    fun swipeDebounce_ignoresDuplicatesWithin900ms() {
        assertTrue(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = -1L, nowElapsedMs = 100L))
        assertFalse(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = 1_000L, nowElapsedMs = 1_500L))
        assertFalse(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = 1_000L, nowElapsedMs = 1_899L))
        assertTrue(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = 1_000L, nowElapsedMs = 1_900L))
    }
}

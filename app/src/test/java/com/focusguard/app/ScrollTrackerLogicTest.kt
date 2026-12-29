package com.focusguard.app

import com.focusguard.app.logic.ScrollTrackerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollTrackerLogicTest {

    @Test
    fun within24Hours_preservesCountAndSecondsAcrossToggles() {
        val windowStart = 1_000_000L
        val eveningNow = windowStart + (10 * 3_600_000L) // 10 hours later, same 24h window

        val resolved = ScrollTrackerLogic.resolveWindowState(
            count = 100,
            seconds = 600L,
            windowStartTimestampMs = windowStart,
            nowMs = eveningNow
        )

        assertEquals(100, resolved.count)
        assertEquals(600L, resolved.seconds)
        assertEquals(windowStart, resolved.windowStartTimestampMs)

        // Next scroll increments seamlessly to 101
        assertEquals(101, resolved.count + 1)
    }

    @Test
    fun after24Hours_resetsCountAndSecondsToZero() {
        val windowStart = 1_000_000L
        val after24h = windowStart + ScrollTrackerLogic.TWENTY_FOUR_HOURS_MS

        val resolved = ScrollTrackerLogic.resolveWindowState(
            count = 134,
            seconds = 750L,
            windowStartTimestampMs = windowStart,
            nowMs = after24h
        )

        assertEquals(0, resolved.count)
        assertEquals(0L, resolved.seconds)
        assertEquals(after24h, resolved.windowStartTimestampMs)
    }

    @Test
    fun formatDurationSeconds_formatsMmSsProperly() {
        assertEquals("00:00", ScrollTrackerLogic.formatDurationSeconds(0L))
        assertEquals("00:09", ScrollTrackerLogic.formatDurationSeconds(9L))
        assertEquals("10:00", ScrollTrackerLogic.formatDurationSeconds(600L))
        assertEquals("61:05", ScrollTrackerLogic.formatDurationSeconds(3665L))
    }

    @Test
    fun swipeDebounce_ignoresDuplicatesWithin900ms() {
        assertTrue(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = -1L, nowElapsedMs = 100L))
        assertFalse(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = 1_000L, nowElapsedMs = 1_500L))
        assertFalse(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = 1_000L, nowElapsedMs = 1_899L))
        assertTrue(ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs = 1_000L, nowElapsedMs = 1_900L))
    }
}

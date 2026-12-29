package com.focusguard.app

import com.focusguard.app.logic.FocusModeLogic
import com.focusguard.app.logic.FocusModeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusModeLogicTest {

    @Test
    fun formatFocusDuration_formatsZeroMinutesAndHoursProperly() {
        assertEquals("0m", FocusModeLogic.formatFocusDuration(0L))
        assertEquals("45m", FocusModeLogic.formatFocusDuration(2700L))
        assertEquals("1h 40m", FocusModeLogic.formatFocusDuration(6000L))
    }

    @Test
    fun computeFocusProgress_clampsBetweenZeroAndOneAgainstDailyGoal() {
        assertEquals(0f, FocusModeLogic.computeFocusProgress(0L), 0.0001f)
        assertEquals(0.5f, FocusModeLogic.computeFocusProgress(3600L), 0.0001f) // 60m / 120m
        assertEquals(1f, FocusModeLogic.computeFocusProgress(7200L), 0.0001f) // 120m / 120m
        assertEquals(1f, FocusModeLogic.computeFocusProgress(14400L), 0.0001f) // clamped at 1f
    }

    @Test
    fun shouldLockAppForActiveMode_locksSocialAppsDuringQuickSprintAndStudyTime() {
        val now = 1_000_000L
        val endsAt = now + (15 * 60_000L)

        // Instagram & X locked during Quick Sprint and Study Time
        assertTrue(
            FocusModeLogic.shouldLockAppForActiveMode(
                mode = FocusModeType.QUICK_SPRINT,
                packageName = "com.instagram.android",
                nowMs = now,
                endsAtMs = endsAt
            )
        )
        assertTrue(
            FocusModeLogic.shouldLockAppForActiveMode(
                mode = FocusModeType.STUDY_TIME,
                packageName = "com.twitter.android",
                nowMs = now,
                endsAtMs = endsAt
            )
        )

        // Regular YouTube is NOT locked during Study Time (or Quick Sprint)
        assertFalse(
            FocusModeLogic.shouldLockAppForActiveMode(
                mode = FocusModeType.STUDY_TIME,
                packageName = "com.google.android.youtube",
                nowMs = now,
                endsAtMs = endsAt
            )
        )

        // Nothing is locked once expired, or during Pomodoro / None
        assertFalse(
            FocusModeLogic.shouldLockAppForActiveMode(
                mode = FocusModeType.STUDY_TIME,
                packageName = "com.instagram.android",
                nowMs = endsAt,
                endsAtMs = endsAt
            )
        )
        assertFalse(
            FocusModeLogic.shouldLockAppForActiveMode(
                mode = FocusModeType.POMODORO,
                packageName = "com.instagram.android",
                nowMs = now,
                endsAtMs = endsAt
            )
        )
        assertFalse(
            FocusModeLogic.shouldLockAppForActiveMode(
                mode = FocusModeType.NONE,
                packageName = "com.instagram.android",
                nowMs = now,
                endsAtMs = endsAt
            )
        )
    }
}

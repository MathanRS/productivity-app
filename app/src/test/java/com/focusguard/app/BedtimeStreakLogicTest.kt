package com.focusguard.app

import com.focusguard.app.logic.BedtimeStreakLogic
import com.focusguard.app.logic.StreakStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BedtimeStreakLogicTest {

    @Test
    fun essentialPackages_areExemptFromBedtimePenalty() {
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.google.android.dialer"))
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.android.server.telecom"))
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.samsung.android.incallui"))
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.google.android.deskclock"))
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.android.systemui"))
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.google.android.apps.nexuslauncher"))
        assertTrue(BedtimeStreakLogic.isExemptPackage("com.focusguard.app"))

        assertFalse(BedtimeStreakLogic.isExemptPackage("com.instagram.android"))
        assertFalse(BedtimeStreakLogic.isExemptPackage("com.google.android.youtube"))
    }

    @Test
    fun tenMinutePhoneCallAndClockUsage_staysBlueStreak() {
        val nightUsage = mapOf(
            "com.google.android.dialer" to 10 * 60_000L,
            "com.google.android.deskclock" to 60_000L,
            "com.android.systemui" to 45_000L
        )

        val (status, distractingMs) = BedtimeStreakLogic.evaluateNight(nightUsage)
        assertEquals(StreakStatus.BLUE, status)
        assertEquals(0L, distractingMs)
    }

    @Test
    fun graceRule_twoMinutesOrLessIsBlue_overTwoMinutesIsRed() {
        val withinGrace = mapOf(
            "com.instagram.android" to 90_000L,
            "com.whatsapp" to 30_000L // total = 120,000 ms (exact 2 min limit)
        )
        val (graceStatus, graceMs) = BedtimeStreakLogic.evaluateNight(withinGrace)
        assertEquals(StreakStatus.BLUE, graceStatus)
        assertEquals(120_000L, graceMs)

        val overGrace = mapOf(
            "com.instagram.android" to 121_000L,
            "com.google.android.youtube" to 60_000L
        )
        val (brokenStatus, brokenMs) = BedtimeStreakLogic.evaluateNight(overGrace)
        assertEquals(StreakStatus.RED, brokenStatus)
        assertEquals(181_000L, brokenMs)
    }

    @Test
    fun computeStreaks_calculatesCurrentAndBestStreaksAccurately() {
        val history = listOf(
            StreakStatus.BLUE,
            StreakStatus.BLUE,
            StreakStatus.BLUE,
            StreakStatus.RED,
            StreakStatus.BLUE,
            StreakStatus.BLUE
        )

        val summary = BedtimeStreakLogic.computeStreaks(history)
        assertEquals(2, summary.currentStreak)
        assertEquals(3, summary.bestStreak)
    }
}

package com.focusguard.app.logic

enum class StreakStatus {
    BLUE,
    RED
}

data class StreakSummary(
    val currentStreak: Int,
    val bestStreak: Int
)

/**
 * Pure Kotlin evaluator for the 10:00 PM – 4:00 AM bedtime streak.
 */
object BedtimeStreakLogic {

    const val BEDTIME_GRACE_LIMIT_MS = 120_000L // 2 minutes

    private val EXEMPT_PACKAGE_MARKERS = listOf(
        "telecom",
        "dialer",
        "incallui",
        "phone",
        "deskclock",
        "clock",
        "alarm",
        "systemui",
        "keyguard",
        "launcher"
    )

    fun isExemptPackage(
        packageName: String,
        focusGuardPackage: String = "com.focusguard.app"
    ): Boolean {
        if (packageName == focusGuardPackage) return true
        val lower = packageName.lowercase()
        if (lower.endsWith(".home") || lower.contains(".home.")) return true
        return EXEMPT_PACKAGE_MARKERS.any { marker -> lower.contains(marker) }
    }

    /**
     * Evaluates a single 10 PM – 4 AM night window.
     *
     * Returns [StreakStatus.RED] only when non-exempt active foreground usage
     * strictly exceeds 2 minutes (120,000 ms). Otherwise returns [StreakStatus.BLUE].
     */
    fun evaluateNight(
        usageByPackageMs: Map<String, Long>,
        focusGuardPackage: String = "com.focusguard.app"
    ): Pair<StreakStatus, Long> {
        var distractingMs = 0L
        for ((pkg, durationMs) in usageByPackageMs) {
            if (durationMs > 0L && !isExemptPackage(pkg, focusGuardPackage)) {
                distractingMs += durationMs
            }
        }
        val status = if (distractingMs > BEDTIME_GRACE_LIMIT_MS) {
            StreakStatus.RED
        } else {
            StreakStatus.BLUE
        }
        return status to distractingMs
    }

    /**
     * Computes current and best consecutive [StreakStatus.BLUE] streaks from
     * chronological (oldest -> newest) night statuses.
     */
    fun computeStreaks(statusesOldestToNewest: List<StreakStatus>): StreakSummary {
        var best = 0
        var running = 0
        for (status in statusesOldestToNewest) {
            if (status == StreakStatus.BLUE) {
                running += 1
                if (running > best) best = running
            } else {
                running = 0
            }
        }
        return StreakSummary(
            currentStreak = running,
            bestStreak = best
        )
    }
}

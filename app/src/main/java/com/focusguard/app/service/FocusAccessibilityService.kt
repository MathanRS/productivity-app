package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusguard.app.FreezeActivity
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.DetectionResult
import com.focusguard.app.logic.FreezeTimerLogic
import com.focusguard.app.logic.NodeSnapshot
import com.focusguard.app.logic.ShortFormDetector

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var prefs: FocusPrefs
    private val handler = Handler(Looper.getMainLooper())

    private var currentMonitoredPkg: String? = null
    private var lastBackPressElapsed: Long = 0L
    private var lastFreezeLaunchElapsed: Long = 0L

    private val sessionLimitRunnable = Runnable {
        val pkg = currentMonitoredPkg ?: return@Runnable
        val freezeUntil = prefs.setPackageFrozen(pkg, prefs.freezeDurationMinutes)
        currentMonitoredPkg = null
        performGlobalAction(GLOBAL_ACTION_HOME)
        launchFreezeActivity(pkg, freezeUntil)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = FocusPrefs(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            return
        }

        val pkg = event.packageName?.toString() ?: return

        // Ignore our own app and system UI overlays
        if (pkg == packageName || pkg == "com.android.systemui") {
            return
        }

        val isMonitored = prefs.isPackageMonitored(pkg)

        // Cancel any active session timer immediately when leaving a monitored app
        if (!isMonitored && currentMonitoredPkg != null) {
            cancelSessionTimer()
        }

        // Feature 2: Enforce freeze cooldown & schedule single-shot session limit timer
        if (isMonitored) {
            val remainingFreeze = prefs.getRemainingFreezeMillis(pkg)
            if (remainingFreeze > 0L) {
                cancelSessionTimer()
                val now = SystemClock.elapsedRealtime()
                if (now - lastFreezeLaunchElapsed >= 800L) {
                    lastFreezeLaunchElapsed = now
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    launchFreezeActivity(pkg, prefs.getFreezeUntilTimestamp(pkg))
                }
                return
            }

            if (currentMonitoredPkg != pkg) {
                cancelSessionTimer()
                currentMonitoredPkg = pkg
                val limitMillis = FreezeTimerLogic.minutesToMillis(prefs.sessionLimitMinutes)
                handler.postDelayed(sessionLimitRunnable, limitMillis)
            }
        }

        // Feature 1: Independent, event-driven Reels / Stories / Shorts detection
        when (pkg) {
            FocusPrefs.PKG_INSTAGRAM -> {
                val blockReels = prefs.blockInstagramReels
                val blockStories = prefs.blockInstagramStories
                if (!blockReels && !blockStories) return
                val root = rootInActiveWindow ?: return
                val snapshots = collectVisibleNodes(root)
                val result = ShortFormDetector.detectInstagram(
                    nodes = snapshots,
                    blockInstagramReels = blockReels,
                    blockInstagramStories = blockStories
                )
                if (result == DetectionResult.INSTAGRAM_REELS ||
                    result == DetectionResult.INSTAGRAM_STORIES
                ) {
                    triggerDebouncedBack()
                }
            }

            FocusPrefs.PKG_YOUTUBE -> {
                val blockShorts = prefs.blockYouTubeShorts
                if (!blockShorts) return
                val root = rootInActiveWindow ?: return
                val snapshots = collectVisibleNodes(root)
                val result = ShortFormDetector.detectYouTube(
                    nodes = snapshots,
                    blockYouTubeShorts = blockShorts
                )
                if (result == DetectionResult.YOUTUBE_SHORTS) {
                    triggerDebouncedBack()
                }
            }
        }
    }

    private fun triggerDebouncedBack() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBackPressElapsed >= BACK_DEBOUNCE_MS) {
            lastBackPressElapsed = now
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    private fun cancelSessionTimer() {
        handler.removeCallbacks(sessionLimitRunnable)
        currentMonitoredPkg = null
    }

    private fun launchFreezeActivity(pkg: String, freezeUntil: Long) {
        val intent = Intent(this, FreezeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(FreezeActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(FreezeActivity.EXTRA_FREEZE_UNTIL, freezeUntil)
        }
        startActivity(intent)
    }

    private fun collectVisibleNodes(
        root: AccessibilityNodeInfo,
        maxDepth: Int = 14,
        maxNodes: Int = 400
    ): List<NodeSnapshot> {
        val result = ArrayList<NodeSnapshot>(64)
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)

        while (queue.isNotEmpty() && result.size < maxNodes) {
            val (node, depth) = queue.removeFirst()
            if (!node.isVisibleToUser) continue

            val viewId = node.viewIdResourceName
            val desc = node.contentDescription?.toString()
            if (viewId != null || !desc.isNullOrBlank() || node.isSelected) {
                result.add(
                    NodeSnapshot(
                        viewId = viewId,
                        contentDescription = desc,
                        isSelected = node.isSelected
                    )
                )
            }

            if (depth < maxDepth) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    queue.add(child to depth + 1)
                }
            }
        }
        return result
    }

    override fun onInterrupt() {
        cancelSessionTimer()
    }

    override fun onDestroy() {
        cancelSessionTimer()
        super.onDestroy()
    }

    companion object {
        private const val BACK_DEBOUNCE_MS = 400L
    }
}

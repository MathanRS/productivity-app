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

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var prefs: FocusPrefs
    private val handler = Handler(Looper.getMainLooper())

    private var currentMonitoredPkg: String? = null
    private var lastBackPressElapsed: Long = 0L
    private var lastFreezeLaunchElapsed: Long = 0L

    private val sessionLimitRunnable = Runnable {
        val pkg = currentMonitoredPkg ?: return@Runnable
        val freezeMillis = prefs.freezeDurationMinutes * 60_000L
        val freezeUntil = prefs.setPackageFrozen(pkg, freezeMillis)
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

        val monitoredPackages = prefs.monitoredPackages
        val isMonitored = pkg in monitoredPackages

        // If user switched to an unmonitored app or Home screen, cancel any active timer immediately
        if (!isMonitored && currentMonitoredPkg != null) {
            cancelSessionTimer()
        }

        // Feature 2: Check freeze status & manage session timer for monitored apps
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
                val limitMillis = prefs.sessionLimitMinutes * 60_000L
                handler.postDelayed(sessionLimitRunnable, limitMillis)
            }
        }

        // Feature 1: Instant Reels & Shorts Disabler
        if (pkg == PKG_INSTAGRAM && prefs.blockIgReels) {
            val root = rootInActiveWindow ?: return
            if (containsInstagramReels(root)) {
                triggerDebouncedBack()
            }
        } else if (pkg == PKG_YOUTUBE && prefs.blockYtShorts) {
            val root = rootInActiveWindow ?: return
            if (containsYouTubeShorts(root)) {
                triggerDebouncedBack()
            }
        }
    }

    private fun triggerDebouncedBack() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBackPressElapsed >= 400L) {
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

    private fun containsInstagramReels(root: AccessibilityNodeInfo): Boolean {
        return hasMatchingNode(root, depth = 0, maxDepth = 12) { node ->
            val viewId = node.viewIdResourceName ?: ""
            if (viewId.contains("clips_viewer_view_pager") || viewId.contains("reel_viewer")) {
                return@hasMatchingNode true
            }
            val desc = node.contentDescription?.toString() ?: ""
            node.isSelected && desc.contains("Reels", ignoreCase = true)
        }
    }

    private fun containsYouTubeShorts(root: AccessibilityNodeInfo): Boolean {
        return hasMatchingNode(root, depth = 0, maxDepth = 12) { node ->
            val viewId = node.viewIdResourceName ?: ""
            if (viewId.contains("reel_recycler") ||
                viewId.contains("reel_watch_player") ||
                viewId.contains("shorts_player")
            ) {
                return@hasMatchingNode true
            }
            val desc = node.contentDescription?.toString() ?: ""
            node.isSelected && desc.contains("Shorts", ignoreCase = true)
        }
    }

    private fun hasMatchingNode(
        node: AccessibilityNodeInfo?,
        depth: Int,
        maxDepth: Int,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): Boolean {
        if (node == null || depth > maxDepth) return false
        if (predicate(node)) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                val matched = hasMatchingNode(child, depth + 1, maxDepth, predicate)
                if (matched) return true
            }
        }
        return false
    }

    override fun onInterrupt() {
        cancelSessionTimer()
    }

    override fun onDestroy() {
        cancelSessionTimer()
        super.onDestroy()
    }

    companion object {
        private const val PKG_INSTAGRAM = "com.instagram.android"
        private const val PKG_YOUTUBE = "com.google.android.youtube"
    }
}

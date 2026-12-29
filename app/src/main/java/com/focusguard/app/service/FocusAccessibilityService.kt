package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.DetectionResult
import com.focusguard.app.logic.NodeSnapshot
import com.focusguard.app.logic.ScrollTrackerLogic
import com.focusguard.app.logic.ShortFormDetector

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var prefs: FocusPrefs
    private lateinit var overlayManager: ScrollOverlayManager
    private val handler = Handler(Looper.getMainLooper())

    private var lastBackPressElapsed: Long = 0L

    private var isTrackingShortForm: Boolean = false
    private var activeTrackedPkg: String? = null
    private var currentCount: Int = 0
    private var currentSeconds: Long = 0L
    private var currentWindowStartMs: Long = 0L
    private var lastSwipeElapsedMs: Long = -1L

    private val secondTickRunnable = object : Runnable {
        override fun run() {
            if (!isTrackingShortForm) return

            // If user exited Instagram/YouTube (e.g., pressed Home or switched apps), stop immediately
            val activePkg = rootInActiveWindow?.packageName?.toString()
            if (activePkg != null && activePkg != activeTrackedPkg) {
                stopTrackingAndHideOverlay()
                return
            }

            val nowMs = System.currentTimeMillis()
            val resolved = ScrollTrackerLogic.resolveWindowState(
                count = currentCount,
                seconds = currentSeconds,
                windowStartTimestampMs = currentWindowStartMs,
                nowMs = nowMs
            )
            currentCount = resolved.count
            currentSeconds = resolved.seconds + 1L
            currentWindowStartMs = resolved.windowStartTimestampMs

            prefs.saveScrollStats(currentCount, currentSeconds, currentWindowStartMs)
            overlayManager.update(
                count = currentCount,
                formattedTime = ScrollTrackerLogic.formatDurationSeconds(currentSeconds)
            )

            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = FocusPrefs(applicationContext)
        overlayManager = ScrollOverlayManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED
        ) {
            return
        }

        val pkg = event.packageName?.toString() ?: return
        if (pkg != FocusPrefs.PKG_INSTAGRAM && pkg != FocusPrefs.PKG_YOUTUBE) {
            if (isTrackingShortForm) {
                stopTrackingAndHideOverlay()
            }
            return
        }

        val root = rootInActiveWindow ?: return
        val snapshots = collectVisibleNodes(root)

        val (inShortForm, blockerEnabled) = when (pkg) {
            FocusPrefs.PKG_INSTAGRAM -> {
                val detected = ShortFormDetector.detectInstagram(
                    nodes = snapshots,
                    blockInstagramReels = true
                ) == DetectionResult.INSTAGRAM_REELS
                detected to prefs.blockInstagramReels
            }
            FocusPrefs.PKG_YOUTUBE -> {
                val detected = ShortFormDetector.detectYouTube(
                    nodes = snapshots,
                    blockYouTubeShorts = true
                ) == DetectionResult.YOUTUBE_SHORTS
                detected to prefs.blockYouTubeShorts
            }
            else -> false to false
        }

        if (!inShortForm) {
            if (isTrackingShortForm) {
                stopTrackingAndHideOverlay()
            }
            return
        }

        if (blockerEnabled) {
            if (isTrackingShortForm) {
                stopTrackingAndHideOverlay()
            }
            triggerDebouncedBack()
            return
        }

        // Blocker is OFF and user is actively inside Reels or Shorts
        val nowElapsed = SystemClock.elapsedRealtime()
        if (!isTrackingShortForm || activeTrackedPkg != pkg) {
            startTrackingSession(pkg, nowElapsed)
        } else if (eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs, nowElapsed)
        ) {
            lastSwipeElapsedMs = nowElapsed
            currentCount += 1
            prefs.saveScrollStats(currentCount, currentSeconds, currentWindowStartMs)
            overlayManager.update(
                count = currentCount,
                formattedTime = ScrollTrackerLogic.formatDurationSeconds(currentSeconds)
            )
        }
    }

    private fun startTrackingSession(pkg: String, nowElapsed: Long) {
        handler.removeCallbacks(secondTickRunnable)
        val activeState = prefs.getActiveScrollState(System.currentTimeMillis())

        isTrackingShortForm = true
        activeTrackedPkg = pkg
        currentCount = activeState.count + 1
        currentSeconds = activeState.seconds
        currentWindowStartMs = activeState.windowStartTimestampMs
        lastSwipeElapsedMs = nowElapsed

        prefs.saveScrollStats(currentCount, currentSeconds, currentWindowStartMs)
        overlayManager.show(
            count = currentCount,
            formattedTime = ScrollTrackerLogic.formatDurationSeconds(currentSeconds)
        )
        handler.postDelayed(secondTickRunnable, 1_000L)
    }

    private fun stopTrackingAndHideOverlay() {
        handler.removeCallbacks(secondTickRunnable)
        if (isTrackingShortForm) {
            prefs.saveScrollStats(currentCount, currentSeconds, currentWindowStartMs)
        }
        isTrackingShortForm = false
        activeTrackedPkg = null
        lastSwipeElapsedMs = -1L
        overlayManager.hide()
    }

    private fun triggerDebouncedBack() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBackPressElapsed >= BACK_DEBOUNCE_MS) {
            lastBackPressElapsed = now
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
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
            val text = node.text?.toString()
            val hint = node.hintText?.toString()

            if (viewId != null ||
                !desc.isNullOrBlank() ||
                !text.isNullOrBlank() ||
                !hint.isNullOrBlank() ||
                node.isSelected
            ) {
                result.add(
                    NodeSnapshot(
                        viewId = viewId,
                        contentDescription = desc,
                        text = text,
                        hintText = hint,
                        isSelected = node.isSelected,
                        isVisibleToUser = node.isVisibleToUser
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
        stopTrackingAndHideOverlay()
    }

    override fun onDestroy() {
        stopTrackingAndHideOverlay()
        super.onDestroy()
    }

    companion object {
        private const val BACK_DEBOUNCE_MS = 400L
    }
}

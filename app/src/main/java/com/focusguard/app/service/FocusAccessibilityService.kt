package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusguard.app.MainActivity
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.data.UsageStatsRepository
import com.focusguard.app.logic.DetectionResult
import com.focusguard.app.logic.FocusModeLogic
import com.focusguard.app.logic.FocusModeType
import com.focusguard.app.logic.NodeSnapshot
import com.focusguard.app.logic.ScrollTrackerLogic
import com.focusguard.app.logic.ShortFormDetector
import com.focusguard.app.util.DndController

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var prefs: FocusPrefs
    private lateinit var overlayManager: ScrollOverlayManager

    private var lastBackPressElapsed: Long = 0L
    private var lastHomePressElapsed: Long = 0L
    private var lastSnapshotElapsed: Long = -SNAPSHOT_MIN_INTERVAL_MS
    private var lastWindowPkg: String? = null

    private var isTrackingShortForm: Boolean = false
    private var activeTrackedPkg: String? = null
    private var currentCount: Int = 0
    private var currentWindowStartMs: Long = 0L
    private var lastSwipeElapsedMs: Long = -1L

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = FocusPrefs(applicationContext)
        overlayManager = ScrollOverlayManager(this)

        if (prefs.pendingAccessibilityReturn) {
            prefs.pendingAccessibilityReturn = false
            val returnIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(returnIntent)
        }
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
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWallMs = System.currentTimeMillis()

        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg != lastWindowPkg) {
            lastWindowPkg = pkg
            if (nowElapsed - lastSnapshotElapsed >= SNAPSHOT_MIN_INTERVAL_MS) {
                lastSnapshotElapsed = nowElapsed
                UsageStatsRepository.captureQuickSnapshot(applicationContext, prefs, nowWallMs)
            }
        }

        // Enforce Quick Sprint / Study Time social app lock (while keeping YouTube study videos open)
        val activeMode = FocusModeType.fromName(prefs.activeFocusMode)
        val endsAtMs = prefs.activeFocusEndsAtMs
        if (activeMode == FocusModeType.QUICK_SPRINT || activeMode == FocusModeType.STUDY_TIME) {
            if (endsAtMs > 0L && nowWallMs >= endsAtMs) {
                prefs.clearActiveFocusMode()
                DndController.restoreDnd(applicationContext, prefs)
            } else if (FocusModeLogic.shouldLockAppForActiveMode(activeMode, pkg, nowWallMs, endsAtMs)) {
                if (isTrackingShortForm) {
                    stopTrackingAndHideOverlay()
                }
                triggerDebouncedHome()
                return
            }
        }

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
                detected to prefs.isInstagramReelsBlockedNow(nowWallMs)
            }
            FocusPrefs.PKG_YOUTUBE -> {
                val detected = ShortFormDetector.detectYouTube(
                    nodes = snapshots,
                    blockYouTubeShorts = true
                ) == DetectionResult.YOUTUBE_SHORTS
                detected to prefs.isYouTubeShortsBlockedNow(nowWallMs)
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

        // Blocker is temporarily unblocked or OFF and user is inside Reels or Shorts
        if (!isTrackingShortForm || activeTrackedPkg != pkg) {
            startTrackingSession(pkg, nowElapsed, nowWallMs)
        } else if (eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            ScrollTrackerLogic.shouldCountSwipe(lastSwipeElapsedMs, nowElapsed)
        ) {
            lastSwipeElapsedMs = nowElapsed
            val activeState = prefs.getActiveScrollState(nowWallMs)
            currentCount = activeState.count + 1
            currentWindowStartMs = activeState.windowStartTimestampMs
            prefs.saveScrollCount(currentCount, currentWindowStartMs)
            overlayManager.update(currentCount)
        }
    }

    private fun startTrackingSession(pkg: String, nowElapsed: Long, nowWallMs: Long) {
        val activeState = prefs.getActiveScrollState(nowWallMs)

        isTrackingShortForm = true
        activeTrackedPkg = pkg
        currentCount = activeState.count + 1
        currentWindowStartMs = activeState.windowStartTimestampMs
        lastSwipeElapsedMs = nowElapsed

        prefs.saveScrollCount(currentCount, currentWindowStartMs)
        overlayManager.show(currentCount)
    }

    private fun stopTrackingAndHideOverlay() {
        if (isTrackingShortForm) {
            prefs.saveScrollCount(currentCount, currentWindowStartMs)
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

    private fun triggerDebouncedHome() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastHomePressElapsed >= HOME_DEBOUNCE_MS) {
            lastHomePressElapsed = now
            performGlobalAction(GLOBAL_ACTION_HOME)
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
        private const val HOME_DEBOUNCE_MS = 500L
        private const val SNAPSHOT_MIN_INTERVAL_MS = 30_000L
    }
}

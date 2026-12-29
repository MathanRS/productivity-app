package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.DetectionResult
import com.focusguard.app.logic.NodeSnapshot
import com.focusguard.app.logic.ShortFormDetector

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var prefs: FocusPrefs
    private var lastBackPressElapsed: Long = 0L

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

        when (pkg) {
            FocusPrefs.PKG_INSTAGRAM -> {
                if (!prefs.blockInstagramReels) return
                val root = rootInActiveWindow ?: return
                val snapshots = collectVisibleNodes(root)
                val result = ShortFormDetector.detectInstagram(
                    nodes = snapshots,
                    blockInstagramReels = true
                )
                if (result == DetectionResult.INSTAGRAM_REELS) {
                    triggerDebouncedBack()
                }
            }

            FocusPrefs.PKG_YOUTUBE -> {
                if (!prefs.blockYouTubeShorts) return
                val root = rootInActiveWindow ?: return
                val snapshots = collectVisibleNodes(root)
                val result = ShortFormDetector.detectYouTube(
                    nodes = snapshots,
                    blockYouTubeShorts = true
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
        // No active timers or background tasks to clean up
    }

    companion object {
        private const val BACK_DEBOUNCE_MS = 400L
    }
}

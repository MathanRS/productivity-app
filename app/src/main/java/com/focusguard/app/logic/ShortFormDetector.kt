package com.focusguard.app.logic

/**
 * Pure Kotlin snapshot of an AccessibilityNodeInfo so view-ID and visibility
 * detection logic can be unit-tested on the JVM with JUnit.
 */
data class NodeSnapshot(
    val viewId: String?,
    val contentDescription: String? = null,
    val text: String? = null,
    val hintText: String? = null,
    val isSelected: Boolean = false,
    val isVisibleToUser: Boolean = true
)

enum class DetectionResult {
    NONE,
    INSTAGRAM_REELS,
    YOUTUBE_SHORTS
}

object ShortFormDetector {

    private val IG_STORY_ALLOWLIST_IDS = listOf(
        "reel_viewer_progress_bar",
        "story_viewer",
        "reel_viewer_root",
        "reel_viewer_message_composer"
    )

    private val IG_DM_ALLOWLIST_IDS = listOf(
        "direct_inbox",
        "direct_thread",
        "thread_list",
        "message_list",
        "row_thread_composer"
    )

    private val YT_SHORTS_PLAYER_IDS = listOf(
        "reel_watch_player",
        "shorts_player",
        "reel_recycler"
    )

    /**
     * Evaluates an Instagram window snapshot using a strict Story-First Allowlist:
     *
     * Step A (Story-First Allowlist — HIGHEST PRIORITY):
     *   If ANY visible Story marker (`reel_viewer_progress_bar`, `story_viewer`,
     *   `reel_viewer_root`, `reel_viewer_message_composer`, or visible text/hint
     *   containing "Send message") is present -> DO NOT BLOCK.
     *
     * Step B (Home Feed / DM Protection):
     *   If `feed_tab` is selected or a DM/inbox container is visible -> DO NOT BLOCK.
     *
     * Step C (Reels-Only Detection):
     *   Trigger ONLY when [blockInstagramReels] is true AND either:
     *     1. `clips_tab` is selected (`isSelected && isVisibleToUser`), OR
     *     2. `clips_viewer_view_pager` has `isVisibleToUser == true`.
     */
    fun detectInstagram(
        nodes: List<NodeSnapshot>,
        blockInstagramReels: Boolean
    ): DetectionResult {
        if (!blockInstagramReels) {
            return DetectionResult.NONE
        }

        val visibleNodes = nodes.filter { it.isVisibleToUser }

        // Step A: Story-First Allowlist
        val isStoryVisible = visibleNodes.any { node ->
            matchesAnyId(node.viewId, IG_STORY_ALLOWLIST_IDS) ||
                node.text?.contains("Send message", ignoreCase = true) == true ||
                node.hintText?.contains("Send message", ignoreCase = true) == true
        }
        if (isStoryVisible) {
            return DetectionResult.NONE
        }

        // Step B: Home Feed / DM Protection
        val isHomeOrDmVisible = visibleNodes.any { node ->
            (node.isSelected && matchesId(node.viewId, "feed_tab")) ||
                matchesAnyId(node.viewId, IG_DM_ALLOWLIST_IDS)
        }
        if (isHomeOrDmVisible) {
            return DetectionResult.NONE
        }

        // Step C: Reels-Only Detection
        val isReelsActive = visibleNodes.any { node ->
            (node.isSelected && matchesId(node.viewId, "clips_tab")) ||
                matchesId(node.viewId, "clips_viewer_view_pager")
        }

        return if (isReelsActive) DetectionResult.INSTAGRAM_REELS else DetectionResult.NONE
    }

    /**
     * Evaluates a YouTube window snapshot.
     *
     * Triggers ONLY when [blockYouTubeShorts] is true AND a visible Shorts
     * container (`reel_watch_player`, `shorts_player`, `reel_recycler`) is
     * active OR the "Shorts" tab is selected & visible.
     * Regular videos, Home feed, and Search are never blocked.
     */
    fun detectYouTube(
        nodes: List<NodeSnapshot>,
        blockYouTubeShorts: Boolean
    ): DetectionResult {
        if (!blockYouTubeShorts) {
            return DetectionResult.NONE
        }

        val visibleNodes = nodes.filter { it.isVisibleToUser }

        val hasVisibleShortsContainer = visibleNodes.any { node ->
            matchesAnyId(node.viewId, YT_SHORTS_PLAYER_IDS)
        }
        if (hasVisibleShortsContainer) {
            return DetectionResult.YOUTUBE_SHORTS
        }

        val isShortsTabSelected = visibleNodes.any { node ->
            node.isSelected &&
                (node.contentDescription?.contains("Shorts", ignoreCase = true) == true ||
                    node.text?.equals("Shorts", ignoreCase = true) == true)
        }
        return if (isShortsTabSelected) DetectionResult.YOUTUBE_SHORTS else DetectionResult.NONE
    }

    private fun matchesAnyId(viewId: String?, targets: List<String>): Boolean {
        if (viewId.isNullOrBlank()) return false
        return targets.any { target -> matchesId(viewId, target) }
    }

    private fun matchesId(viewId: String?, target: String): Boolean {
        if (viewId.isNullOrBlank()) return false
        return viewId.contains(target, ignoreCase = true)
    }
}

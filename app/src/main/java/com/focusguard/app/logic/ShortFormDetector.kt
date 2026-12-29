package com.focusguard.app.logic

/**
 * Pure Kotlin representation of an AccessibilityNodeInfo node so view-ID
 * detection logic can be tested cleanly on the JVM with JUnit.
 */
data class NodeSnapshot(
    val viewId: String?,
    val contentDescription: String? = null,
    val isSelected: Boolean = false
)

enum class DetectionResult {
    NONE,
    INSTAGRAM_REELS,
    INSTAGRAM_STORIES,
    YOUTUBE_SHORTS
}

object ShortFormDetector {

    private val IG_STORIES_IDS = listOf(
        "reel_viewer_root",
        "story_viewer"
    )

    private val IG_REELS_VIEWER_IDS = listOf(
        "clips_viewer_view_pager"
    )

    private val YT_SHORTS_PLAYER_IDS = listOf(
        "reel_watch_player",
        "shorts_player"
    )

    /**
     * Evaluates an Instagram window snapshot.
     *
     * Rules:
     * - Stories: blocked ONLY when [blockInstagramStories] is true AND
     *   `reel_viewer_root` or `story_viewer` is visible.
     * - Reels: blocked ONLY when [blockInstagramReels] is true AND
     *   (`clips_tab` is selected OR (`clips_viewer_view_pager` is visible AND `feed_tab` is NOT selected)).
     * - Home feed and regular posts/videos are never blocked.
     */
    fun detectInstagram(
        nodes: List<NodeSnapshot>,
        blockInstagramReels: Boolean,
        blockInstagramStories: Boolean
    ): DetectionResult {
        if (!blockInstagramReels && !blockInstagramStories) {
            return DetectionResult.NONE
        }

        val hasStoryViewer = nodes.any { node ->
            matchesAnyId(node.viewId, IG_STORIES_IDS)
        }
        if (blockInstagramStories && hasStoryViewer) {
            return DetectionResult.INSTAGRAM_STORIES
        }

        if (blockInstagramReels) {
            val isFeedTabSelected = nodes.any { node ->
                node.isSelected && matchesId(node.viewId, "feed_tab")
            }
            val isClipsTabSelected = nodes.any { node ->
                node.isSelected && matchesId(node.viewId, "clips_tab")
            }
            val hasClipsViewer = nodes.any { node ->
                matchesAnyId(node.viewId, IG_REELS_VIEWER_IDS)
            }

            if (isClipsTabSelected || (hasClipsViewer && !isFeedTabSelected)) {
                return DetectionResult.INSTAGRAM_REELS
            }
        }

        return DetectionResult.NONE
    }

    /**
     * Evaluates a YouTube window snapshot.
     *
     * Rules:
     * - Shorts: blocked ONLY when [blockYouTubeShorts] is true AND a Shorts player
     *   container (`reel_watch_player`, `shorts_player`) is visible OR a selected
     *   tab has contentDescription matching "Shorts".
     * - Regular horizontal videos and Search are never blocked.
     */
    fun detectYouTube(
        nodes: List<NodeSnapshot>,
        blockYouTubeShorts: Boolean
    ): DetectionResult {
        if (!blockYouTubeShorts) {
            return DetectionResult.NONE
        }

        val hasShortsPlayer = nodes.any { node ->
            matchesAnyId(node.viewId, YT_SHORTS_PLAYER_IDS)
        }
        if (hasShortsPlayer) {
            return DetectionResult.YOUTUBE_SHORTS
        }

        val isShortsTabSelected = nodes.any { node ->
            node.isSelected &&
                node.contentDescription?.contains("Shorts", ignoreCase = true) == true
        }
        if (isShortsTabSelected) {
            return DetectionResult.YOUTUBE_SHORTS
        }

        return DetectionResult.NONE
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

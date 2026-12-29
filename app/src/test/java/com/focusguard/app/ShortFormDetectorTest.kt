package com.focusguard.app

import com.focusguard.app.logic.DetectionResult
import com.focusguard.app.logic.NodeSnapshot
import com.focusguard.app.logic.ShortFormDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortFormDetectorTest {

    @Test
    fun instagramHomeFeed_isNeverBlocked_evenWithPreloadedReelsPager() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/feed_tab", contentDescription = "Home", isSelected = true),
            NodeSnapshot(viewId = "com.instagram.android:id/clips_tab", contentDescription = "Reels", isSelected = false),
            NodeSnapshot(viewId = "com.instagram.android:id/clips_viewer_view_pager", isSelected = false),
            NodeSnapshot(viewId = "com.instagram.android:id/row_feed_photo_imageview", contentDescription = "Photo post")
        )

        val result = ShortFormDetector.detectInstagram(
            nodes = nodes,
            blockInstagramReels = true,
            blockInstagramStories = true
        )

        assertEquals(DetectionResult.NONE, result)
    }

    @Test
    fun instagramHomeFeed_withRegularNodes_isNeverBlocked() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/feed_tab", contentDescription = "Home", isSelected = true),
            NodeSnapshot(viewId = "com.instagram.android:id/row_feed_button_like", contentDescription = "Like"),
            NodeSnapshot(viewId = "com.instagram.android:id/row_feed_comment_textview_layout")
        )

        val result = ShortFormDetector.detectInstagram(
            nodes = nodes,
            blockInstagramReels = true,
            blockInstagramStories = true
        )

        assertEquals(DetectionResult.NONE, result)
    }

    @Test
    fun instagramStories_ignoredWhenOnlyReelsBlocked() {
        val storyNodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/reel_viewer_root"),
            NodeSnapshot(viewId = "com.instagram.android:id/story_viewer")
        )

        val result = ShortFormDetector.detectInstagram(
            nodes = storyNodes,
            blockInstagramReels = true,
            blockInstagramStories = false
        )

        assertEquals(DetectionResult.NONE, result)
    }

    @Test
    fun instagramStories_blockedWhenStoriesToggleEnabled() {
        val storyRootNodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/reel_viewer_root")
        )
        val storyViewerNodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/story_viewer")
        )

        assertEquals(
            DetectionResult.INSTAGRAM_STORIES,
            ShortFormDetector.detectInstagram(
                nodes = storyRootNodes,
                blockInstagramReels = false,
                blockInstagramStories = true
            )
        )
        assertEquals(
            DetectionResult.INSTAGRAM_STORIES,
            ShortFormDetector.detectInstagram(
                nodes = storyViewerNodes,
                blockInstagramReels = false,
                blockInstagramStories = true
            )
        )
    }

    @Test
    fun instagramReels_blockedWhenClipsTabSelected() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/feed_tab", contentDescription = "Home", isSelected = false),
            NodeSnapshot(viewId = "com.instagram.android:id/clips_tab", contentDescription = "Reels", isSelected = true)
        )

        val result = ShortFormDetector.detectInstagram(
            nodes = nodes,
            blockInstagramReels = true,
            blockInstagramStories = false
        )

        assertEquals(DetectionResult.INSTAGRAM_REELS, result)
    }

    @Test
    fun instagramReels_blockedWhenClipsViewerVisibleAndFeedNotSelected() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/clips_viewer_view_pager"),
            NodeSnapshot(viewId = "com.instagram.android:id/feed_tab", isSelected = false)
        )

        val result = ShortFormDetector.detectInstagram(
            nodes = nodes,
            blockInstagramReels = true,
            blockInstagramStories = false
        )

        assertEquals(DetectionResult.INSTAGRAM_REELS, result)
    }

    @Test
    fun instagramReels_notBlockedWhenToggleDisabled() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/clips_tab", isSelected = true),
            NodeSnapshot(viewId = "com.instagram.android:id/clips_viewer_view_pager")
        )

        val result = ShortFormDetector.detectInstagram(
            nodes = nodes,
            blockInstagramReels = false,
            blockInstagramStories = false
        )

        assertEquals(DetectionResult.NONE, result)
    }

    @Test
    fun youtubeShorts_blockedWhenEnabled() {
        val playerNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/reel_watch_player")
        )
        val shortsPlayerNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/shorts_player")
        )
        val selectedShortsTab = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/tab_item", contentDescription = "Shorts", isSelected = true)
        )

        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(playerNodes, true))
        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(shortsPlayerNodes, true))
        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(selectedShortsTab, true))
    }

    @Test
    fun youtubeRegularVideoAndSearch_neverBlocked() {
        val regularVideoNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/player_view"),
            NodeSnapshot(viewId = "com.google.android.youtube:id/watch_panel"),
            NodeSnapshot(viewId = "com.google.android.youtube:id/tab_item", contentDescription = "Shorts", isSelected = false)
        )
        val searchNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/search_edit_text", contentDescription = "Search YouTube")
        )

        assertEquals(DetectionResult.NONE, ShortFormDetector.detectYouTube(regularVideoNodes, true))
        assertEquals(DetectionResult.NONE, ShortFormDetector.detectYouTube(searchNodes, true))
    }

    @Test
    fun youtubeShorts_notBlockedWhenToggleDisabled() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/reel_watch_player")
        )

        assertEquals(DetectionResult.NONE, ShortFormDetector.detectYouTube(nodes, false))
    }
}

package com.focusguard.app

import com.focusguard.app.logic.DetectionResult
import com.focusguard.app.logic.NodeSnapshot
import com.focusguard.app.logic.ShortFormDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortFormDetectorTest {

    @Test
    fun instagramStoryVisible_withOffscreenReelsPager_isNeverBlocked() {
        val nodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/reel_viewer_progress_bar", isVisibleToUser = true),
            NodeSnapshot(viewId = "com.instagram.android:id/reel_viewer_root", isVisibleToUser = true),
            NodeSnapshot(
                viewId = "com.instagram.android:id/reel_viewer_message_composer",
                hintText = "Send message",
                isVisibleToUser = true
            ),
            NodeSnapshot(
                viewId = "com.instagram.android:id/clips_viewer_view_pager",
                isVisibleToUser = false
            )
        )

        val result = ShortFormDetector.detectInstagram(nodes, blockInstagramReels = true)

        assertEquals(DetectionResult.NONE, result)
    }

    @Test
    fun instagramStoryComposerText_isAllowlistedEvenWithoutStoryRootId() {
        val nodes = listOf(
            NodeSnapshot(
                viewId = "com.instagram.android:id/story_composer",
                hintText = "Send message",
                isVisibleToUser = true
            ),
            NodeSnapshot(
                viewId = "com.instagram.android:id/clips_viewer_view_pager",
                isVisibleToUser = true
            )
        )

        val result = ShortFormDetector.detectInstagram(nodes, blockInstagramReels = true)

        assertEquals(DetectionResult.NONE, result)
    }

    @Test
    fun instagramHomeFeed_andDms_areNeverBlocked() {
        val homeNodes = listOf(
            NodeSnapshot(
                viewId = "com.instagram.android:id/feed_tab",
                contentDescription = "Home",
                isSelected = true,
                isVisibleToUser = true
            ),
            NodeSnapshot(
                viewId = "com.instagram.android:id/clips_tab",
                contentDescription = "Reels",
                isSelected = false,
                isVisibleToUser = true
            )
        )
        val dmNodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/direct_inbox", isVisibleToUser = true),
            NodeSnapshot(viewId = "com.instagram.android:id/row_thread_composer", isVisibleToUser = true)
        )

        assertEquals(DetectionResult.NONE, ShortFormDetector.detectInstagram(homeNodes, blockInstagramReels = true))
        assertEquals(DetectionResult.NONE, ShortFormDetector.detectInstagram(dmNodes, blockInstagramReels = true))
    }

    @Test
    fun instagramReels_blockedWhenVisibleAndEnabled_andIgnoredWhenDisabled() {
        val clipsPagerNodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/clips_viewer_view_pager", isVisibleToUser = true),
            NodeSnapshot(viewId = "com.instagram.android:id/feed_tab", isSelected = false, isVisibleToUser = true)
        )
        val clipsTabNodes = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/clips_tab", isSelected = true, isVisibleToUser = true)
        )
        val offscreenCachedReels = listOf(
            NodeSnapshot(viewId = "com.instagram.android:id/clips_viewer_view_pager", isVisibleToUser = false)
        )

        assertEquals(DetectionResult.INSTAGRAM_REELS, ShortFormDetector.detectInstagram(clipsPagerNodes, blockInstagramReels = true))
        assertEquals(DetectionResult.INSTAGRAM_REELS, ShortFormDetector.detectInstagram(clipsTabNodes, blockInstagramReels = true))
        assertEquals(DetectionResult.NONE, ShortFormDetector.detectInstagram(clipsPagerNodes, blockInstagramReels = false))
        assertEquals(DetectionResult.NONE, ShortFormDetector.detectInstagram(offscreenCachedReels, blockInstagramReels = true))
    }

    @Test
    fun youtubeShorts_blockedWhenVisibleAndEnabled_andIgnoredWhenDisabled() {
        val watchPlayerNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/reel_watch_player", isVisibleToUser = true)
        )
        val shortsPlayerNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/shorts_player", isVisibleToUser = true)
        )
        val reelRecyclerNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/reel_recycler", isVisibleToUser = true)
        )
        val selectedShortsTab = listOf(
            NodeSnapshot(
                viewId = "com.google.android.youtube:id/tab_item",
                contentDescription = "Shorts",
                isSelected = true,
                isVisibleToUser = true
            )
        )

        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(watchPlayerNodes, blockYouTubeShorts = true))
        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(shortsPlayerNodes, blockYouTubeShorts = true))
        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(reelRecyclerNodes, blockYouTubeShorts = true))
        assertEquals(DetectionResult.YOUTUBE_SHORTS, ShortFormDetector.detectYouTube(selectedShortsTab, blockYouTubeShorts = true))
        assertEquals(DetectionResult.NONE, ShortFormDetector.detectYouTube(watchPlayerNodes, blockYouTubeShorts = false))
    }

    @Test
    fun youtubeRegularVideo_homeFeed_andSearch_areNeverBlocked() {
        val regularVideoNodes = listOf(
            NodeSnapshot(viewId = "com.google.android.youtube:id/player_view", isVisibleToUser = true),
            NodeSnapshot(viewId = "com.google.android.youtube:id/watch_panel", isVisibleToUser = true),
            NodeSnapshot(
                viewId = "com.google.android.youtube:id/tab_item",
                contentDescription = "Shorts",
                isSelected = false,
                isVisibleToUser = true
            )
        )
        val searchNodes = listOf(
            NodeSnapshot(
                viewId = "com.google.android.youtube:id/search_edit_text",
                contentDescription = "Search YouTube",
                isVisibleToUser = true
            )
        )

        assertEquals(DetectionResult.NONE, ShortFormDetector.detectYouTube(regularVideoNodes, blockYouTubeShorts = true))
        assertEquals(DetectionResult.NONE, ShortFormDetector.detectYouTube(searchNodes, blockYouTubeShorts = true))
    }
}

package com.lockin.nobrainrot.detector

import com.lockin.nobrainrot.data.model.LockInSettings
import com.lockin.nobrainrot.data.model.LockInStats
import com.lockin.nobrainrot.data.model.SupportedApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortFormDetectorTest {

    private val screenW = 1080
    private val screenH = 2400

    private fun node(
        viewId: String? = null,
        className: String? = "android.view.ViewGroup",
        text: String? = null,
        desc: String? = null,
        bounds: RectBounds = RectBounds(0, 0, screenW, screenH),
        selected: Boolean = false,
        visible: Boolean = true,
        password: Boolean = false,
        children: List<AccessibilityNodeSnapshot> = emptyList()
    ) = AccessibilityNodeSnapshot(
        viewIdResourceName = viewId,
        className = className,
        text = text,
        contentDescription = desc,
        boundsInScreen = bounds,
        isSelected = selected,
        isVisibleToUser = visible,
        isPassword = password,
        children = children
    )

    @Test
    fun `youtube shorts player triggers full screen block`() {
        val root = node(
            children = listOf(
                node(viewId = "com.google.android.youtube:id/reel_recycler")
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.YOUTUBE, root, screenW, screenH)
        assertTrue(result is DetectionResult.FullScreenShortForm)
        assertEquals(SupportedApp.YOUTUBE, (result as DetectionResult.FullScreenShortForm).app)
    }

    @Test
    fun `youtube selected shorts tab triggers full screen block`() {
        val root = node(
            children = listOf(
                node(
                    className = "android.widget.Button",
                    desc = "Shorts",
                    selected = true,
                    bounds = RectBounds(216, 2200, 432, 2360)
                )
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.YOUTUBE, root, screenW, screenH)
        assertTrue(result is DetectionResult.FullScreenShortForm)
    }

    @Test
    fun `youtube shorts shelf on home feed returns inline region without blocking whole screen`() {
        val shelfBounds = RectBounds(0, 600, 1080, 1250)
        val root = node(
            children = listOf(
                node(
                    viewId = "com.google.android.youtube:id/shorts_shelf",
                    bounds = shelfBounds
                )
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.YOUTUBE, root, screenW, screenH)
        assertTrue(result is DetectionResult.InlineShortFormRegions)
        val inline = result as DetectionResult.InlineShortFormRegions
        assertEquals(listOf(shelfBounds), inline.regions)
    }

    @Test
    fun `jee and pw physics lecture with short notes in title is never blocked`() {
        val root = node(
            children = listOf(
                node(
                    viewId = "com.google.android.youtube:id/watch_player",
                    bounds = RectBounds(0, 80, 1080, 700)
                ),
                node(
                    viewId = "com.google.android.youtube:id/title",
                    className = "android.widget.TextView",
                    text = "PW JEE Physics Lecture - Short Notes & Short Tricks for Electrostatics",
                    bounds = RectBounds(24, 720, 1056, 820)
                ),
                node(
                    className = "android.widget.TextView",
                    text = "0:42 / 1:45:10",
                    bounds = RectBounds(24, 650, 220, 690)
                )
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.YOUTUBE, root, screenW, screenH)
        assertEquals(DetectionResult.None, result)
    }

    @Test
    fun `youtube search edittext containing shorts does not trigger block`() {
        val root = node(
            children = listOf(
                node(
                    viewId = "com.google.android.youtube:id/search_edit_text",
                    className = "android.widget.EditText",
                    text = "Shorts",
                    selected = true,
                    bounds = RectBounds(120, 80, 960, 180)
                )
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.YOUTUBE, root, screenW, screenH)
        assertEquals(DetectionResult.None, result)
    }

    @Test
    fun `instagram clips viewer triggers full screen block`() {
        val root = node(
            children = listOf(
                node(viewId = "com.instagram.android:id/clips_viewer_view_pager")
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.INSTAGRAM, root, screenW, screenH)
        assertTrue(result is DetectionResult.FullScreenShortForm)
        assertEquals(SupportedApp.INSTAGRAM, (result as DetectionResult.FullScreenShortForm).app)
    }

    @Test
    fun `instagram stories and direct messages are allowed`() {
        val storiesRoot = node(
            children = listOf(
                node(viewId = "com.instagram.android:id/reel_viewer_root")
            )
        )
        assertEquals(
            DetectionResult.None,
            ShortFormDetector.detect(SupportedApp.INSTAGRAM, storiesRoot, screenW, screenH)
        )

        val dmRoot = node(
            children = listOf(
                node(viewId = "com.instagram.android:id/direct_inbox_recycler_view")
            )
        )
        assertEquals(
            DetectionResult.None,
            ShortFormDetector.detect(SupportedApp.INSTAGRAM, dmRoot, screenW, screenH)
        )
    }

    @Test
    fun `facebook reels viewer triggers full screen block and normal posts stay allowed`() {
        val reelsRoot = node(
            children = listOf(
                node(viewId = "com.facebook.katana:id/fb_shorts_viewer")
            )
        )
        val blocked = ShortFormDetector.detect(SupportedApp.FACEBOOK, reelsRoot, screenW, screenH)
        assertTrue(blocked is DetectionResult.FullScreenShortForm)

        val feedPostRoot = node(
            children = listOf(
                node(
                    className = "android.widget.TextView",
                    text = "Study Group Discussion: Organic Chemistry Mechanisms",
                    bounds = RectBounds(24, 300, 1056, 480)
                )
            )
        )
        assertEquals(
            DetectionResult.None,
            ShortFormDetector.detect(SupportedApp.FACEBOOK, feedPostRoot, screenW, screenH)
        )
    }

    @Test
    fun `per app settings and estimated time saved calculations behave accurately`() {
        val settings = LockInSettings(
            masterEnabled = true,
            youtubeEnabled = true,
            instagramEnabled = false,
            facebookEnabled = true
        )
        assertTrue(settings.isAppBlockingActive(SupportedApp.YOUTUBE))
        assertFalse(settings.isAppBlockingActive(SupportedApp.INSTAGRAM))
        assertTrue(settings.isAppBlockingActive(SupportedApp.FACEBOOK))

        val pausedSettings = settings.copy(masterEnabled = false)
        assertFalse(pausedSettings.isAppBlockingActive(SupportedApp.YOUTUBE))

        val stats = LockInStats(
            todayYoutubeShorts = 4,
            todayInstagramReels = 2,
            todayFacebookReels = 2,
            allTimeBlocked = 20
        )
        assertEquals(4, stats.shortsBlockedToday)
        assertEquals(4, stats.reelsBlockedToday)
        assertEquals(8, stats.totalBlockedToday)
        assertEquals(6, stats.estimatedMinutesSavedToday) // 8 * 45s = 360s = 6 min
        assertEquals(15, stats.estimatedMinutesSavedAllTime) // 20 * 45s = 900s = 15 min
    }

    @Test
    fun `youtube shorts litho player controls and parent-selected tab trigger block`() {
        val lithoPlayerRoot = node(
            children = listOf(
                node(
                    className = "android.view.ViewGroup",
                    desc = "Dislike this Short",
                    bounds = RectBounds(920, 1400, 1040, 1520)
                )
            )
        )
        assertTrue(
            ShortFormDetector.detect(SupportedApp.YOUTUBE, lithoPlayerRoot, screenW, screenH)
                is DetectionResult.FullScreenShortForm
        )

        val parentSelectedTabRoot = node(
            children = listOf(
                node(
                    className = "android.widget.FrameLayout",
                    selected = true,
                    bounds = RectBounds(216, 2220, 432, 2380),
                    children = listOf(
                        node(
                            className = "android.widget.TextView",
                            text = "Shorts",
                            selected = false,
                            bounds = RectBounds(250, 2290, 390, 2340)
                        )
                    )
                )
            )
        )
        assertTrue(
            ShortFormDetector.detect(SupportedApp.YOUTUBE, parentSelectedTabRoot, screenW, screenH)
                is DetectionResult.FullScreenShortForm
        )
    }

    @Test
    fun `instagram clips viewer blocks even if story or direct icon exists in top bar`() {
        val root = node(
            children = listOf(
                node(viewId = "com.instagram.android:id/story_camera_button"),
                node(viewId = "com.instagram.android:id/clips_viewer_view_pager")
            )
        )
        val result = ShortFormDetector.detect(SupportedApp.INSTAGRAM, root, screenW, screenH)
        assertTrue(result is DetectionResult.FullScreenShortForm)
    }
}

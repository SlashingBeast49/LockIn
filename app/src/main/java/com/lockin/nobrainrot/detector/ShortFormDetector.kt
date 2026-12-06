package com.lockin.nobrainrot.detector

import com.lockin.nobrainrot.data.model.SupportedApp

/**
 * Pure, deterministic short-form content detector.
 *
 * Design principles:
 * 1. Fail-safe: if indicators are ambiguous or absent, return [DetectionResult.None]
 *    so regular videos, educational lectures, posts, and messages are never blocked.
 * 2. Never block based on video duration or arbitrary title keywords (e.g. "Short Notes").
 * 3. Never inspect password fields or editable text inputs.
 */
object ShortFormDetector {

    private val YOUTUBE_PLAYER_IDS = setOf(
        "reel_recycler",
        "reel_watch_fragment_root",
        "reel_player_page_container",
        "reel_main_container",
        "reel_progress_bar",
        "reel_vod_badge",
        "reel_player_underlay",
        "reel_dyn_like",
        "reel_dyn_dislike",
        "reel_dyn_comment",
        "reel_dyn_share",
        "reel_channel_bar",
        "reel_back_button",
        "shorts_player",
        "shorts_player_container",
        "shorts_pivot_button",
        "shorts_creation_button"
    )

    private val YOUTUBE_INLINE_IDS = setOf(
        "shorts_shelf",
        "reel_shelf",
        "shorts_lockup_view_model",
        "inline_shorts_container",
        "reel_item_container",
        "shorts_video_cell"
    )

    private val YOUTUBE_SHORTS_PLAYER_DESCS = listOf(
        "dislike this short",
        "like this short",
        "comment on this short",
        "share this short",
        "pause short",
        "play short",
        "remix this short",
        "shorts player"
    )

    // Note: Instagram internally names Stories "reel_viewer" / "reels_tray",
    // while actual Instagram Reels use "clips_" identifiers.
    private val INSTAGRAM_FULLSCREEN_IDS = setOf(
        "clips_viewer_view_pager",
        "clips_viewer",
        "clips_video_container",
        "clips_ufi",
        "clips_overlay",
        "clips_player",
        "clips_author_info",
        "clips_caption",
        "clips_audio",
        "clips_tab",
        "clips_root"
    )

    private val INSTAGRAM_INLINE_IDS = setOf(
        "clips_grid",
        "clips_card",
        "clips_preview",
        "clips_shelf",
        "clips_unit"
    )

    private val INSTAGRAM_SAFE_FULLSCREEN_IDS = listOf(
        "direct_thread",
        "direct_inbox",
        "thread_fragment",
        "reel_viewer_root",
        "story_viewer"
    )

    private val FACEBOOK_FULLSCREEN_IDS = setOf(
        "fb_shorts_viewer",
        "fb_shorts_container",
        "fb_shorts_player",
        "reels_viewer",
        "reels_feed",
        "reels_tab",
        "video_reels_player"
    )

    private val FACEBOOK_INLINE_IDS = setOf(
        "reels_tray",
        "reels_unit",
        "fb_shorts_unit",
        "reels_shelf"
    )

    private val YOUTUBE_SHORTS_BADGE_REGEX = Regex(
        """(^|,\s*|-\s*)(shorts|short|play short|shorts video|youtube shorts)\s*$""",
        RegexOption.IGNORE_CASE
    )

    fun detect(
        app: SupportedApp,
        root: AccessibilityNodeSnapshot?,
        screenWidth: Int,
        screenHeight: Int
    ): DetectionResult {
        if (root == null || screenWidth <= 0 || screenHeight <= 0) {
            return DetectionResult.None
        }
        return when (app) {
            SupportedApp.YOUTUBE -> detectYouTube(root, screenWidth, screenHeight)
            SupportedApp.INSTAGRAM -> detectInstagram(root, screenWidth, screenHeight)
            SupportedApp.FACEBOOK -> detectFacebook(root, screenWidth, screenHeight)
        }
    }

    private fun detectYouTube(
        root: AccessibilityNodeSnapshot,
        screenWidth: Int,
        screenHeight: Int
    ): DetectionResult {
        val nodes = flattenVisible(root)

        // 1. Check full-screen Shorts player or active Shorts tab.
        for (node in nodes) {
            if (node.isPassword || node.isEditableInput) continue
            val vid = node.shortViewId
            if (vid != null && YOUTUBE_PLAYER_IDS.any { vid.contains(it) }) {
                return DetectionResult.FullScreenShortForm(
                    app = SupportedApp.YOUTUBE,
                    reason = "YouTube Shorts player ($vid)"
                )
            }
            val descLower = node.contentDescription?.trim()?.lowercase()
            if (descLower != null && YOUTUBE_SHORTS_PLAYER_DESCS.any { descLower.contains(it) }) {
                return DetectionResult.FullScreenShortForm(
                    app = SupportedApp.YOUTUBE,
                    reason = "YouTube Shorts player controls ($descLower)"
                )
            }
            if (isSelectedTabNamed(node, "shorts", screenHeight)) {
                return DetectionResult.FullScreenShortForm(
                    app = SupportedApp.YOUTUBE,
                    reason = "YouTube Shorts tab selected"
                )
            }
        }

        // 2. Check inline Shorts shelves & cards in Home, Search, and Subscriptions.
        val regions = mutableListOf<RectBounds>()
        collectYouTubeInlineRegions(root, screenWidth, screenHeight, regions)
        val merged = mergeOverlappingRegions(regions)
        if (merged.isNotEmpty()) {
            return DetectionResult.InlineShortFormRegions(
                app = SupportedApp.YOUTUBE,
                regions = merged,
                reason = "YouTube Shorts shelf or card"
            )
        }

        return DetectionResult.None
    }

    private fun collectYouTubeInlineRegions(
        node: AccessibilityNodeSnapshot,
        screenWidth: Int,
        screenHeight: Int,
        out: MutableList<RectBounds>
    ) {
        if (!node.isVisibleToUser || node.isPassword) return

        val vid = node.shortViewId
        if (!node.isEditableInput) {
            val isExplicitId = vid != null && YOUTUBE_INLINE_IDS.any { vid.contains(it) }
            val isShortsCardDesc = isYouTubeShortsCardDescription(node.contentDescription)
            if ((isExplicitId || isShortsCardDesc) && isReasonableInlineRegion(node.boundsInScreen, screenWidth, screenHeight)) {
                out.add(node.boundsInScreen)
                return
            }

            // Detect a Shorts shelf container whose shallow header text is strictly "Shorts".
            if (isYouTubeShortsShelfContainer(node, screenWidth, screenHeight)) {
                out.add(node.boundsInScreen)
                return
            }
        }

        for (child in node.children) {
            collectYouTubeInlineRegions(child, screenWidth, screenHeight, out)
        }
    }

    private fun isYouTubeShortsCardDescription(desc: String?): Boolean {
        if (desc.isNullOrBlank()) return false
        val trimmed = desc.trim()
        if (trimmed.equals("Shorts", ignoreCase = true)) return false
        return YOUTUBE_SHORTS_BADGE_REGEX.containsMatchIn(trimmed)
    }

    private fun isYouTubeShortsShelfContainer(
        node: AccessibilityNodeSnapshot,
        screenWidth: Int,
        screenHeight: Int
    ): Boolean {
        if (node.children.isEmpty()) return false
        if (!isReasonableInlineRegion(node.boundsInScreen, screenWidth, screenHeight)) return false
        if (node.boundsInScreen.top >= (screenHeight * 0.85f).toInt()) return false
        if (node.boundsInScreen.height < 220) return false

        val hasShallowShortsHeader = hasShallowExactLabel(node, setOf("shorts"), maxDepth = 3)
        return hasShallowShortsHeader
    }

    private fun detectInstagram(
        root: AccessibilityNodeSnapshot,
        screenWidth: Int,
        screenHeight: Int
    ): DetectionResult {
        val nodes = flattenVisible(root)

        var hasClipsViewer = false
        var hasSelectedReelsTab = false
        var hasSafeFullscreen = false
        var hasReelsHeader = false
        var hasReelsAudioCue = false

        for (node in nodes) {
            if (node.isPassword || node.isEditableInput) continue
            val vid = node.shortViewId
            if (vid != null) {
                if (INSTAGRAM_FULLSCREEN_IDS.any { vid.contains(it) }) {
                    hasClipsViewer = true
                }
                if (INSTAGRAM_SAFE_FULLSCREEN_IDS.any { vid.contains(it) }) {
                    hasSafeFullscreen = true
                }
            }
            if (isSelectedTabNamed(node, "reels", screenHeight)) {
                hasSelectedReelsTab = true
            }
            val label = (node.text ?: node.contentDescription)?.trim()
            if (label.equals("Reels", ignoreCase = true) &&
                node.boundsInScreen.top < (screenHeight * 0.2f).toInt()
            ) {
                hasReelsHeader = true
            }
            if (label != null &&
                (label.contains("Original audio", ignoreCase = true) ||
                    label.equals("Audio", ignoreCase = true) ||
                    label.equals("Remix", ignoreCase = true) ||
                    label.contains("Audio is muted", ignoreCase = true))
            ) {
                hasReelsAudioCue = true
            }
        }

        if (hasClipsViewer || hasSelectedReelsTab) {
            return DetectionResult.FullScreenShortForm(
                app = SupportedApp.INSTAGRAM,
                reason = if (hasClipsViewer) "Instagram Reels viewer" else "Instagram Reels tab selected"
            )
        }

        if (hasSafeFullscreen) {
            return DetectionResult.None
        }

        if (hasReelsHeader && hasReelsAudioCue) {
            return DetectionResult.FullScreenShortForm(
                app = SupportedApp.INSTAGRAM,
                reason = "Instagram Reels header + audio controls"
            )
        }

        val regions = mutableListOf<RectBounds>()
        collectInlineByIdsOrHeader(
            node = root,
            explicitIds = INSTAGRAM_INLINE_IDS,
            exactHeaders = setOf("suggested reels", "reels"),
            contentDescMarkers = listOf("watch reel", "reel by "),
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            out = regions
        )
        val merged = mergeOverlappingRegions(regions)
        if (merged.isNotEmpty()) {
            return DetectionResult.InlineShortFormRegions(
                app = SupportedApp.INSTAGRAM,
                regions = merged,
                reason = "Instagram Reels shelf or card"
            )
        }

        return DetectionResult.None
    }

    private fun detectFacebook(
        root: AccessibilityNodeSnapshot,
        screenWidth: Int,
        screenHeight: Int
    ): DetectionResult {
        val nodes = flattenVisible(root)

        var hasReelsHeader = false
        var hasReelsAction = false

        for (node in nodes) {
            if (node.isPassword || node.isEditableInput) continue
            val vid = node.shortViewId
            if (vid != null && FACEBOOK_FULLSCREEN_IDS.any { vid.contains(it) }) {
                return DetectionResult.FullScreenShortForm(
                    app = SupportedApp.FACEBOOK,
                    reason = "Facebook Reels viewer ($vid)"
                )
            }
            if (isSelectedTabNamed(node, "reels", screenHeight)) {
                return DetectionResult.FullScreenShortForm(
                    app = SupportedApp.FACEBOOK,
                    reason = "Facebook Reels tab selected"
                )
            }
            val label = (node.text ?: node.contentDescription)?.trim()
            if (label.equals("Reels", ignoreCase = true) &&
                node.boundsInScreen.top < (screenHeight * 0.2f).toInt()
            ) {
                hasReelsHeader = true
            }
            if (label != null &&
                (label.equals("Create reel", ignoreCase = true) ||
                    label.equals("Original audio", ignoreCase = true))
            ) {
                hasReelsAction = true
            }
        }

        if (hasReelsHeader && hasReelsAction) {
            return DetectionResult.FullScreenShortForm(
                app = SupportedApp.FACEBOOK,
                reason = "Facebook Reels viewer header"
            )
        }

        val regions = mutableListOf<RectBounds>()
        collectInlineByIdsOrHeader(
            node = root,
            explicitIds = FACEBOOK_INLINE_IDS,
            exactHeaders = setOf("reels", "reels and short videos", "suggested reels"),
            contentDescMarkers = listOf("watch reel"),
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            out = regions
        )
        val merged = mergeOverlappingRegions(regions)
        if (merged.isNotEmpty()) {
            return DetectionResult.InlineShortFormRegions(
                app = SupportedApp.FACEBOOK,
                regions = merged,
                reason = "Facebook Reels section"
            )
        }

        return DetectionResult.None
    }

    private fun collectInlineByIdsOrHeader(
        node: AccessibilityNodeSnapshot,
        explicitIds: Set<String>,
        exactHeaders: Set<String>,
        contentDescMarkers: List<String>,
        screenWidth: Int,
        screenHeight: Int,
        out: MutableList<RectBounds>
    ) {
        if (!node.isVisibleToUser || node.isPassword) return

        if (!node.isEditableInput) {
            val vid = node.shortViewId
            val idMatch = vid != null && explicitIds.any { vid.contains(it) }
            val descLower = node.contentDescription?.trim()?.lowercase()
            val descMatch = descLower != null && contentDescMarkers.any { descLower.contains(it) }
            if ((idMatch || descMatch) && isReasonableInlineRegion(node.boundsInScreen, screenWidth, screenHeight)) {
                out.add(node.boundsInScreen)
                return
            }

            if (node.children.isNotEmpty() &&
                isReasonableInlineRegion(node.boundsInScreen, screenWidth, screenHeight) &&
                node.boundsInScreen.top < (screenHeight * 0.85f).toInt() &&
                node.boundsInScreen.height >= 220
            ) {
                if (hasShallowExactLabel(node, exactHeaders, maxDepth = 3)) {
                    out.add(node.boundsInScreen)
                    return
                }
            }
        }

        for (child in node.children) {
            collectInlineByIdsOrHeader(
                node = child,
                explicitIds = explicitIds,
                exactHeaders = exactHeaders,
                contentDescMarkers = contentDescMarkers,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                out = out
            )
        }
    }

    /**
     * Checks whether [node] is a selected/checked navigation tab for [expectedLabel].
     * Handles both Android View tabs (where [isSelected] and label live on the same node)
     * and Litho/Compose tabs (where [isSelected]/[isChecked] is on the parent container
     * and the label is on a child node, or `contentDescription` is `"Shorts, tab..."`).
     */
    private fun isSelectedTabNamed(
        node: AccessibilityNodeSnapshot,
        expectedLabel: String,
        screenHeight: Int
    ): Boolean {
        if (!node.isVisibleToUser || node.isEditableInput || node.isPassword) return false
        val bounds = node.boundsInScreen
        if (bounds.height !in 1..300) return false
        val inTopBar = bounds.top < (screenHeight * 0.2f).toInt()
        val inBottomBar = bounds.bottom > (screenHeight * 0.78f).toInt()
        if (!inTopBar && !inBottomBar) return false

        val isActive = node.isSelected || node.isChecked
        if (!isActive) return false

        if (matchesTabLabel(node, expectedLabel)) return true
        return node.children.any { child ->
            child.isVisibleToUser && !child.isEditableInput && matchesTabLabel(child, expectedLabel)
        }
    }

    private fun matchesTabLabel(node: AccessibilityNodeSnapshot, expectedLabel: String): Boolean {
        val t = node.text?.trim()
        val d = node.contentDescription?.trim()
        return matchesLabelOrTabPrefix(t, expectedLabel) || matchesLabelOrTabPrefix(d, expectedLabel)
    }

    private fun matchesLabelOrTabPrefix(raw: String?, expectedLabel: String): Boolean {
        if (raw.isNullOrBlank()) return false
        if (raw.equals(expectedLabel, ignoreCase = true)) return true
        val lower = raw.lowercase()
        val expectedLower = expectedLabel.lowercase()
        return lower.startsWith("$expectedLower,") || lower.startsWith("$expectedLower tab")
    }

    private fun hasShallowExactLabel(
        container: AccessibilityNodeSnapshot,
        exactLabels: Set<String>,
        maxDepth: Int
    ): Boolean {
        fun search(current: AccessibilityNodeSnapshot, depth: Int): Boolean {
            if (depth > maxDepth || !current.isVisibleToUser || current.isPassword || current.isEditableInput) {
                return false
            }
            if (depth > 0) {
                val t = current.text?.trim()?.lowercase()
                val d = current.contentDescription?.trim()?.lowercase()
                if (((t != null && t in exactLabels) || (d != null && d in exactLabels)) &&
                    current.boundsInScreen.height in 16..240
                ) {
                    return true
                }
            }
            return current.children.any { search(it, depth + 1) }
        }
        return search(container, 0)
    }

    private fun isReasonableInlineRegion(
        bounds: RectBounds,
        screenWidth: Int,
        screenHeight: Int
    ): Boolean {
        if (!bounds.isValid) return false
        if (bounds.width < 120 || bounds.height < 100) return false
        val coversAlmostWholeScreen =
            bounds.width >= (screenWidth * 0.9f).toInt() &&
                bounds.height >= (screenHeight * 0.85f).toInt()
        return !coversAlmostWholeScreen
    }

    private fun flattenVisible(
        root: AccessibilityNodeSnapshot,
        maxNodes: Int = 650
    ): List<AccessibilityNodeSnapshot> {
        val result = ArrayList<AccessibilityNodeSnapshot>(128)
        val queue = ArrayDeque<AccessibilityNodeSnapshot>()
        queue.add(root)
        while (queue.isNotEmpty() && result.size < maxNodes) {
            val current = queue.removeFirst()
            if (!current.isVisibleToUser) continue
            result.add(current)
            for (child in current.children) {
                queue.addLast(child)
            }
        }
        return result
    }

    private fun mergeOverlappingRegions(regions: List<RectBounds>): List<RectBounds> {
        if (regions.size <= 1) return regions
        val deduplicated = mutableListOf<RectBounds>()
        for (region in regions) {
            val alreadyCovered = deduplicated.any { existing ->
                existing.left <= region.left &&
                    existing.top <= region.top &&
                    existing.right >= region.right &&
                    existing.bottom >= region.bottom
            }
            if (!alreadyCovered) {
                deduplicated.add(region)
            }
        }
        return deduplicated
    }
}

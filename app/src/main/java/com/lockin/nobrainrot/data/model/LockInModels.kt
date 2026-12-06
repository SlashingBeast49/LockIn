package com.lockin.nobrainrot.data.model

enum class SupportedApp(
    val packageName: String,
    val displayName: String,
    val shortFormLabel: String,
    val blockedSummary: String,
    val allowedSummary: String
) {
    YOUTUBE(
        packageName = "com.google.android.youtube",
        displayName = "YouTube",
        shortFormLabel = "Shorts",
        blockedSummary = "Shorts player, Shorts tab, Shorts shelves & Shorts search cards",
        allowedSummary = "Regular videos, JEE/PW lectures, podcasts, search & subscriptions"
    ),
    INSTAGRAM(
        packageName = "com.instagram.android",
        displayName = "Instagram",
        shortFormLabel = "Reels",
        blockedSummary = "Reels viewer, Reels tab & identifiable Reels shelves",
        allowedSummary = "Normal posts, Stories, DMs, profiles, comments & photo carousels"
    ),
    FACEBOOK(
        packageName = "com.facebook.katana",
        displayName = "Facebook",
        shortFormLabel = "Reels",
        blockedSummary = "Reels viewer, Reels feed & identifiable Reels sections",
        allowedSummary = "Normal posts, Groups, Pages, Messenger, photos & regular videos"
    );

    companion object {
        fun fromPackageName(packageName: String?): SupportedApp? =
            entries.firstOrNull { it.packageName == packageName }
    }
}

enum class AppThemeOption(
    val displayName: String,
    val description: String
) {
    OBSIDIAN_DARK("Obsidian Dark", "Deep charcoal surfaces with electric purple & blue accents"),
    AMOLED_BLACK("AMOLED Black", "True pure black background for OLED power efficiency"),
    MIDNIGHT_INDIGO("Midnight Indigo", "Cool dark slate with vibrant violet highlights");

    companion object {
        fun fromStorageKey(key: String?): AppThemeOption =
            entries.firstOrNull { it.name == key } ?: OBSIDIAN_DARK
    }
}

data class DailyBlockStats(
    val dateKey: String,
    val dayLabel: String,
    val youtubeShorts: Int,
    val instagramReels: Int,
    val facebookReels: Int
) {
    val total: Int get() = youtubeShorts + instagramReels + facebookReels
}

data class LockInSettings(
    val masterEnabled: Boolean = true,
    val youtubeEnabled: Boolean = true,
    val instagramEnabled: Boolean = true,
    val facebookEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val themeOption: AppThemeOption = AppThemeOption.OBSIDIAN_DARK
) {
    fun isAppBlockingActive(app: SupportedApp): Boolean {
        if (!masterEnabled) return false
        return when (app) {
            SupportedApp.YOUTUBE -> youtubeEnabled
            SupportedApp.INSTAGRAM -> instagramEnabled
            SupportedApp.FACEBOOK -> facebookEnabled
        }
    }
}

data class LockInStats(
    val todayYoutubeShorts: Int = 0,
    val todayInstagramReels: Int = 0,
    val todayFacebookReels: Int = 0,
    val totalThisWeek: Int = 0,
    val allTimeBlocked: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val last7Days: List<DailyBlockStats> = emptyList()
) {
    val shortsBlockedToday: Int get() = todayYoutubeShorts
    val reelsBlockedToday: Int get() = todayInstagramReels + todayFacebookReels
    val totalBlockedToday: Int get() = shortsBlockedToday + reelsBlockedToday

    /**
     * Estimated minutes saved assuming an average distracting short-form session
     * detour of ~45 seconds per blocked Short or Reel attempt. Clearly presented
     * in the UI as an estimate rather than a measured screen-time figure.
     */
    val estimatedMinutesSavedToday: Int get() = (totalBlockedToday * ESTIMATED_SECONDS_PER_BLOCK) / 60
    val estimatedMinutesSavedAllTime: Int get() = (allTimeBlocked * ESTIMATED_SECONDS_PER_BLOCK) / 60

    companion object {
        const val ESTIMATED_SECONDS_PER_BLOCK = 45
    }
}

enum class BlockingStatus {
    ACTIVE,
    PAUSED,
    PERMISSION_REQUIRED
}

package com.lockin.nobrainrot.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lockin.nobrainrot.data.model.AppThemeOption
import com.lockin.nobrainrot.data.model.DailyBlockStats
import com.lockin.nobrainrot.data.model.LockInSettings
import com.lockin.nobrainrot.data.model.LockInStats
import com.lockin.nobrainrot.data.model.SupportedApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val Context.lockInDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lockin_preferences"
)

class LockInRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val YOUTUBE_ENABLED = booleanPreferencesKey("youtube_enabled")
        val INSTAGRAM_ENABLED = booleanPreferencesKey("instagram_enabled")
        val FACEBOOK_ENABLED = booleanPreferencesKey("facebook_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_OPTION = stringPreferencesKey("theme_option")

        val ALL_TIME_BLOCKED = intPreferencesKey("all_time_blocked")
        val CURRENT_STREAK_DAYS = intPreferencesKey("current_streak_days")
        val BEST_STREAK_DAYS = intPreferencesKey("best_streak_days")
        val LAST_STREAK_DATE = stringPreferencesKey("last_streak_date")

        fun dailyYtKey(dateKey: String) = intPreferencesKey("day_${dateKey}_yt")
        fun dailyIgKey(dateKey: String) = intPreferencesKey("day_${dateKey}_ig")
        fun dailyFbKey(dateKey: String) = intPreferencesKey("day_${dateKey}_fb")
    }

    private val preferencesFlow: Flow<Preferences> = context.lockInDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val settingsFlow: Flow<LockInSettings> = preferencesFlow.map { prefs ->
        LockInSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
            youtubeEnabled = prefs[Keys.YOUTUBE_ENABLED] ?: true,
            instagramEnabled = prefs[Keys.INSTAGRAM_ENABLED] ?: true,
            facebookEnabled = prefs[Keys.FACEBOOK_ENABLED] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeOption = AppThemeOption.fromStorageKey(prefs[Keys.THEME_OPTION])
        )
    }

    val statsFlow: Flow<LockInStats> = preferencesFlow.map { prefs ->
        val today = LocalDate.now()
        val last7 = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val key = date.toString()
            val label = if (offset == 0) {
                "Today"
            } else {
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            }
            DailyBlockStats(
                dateKey = key,
                dayLabel = label,
                youtubeShorts = prefs[Keys.dailyYtKey(key)] ?: 0,
                instagramReels = prefs[Keys.dailyIgKey(key)] ?: 0,
                facebookReels = prefs[Keys.dailyFbKey(key)] ?: 0
            )
        }

        val todayStats = last7.last()
        val totalWeek = last7.sumOf { it.total }
        val storedStreak = prefs[Keys.CURRENT_STREAK_DAYS] ?: 0
        val lastStreakDate = prefs[Keys.LAST_STREAK_DATE]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val activeStreak = when {
            lastStreakDate == null -> 0
            lastStreakDate == today || lastStreakDate == today.minusDays(1) -> storedStreak
            else -> 0
        }

        LockInStats(
            todayYoutubeShorts = todayStats.youtubeShorts,
            todayInstagramReels = todayStats.instagramReels,
            todayFacebookReels = todayStats.facebookReels,
            totalThisWeek = totalWeek,
            allTimeBlocked = prefs[Keys.ALL_TIME_BLOCKED] ?: 0,
            currentStreakDays = activeStreak,
            bestStreakDays = prefs[Keys.BEST_STREAK_DAYS] ?: 0,
            last7Days = last7
        )
    }

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.lockInDataStore.edit { prefs ->
            prefs[Keys.MASTER_ENABLED] = enabled
        }
    }

    suspend fun setAppEnabled(app: SupportedApp, enabled: Boolean) {
        context.lockInDataStore.edit { prefs ->
            when (app) {
                SupportedApp.YOUTUBE -> prefs[Keys.YOUTUBE_ENABLED] = enabled
                SupportedApp.INSTAGRAM -> prefs[Keys.INSTAGRAM_ENABLED] = enabled
                SupportedApp.FACEBOOK -> prefs[Keys.FACEBOOK_ENABLED] = enabled
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.lockInDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setThemeOption(option: AppThemeOption) {
        context.lockInDataStore.edit { prefs ->
            prefs[Keys.THEME_OPTION] = option.name
        }
    }

    suspend fun recordBlockedAttempt(app: SupportedApp) {
        val today = LocalDate.now()
        val todayKey = today.toString()
        context.lockInDataStore.edit { prefs ->
            val key = when (app) {
                SupportedApp.YOUTUBE -> Keys.dailyYtKey(todayKey)
                SupportedApp.INSTAGRAM -> Keys.dailyIgKey(todayKey)
                SupportedApp.FACEBOOK -> Keys.dailyFbKey(todayKey)
            }
            prefs[key] = (prefs[key] ?: 0) + 1
            prefs[Keys.ALL_TIME_BLOCKED] = (prefs[Keys.ALL_TIME_BLOCKED] ?: 0) + 1
            updateStreakLocked(prefs, today)
        }
    }

    suspend fun syncDailyStreak(isProtectionActive: Boolean) {
        if (!isProtectionActive) return
        val today = LocalDate.now()
        context.lockInDataStore.edit { prefs ->
            updateStreakLocked(prefs, today)
        }
    }

    suspend fun resetStatistics() {
        context.lockInDataStore.edit { prefs ->
            val master = prefs[Keys.MASTER_ENABLED] ?: true
            val yt = prefs[Keys.YOUTUBE_ENABLED] ?: true
            val ig = prefs[Keys.INSTAGRAM_ENABLED] ?: true
            val fb = prefs[Keys.FACEBOOK_ENABLED] ?: true
            val onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: false
            val theme = prefs[Keys.THEME_OPTION] ?: AppThemeOption.OBSIDIAN_DARK.name

            prefs.clear()

            prefs[Keys.MASTER_ENABLED] = master
            prefs[Keys.YOUTUBE_ENABLED] = yt
            prefs[Keys.INSTAGRAM_ENABLED] = ig
            prefs[Keys.FACEBOOK_ENABLED] = fb
            prefs[Keys.ONBOARDING_COMPLETED] = onboarded
            prefs[Keys.THEME_OPTION] = theme
        }
    }

    private fun updateStreakLocked(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        today: LocalDate
    ) {
        val lastDate = prefs[Keys.LAST_STREAK_DATE]?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val current = prefs[Keys.CURRENT_STREAK_DAYS] ?: 0
        val newStreak = when {
            lastDate == today -> maxOf(current, 1)
            lastDate == today.minusDays(1) -> current + 1
            else -> 1
        }
        val best = maxOf(prefs[Keys.BEST_STREAK_DAYS] ?: 0, newStreak)
        prefs[Keys.CURRENT_STREAK_DAYS] = newStreak
        prefs[Keys.BEST_STREAK_DAYS] = best
        prefs[Keys.LAST_STREAK_DATE] = today.toString()
    }
}

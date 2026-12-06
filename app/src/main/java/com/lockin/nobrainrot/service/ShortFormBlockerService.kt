package com.lockin.nobrainrot.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.lockin.nobrainrot.LockInApplication
import com.lockin.nobrainrot.MainActivity
import com.lockin.nobrainrot.data.model.LockInSettings
import com.lockin.nobrainrot.data.model.LockInStats
import com.lockin.nobrainrot.data.model.SupportedApp
import com.lockin.nobrainrot.data.repository.LockInRepository
import com.lockin.nobrainrot.detector.DetectionResult
import com.lockin.nobrainrot.detector.ShortFormDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ShortFormBlockerService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var repository: LockInRepository
    private lateinit var overlayManager: OverlayShieldManager

    private var currentSettings = LockInSettings()
    private var currentStats = LockInStats()
    private var currentForegroundApp: SupportedApp? = null

    private var scheduledCheckRunnable: Runnable? = null
    private var lastInspectMs: Long = 0L
    private var lastFullScreenTriggerMs: Long = 0L
    private var lastInlineCountMs: Long = 0L
    private var lastUserGoBackMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = (application as LockInApplication).repository
        overlayManager = OverlayShieldManager(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isServiceConnected.value = true
        activeInstance = this

        serviceScope.launch {
            repository.settingsFlow.collect { settings ->
                currentSettings = settings
                if (!settings.masterEnabled) {
                    overlayManager.clearAll()
                }
            }
        }

        serviceScope.launch {
            repository.statsFlow.collect { stats ->
                currentStats = stats
            }
        }

        serviceScope.launch {
            repository.syncDailyStreak(isProtectionActive = currentSettings.masterEnabled)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString()
        val app = SupportedApp.fromPackageName(packageName)

        if (app == null) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                packageName != applicationContext.packageName
            ) {
                currentForegroundApp = null
                overlayManager.clearAll()
            }
            return
        }

        currentForegroundApp = app

        if (!currentSettings.isAppBlockingActive(app)) {
            overlayManager.clearAll()
            return
        }

        if (overlayManager.isFullScreenShowing) {
            return
        }

        val now = SystemClock.elapsedRealtime()
        val elapsed = now - lastInspectMs

        // Throttle (never debounce-starve) so active video playback or continuous scrolling
        // is always inspected at least once every THROTTLE_INTERVAL_MS.
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || elapsed >= THROTTLE_INTERVAL_MS) {
            scheduledCheckRunnable?.let { mainHandler.removeCallbacks(it) }
            scheduledCheckRunnable = null
            inspectActiveWindow(app)
        } else if (scheduledCheckRunnable == null) {
            val delay = (THROTTLE_INTERVAL_MS - elapsed).coerceAtLeast(16L)
            val runnable = Runnable {
                scheduledCheckRunnable = null
                currentForegroundApp?.let { activeApp ->
                    inspectActiveWindow(activeApp)
                }
            }
            scheduledCheckRunnable = runnable
            mainHandler.postDelayed(runnable, delay)
        }
    }

    private fun inspectActiveWindow(app: SupportedApp) {
        lastInspectMs = SystemClock.elapsedRealtime()

        if (!currentSettings.isAppBlockingActive(app)) {
            overlayManager.clearAll()
            return
        }

        val root = rootInActiveWindow ?: return
        val snapshot = try {
            AccessibilityNodeMapper.toSnapshot(root)
        } finally {
            AccessibilityNodeMapper.recycleCompat(root)
        }

        val metrics = resources.displayMetrics
        val result = ShortFormDetector.detect(
            app = app,
            root = snapshot,
            screenWidth = metrics.widthPixels,
            screenHeight = metrics.heightPixels
        )

        val now = SystemClock.elapsedRealtime()

        when (result) {
            is DetectionResult.None -> {
                overlayManager.clearInlineShields()
            }

            is DetectionResult.InlineShortFormRegions -> {
                overlayManager.showInlineShields(app, result.regions)
                if (now - lastInlineCountMs > INLINE_COUNT_COOLDOWN_MS) {
                    lastInlineCountMs = now
                    serviceScope.launch {
                        repository.recordBlockedAttempt(app)
                    }
                }
            }

            is DetectionResult.FullScreenShortForm -> {
                overlayManager.clearInlineShields()
                if (now - lastUserGoBackMs < GO_BACK_SETTLE_MS) {
                    return
                }
                if (now - lastFullScreenTriggerMs < FULLSCREEN_TRIGGER_COOLDOWN_MS) {
                    return
                }
                lastFullScreenTriggerMs = now

                val projectedToday = currentStats.totalBlockedToday + 1
                val projectedStreak = currentStats.currentStreakDays.coerceAtLeast(1)

                serviceScope.launch {
                    repository.recordBlockedAttempt(app)
                }

                // Exit the Shorts/Reels player behind the shield AND show an immediate
                // TYPE_ACCESSIBILITY_OVERLAY blocker that works across all Android/OEM BAL policies.
                performGlobalAction(GLOBAL_ACTION_BACK)
                overlayManager.showFullScreenBlocker(
                    app = app,
                    blockedToday = projectedToday,
                    streakDays = projectedStreak,
                    onGoBack = {
                        lastUserGoBackMs = SystemClock.elapsedRealtime()
                        overlayManager.dismissFullScreenBlocker()
                    },
                    onReturnToStudying = {
                        lastUserGoBackMs = SystemClock.elapsedRealtime()
                        overlayManager.dismissFullScreenBlocker()
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    },
                    onOpenSettings = {
                        lastUserGoBackMs = SystemClock.elapsedRealtime()
                        overlayManager.dismissFullScreenBlocker()
                        openLockInSettings()
                    }
                )
            }
        }
    }

    private fun openLockInSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_SETTINGS)
        }
        runCatching { startActivity(intent) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlayManager.clearInlineShields()
    }

    override fun onInterrupt() {
        overlayManager.clearAll()
    }

    override fun onDestroy() {
        scheduledCheckRunnable?.let { mainHandler.removeCallbacks(it) }
        overlayManager.clearAll()
        _isServiceConnected.value = false
        if (activeInstance === this) {
            activeInstance = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val THROTTLE_INTERVAL_MS = 100L
        private const val FULLSCREEN_TRIGGER_COOLDOWN_MS = 1200L
        private const val GO_BACK_SETTLE_MS = 1500L
        private const val INLINE_COUNT_COOLDOWN_MS = 15000L

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        @Volatile
        private var activeInstance: ShortFormBlockerService? = null

        fun notifyUserChoseGoBack() {
            activeInstance?.let { service ->
                service.lastUserGoBackMs = SystemClock.elapsedRealtime()
                service.overlayManager.dismissFullScreenBlocker()
            }
        }
    }
}

package com.lockin.nobrainrot.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lockin.nobrainrot.LockInApplication
import com.lockin.nobrainrot.data.model.AppThemeOption
import com.lockin.nobrainrot.data.model.BlockingStatus
import com.lockin.nobrainrot.data.model.LockInSettings
import com.lockin.nobrainrot.data.model.LockInStats
import com.lockin.nobrainrot.data.model.SupportedApp
import com.lockin.nobrainrot.service.AccessibilityPermissionHelper
import com.lockin.nobrainrot.service.ShortFormBlockerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LockInUiState(
    val isLoaded: Boolean = false,
    val settings: LockInSettings = LockInSettings(),
    val stats: LockInStats = LockInStats(),
    val isAccessibilityEnabled: Boolean = false,
    val isServiceConnected: Boolean = false,
    val installedApps: Map<SupportedApp, Boolean> = emptyMap()
) {
    val blockingStatus: BlockingStatus
        get() = when {
            !isAccessibilityEnabled -> BlockingStatus.PERMISSION_REQUIRED
            !settings.masterEnabled -> BlockingStatus.PAUSED
            else -> BlockingStatus.ACTIVE
        }
}

class LockInViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as LockInApplication).repository

    private val accessibilitySettingFlow = MutableStateFlow(
        AccessibilityPermissionHelper.isAccessibilityServiceEnabled(application)
    )
    private val installedAppsFlow = MutableStateFlow(readInstalledApps(application))

    val uiState: StateFlow<LockInUiState> = combine(
        repository.settingsFlow,
        repository.statsFlow,
        accessibilitySettingFlow,
        ShortFormBlockerService.isServiceConnected,
        installedAppsFlow
    ) { settings, stats, accessibilityEnabled, serviceConnected, installed ->
        LockInUiState(
            isLoaded = true,
            settings = settings,
            stats = stats,
            isAccessibilityEnabled = accessibilityEnabled || serviceConnected,
            isServiceConnected = serviceConnected,
            installedApps = installed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LockInUiState()
    )

    fun refreshSystemStatus() {
        val context = getApplication<Application>()
        val enabled = AccessibilityPermissionHelper.isAccessibilityServiceEnabled(context)
        accessibilitySettingFlow.value = enabled
        installedAppsFlow.value = readInstalledApps(context)

        viewModelScope.launch {
            val active = enabled && uiState.value.settings.masterEnabled
            repository.syncDailyStreak(isProtectionActive = active)
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMasterEnabled(enabled)
        }
    }

    fun setAppEnabled(app: SupportedApp, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAppEnabled(app, enabled)
        }
    }

    fun setThemeOption(option: AppThemeOption) {
        viewModelScope.launch {
            repository.setThemeOption(option)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(false)
        }
    }

    fun resetStatistics() {
        viewModelScope.launch {
            repository.resetStatistics()
        }
    }

    fun openAccessibilitySettings() {
        AccessibilityPermissionHelper.openAccessibilitySettings(getApplication())
    }

    private fun readInstalledApps(context: Application): Map<SupportedApp, Boolean> =
        SupportedApp.entries.associateWith { app ->
            AccessibilityPermissionHelper.isAppInstalled(context, app)
        }
}

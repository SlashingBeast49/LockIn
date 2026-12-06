package com.lockin.nobrainrot

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockin.nobrainrot.ui.LockInViewModel
import com.lockin.nobrainrot.ui.screens.DashboardScreen
import com.lockin.nobrainrot.ui.screens.OnboardingScreen
import com.lockin.nobrainrot.ui.screens.SettingsScreen
import com.lockin.nobrainrot.ui.screens.StatisticsScreen
import com.lockin.nobrainrot.ui.theme.LocalLockInPalette
import com.lockin.nobrainrot.ui.theme.LockInTheme

enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Dashboard),
    STATISTICS("statistics", "Stats", Icons.Rounded.BarChart),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: LockInViewModel by viewModels()
    private val requestedTabState = mutableStateOf<MainTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeTabIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshSystemStatus()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LockInTheme(themeOption = uiState.settings.themeOption) {
                if (!uiState.isLoaded) {
                    Box(modifier = Modifier.fillMaxSize())
                } else if (!uiState.settings.onboardingCompleted) {
                    OnboardingScreen(
                        uiState = uiState,
                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                        onFinishOnboarding = viewModel::completeOnboarding
                    )
                } else {
                    var selectedTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
                    requestedTabState.value?.let { pendingTab ->
                        selectedTab = pendingTab
                        requestedTabState.value = null
                    }

                    MainScaffold(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        content = { innerModifier ->
                            when (selectedTab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onToggleMaster = viewModel::setMasterEnabled,
                                    onToggleApp = viewModel::setAppEnabled,
                                    onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                    modifier = innerModifier
                                )

                                MainTab.STATISTICS -> StatisticsScreen(
                                    uiState = uiState,
                                    onResetStats = viewModel::resetStatistics,
                                    modifier = innerModifier
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onToggleMaster = viewModel::setMasterEnabled,
                                    onToggleApp = viewModel::setAppEnabled,
                                    onSelectTheme = viewModel::setThemeOption,
                                    onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                    onReopenOnboarding = viewModel::reopenOnboarding,
                                    onResetStats = viewModel::resetStatistics,
                                    modifier = innerModifier
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeTabIntent(intent)
    }

    private fun consumeTabIntent(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_OPEN_TAB) == TAB_SETTINGS) {
            requestedTabState.value = MainTab.SETTINGS
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_SETTINGS = "settings"
    }
}

@Composable
private fun MainScaffold(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val palette = LocalLockInPalette.current
    Scaffold(
        containerColor = palette.background,
        bottomBar = {
            NavigationBar(containerColor = palette.surface) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = palette.blueAccent,
                            selectedTextColor = palette.blueAccent,
                            indicatorColor = palette.purpleSoft,
                            unselectedIconColor = palette.textSecondary,
                            unselectedTextColor = palette.textSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        content(Modifier.padding(innerPadding))
    }
}

package com.lockin.nobrainrot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lockin.nobrainrot.BuildConfig
import com.lockin.nobrainrot.data.model.AppThemeOption
import com.lockin.nobrainrot.data.model.SupportedApp
import com.lockin.nobrainrot.ui.LockInUiState
import com.lockin.nobrainrot.ui.theme.LocalLockInPalette

@Composable
fun SettingsScreen(
    uiState: LockInUiState,
    onToggleMaster: (Boolean) -> Unit,
    onToggleApp: (SupportedApp, Boolean) -> Unit,
    onSelectTheme: (AppThemeOption) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLockInPalette.current
    val settings = uiState.settings

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary
            )
            Text(
                text = "Blocking controls, appearance, privacy & diagnostics",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        // Blocking switches
        item {
            SettingsSectionCard(title = "Blocking Switches") {
                SwitchSettingRow(
                    title = "Master Blocking",
                    subtitle = "Enable or pause all short-form blocking",
                    checked = settings.masterEnabled,
                    onCheckedChange = onToggleMaster
                )
                SupportedApp.entries.forEach { app ->
                    val checked = when (app) {
                        SupportedApp.YOUTUBE -> settings.youtubeEnabled
                        SupportedApp.INSTAGRAM -> settings.instagramEnabled
                        SupportedApp.FACEBOOK -> settings.facebookEnabled
                    }
                    SwitchSettingRow(
                        title = "${app.displayName} (${app.shortFormLabel})",
                        subtitle = app.allowedSummary,
                        checked = checked,
                        onCheckedChange = { onToggleApp(app, it) }
                    )
                }
            }
        }

        // Accessibility Service Status
        item {
            SettingsSectionCard(title = "Accessibility Service") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.isAccessibilityEnabled) "Service Active" else "Service Disabled",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.isAccessibilityEnabled) palette.successGreen else palette.warningAmber
                        )
                        Text(
                            text = "Scoped strictly to YouTube, Instagram, and Facebook",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenAccessibilitySettings,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.blueAccent,
                        contentColor = Color(0xFF04131E)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Android Accessibility Settings")
                }
            }
        }

        // Theme selection
        item {
            SettingsSectionCard(title = "Theme") {
                AppThemeOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTheme(option) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.themeOption == option,
                            onClick = { onSelectTheme(option) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.purpleAccent,
                                unselectedColor = palette.textSecondary
                            )
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Data & Onboarding
        item {
            SettingsSectionCard(title = "Setup & Data") {
                OutlinedButton(
                    onClick = onReopenOnboarding,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View Setup & Permission Guide", color = palette.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.dangerRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Statistics", color = palette.dangerRed)
                }
            }
        }

        // Privacy, About & Version Info
        item {
            SettingsSectionCard(title = "Privacy & About") {
                ActionLinkRow(
                    title = "Privacy Policy",
                    subtitle = "No ads, no analytics, no internet permission, local-only storage",
                    onClick = { showPrivacyDialog = true }
                )
                ActionLinkRow(
                    title = "About & Known Limitations",
                    subtitle = "LOCK IN – NO BRAIN ROT • v${BuildConfig.VERSION_NAME}",
                    onClick = { showAboutDialog = true }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Package: ${BuildConfig.APPLICATION_ID} • Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Privacy Policy", color = palette.textPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = """
LOCK IN – NO BRAIN ROT is built with a strict local-only privacy architecture:

1. AccessibilityService Disclosure
Android AccessibilityService is used solely to detect short-form video user interface elements (YouTube Shorts, Instagram Reels, Facebook Reels) while you are inside those three apps.

2. What We Never Do
• We never collect passwords, keystrokes, private messages, or personal files.
• We never record your screen or upload window contents.
• We do not include advertising SDKs, analytics trackers, or external servers.
• The app does not request Android INTERNET permission.

3. Local Storage
Your preferences, blocked attempt counters, and daily streaks are stored locally on your device using Android DataStore and can be cleared anytime via "Reset Statistics" or by uninstalling the app.
                        """.trimIndent(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = palette.blueAccent)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("About & Platform Limitations", color = palette.textPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = """
LOCK IN – NO BRAIN ROT
"Less scrolling. More solving. More living."
Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})

Known Platform Limitations:
• Short-form detection relies on accessibility view hierarchy exposed by YouTube, Instagram, and Facebook. If a third-party app update changes view IDs or omits labels, Lock In fails safely rather than blocking normal videos, lectures, or messages.
• Embedded Reels/Shorts inside external web browsers or third-party wrapper apps are outside the three monitored official app packages.
• Estimated time saved is an approximation (~45 seconds per blocked attempt).
• Google Play Protect performs its own independent security checks on Android devices.
                        """.trimIndent(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = palette.blueAccent)
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Reset Statistics?", color = palette.textPrimary) },
            text = {
                Text(
                    "All daily/weekly counters and streaks will be cleared.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetStats()
                    }
                ) {
                    Text("Reset", color = palette.dangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = palette.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalLockInPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.purpleAccent
            )
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLockInPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.purpleAccent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceElevated
            )
        )
    }
}

@Composable
private fun ActionLinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalLockInPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
    }
}

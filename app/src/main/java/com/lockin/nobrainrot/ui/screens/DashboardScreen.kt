package com.lockin.nobrainrot.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lockin.nobrainrot.data.model.BlockingStatus
import com.lockin.nobrainrot.data.model.SupportedApp
import com.lockin.nobrainrot.ui.LockInUiState
import com.lockin.nobrainrot.ui.theme.LocalLockInPalette

@Composable
fun DashboardScreen(
    uiState: LockInUiState,
    onToggleMaster: (Boolean) -> Unit,
    onToggleApp: (SupportedApp, Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLockInPalette.current
    val stats = uiState.stats
    val settings = uiState.settings

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LOCK IN – NO BRAIN ROT",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Less scrolling. More solving. More living.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.blueAccent
                    )
                }
                StatusBadge(status = uiState.blockingStatus)
            }
        }

        // Permission callout if AccessibilityService is disabled
        if (!uiState.isAccessibilityEnabled) {
            item {
                PermissionWarningCard(
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings
                )
            }
        }

        // Master Blocking Toggle Hero Card
        item {
            MasterToggleCard(
                masterEnabled = settings.masterEnabled,
                blockingStatus = uiState.blockingStatus,
                onToggle = onToggleMaster
            )
        }

        // Metrics Section Title
        item {
            Text(
                text = "Focus Telemetry",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 2x3 Metric Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Shorts Blocked Today",
                        value = stats.shortsBlockedToday.toString(),
                        subtitle = "YouTube Shorts",
                        icon = Icons.Rounded.PlayCircle,
                        accent = palette.purpleAccent,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Reels Blocked Today",
                        value = stats.reelsBlockedToday.toString(),
                        subtitle = "IG + FB Reels",
                        icon = Icons.Rounded.Shield,
                        accent = palette.blueAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Blocked This Week",
                        value = stats.totalThisWeek.toString(),
                        subtitle = "7-day total",
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accent = palette.blueAccent,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Daily Lock-In Streak",
                        value = "${stats.currentStreakDays}d",
                        subtitle = "Best: ${stats.bestStreakDays}d",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = palette.warningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Est. Time Saved",
                        value = "~${stats.estimatedMinutesSavedToday}m",
                        subtitle = "Estimate (~45s / block)",
                        icon = Icons.Rounded.Schedule,
                        accent = palette.successGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Service Status",
                        value = when (uiState.blockingStatus) {
                            BlockingStatus.ACTIVE -> "Active"
                            BlockingStatus.PAUSED -> "Paused"
                            BlockingStatus.PERMISSION_REQUIRED -> "Setup"
                        },
                        subtitle = if (uiState.isAccessibilityEnabled) {
                            "Accessibility On"
                        } else {
                            "Permission Off"
                        },
                        icon = Icons.Rounded.Bolt,
                        accent = when (uiState.blockingStatus) {
                            BlockingStatus.ACTIVE -> palette.successGreen
                            BlockingStatus.PAUSED -> palette.warningAmber
                            BlockingStatus.PERMISSION_REQUIRED -> palette.dangerRed
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Per-App Blocking Toggles
        item {
            Text(
                text = "App Controls",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(SupportedApp.entries.size) { index ->
            val app = SupportedApp.entries[index]
            val enabled = when (app) {
                SupportedApp.YOUTUBE -> settings.youtubeEnabled
                SupportedApp.INSTAGRAM -> settings.instagramEnabled
                SupportedApp.FACEBOOK -> settings.facebookEnabled
            }
            val todayCount = when (app) {
                SupportedApp.YOUTUBE -> stats.todayYoutubeShorts
                SupportedApp.INSTAGRAM -> stats.todayInstagramReels
                SupportedApp.FACEBOOK -> stats.todayFacebookReels
            }
            val installed = uiState.installedApps[app] == true

            AppControlCard(
                app = app,
                enabled = enabled,
                masterEnabled = settings.masterEnabled,
                todayBlocked = todayCount,
                isInstalled = installed,
                onToggle = { onToggleApp(app, it) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatusBadge(status: BlockingStatus) {
    val palette = LocalLockInPalette.current
    val (label, color) = when (status) {
        BlockingStatus.ACTIVE -> "Protected" to palette.successGreen
        BlockingStatus.PAUSED -> "Paused" to palette.warningAmber
        BlockingStatus.PERMISSION_REQUIRED -> "Setup Needed" to palette.dangerRed
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = color
            )
        }
    }
}

@Composable
private fun PermissionWarningCard(onOpenAccessibilitySettings: () -> Unit) {
    val palette = LocalLockInPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.warningAmber.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    tint = palette.warningAmber
                )
                Text(
                    text = "Accessibility Permission Required",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant Accessibility access so Lock In can detect Shorts and Reels inside YouTube, Instagram, and Facebook. Only those 3 apps are monitored.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenAccessibilitySettings,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.blueAccent,
                    contentColor = Color(0xFF04131E)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enable in Accessibility Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MasterToggleCard(
    masterEnabled: Boolean,
    blockingStatus: BlockingStatus,
    onToggle: (Boolean) -> Unit
) {
    val palette = LocalLockInPalette.current
    val borderBrush = if (masterEnabled) {
        Brush.linearGradient(listOf(palette.purpleAccent, palette.blueAccent))
    } else {
        Brush.linearGradient(listOf(palette.cardBorder, palette.cardBorder))
    }

    val statusText = when (blockingStatus) {
        BlockingStatus.ACTIVE -> "Shorts & Reels shielding is active"
        BlockingStatus.PAUSED -> "Master shield is paused"
        BlockingStatus.PERMISSION_REQUIRED -> "Waiting for Accessibility permission"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.5.dp, borderBrush),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (masterEnabled) {
                                Brush.linearGradient(listOf(palette.purpleAccent, palette.blueAccent))
                            } else {
                                Brush.linearGradient(listOf(palette.cardBorder, palette.cardBorder))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (masterEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.PauseCircle,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Column {
                    Text(
                        text = "Master Focus Shield",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            Switch(
                checked = masterEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.purpleAccent,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surface
                )
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalLockInPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun AppControlCard(
    app: SupportedApp,
    enabled: Boolean,
    masterEnabled: Boolean,
    todayBlocked: Int,
    isInstalled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val palette = LocalLockInPalette.current
    val borderColor by animateColorAsState(
        targetValue = if (enabled && masterEnabled) {
            palette.purpleAccent.copy(alpha = 0.55f)
        } else {
            palette.cardBorder
        },
        label = "app_card_border"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.surfaceElevated
                    ) {
                        Text(
                            text = if (isInstalled) "Installed" else "Not Detected",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isInstalled) palette.blueAccent else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "Blocks ${app.shortFormLabel} • Today: $todayBlocked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.purpleAccent
                )
                Text(
                    text = "Allowed: ${app.allowedSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.blueAccent,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surfaceElevated
                )
            )
        }
    }
}

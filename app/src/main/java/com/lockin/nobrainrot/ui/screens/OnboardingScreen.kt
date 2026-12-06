package com.lockin.nobrainrot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayLesson
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lockin.nobrainrot.data.model.SupportedApp
import com.lockin.nobrainrot.ui.LockInUiState
import com.lockin.nobrainrot.ui.theme.LocalLockInPalette
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    uiState: LockInUiState,
    onOpenAccessibilitySettings: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val palette = LocalLockInPalette.current
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top bar with Skip option
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LOCK IN",
                style = MaterialTheme.typography.titleMedium,
                color = palette.purpleAccent
            )
            if (pagerState.currentPage < 3) {
                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(3) } }) {
                    Text("Skip to Setup", color = palette.textSecondary)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> OnboardingIntroPage()
                1 -> OnboardingAppsPage()
                2 -> OnboardingPrivacyPage()
                3 -> OnboardingPermissionPage(
                    isAccessibilityEnabled = uiState.isAccessibilityEnabled,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings
                )
            }
        }

        // Page indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (active) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) palette.purpleAccent else palette.cardBorder)
                )
            }
        }

        // Bottom controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pagerState.currentPage > 0) {
                OutlinedButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Back", color = palette.textPrimary)
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < 3) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinishOnboarding()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.purpleAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(if (pagerState.currentPage > 0) 1.6f else 1f)
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        pagerState.currentPage < 3 -> "Continue"
                        uiState.isAccessibilityEnabled -> "Start Locking In"
                        else -> "Continue to Dashboard"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun OnboardingIntroPage() {
    val palette = LocalLockInPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(listOf(palette.purpleAccent, palette.blueAccent))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = "LOCK IN – NO BRAIN ROT",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.textPrimary
        )
        Text(
            text = "Less scrolling. More solving. More living.",
            style = MaterialTheme.typography.titleMedium,
            color = palette.blueAccent
        )
        Text(
            text = "Short-form loops are built to hijack your focus. Lock In selectively blocks YouTube Shorts, Instagram Reels, and Facebook Reels while keeping your study lectures, normal videos, posts, and messages open.",
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary
        )

        InfoBulletCard(
            icon = Icons.Rounded.PlayLesson,
            title = "Never blocks entire apps",
            body = "Watch JEE lectures, PW classes, Physics, Chemistry & Maths tutorials, podcasts, and regular videos without interruption — even short regular videos."
        )
        InfoBulletCard(
            icon = Icons.Rounded.Shield,
            title = "Selective short-form shield",
            body = "Detects platform-specific Shorts and Reels UI elements and stops endless vertical scrolling before it eats your study block."
        )
    }
}

@Composable
private fun OnboardingAppsPage() {
    val palette = LocalLockInPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Supported Platforms",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )
        Text(
            text = "Toggle each app independently anytime. If a third-party app update obscures UI labels, Lock In fails safely instead of blocking normal content.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )

        SupportedApp.entries.forEach { app ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Blocked: ${app.blockedSummary}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.purpleAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Allowed: ${app.allowedSummary}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.successGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPrivacyPage() {
    val palette = LocalLockInPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Why Accessibility Is Needed",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )
        Text(
            text = "Android does not expose another app's navigation state directly. Android AccessibilityService allows Lock In to detect when a Shorts or Reels UI appears inside YouTube, Instagram, or Facebook.",
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary
        )

        InfoBulletCard(
            icon = Icons.Rounded.PrivacyTip,
            title = "Strict Privacy Boundaries",
            body = "The service is scoped exclusively to YouTube, Instagram, and Facebook. It never inspects banking apps, keyboards, passwords, private messages, or other apps."
        )
        InfoBulletCard(
            icon = Icons.Rounded.Lock,
            title = "100% On-Device & Offline",
            body = "Lock In does not request Internet permission, has zero ads or analytics SDKs, never records your screen, and stores all settings and counters locally on your phone."
        )
    }
}

@Composable
private fun OnboardingPermissionPage(
    isAccessibilityEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit
) {
    val palette = LocalLockInPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Enable Protection",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )
        Text(
            text = "You are always in control. Lock In will never enable services secretly, and you can disable blocking anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )

        // Actual live permission status card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isAccessibilityEnabled) palette.blueSoft else palette.surface,
            border = BorderStroke(
                1.dp,
                if (isAccessibilityEnabled) palette.successGreen else palette.warningAmber
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isAccessibilityEnabled) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.AccessibilityNew
                    },
                    contentDescription = null,
                    tint = if (isAccessibilityEnabled) palette.successGreen else palette.warningAmber,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAccessibilityEnabled) {
                            "Accessibility Service Enabled"
                        } else {
                            "Accessibility Permission Required"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isAccessibilityEnabled) {
                            "Lock In is ready to guard your focus."
                        } else {
                            "Tap below, choose 'Lock In – Short-Form Blocker', and switch it On."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }

        Button(
            onClick = onOpenAccessibilitySettings,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.blueAccent,
                contentColor = Color(0xFF04131E)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = if (isAccessibilityEnabled) "Review Accessibility Settings" else "Open Accessibility Settings",
                fontWeight = FontWeight.Bold
            )
        }

        InfoBulletCard(
            icon = Icons.Rounded.Settings,
            title = "How to disable blocking later",
            body = "Open Lock In → Settings (or Dashboard) to pause the master switch or disable YouTube, Instagram, or Facebook individually. You can also turn off the service in Android Accessibility Settings anytime."
        )
    }
}

@Composable
private fun InfoBulletCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val palette = LocalLockInPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.blueAccent,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }
    }
}

package com.lockin.nobrainrot.ui.blocking

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockin.nobrainrot.LockInApplication
import com.lockin.nobrainrot.MainActivity
import com.lockin.nobrainrot.service.ShortFormBlockerService
import com.lockin.nobrainrot.ui.theme.LocalLockInPalette
import com.lockin.nobrainrot.ui.theme.LockInTheme

class BlockingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Short-Form"
        val shortFormLabel = intent.getStringExtra(EXTRA_SHORT_FORM_LABEL) ?: "Video"

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handleGoBack()
                }
            }
        )

        val repository = (application as LockInApplication).repository

        setContent {
            val settings by repository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.lockin.nobrainrot.data.model.LockInSettings()
            )
            val stats by repository.statsFlow.collectAsStateWithLifecycle(
                initialValue = com.lockin.nobrainrot.data.model.LockInStats()
            )

            LockInTheme(themeOption = settings.themeOption) {
                BlockingScreen(
                    blockedSourceLabel = "$appName $shortFormLabel Blocked",
                    blockedToday = stats.totalBlockedToday,
                    streakDays = stats.currentStreakDays,
                    onGoBack = ::handleGoBack,
                    onReturnToStudying = ::handleReturnToStudying,
                    onOpenSettings = ::handleOpenSettings
                )
            }
        }
    }

    private fun handleGoBack() {
        ShortFormBlockerService.notifyUserChoseGoBack()
        finish()
    }

    private fun handleReturnToStudying() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun handleOpenSettings() {
        val settingsIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_SETTINGS)
        }
        startActivity(settingsIntent)
        finish()
    }

    companion object {
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_SHORT_FORM_LABEL = "extra_short_form_label"
    }
}

private val MOTIVATIONAL_QUOTES = listOf(
    "\"Discipline is choosing between what you want now and what you want most.\"",
    "\"Every problem you solve today compounds into confidence on exam day.\"",
    "\"Algorithms are engineered to steal your hours. Own your attention.\"",
    "\"Greatness is built in quiet, unglamorous study blocks — not 30-second loops.\"",
    "\"Your future self is watching what you do with the next 15 minutes.\"",
    "\"Hard concepts become easy when you give them uninterrupted focus.\"",
    "\"Do not trade long-term mastery for cheap dopamine.\"",
    "\"Less scrolling. More solving. More living.\""
)

@Composable
private fun BlockingScreen(
    blockedSourceLabel: String,
    blockedToday: Int,
    streakDays: Int,
    onGoBack: () -> Unit,
    onReturnToStudying: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalLockInPalette.current
    val quote = remember { MOTIVATIONAL_QUOTES.random() }

    val pulseTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        Color(0xFF0E1020),
                        palette.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top source badge
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.purpleSoft,
                border = BorderStroke(1.dp, palette.purpleAccent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.blueAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = blockedSourceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                }
            }

            // Center callout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.purpleAccent.copy(alpha = 0.35f * pulseAlpha),
                                    palette.blueAccent.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                listOf(palette.purpleAccent, palette.blueAccent)
                            ),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked In",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "STOP SCROLLING.\nSTART BUILDING YOUR FUTURE.",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Those 30 seconds won't get you closer to your dreams. Get back to work.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Motivational quote card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = quote,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium
                            ),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Blocked today: $blockedToday",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.blueAccent
                            )
                            Text(
                                text = "•",
                                color = palette.textSecondary
                            )
                            Text(
                                text = "Streak: ${streakDays.coerceAtLeast(1)}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.purpleAccent
                            )
                        }
                    }
                }
            }

            // Bottom action buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onReturnToStudying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.purpleAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        text = "Return to Studying",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedButton(
                    onClick = onGoBack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.blueAccent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.blueAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Go Back",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.alpha(0.85f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Disable Blocking (only through settings)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

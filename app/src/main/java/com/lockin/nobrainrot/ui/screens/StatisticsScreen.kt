package com.lockin.nobrainrot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lockin.nobrainrot.data.model.DailyBlockStats
import com.lockin.nobrainrot.ui.LockInUiState
import com.lockin.nobrainrot.ui.theme.LocalLockInPalette

@Composable
fun StatisticsScreen(
    uiState: LockInUiState,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLockInPalette.current
    val stats = uiState.stats
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary
            )
            Text(
                text = "Stored locally on your device across restarts",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Last 7 Days Blocked Attempts",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    WeeklyBarChart(days = stats.last7Days)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Today's Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    StatRow("YouTube Shorts", "${stats.todayYoutubeShorts} blocked")
                    StatRow("Instagram Reels", "${stats.todayInstagramReels} blocked")
                    StatRow("Facebook Reels", "${stats.todayFacebookReels} blocked")
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cumulative Focus",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    StatRow("Total Blocked This Week", "${stats.totalThisWeek}")
                    StatRow("All-Time Blocked", "${stats.allTimeBlocked}")
                    StatRow("Current Streak", "${stats.currentStreakDays} days")
                    StatRow("Best Streak", "${stats.bestStreakDays} days")
                    StatRow(
                        "Est. Time Saved (All-Time)",
                        "~${stats.estimatedMinutesSavedAllTime} min (Estimate)"
                    )
                    Text(
                        text = "Note: Time saved is an estimate (~45 seconds per blocked Short or Reel detour) and not an exact screen-time measurement.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showResetConfirm = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.dangerRed.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.dangerRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Reset Statistics")
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Reset Statistics?", color = palette.textPrimary) },
            text = {
                Text(
                    "This clears all local block counters and streaks. Your blocking toggles will be preserved.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetStats()
                    }
                ) {
                    Text("Reset", color = palette.dangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = palette.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun WeeklyBarChart(days: List<DailyBlockStats>) {
    val palette = LocalLockInPalette.current
    val maxVal = (days.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Text(
                    text = day.total.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day.total > 0) palette.blueAccent else palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            if (days.isEmpty()) return@Canvas
            val slotWidth = size.width / days.size
            val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
            val maxBarHeight = size.height - 8.dp.toPx()

            days.forEachIndexed { index, day ->
                val ratio = day.total.toFloat() / maxVal.toFloat()
                val barHeight = (maxBarHeight * ratio).coerceAtLeast(
                    if (day.total > 0) 10.dp.toPx() else 4.dp.toPx()
                )
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight

                drawRoundRect(
                    brush = if (day.total > 0) {
                        Brush.verticalGradient(listOf(palette.blueAccent, palette.purpleAccent))
                    } else {
                        Brush.verticalGradient(listOf(palette.cardBorder, palette.cardBorder))
                    },
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Text(
                    text = day.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    val palette = LocalLockInPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
    }
}

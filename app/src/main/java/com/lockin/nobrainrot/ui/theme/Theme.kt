package com.lockin.nobrainrot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lockin.nobrainrot.data.model.AppThemeOption

@Immutable
data class LockInPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val cardBorder: Color,
    val purpleAccent: Color,
    val purpleSoft: Color,
    val blueAccent: Color,
    val blueSoft: Color,
    val successGreen: Color,
    val warningAmber: Color,
    val dangerRed: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val LocalLockInPalette = staticCompositionLocalOf {
    obsidianPalette()
}

private fun obsidianPalette() = LockInPalette(
    background = Color(0xFF090A0F),
    surface = Color(0xFF12141F),
    surfaceElevated = Color(0xFF1A1D2E),
    cardBorder = Color(0xFF262A40),
    purpleAccent = Color(0xFF8B5CF6),
    purpleSoft = Color(0xFF231942),
    blueAccent = Color(0xFF38BDF8),
    blueSoft = Color(0xFF0F2537),
    successGreen = Color(0xFF34D399),
    warningAmber = Color(0xFFFBBF24),
    dangerRed = Color(0xFFF87171),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8)
)

private fun amoledPalette() = obsidianPalette().copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0B0C12),
    surfaceElevated = Color(0xFF131520),
    cardBorder = Color(0xFF222536)
)

private fun midnightIndigoPalette() = obsidianPalette().copy(
    background = Color(0xFF0B0D1A),
    surface = Color(0xFF13172B),
    surfaceElevated = Color(0xFF1C213D),
    cardBorder = Color(0xFF2B3258),
    purpleAccent = Color(0xFFA78BFA),
    blueAccent = Color(0xFF60A5FA)
)

private val LockInTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun LockInTheme(
    themeOption: AppThemeOption = AppThemeOption.OBSIDIAN_DARK,
    content: @Composable () -> Unit
) {
    val palette = when (themeOption) {
        AppThemeOption.OBSIDIAN_DARK -> obsidianPalette()
        AppThemeOption.AMOLED_BLACK -> amoledPalette()
        AppThemeOption.MIDNIGHT_INDIGO -> midnightIndigoPalette()
    }

    val colorScheme = darkColorScheme(
        primary = palette.purpleAccent,
        onPrimary = Color.White,
        secondary = palette.blueAccent,
        onSecondary = Color(0xFF04131E),
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.cardBorder,
        error = palette.dangerRed
    )

    CompositionLocalProvider(LocalLockInPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LockInTypography,
            content = content
        )
    }
}

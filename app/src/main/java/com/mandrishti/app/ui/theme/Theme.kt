package com.mandrishti.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    val Background = Color(0xFF0B0F17)
    val Surface = Color(0xFF131926)
    val SurfaceElevated = Color(0xFF1B2335)
    val SurfaceBorder = Color(0xFF28334A)

    val Teal = Color(0xFF2DD4BF)       // Listening / Wants / Positive
    val TealSoft = Color(0xFF132E32)
    val Violet = Color(0xFFA78BFA)     // Psychology / Mentality
    val VioletSoft = Color(0xFF231D3F)
    val Amber = Color(0xFFFBBF24)      // Thinking / Hesitation
    val AmberSoft = Color(0xFF312611)
    val Coral = Color(0xFFFB7185)      // Avoids / Red Flags / Recording
    val CoralSoft = Color(0xFF351722)
    val Sky = Color(0xFF38BDF8)        // Communication / Info

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val ManDrishtiColorScheme = darkColorScheme(
    primary = AppColors.Teal,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = AppColors.TealSoft,
    onPrimaryContainer = AppColors.Teal,
    secondary = AppColors.Violet,
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = AppColors.VioletSoft,
    onSecondaryContainer = AppColors.Violet,
    tertiary = AppColors.Amber,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceElevated,
    onSurfaceVariant = AppColors.TextSecondary,
    outline = AppColors.SurfaceBorder,
    error = AppColors.Coral,
    errorContainer = AppColors.CoralSoft
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp, color = AppColors.TextPrimary),
    headlineMedium = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp, color = AppColors.TextPrimary),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp, color = AppColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, color = AppColors.TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp, color = AppColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp, color = AppColors.TextSecondary),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp, color = AppColors.TextSecondary),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp, color = AppColors.TextMuted)
)

@Composable
fun ManDrishtiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ManDrishtiColorScheme,
        typography = AppTypography,
        content = content
    )
}

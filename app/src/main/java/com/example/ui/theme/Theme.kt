package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AppThemeMode

private val DeepNavyColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF001C33),
    primaryContainer = Color(0xFF0B3568),
    onPrimaryContainer = LuminousCyan,
    secondary = CobaltPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF102A5C),
    onSecondaryContainer = SkyGlow,
    tertiary = SuccessMint,
    onTertiary = Color(0xFF002118),
    background = NavyCanvas,
    onBackground = NavyTextPrimary,
    surface = NavySurface,
    onSurface = NavyTextPrimary,
    surfaceVariant = NavySurfaceHigh,
    onSurfaceVariant = NavyTextSecondary,
    surfaceContainerLowest = NavyCanvas,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavySurfaceHigh,
    surfaceContainerHigh = NavySurfaceHighest,
    surfaceContainerHighest = Color(0xFF1B3363),
    outline = NavyOutline,
    outlineVariant = NavyOutlineSoft,
    error = ErrorCoral,
    onError = Color(0xFF33000B),
    errorContainer = Color(0xFF4B1020),
    onErrorContainer = Color(0xFFFFD8DF)
)

private val OledMidnightColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF001A30),
    primaryContainer = Color(0xFF09284E),
    onPrimaryContainer = LuminousCyan,
    secondary = CobaltPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0E1F42),
    onSecondaryContainer = SkyGlow,
    tertiary = SuccessMint,
    onTertiary = Color(0xFF002118),
    background = OledCanvas,
    onBackground = NavyTextPrimary,
    surface = OledSurface,
    onSurface = NavyTextPrimary,
    surfaceVariant = OledSurfaceHigh,
    onSurfaceVariant = NavyTextSecondary,
    surfaceContainerLowest = OledCanvas,
    surfaceContainerLow = OledSurface,
    surfaceContainer = OledSurfaceHigh,
    surfaceContainerHigh = OledSurfaceHighest,
    surfaceContainerHighest = Color(0xFF182A4D),
    outline = Color(0xFF193059),
    outlineVariant = Color(0xFF0F1E3A),
    error = ErrorCoral,
    onError = Color(0xFF33000B),
    errorContainer = Color(0xFF470E1C),
    onErrorContainer = Color(0xFFFFD8DF)
)

private val LightIceColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E8FF),
    onPrimaryContainer = Color(0xFF002B66),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF0F5FF),
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFCDE0FF),
    outline = LightOutline,
    outlineVariant = Color(0xFFD6E4FA),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AYAssistantTheme(
    themeMode: AppThemeMode = AppThemeMode.DEEP_NAVY,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.DEEP_NAVY -> DeepNavyColorScheme
        AppThemeMode.OLED_BLACK -> OledMidnightColorScheme
        AppThemeMode.LIGHT_ICE -> LightIceColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}

package com.awn.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF060C0D)
val ObsidianSurface = Color(0xFF0E1A1C)
val ObsidianElevated = Color(0xFF132326)
val TealBorder = Color(0xFF1E3C3F)
val TealAccent = Color(0xFF00D2A8)
val TealGlow = Color(0xFF00F2C3)
val TealMuted = Color(0xFF0A3D36)
val TextPrimary = Color(0xFFECFFF9)
val TextSecondary = Color(0xFF8FB5AE)
val CoralWarn = Color(0xFFFF7A6B)
val AmberInfo = Color(0xFFFFC15A)

private val AwnDarkColorScheme = darkColorScheme(
    primary = TealAccent,
    onPrimary = Color(0xFF03231D),
    primaryContainer = TealMuted,
    onPrimaryContainer = TextPrimary,
    secondary = Color(0xFF4FD8C0),
    onSecondary = Color(0xFF03231D),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    error = CoralWarn,
    outline = TealBorder
)

private val AwnTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextPrimary
    )
)

@Composable
fun AwnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AwnDarkColorScheme,
        typography = AwnTypography,
        content = content
    )
}

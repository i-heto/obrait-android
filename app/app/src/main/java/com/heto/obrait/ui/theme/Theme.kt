package com.heto.obrait.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Obrait is dark-only by design, matching the PWA's #0a0a10 background.
private val Bg = Color(0xFF0A0A10)
private val Surface1 = Color(0xFF14141C)
private val Surface2 = Color(0xFF1C1C26)
private val Accent = Color(0xFF7C5CFF)
private val AccentSoft = Color(0xFF9C82FF)
private val OnDark = Color(0xFFF2F2F7)
private val Muted = Color(0xFF9A9AAE)
private val Danger = Color(0xFFFF5A5A)

val ObraitColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Accent.copy(alpha = 0.22f),
    onPrimaryContainer = AccentSoft,
    secondary = AccentSoft,
    onSecondary = Color.White,
    background = Bg,
    onBackground = OnDark,
    surface = Surface1,
    onSurface = OnDark,
    surfaceVariant = Surface2,
    onSurfaceVariant = Muted,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    outline = Color(0xFF2A2A38),
    error = Danger,
    onError = Color.White,
)

// Arabic-first type. System font keeps Arabic shaping correct on every device.
private val AppType = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun ObraitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ObraitColors, typography = AppType, content = content)
}

package com.xiaomi.vietremote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val XiaomiBlue = Color(0xFF0D84FF)
val XiaomiBlueDark = Color(0xFF3B9EFF)
val CoolCyan = Color(0xFF00B4D8)
val PowerCoral = Color(0xFFFF4D4F)
val WarmAmber = Color(0xFFFF9500)
val MintGreen = Color(0xFF10B981)
val IndigoAccent = Color(0xFF6366F1)

private val LightColors = lightColorScheme(
    primary = XiaomiBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEFF),
    onPrimaryContainer = Color(0xFF00325E),
    secondary = CoolCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F4FB),
    onSecondaryContainer = Color(0xFF003642),
    tertiary = WarmAmber,
    onTertiary = Color.White,
    error = PowerCoral,
    onError = Color.White,
    background = Color(0xFFF3F6FA),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = XiaomiBlueDark,
    onPrimary = Color(0xFF002447),
    primaryContainer = Color(0xFF0E345C),
    onPrimaryContainer = Color(0xFFD2E7FF),
    secondary = Color(0xFF38D3F0),
    onSecondary = Color(0xFF00303B),
    secondaryContainer = Color(0xFF093945),
    onSecondaryContainer = Color(0xFFBDF2FD),
    tertiary = Color(0xFFFFB247),
    onTertiary = Color(0xFF3D2200),
    error = Color(0xFFFF6B6D),
    onError = Color(0xFF4A0809),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF161C26),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF212A38),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun VietRemoteTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}

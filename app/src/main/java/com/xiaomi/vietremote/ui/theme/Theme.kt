package com.xiaomi.vietremote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Flagship HyperOS / Smart Home Pro Palette
val XiaomiBlue = Color(0xFF1A8CFF)
val XiaomiBlueDark = Color(0xFF3DA2FF)
val CoolCyan = Color(0xFF00D2FF)
val DeepArctic = Color(0xFF0077E6)
val PowerCoral = Color(0xFFFF4757)
val WarmAmber = Color(0xFFFF9F1A)
val MintGreen = Color(0xFF00D68F)
val IndigoAccent = Color(0xFF6C63FF)
val RosePink = Color(0xFFFF4D8D)
val VioletGlow = Color(0xFF9B5DE5)

data class ExtendedThemeColors(
    val isDark: Boolean,
    val canvasDeep: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val pillBackground: Color,
    val subtleText: Color
)

private val DarkExtended = ExtendedThemeColors(
    isDark = true,
    canvasDeep = Color(0xFF070B14),
    cardSurface = Color(0xFF111827),
    cardElevated = Color(0xFF1B2538),
    glassBorder = Color(0x1FFFFFFF),
    glassHighlight = Color(0x14FFFFFF),
    pillBackground = Color(0xFF172133),
    subtleText = Color(0xFF8B9AB5)
)

private val LightExtended = ExtendedThemeColors(
    isDark = false,
    canvasDeep = Color(0xFFF0F4FA),
    cardSurface = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF5F8FD),
    glassBorder = Color(0xFFDCE5F2),
    glassHighlight = Color(0xFFFFFFFF),
    pillBackground = Color(0xFFE7EEF8),
    subtleText = Color(0xFF64748B)
)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtended }

private val LightColors = lightColorScheme(
    primary = XiaomiBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEFF),
    onPrimaryContainer = Color(0xFF00325E),
    secondary = Color(0xFF009EC2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F4FB),
    onSecondaryContainer = Color(0xFF003642),
    tertiary = WarmAmber,
    onTertiary = Color.White,
    error = PowerCoral,
    onError = Color.White,
    background = Color(0xFFF0F4FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6EDF7),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = XiaomiBlueDark,
    onPrimary = Color(0xFF001E3C),
    primaryContainer = Color(0xFF0F2D52),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = CoolCyan,
    onSecondary = Color(0xFF002733),
    secondaryContainer = Color(0xFF083545),
    onSecondaryContainer = Color(0xFFC2F5FF),
    tertiary = WarmAmber,
    onTertiary = Color(0xFF3D2200),
    error = PowerCoral,
    onError = Color.White,
    background = Color(0xFF070B14),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1B2538),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF2B3952)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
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
    themeMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val extended = if (darkTheme) DarkExtended else LightExtended
    CompositionLocalProvider(LocalExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}

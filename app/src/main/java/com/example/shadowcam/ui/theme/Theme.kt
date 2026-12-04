package com.example.shadowcam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ShadowCamDarkScheme = darkColorScheme(
    primary = ShadowRed,
    onPrimary = Color.White,
    secondary = ShadowDeepRed,
    onSecondary = Color.White,
    tertiary = Color(0xFFEA5965),
    background = ShadowBlack,
    onBackground = ShadowWhite,
    surface = ShadowSurface,
    onSurface = ShadowWhite,
    surfaceVariant = Color(0xFF202022),
    onSurfaceVariant = ShadowMuted,
    outline = ShadowBorder,
    error = Color(0xFFFF5B65)
)

private val ShadowCamLightScheme = lightColorScheme(
    primary = ShadowRed,
    onPrimary = Color.White,
    secondary = ShadowDeepRed,
    onSecondary = Color.White,
    tertiary = Color(0xFFB00020),
    background = Color(0xFFF4F4F6),
    onBackground = Color(0xFF17171A),
    surface = Color.White,
    onSurface = Color(0xFF17171A),
    surfaceVariant = Color(0xFFE9E9EC),
    onSurfaceVariant = Color(0xFF66666B),
    outline = Color(0xFFD4D4D8),
    error = Color(0xFFB00020)
)

@Composable
fun ShadowCamTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) ShadowCamDarkScheme else ShadowCamLightScheme,
        typography = Typography,
        content = content
    )
}

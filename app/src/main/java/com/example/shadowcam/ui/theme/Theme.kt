package com.example.shadowcam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ShadowCamColorScheme = darkColorScheme(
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

@Composable
fun ShadowCamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShadowCamColorScheme,
        typography = Typography,
        content = content
    )
}

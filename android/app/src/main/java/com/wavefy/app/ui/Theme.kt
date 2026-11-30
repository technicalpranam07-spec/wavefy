package com.wavefy.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WavefyColors = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    onPrimary = Color.White,
    secondary = Color(0xFF22D3EE),
    background = Color(0xFF0B0B10),
    onBackground = Color(0xFFEDEDF2),
    surface = Color(0xFF15151D),
    onSurface = Color(0xFFEDEDF2),
    surfaceVariant = Color(0xFF1E1E29),
    onSurfaceVariant = Color(0xFFB4B4C2),
    error = Color(0xFFFF6B6B)
)

@Composable
fun WavefyTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = WavefyColors,
        content = content
    )
}

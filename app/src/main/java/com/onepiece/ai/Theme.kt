package com.onepiece.ai

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OnePieceColors = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    onPrimary = Color.White,
    secondary = Color(0xFFB794F6),
    onSecondary = Color(0xFF1A1028),
    tertiary = Color(0xFFFFD166),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF101014),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF1A1A22),
    onSurfaceVariant = Color(0xFFB7B7C2),
    outline = Color(0xFF393943),
    error = Color(0xFFFF6B78),
    onError = Color.White
)

@Composable
fun OnePieceTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OnePieceColors,
        content = content
    )
}

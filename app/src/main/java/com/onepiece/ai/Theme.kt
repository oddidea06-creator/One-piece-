package com.onepiece.ai

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OnePiecePalette {
    val Navy = Color(0xFF061629)
    val Ocean = Color(0xFF0B2D4A)
    val OceanLight = Color(0xFF174D70)
    val Red = Color(0xFFE4473F)
    val Gold = Color(0xFFFFC857)
    val Foam = Color(0xFFF4F7FA)
    val Muted = Color(0xFFA9C0D1)
    val Panel = Color(0xFF10334E)
}

private val OnePieceColors = darkColorScheme(
    primary = OnePiecePalette.Gold,
    onPrimary = OnePiecePalette.Navy,
    secondary = OnePiecePalette.Red,
    onSecondary = Color.White,
    tertiary = Color(0xFF4CB4D8),
    background = OnePiecePalette.Navy,
    onBackground = OnePiecePalette.Foam,
    surface = Color(0xFF0B243B),
    onSurface = OnePiecePalette.Foam,
    surfaceVariant = Color(0xFF123B58),
    onSurfaceVariant = OnePiecePalette.Muted,
    primaryContainer = Color(0xFF77521A),
    onPrimaryContainer = Color(0xFFFFE5A3),
    secondaryContainer = Color(0xFF612B32),
    onSecondaryContainer = Color(0xFFFFD9D8),
    outline = Color(0xFF315B75),
    error = Color(0xFFFF7770),
    onError = Color.White
)

@Composable
fun OnePieceTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(colorScheme = OnePieceColors, content = content)
}

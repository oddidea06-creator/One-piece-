
package com.onepiece.ai

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// =====================================
// ONE PIECE AI - BRAND COLORS
// =====================================

private val PrimaryBlue = Color(0xFF356AE6)
private val SecondaryBlue = Color(0xFF7298F5)
private val AccentPurple = Color(0xFF8B5CF6)

private val LightBackground = Color(0xFFF7F8FC)
private val LightSurface = Color(0xFFFFFFFF)
private val LightText = Color(0xFF171923)
private val LightSecondaryText = Color(0xFF687083)

private val DarkBackground = Color(0xFF10131B)
private val DarkSurface = Color(0xFF1B202B)
private val DarkText = Color(0xFFF4F5F8)
private val DarkSecondaryText = Color(0xFFA8B0C0)

// =====================================
// LIGHT COLOR SCHEME
// =====================================

private val OnePieceLightColors = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,

    secondary = SecondaryBlue,
    onSecondary = Color.White,

    tertiary = AccentPurple,
    onTertiary = Color.White,

    background = LightBackground,
    onBackground = LightText,

    surface = LightSurface,
    onSurface = LightText,

    surfaceVariant = Color(0xFFEAEDF5),
    onSurfaceVariant = LightSecondaryText,

    outline = Color(0xFFD5DAE5),

    error = Color(0xFFDC3545),
    onError = Color.White
)

// =====================================
// DARK COLOR SCHEME
// =====================================

private val OnePieceDarkColors = darkColorScheme(
    primary = Color(0xFF86A9FF),
    onPrimary = Color(0xFF102B65),

    secondary = Color(0xFFA7BCFF),
    onSecondary = Color(0xFF172D5C),

    tertiary = Color(0xFFC3A5FF),
    onTertiary = Color(0xFF35166B),

    background = DarkBackground,
    onBackground = DarkText,

    surface = DarkSurface,
    onSurface = DarkText,

    surfaceVariant = Color(0xFF292F3D),
    onSurfaceVariant = DarkSecondaryText,

    outline = Color(0xFF414A5B),

    error = Color(0xFFFF6B78),
    onError = Color(0xFF4B1018)
)

// =====================================
// MAIN APP THEME
// =====================================

@Composable
fun OnePieceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) {
        OnePieceDarkColors
    } else {
        OnePieceLightColors
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}

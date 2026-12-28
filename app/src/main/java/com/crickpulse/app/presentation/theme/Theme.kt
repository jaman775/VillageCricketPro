package com.crickpulse.app.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val Green = Color(0xFF00875A)
val DarkGreen = Color(0xFF006644)
val LightGreen = Color(0xFFE8F5EE)
val SurfaceTint = Color(0xFFF7F9F8)
val Ink = Color(0xFF17221D)
val Muted = Color(0xFF5F6E66) // Slightly darker than #718078 for readable contrast.
val WicketRed = Color(0xFFC62828)
val BoundaryBlue = Color(0xFF1565C0)

private val Light = lightColorScheme(
    primary = Green, onPrimary = Color.White,
    primaryContainer = LightGreen, onPrimaryContainer = DarkGreen,
    secondaryContainer = LightGreen, onSecondaryContainer = DarkGreen,
    background = Color.White, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = SurfaceTint, onSurfaceVariant = Muted,
    surfaceContainer = SurfaceTint, surfaceContainerLow = SurfaceTint,
    surfaceContainerHigh = SurfaceTint, surfaceContainerHighest = SurfaceTint,
    outlineVariant = Color(0xFFDDE6E1)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF5BD6A4), onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF00513A), onPrimaryContainer = Color(0xFFB9F2D7),
    secondaryContainer = Color(0xFF00513A), onSecondaryContainer = Color(0xFFB9F2D7),
    background = Color(0xFF0F1713), onBackground = Color(0xFFE3ECE7),
    surface = Color(0xFF0F1713), onSurface = Color(0xFFE3ECE7),
    surfaceVariant = Color(0xFF19241F), onSurfaceVariant = Color(0xFFA7B7AE),
    surfaceContainer = Color(0xFF19241F), surfaceContainerLow = Color(0xFF19241F),
    surfaceContainerHigh = Color(0xFF202D27), surfaceContainerHighest = Color(0xFF26342D),
    outlineVariant = Color(0xFF2D3C34)
)

/** System sans serif, which falls back to Noto Sans Bengali for Bangla. */
private val Type = Typography().let {
    it.copy(
        titleLarge = it.titleLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold),
        titleMedium = it.titleMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = it.headlineSmall.copy(fontWeight = FontWeight.Bold)
    )
}

@Composable
fun CrickPulseTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = Type,
        shapes = Shapes(medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(20.dp)),
        content = content
    )
}

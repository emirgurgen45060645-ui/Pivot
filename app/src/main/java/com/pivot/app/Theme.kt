package com.pivot.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF0B2530)
val Lime = Color(0xFFC6F432)

private val LightScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Lime,
    secondary = Color(0xFF2F6F73),
    tertiary = Color(0xFF2F6F73),
    background = Color(0xFFF1F4EE),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE0E7DC),
    onSurfaceVariant = Color(0xFF3E5560),
    secondaryContainer = Lime,
    onSecondaryContainer = Ink
)

private val DarkScheme = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    secondary = Color(0xFF7FD1C9),
    tertiary = Color(0xFF7FD1C9),
    background = Color(0xFF0A171C),
    onBackground = Color(0xFFE6EFE4),
    surface = Color(0xFF11242B),
    onSurface = Color(0xFFE6EFE4),
    surfaceVariant = Color(0xFF1B343D),
    onSurfaceVariant = Color(0xFFA9C0C6),
    secondaryContainer = Color(0xFF2E4A12),
    onSecondaryContainer = Lime
)

@Composable
fun PivotTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
}

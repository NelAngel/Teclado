package com.smarttouch.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SmartTouchColors = darkColorScheme(
    primary = Orange,
    onPrimary = Black,
    primaryContainer = OrangeDark,
    secondary = Gray,
    onSecondary = Black,
    background = Black,
    onBackground = GrayLight,
    surface = Surface,
    onSurface = GrayLight,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = Gray,
)

@Composable
fun SmartTouchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SmartTouchColors, content = content)
}

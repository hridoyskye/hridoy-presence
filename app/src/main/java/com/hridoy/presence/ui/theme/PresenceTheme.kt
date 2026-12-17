package com.hridoy.presence.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PresenceColors = darkColorScheme(
    primary = Color(0xFFB88CFF),
    onPrimary = Color(0xFF210D3E),
    secondary = Color(0xFF8C6BEA),
    background = Color(0xFF0B0812),
    surface = Color(0xFF17121F),
    surfaceVariant = Color(0xFF251C31),
    onBackground = Color(0xFFF4EFFA),
    onSurface = Color(0xFFF4EFFA),
    onSurfaceVariant = Color(0xFFC7BDD4),
    outline = Color(0xFF51475E)
)

@Composable
fun PresenceTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PresenceColors, content = content)
}

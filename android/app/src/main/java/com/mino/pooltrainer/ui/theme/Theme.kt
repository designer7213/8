package com.mino.pooltrainer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MinoColors = darkColorScheme(
    primary = Color(0xFF39FF88),          // neon green
    onPrimary = Color(0xFF06210F),
    secondary = Color(0xFF22D3EE),        // cyan
    onSecondary = Color(0xFF032A31),
    background = Color(0xFF121417),       // charcoal
    onBackground = Color(0xFFE8ECEF),
    surface = Color(0xFF1C1F24),
    onSurface = Color(0xFFE8ECEF),
    surfaceVariant = Color(0xFF2A2F37),
    onSurfaceVariant = Color(0xFFA9B1BB),
    error = Color(0xFFFF5A6E),
)

@Composable
fun MinoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MinoColors, content = content)
}

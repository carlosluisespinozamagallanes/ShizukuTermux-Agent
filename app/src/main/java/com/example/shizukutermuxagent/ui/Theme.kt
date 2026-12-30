package com.example.shizukutermuxagent.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkPalette = darkColorScheme(
    primary = Color(0xFF4F8EF7),
    secondary = Color(0xFF2DD4BF),
    background = Color(0xFF0F1117),
    surface = Color(0xFF1A1D27),
    onPrimary = Color.White,
    onBackground = Color(0xFFE6E9F0),
    onSurface = Color(0xFFE6E9F0)
)

@Composable
fun AgentTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        content = content
    )
}

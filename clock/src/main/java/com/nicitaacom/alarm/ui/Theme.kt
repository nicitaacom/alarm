package com.nicitaacom.alarm.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Accent = Color(0xFFFFB74D)
private val Background = Color(0xFF0F1115)
private val Card = Color(0xFF1A1D24)

private val colors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF231400),
    primaryContainer = Color(0xFF4A3413),
    onPrimaryContainer = Color(0xFFFFDDB0),
    secondaryContainer = Color(0xFF363D4C),
    onSecondaryContainer = Color(0xFFF1F3F8),
    errorContainer = Color(0xFF4B2023),
    onErrorContainer = Color(0xFFFFB4AB),
    background = Background,
    surface = Background,
    surfaceContainer = Card,
    surfaceContainerHigh = Card,
    surfaceContainerHighest = Color(0xFF252933),
    surfaceVariant = Color(0xFF252933),
)

@Composable
fun ClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}

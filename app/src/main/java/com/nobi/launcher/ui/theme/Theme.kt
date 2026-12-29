package com.nobi.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Mono = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0B0B0B),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceVariant = Color(0xFF1C1C1C),
)

@Composable
fun NobiTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Mono, content = content)

package com.fuerza.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF1F5C4A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE8DD),
    onPrimaryContainer = Color(0xFF0B2F24),
    secondary = Color(0xFF1F5C4A),
    secondaryContainer = Color(0xFFE2EBE6),
    onSecondaryContainer = Color(0xFF1B2B25),
    background = Color(0xFFF7F9F7),
    onBackground = Color(0xFF17201C),
    surface = Color(0xFFF7F9F7),
    onSurface = Color(0xFF17201C),
    surfaceContainer = Color(0xFFEDF2EF),
    surfaceContainerLow = Color.White,
    surfaceContainerHighest = Color(0xFFE2EBE6),
    onSurfaceVariant = Color(0xFF4B5B54),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8FD3BA),
    onPrimary = Color(0xFF07372A),
    primaryContainer = Color(0xFF1F5C4A),
    onPrimaryContainer = Color(0xFFD5F2E6),
    secondary = Color(0xFF8FD3BA),
    secondaryContainer = Color(0xFF2B3A34),
    onSecondaryContainer = Color(0xFFDCE8E2),
    background = Color(0xFF101614),
    onBackground = Color(0xFFE3EAE6),
    surface = Color(0xFF101614),
    onSurface = Color(0xFFE3EAE6),
    surfaceContainer = Color(0xFF18211D),
    surfaceContainerLow = Color(0xFF1A2420),
    surfaceContainerHighest = Color(0xFF2B3A34),
    onSurfaceVariant = Color(0xFFABBBB3),
)

@Composable
fun FuerzaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)

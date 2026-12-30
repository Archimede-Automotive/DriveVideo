package com.archimede.drivevideo.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Provisional tokens from the ecosystem GT palette. Final look awaits the owner's approval.
private val GtRed = Color(0xFFFF1633)

private val Night = darkColorScheme(
    primary = GtRed, onPrimary = Color.White,
    secondaryContainer = Color(0xFF5A0D18), onSecondaryContainer = Color.White,
    background = Color(0xFF07080A), onBackground = Color(0xFFF1F1F4),
    surface = Color(0xFF07080A), onSurface = Color(0xFFF1F1F4),
    surfaceVariant = Color(0xFF101215), onSurfaceVariant = Color(0xFFB7B9BE),
    outline = Color(0xFF6D7079),
)

private val Day = lightColorScheme(
    primary = Color(0xFFC4001D), onPrimary = Color.White,
    secondaryContainer = Color(0xFFFFDADB), onSecondaryContainer = Color(0xFF410008),
    background = Color(0xFFE4E6EB), onBackground = Color(0xFF111216),
    surface = Color(0xFFE4E6EB), onSurface = Color(0xFF111216),
    surfaceVariant = Color(0xFFF8F8FA), onSurfaceVariant = Color(0xFF43454C),
    outline = Color(0xFF6D7079),
)

@Composable
fun DriveVideoTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Night else Day, content = content)

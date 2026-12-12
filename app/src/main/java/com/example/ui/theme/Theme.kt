package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AeroDarkColorScheme =
  darkColorScheme(
    primary = AeroAmber,
    onPrimary = AeroVoid,
    primaryContainer = AeroSurfaceVariant,
    onPrimaryContainer = AeroAmber,
    secondary = AeroCyan,
    onSecondary = AeroVoid,
    secondaryContainer = AeroSurfaceVariant,
    onSecondaryContainer = AeroCyan,
    tertiary = AeroNvgGreen,
    onTertiary = AeroVoid,
    background = AeroVoid,
    onBackground = AeroTextPrimary,
    surface = AeroSurface,
    onSurface = AeroTextPrimary,
    surfaceVariant = AeroSurfaceVariant,
    onSurfaceVariant = AeroTextSecondary,
    outline = AeroOutline,
    error = AeroAlertRed,
    onError = AeroTextPrimary,
  )

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = AeroDarkColorScheme, typography = Typography, content = content)
}

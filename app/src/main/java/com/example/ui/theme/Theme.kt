package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WarpFlowColorScheme =
  darkColorScheme(
    primary = CloudflareAmber,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianSurfaceElevated,
    onPrimaryContainer = CloudflareAmberBright,
    secondary = ElectricCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = ElectricCyan,
    tertiary = EmeraldConnected,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianOutline,
    error = CoralError,
    onError = TextPrimary,
  )

@Composable
fun WarpFlowTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = WarpFlowColorScheme,
    typography = WarpFlowTypography,
    content = content,
  )
}

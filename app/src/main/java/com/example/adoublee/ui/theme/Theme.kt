package com.example.adoublee.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAdoubleeDarkTheme = staticCompositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = ForestAccentDark,
    onPrimary = ForestOnDark,
    primaryContainer = ForestSoftDark,
    onPrimaryContainer = ForestLinkDark,
    secondary = NeutralTextPrimaryDark,
    onSecondary = NeutralCanvasDark,
    secondaryContainer = NeutralSubtleDark,
    onSecondaryContainer = NeutralTextPrimaryDark,
    tertiary = HoneyAmberFgDark,
    onTertiary = NeutralCanvasDark,
    tertiaryContainer = HoneyAmberSoftDark,
    onTertiaryContainer = HoneyAmberOnSoftDark,
    background = NeutralCanvasDark,
    onBackground = NeutralTextPrimaryDark,
    surface = NeutralSurfaceDark,
    onSurface = NeutralTextPrimaryDark,
    surfaceVariant = NeutralSubtleDark,
    onSurfaceVariant = NeutralTextSecondaryDark,
    outline = NeutralBorderStrongDark,
    outlineVariant = NeutralBorderDark,
    error = StatusErrorTextDark,
    onError = StatusErrorBgDark,
    errorContainer = StatusErrorBgDark,
    onErrorContainer = StatusErrorTextDark
)

private val LightColorScheme = lightColorScheme(
    primary = DeepForestLight,
    onPrimary = White,
    primaryContainer = ForestSoftLight,
    onPrimaryContainer = DeepForestLight,
    secondary = NeutralTextPrimaryLight,
    onSecondary = White,
    secondaryContainer = NeutralSubtleLight,
    onSecondaryContainer = NeutralTextPrimaryLight,
    tertiary = HoneyAmberFgLight,
    onTertiary = White,
    tertiaryContainer = HoneyAmberSoftLight,
    onTertiaryContainer = HoneyAmberOnSoftLight,
    background = NeutralCanvasLight,
    onBackground = NeutralTextPrimaryLight,
    surface = NeutralSurfaceLight,
    onSurface = NeutralTextPrimaryLight,
    surfaceVariant = NeutralSubtleLight,
    onSurfaceVariant = NeutralTextSecondaryLight,
    outline = NeutralBorderStrongLight,
    outlineVariant = NeutralBorderLight,
    error = StatusErrorTextLight,
    onError = White,
    errorContainer = StatusErrorBgLight,
    onErrorContainer = StatusErrorTextLight
)

@Composable
fun AdoubleeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAdoubleeDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

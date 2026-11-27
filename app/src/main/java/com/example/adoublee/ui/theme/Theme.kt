package com.example.adoublee.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AdoubleeOrange,
    onPrimary = Zinc950,
    primaryContainer = AdoubleeOrangeSoftDark,
    onPrimaryContainer = AdoubleeOrangeOnSoftDark,
    secondary = Zinc200,
    onSecondary = Zinc950,
    secondaryContainer = Zinc800,
    onSecondaryContainer = Zinc100,
    tertiary = AdoubleeOrange,
    onTertiary = Zinc950,
    background = Zinc950,
    onBackground = Zinc100,
    surface = Zinc900,
    onSurface = Zinc100,
    surfaceVariant = Zinc800,
    onSurfaceVariant = Zinc400,
    outline = Zinc700,
    outlineVariant = Zinc800,
    error = StatusErrorTextDark,
    onError = StatusErrorBgDark,
    errorContainer = StatusErrorBgDark,
    onErrorContainer = StatusErrorTextDark
)

private val LightColorScheme = lightColorScheme(
    primary = AdoubleeOrange,
    onPrimary = Zinc950,
    primaryContainer = AdoubleeOrangeSoftLight,
    onPrimaryContainer = AdoubleeOrangeOnSoftLight,
    secondary = Zinc800,
    onSecondary = White,
    secondaryContainer = Zinc100,
    onSecondaryContainer = Zinc900,
    tertiary = AdoubleeOrangeDeep,
    onTertiary = White,
    background = Zinc50,
    onBackground = Zinc900,
    surface = White,
    onSurface = Zinc900,
    surfaceVariant = Zinc100,
    onSurfaceVariant = Zinc600,
    outline = Zinc300,
    outlineVariant = Zinc200,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

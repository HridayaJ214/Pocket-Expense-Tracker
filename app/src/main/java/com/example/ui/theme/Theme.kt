package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RoyalColorScheme = lightColorScheme(
    primary = RoyalCaramel,
    onPrimary = Color.White,
    primaryContainer = RoyalCaramelLight,
    onPrimaryContainer = RoyalCaramelDark,
    secondary = RoyalGold,
    onSecondary = Color.White,
    secondaryContainer = RoyalGoldLight,
    onSecondaryContainer = RoyalGoldDark,
    tertiary = RoyalBurgundy,
    onTertiary = Color.White,
    tertiaryContainer = RoyalBurgundyLight,
    onTertiaryContainer = RoyalBurgundy,
    background = CremeCanvas,
    onBackground = TextRoyalCharcoal,
    surface = CremeSurface,
    onSurface = TextRoyalCharcoal,
    surfaceVariant = CremeSurfaceWarm,
    onSurfaceVariant = TextRoyalMuted,
    outline = CremeBorder,
    outlineVariant = Color(0xFFEFE8DB),
    error = Color(0xFFB91C1C),
    errorContainer = Color(0xFFFEE2E2),
    onError = Color.White,
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalColorScheme,
        typography = Typography,
        content = content
    )
}

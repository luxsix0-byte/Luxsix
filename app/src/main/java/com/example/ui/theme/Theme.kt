package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LuxDarkColorScheme = darkColorScheme(
    primary = LuxEmerald,
    onPrimary = LuxEmeraldDark,
    primaryContainer = LuxSurfaceHigh,
    onPrimaryContainer = LuxEmerald,
    secondary = LuxCyan,
    onSecondary = LuxObsidian,
    secondaryContainer = LuxSurfaceHigh,
    onSecondaryContainer = LuxCyan,
    tertiary = LuxAmber,
    onTertiary = LuxObsidian,
    tertiaryContainer = LuxSurfaceHigh,
    onTertiaryContainer = LuxAmber,
    background = LuxObsidian,
    onBackground = LuxTextPrimary,
    surface = LuxSurface,
    onSurface = LuxTextPrimary,
    surfaceVariant = LuxSurfaceHigh,
    onSurfaceVariant = LuxTextSecondary,
    surfaceContainerLowest = LuxObsidian,
    surfaceContainerLow = LuxSurface,
    surfaceContainer = LuxSurfaceHigh,
    surfaceContainerHigh = LuxSurfaceHighest,
    surfaceContainerHighest = LuxSurfaceHighest,
    outline = LuxBorderSubtle,
    outlineVariant = LuxBorderSubtle.copy(alpha = 0.6f),
    error = LuxRed,
    onError = LuxTextPrimary,
    errorContainer = LuxRedDeep,
    onErrorContainer = LuxRed
)

val LuxShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LuxDiceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LuxDarkColorScheme,
        typography = LuxTypography,
        shapes = LuxShapes,
        content = content
    )
}

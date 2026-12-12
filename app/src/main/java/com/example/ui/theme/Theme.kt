package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArcadeDarkColorScheme = darkColorScheme(
    primary = PacYellow,
    onPrimary = ArcadeBlack,
    primaryContainer = ArcadeSurfaceElevated,
    onPrimaryContainer = PacYellowBright,
    secondary = InkyCyan,
    onSecondary = ArcadeBlack,
    secondaryContainer = MazeBlue,
    onSecondaryContainer = TextPrimary,
    tertiary = PinkyPink,
    onTertiary = ArcadeBlack,
    background = ArcadeBlack,
    onBackground = TextPrimary,
    surface = ArcadeSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ArcadeBorder,
    error = BlinkyRed,
    onError = TextPrimary
)

@Composable
fun PacManTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArcadeDarkColorScheme,
        typography = PacManTypography,
        content = content
    )
}

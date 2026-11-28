package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VishalMonochromeColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = PureBlack,
    primaryContainer = CharcoalSurface,
    onPrimaryContainer = PureWhite,
    secondary = LightGray,
    onSecondary = PureBlack,
    secondaryContainer = ElevatedCharcoal,
    onSecondaryContainer = PureWhite,
    tertiary = LightGray,
    onTertiary = PureBlack,
    background = PureBlack,
    onBackground = PureWhite,
    surface = CharcoalSurface,
    onSurface = PureWhite,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = LightGray,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = PureBlack,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = ElevatedCharcoal,
    surfaceContainerHighest = ElevatedCharcoal,
    outline = NeutralBorder,
    outlineVariant = NeutralBorder,
    error = PureWhite,
    onError = PureBlack,
    errorContainer = CharcoalSurface,
    onErrorContainer = PureWhite,
    inverseSurface = PureWhite,
    inverseOnSurface = PureBlack,
    inversePrimary = PureBlack
)

private val VishalShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VishalAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VishalMonochromeColorScheme,
        typography = AppTypography,
        shapes = VishalShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DiamondClipColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = OnCrimson,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = TextPrimary,
    secondary = AmberGold,
    onSecondary = OnAmber,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberGlow,
    tertiary = SkyAccent,
    onTertiary = NavyNight,
    background = NavyDeep,
    onBackground = TextPrimary,
    surface = NavyCard,
    onSurface = TextPrimary,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NavyNight,
    surfaceContainerLow = NavyDeep,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyElevated,
    surfaceContainerHighest = NavyPill,
    outline = NavyOutline,
    outlineVariant = NavyPill,
    error = ErrorCoral,
    onError = NavyNight,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

val DiamondClipShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DiamondClipTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DiamondClipColorScheme,
        typography = DiamondClipTypography,
        shapes = DiamondClipShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GlobalFlixColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonRedDark,
    onPrimaryContainer = PureWhite,
    secondary = YellowGold,
    onSecondary = PitchBlack,
    secondaryContainer = Color(0xFF2B2308),
    onSecondaryContainer = YellowGold,
    tertiary = EmeraldSafe,
    onTertiary = PitchBlack,
    background = PitchBlack,
    onBackground = PureWhite,
    surface = PitchBlack,
    onSurface = PureWhite,
    surfaceVariant = DeepCharcoal,
    onSurfaceVariant = MutedSilver,
    surfaceContainerLowest = PitchBlack,
    surfaceContainerLow = DeepCharcoal,
    surfaceContainer = DeepCharcoal,
    surfaceContainerHigh = ElevatedCharcoal,
    surfaceContainerHighest = Color(0xFF23232B),
    outline = SubtleBorder,
    outlineVariant = Color(0xFF1F1F26),
    error = Color(0xFFEF4444),
    onError = PureWhite,
)

val GlobalFlixShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GlobalFlixTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GlobalFlixColorScheme,
        typography = Typography,
        shapes = GlobalFlixShapes,
        content = content,
    )
}

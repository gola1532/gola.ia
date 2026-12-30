package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GolaDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = ElectricBlueDim,
    onPrimaryContainer = PureWhite,
    secondary = CyberCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = CyberCyanSoft,
    onSecondaryContainer = CyberCyan,
    tertiary = ElectricBlueBright,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = PureWhite,
    surface = ObsidianSurface,
    onSurface = PureWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = IceSilver,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianGlass,
    surfaceContainerHighest = ObsidianGlass,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder.copy(alpha = 0.55f),
    error = ErrorCoral,
    onError = ObsidianVoid,
    errorContainer = ErrorCoralContainer,
    onErrorContainer = ErrorCoral
)

val GolaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GolaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GolaDarkColorScheme,
        typography = GolaTypography,
        shapes = GolaShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val AutoDataDarkColorScheme = darkColorScheme(
    primary = WorkshopOrange,
    onPrimary = ObsidianBg,
    primaryContainer = WorkshopOrangeContainer,
    onPrimaryContainer = WorkshopOrangeGlow,
    secondary = DiagnosticCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = DiagnosticCyanContainer,
    onSecondaryContainer = DiagnosticCyan,
    tertiary = ProAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = ProAmberContainer,
    onTertiaryContainer = ProAmber,
    background = ObsidianBg,
    onBackground = TitaniumWhite,
    surface = SlateSurface,
    onSurface = TitaniumWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = SilverSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    outline = SteelBorder,
    outlineVariant = MutedSteel,
    error = CrimsonAlert,
    onError = TitaniumWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = TitaniumWhite,
)

private val AutoDataShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun AutoDataProTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AutoDataDarkColorScheme,
        typography = AutoDataTypography,
        shapes = AutoDataShapes,
        content = content,
    )
}

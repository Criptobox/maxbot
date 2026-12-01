package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MaxBotDarkColorScheme = darkColorScheme(
    primary = ElectricAmber,
    onPrimary = OnElectricAmber,
    primaryContainer = ElectricAmberMuted,
    onPrimaryContainer = ElectricAmberSoft,
    secondary = FacebookBlue,
    onSecondary = TextPrimary,
    secondaryContainer = FacebookBlueContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldMint,
    onTertiary = OnElectricAmber,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = ObsidianOutline,
    error = CoralRed,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = TextPrimary
)

private val MaxBotShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaxBotTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MaxBotDarkColorScheme,
        typography = AppTypography,
        shapes = MaxBotShapes,
        content = content
    )
}

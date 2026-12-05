package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RawAccelDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnCyan,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = SignalAmber,
    onSecondary = OnAmber,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = PhosphorMint,
    onTertiary = OnCyan,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = PhosphorMint,
    error = CoralCrimson,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = CoralCrimson,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = GraphiteElevated,
    surfaceContainerHigh = SlateContainerHighest,
    surfaceContainerHighest = SlateContainerHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder
)

val RawAccelShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun RawAccelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RawAccelDarkScheme,
        typography = RawAccelTypography,
        shapes = RawAccelShapes,
        content = content
    )
}

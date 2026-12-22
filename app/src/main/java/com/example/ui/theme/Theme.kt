package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DaylightReferenceColorScheme = lightColorScheme(
    primary = SensorCrimson,
    onPrimary = Color.White,
    primaryContainer = SensorCrimsonContainer,
    onPrimaryContainer = Color(0xFF881337),
    secondary = ScannerCyan,
    onSecondary = Color.White,
    secondaryContainer = ScannerCyanContainer,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = TacticalAmber,
    onTertiary = Color.White,
    tertiaryContainer = TacticalAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = TacticalSurface,
    onSurface = IceWhite,
    surfaceVariant = TacticalPanel,
    onSurfaceVariant = SlateLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ObsidianBg,
    surfaceContainer = TacticalPanel,
    surfaceContainerHigh = TacticalPanelHigh,
    surfaceContainerHighest = TacticalBorderBright,
    outline = TacticalBorderBright,
    outlineVariant = TacticalBorder,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DaylightShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DexTacticsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DaylightReferenceColorScheme,
        typography = TacticalTypography,
        shapes = DaylightShapes,
        content = content
    )
}

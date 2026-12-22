package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

val LocalColorBlindTypes = compositionLocalOf { false }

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

private val DarkTacticalColorScheme = darkColorScheme(
    primary = Color(0xFFFB7185),
    onPrimary = Color(0xFF4C0519),
    primaryContainer = Color(0xFF881337),
    onPrimaryContainer = Color(0xFFFFE4E6),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF1E3A8A),
    secondaryContainer = Color(0xFF1E40AF),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF92400E),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF020617),
    surfaceContainerLow = Color(0xFF0F172A),
    surfaceContainer = Color(0xFF1E293B),
    surfaceContainerHigh = Color(0xFF273449),
    surfaceContainerHighest = Color(0xFF334155),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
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
    darkTheme: Boolean = false,
    largeText: Boolean = false,
    colorBlindTypes: Boolean = false,
    content: @Composable () -> Unit
) {
    val curDensity = LocalDensity.current
    val adjustedDensity = if (largeText) {
        Density(curDensity.density, curDensity.fontScale * 1.18f)
    } else curDensity
    CompositionLocalProvider(
        LocalDensity provides adjustedDensity,
        LocalColorBlindTypes provides colorBlindTypes
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkTacticalColorScheme else DaylightReferenceColorScheme,
            typography = TacticalTypography,
            shapes = DaylightShapes,
            content = content
        )
    }
}

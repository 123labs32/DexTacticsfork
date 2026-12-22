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
    primary = LightDexColors.crimson,
    onPrimary = LightDexColors.onAccent,
    primaryContainer = LightDexColors.crimsonContainer,
    onPrimaryContainer = Color(0xFF881337),
    secondary = LightDexColors.cyan,
    onSecondary = LightDexColors.onAccent,
    secondaryContainer = LightDexColors.cyanContainer,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = LightDexColors.amber,
    onTertiary = LightDexColors.onAccent,
    tertiaryContainer = LightDexColors.amberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightDexColors.bg,
    onBackground = LightDexColors.inkPrimary,
    surface = LightDexColors.surface,
    onSurface = LightDexColors.inkPrimary,
    surfaceVariant = LightDexColors.panel,
    onSurfaceVariant = LightDexColors.inkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightDexColors.bg,
    surfaceContainer = LightDexColors.panel,
    surfaceContainerHigh = LightDexColors.panelHigh,
    surfaceContainerHighest = LightDexColors.borderBright,
    outline = LightDexColors.borderBright,
    outlineVariant = LightDexColors.border,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkTacticalColorScheme = darkColorScheme(
    primary = ObsidianDarkDexColors.crimson,
    onPrimary = ObsidianDarkDexColors.onAccent,
    primaryContainer = ObsidianDarkDexColors.crimsonContainer,
    onPrimaryContainer = Color(0xFFFFE4E6),
    secondary = ObsidianDarkDexColors.cyan,
    onSecondary = ObsidianDarkDexColors.onAccent,
    secondaryContainer = ObsidianDarkDexColors.cyanContainer,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = ObsidianDarkDexColors.amber,
    onTertiary = Color(0xFF1E1200),
    tertiaryContainer = ObsidianDarkDexColors.amberContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = ObsidianDarkDexColors.bg,
    onBackground = ObsidianDarkDexColors.inkPrimary,
    surface = ObsidianDarkDexColors.surface,
    onSurface = ObsidianDarkDexColors.inkPrimary,
    surfaceVariant = ObsidianDarkDexColors.panel,
    onSurfaceVariant = ObsidianDarkDexColors.inkSecondary,
    surfaceContainerLowest = Color(0xFF04070E),
    surfaceContainerLow = ObsidianDarkDexColors.bg,
    surfaceContainer = ObsidianDarkDexColors.panel,
    surfaceContainerHigh = ObsidianDarkDexColors.panelHigh,
    surfaceContainerHighest = ObsidianDarkDexColors.borderBright,
    outline = ObsidianDarkDexColors.borderBright,
    outlineVariant = ObsidianDarkDexColors.border,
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
    val palette = if (darkTheme) ObsidianDarkDexColors else LightDexColors
    CompositionLocalProvider(
        LocalDensity provides adjustedDensity,
        LocalColorBlindTypes provides colorBlindTypes,
        LocalDexColors provides palette
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkTacticalColorScheme else DaylightReferenceColorScheme,
            typography = TacticalTypography,
            shapes = DaylightShapes,
            content = content
        )
    }
}

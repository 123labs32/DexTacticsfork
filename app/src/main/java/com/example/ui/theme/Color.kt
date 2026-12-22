package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Unified Pro Light + Obsidian Dark semantic palette.
 * Using `staticCompositionLocalOf` ensures zero per-read snapshot overhead across dense lists & canvases.
 */
@Immutable
data class DexColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val panel: Color,
    val panelHigh: Color,
    val border: Color,
    val borderBright: Color,
    val crimson: Color,
    val crimsonContainer: Color,
    val cyan: Color,
    val cyanContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val violet: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val onAccent: Color,
    val sideA: Color,
    val sideASoft: Color,
    val sideB: Color,
    val sideBSoft: Color
)

val LightDexColors = DexColors(
    isDark = false,
    bg = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    panel = Color(0xFFEEF2F7),
    panelHigh = Color(0xFFE2E8F0),
    border = Color(0xFFE2E8F0),
    borderBright = Color(0xFFCBD5E1),
    crimson = Color(0xFFE11D48),
    crimsonContainer = Color(0xFFFFE4E6),
    cyan = Color(0xFF2563EB),
    cyanContainer = Color(0xFFDBEAFE),
    amber = Color(0xFFD97706),
    amberContainer = Color(0xFFFEF3C7),
    emerald = Color(0xFF059669),
    emeraldContainer = Color(0xFFD1FAE5),
    violet = Color(0xFF7C3AED),
    inkPrimary = Color(0xFF0F172A),
    inkSecondary = Color(0xFF334155),
    inkMuted = Color(0xFF64748B),
    onAccent = Color(0xFFFFFFFF),
    sideA = Color(0xFF2563EB),
    sideASoft = Color(0xFFEFF6FF),
    sideB = Color(0xFFE11D48),
    sideBSoft = Color(0xFFFFF1F2)
)

val ObsidianDarkDexColors = DexColors(
    isDark = true,
    bg = Color(0xFF080D18),              // Deep midnight obsidian canvas
    surface = Color(0xFF111827),         // Elevated slate card surface
    panel = Color(0xFF192438),           // Recessed data well
    panelHigh = Color(0xFF223047),       // Active pill / header well
    border = Color(0xFF27354D),          // Subtle steel hairline border
    borderBright = Color(0xFF3A4E6E),    // Crisp emphasized border
    crimson = Color(0xFFF43F5E),         // Luminous Pokédex crimson (high contrast w/ white ink)
    crimsonContainer = Color(0xFF4C1124),
    cyan = Color(0xFF3B82F6),            // Electric azure (high contrast w/ white ink)
    cyanContainer = Color(0xFF152C57),
    amber = Color(0xFFF59E0B),           // Solar gold
    amberContainer = Color(0xFF4A2E07),
    emerald = Color(0xFF10B981),         // Crisp emerald
    emeraldContainer = Color(0xFF0A3A2B),
    violet = Color(0xFF9F7AEA),
    inkPrimary = Color(0xFFE8EEF7),      // Crisp snow ink
    inkSecondary = Color(0xFFA6B4C8),    // Readable cool mist
    inkMuted = Color(0xFF7A8CA8),        // Calm muted label ink
    onAccent = Color(0xFFFFFFFF),
    sideA = Color(0xFF3B82F6),
    sideASoft = Color(0xFF102240),
    sideB = Color(0xFFF43F5E),
    sideBSoft = Color(0xFF33111E)
)

val LocalDexColors = staticCompositionLocalOf { LightDexColors }

// Reactive semantic color accessors — every existing screen automatically adapts to Pro Light & Obsidian Dark!
val ObsidianBg: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.bg
val TacticalSurface: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.surface
val TacticalPanel: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.panel
val TacticalPanelHigh: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.panelHigh
val TacticalBorder: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.border
val TacticalBorderBright: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.borderBright

val SensorCrimson: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.crimson
val SensorCrimsonContainer: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.crimsonContainer
val ScannerCyan: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.cyan
val ScannerCyanContainer: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.cyanContainer
val TacticalAmber: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.amber
val TacticalAmberContainer: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.amberContainer
val TacticalEmerald: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.emerald
val TacticalEmeraldContainer: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.emeraldContainer
val TacticalViolet: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.violet

val IceWhite: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.inkPrimary
val SlateLight: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.inkSecondary
val SlateMuted: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.inkMuted
val DarkInk: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.onAccent

// Pokémon stat bar colors (vivid legibility on both light & obsidian surfaces)
val StatHpColor = Color(0xFF10B981)
val StatAtkColor = Color(0xFFEF4444)
val StatDefColor = Color(0xFFF59E0B)
val StatSpaColor = Color(0xFF3B82F6)
val StatSpdColor = Color(0xFF8B5CF6)
val StatSpeColor = Color(0xFFEC4899)

// Battle side identity colors
val SideABlue: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideA
val SideABlueSoft: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideASoft
val SideBRed: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideB
val SideBRedSoft: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideBSoft

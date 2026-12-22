package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Handheld Pokedex Hardware palette — Warm Paper Day & Twilight Dark.
 * Uses `staticCompositionLocalOf` for zero per-read snapshot overhead across dense lists & canvases.
 */
@Immutable
data class DexColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val panel: Color,
    val panelHigh: Color,
    val lcdWell: Color,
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

/** Warm archival bone chassis with sage-cream recessed display wells and enamel crimson shutter. */
val LightDexColors = DexColors(
    isDark = false,
    bg = Color(0xFFEDE7D9),              // Warm paper/bone molded casing
    surface = Color(0xFFF7F2E7),         // Raised cream plate surface
    panel = Color(0xFFE4DEC8),           // Recessed instrument tray
    panelHigh = Color(0xFFD9D2B9),       // Pressed key / active plate
    lcdWell = Color(0xFFDFE5D5),         // Subtle sage-tinted LCD readout well
    border = Color(0xFFC7BDA3),          // Engraved seam / hairline rule
    borderBright = Color(0xFFA99D80),    // Crisp beveled bezel highlight
    crimson = Color(0xFFC83232),         // Enamel Pokedex shutter crimson
    crimsonContainer = Color(0xFFF6DADA),
    cyan = Color(0xFF1F6A73),            // Field slate-teal lens accent
    cyanContainer = Color(0xFFD3E7E8),
    amber = Color(0xFFB9770E),           // Brass amber indicator LED
    amberContainer = Color(0xFFF6E6C6),
    emerald = Color(0xFF2B7A4B),         // Moss field indicator green
    emeraldContainer = Color(0xFFD4E8DB),
    violet = Color(0xFF6B4C93),          // Muted plum ink
    inkPrimary = Color(0xFF201E19),      // Deep warm charcoal ink
    inkSecondary = Color(0xFF474238),    // Secondary graphite ink
    inkMuted = Color(0xFF6E6758),        // Engraved label ink
    onAccent = Color(0xFFFAF6EE),        // Crisp warm ivory on enamel accents
    sideA = Color(0xFF1F6A73),
    sideASoft = Color(0xFFDCEBEE),
    sideB = Color(0xFFC83232),
    sideBSoft = Color(0xFFF7DFDF)
)

/** Matte anodized graphite chassis with backlit slate-teal LCD wells and warm phosphor ink. */
val ObsidianDarkDexColors = DexColors(
    isDark = true,
    bg = Color(0xFF171A1F),              // Matte graphite handheld body
    surface = Color(0xFF20252C),         // Raised anodized plate
    panel = Color(0xFF131A1D),           // Recessed dark well
    panelHigh = Color(0xFF2A313A),       // Active switch / keycap
    lcdWell = Color(0xFF122124),         // Backlit deep slate-teal LCD readout
    border = Color(0xFF343D48),          // Machined seam line
    borderBright = Color(0xFF4A5563),    // Brushed bezel highlight
    crimson = Color(0xFFE25852),         // Muted coral-enamel shutter
    crimsonContainer = Color(0xFF4A1F1D),
    cyan = Color(0xFF4FA8B2),            // Backlit field teal
    cyanContainer = Color(0xFF16353A),
    amber = Color(0xFFE0A13A),           // Warm brass LED
    amberContainer = Color(0xFF423012),
    emerald = Color(0xFF4EA874),         // Soft phosphor sage green
    emeraldContainer = Color(0xFF163826),
    violet = Color(0xFFA086C9),
    inkPrimary = Color(0xFFEFEAD8),      // Warm cream phosphor ink
    inkSecondary = Color(0xFFC1BA9F),    // Soft parchment secondary ink
    inkMuted = Color(0xFF8C8775),        // Muted bezel label ink
    onAccent = Color(0xFF171A1F),        // Crisp dark ink on luminous LED accents
    sideA = Color(0xFF4FA8B2),
    sideASoft = Color(0xFF163035),
    sideB = Color(0xFFE25852),
    sideBSoft = Color(0xFF3B1E1D)
)

val LocalDexColors = staticCompositionLocalOf { LightDexColors }

// Reactive semantic color accessors — every screen automatically adopts Warm Paper Day & Twilight Dark!
val ObsidianBg: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.bg
val TacticalSurface: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.surface
val TacticalPanel: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.panel
val TacticalPanelHigh: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.panelHigh
val LcdWellBg: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.lcdWell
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

// Pokemon stat gauge colors (grounded enamel tones legible on Warm Paper & Twilight LCD)
val StatHpColor = Color(0xFF2E8B57)
val StatAtkColor = Color(0xFFC9443A)
val StatDefColor = Color(0xFFCC8A1E)
val StatSpaColor = Color(0xFF2B7692)
val StatSpdColor = Color(0xFF6E539B)
val StatSpeColor = Color(0xFFB54E72)

// Battle side identity colors
val SideABlue: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideA
val SideABlueSoft: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideASoft
val SideBRed: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideB
val SideBRedSoft: Color @Composable @ReadOnlyComposable get() = LocalDexColors.current.sideBSoft

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.MapPaintTool
import com.example.domain.TtrpgBiome
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel

private val FULL_PAINT_BIOMES = listOf(
    TtrpgBiome.GRASSLAND,
    TtrpgBiome.MEADOW_FLOWER,
    TtrpgBiome.TEMPERATE_FOREST,
    TtrpgBiome.JUNGLE,
    TtrpgBiome.SWAMP_MARSH,
    TtrpgBiome.DESERT_DUNES,
    TtrpgBiome.BADLANDS_CANYON,
    TtrpgBiome.HIGHLAND_HILLS,
    TtrpgBiome.MOUNTAIN_PEAK,
    TtrpgBiome.VOLCANIC_CALDERA,
    TtrpgBiome.TUNDRA,
    TtrpgBiome.SNOW_ALPINE,
    TtrpgBiome.BEACH_COAST,
    TtrpgBiome.COASTAL_SEA,
    TtrpgBiome.FRESHWATER_LAKE,
    TtrpgBiome.DEEP_OCEAN,
    TtrpgBiome.URBAN_METRO,
    TtrpgBiome.ANCIENT_RUINS,
    TtrpgBiome.HARBOR_PIER,
    TtrpgBiome.VICTORY_PASS
)

/** Compact docked GM Map Painter toolbar with Brush/Line/Fill, Undo/Redo, Save, Reset, and full biome palette. */
@Composable
fun AtlasMapPainterBar(
    activeTool: MapPaintTool,
    paintBiome: TtrpgBiome,
    brushRadius: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    onSelectTool: (MapPaintTool) -> Unit,
    onSelectBiome: (TtrpgBiome) -> Unit,
    onCycleRadius: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    paintShape: com.example.domain.MapPaintShape = com.example.domain.MapPaintShape.BRUSH,
    onSelectShape: (com.example.domain.MapPaintShape) -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .border(1.5.dp, TacticalAmber, RoundedCornerShape(4.dp)),
        color = TacticalPanel
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "GM PAINTER · ${paintShape.label.uppercase()} · R${brushRadius + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCycleRadius, modifier = Modifier.testTag("painter_radius_btn")) {
                    Text("${brushRadius + 1}x", color = ScannerCyan, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("painter_undo_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = if (canUndo) IceWhite else SlateMuted)
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("painter_redo_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo stroke", tint = if (canRedo) IceWhite else SlateMuted)
                }
                IconButton(onClick = onSave, modifier = Modifier.testTag("painter_save_btn")) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save map edits", tint = TacticalEmerald)
                }
                IconButton(onClick = onReset, modifier = Modifier.testTag("painter_reset_btn")) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset edits", tint = SlateMuted)
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("painter_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close painter", tint = IceWhite)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.example.domain.MapPaintShape.entries.forEach { shape ->
                    FilterChip(
                        selected = paintShape == shape,
                        onClick = { onSelectShape(shape) },
                        label = { Text(shape.label, fontFamily = FontFamily.Monospace) },
                        modifier = Modifier.testTag("painter_shape_${shape.name.lowercase()}")
                    )
                }
                Spacer(Modifier.width(4.dp))
                MapPaintTool.entries.forEach { tool ->
                    FilterChip(
                        selected = activeTool == tool,
                        onClick = { onSelectTool(tool) },
                        label = { Text(tool.label, fontFamily = FontFamily.Monospace) },
                        modifier = Modifier.testTag("painter_tool_${tool.name.lowercase()}")
                    )
                }
            }
            if (activeTool == MapPaintTool.BIOME) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FULL_PAINT_BIOMES.forEach { b ->
                        FilterChip(
                            selected = paintBiome == b,
                            onClick = { onSelectBiome(b) },
                            label = { Text(b.displayName.substringBefore(' '), fontFamily = FontFamily.Monospace) }
                        )
                    }
                }
            }
        }
    }
}

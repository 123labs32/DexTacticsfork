package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CalcExtensions
import com.example.domain.ExtendedKoVerdict
import com.example.domain.MoveCategory
import com.example.domain.MoveDetail
import com.example.domain.SpeedEvTargetResult
import com.example.domain.SpeedScenarioRow
import com.example.ui.components.LcdWell
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SideABlue
import com.example.ui.theme.SideBRed
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet

/**
 * Exact 1HKO / 2HKO / 3HKO breakdown card with residual chip & recovery readout.
 */
@Composable
internal fun ExtendedKoSummaryBar(
    verdict: ExtendedKoVerdict,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KoMetricCell("OHKO", "${verdict.ohkoChancePct}%", TacticalEmerald, Modifier.weight(1f))
            KoMetricCell("2HKO", "${verdict.twoHitKoChancePct}%", ScannerCyan, Modifier.weight(1f))
            KoMetricCell("3HKO", "${verdict.threeHitKoChancePct}%", TacticalAmber, Modifier.weight(1f))
        }
        val netText = when {
            verdict.endOfTurnNetDelta > 0 -> "NET CHIP: -${verdict.endOfTurnNetDelta} HP/T"
            verdict.endOfTurnNetDelta < 0 -> "NET HEAL: +${-verdict.endOfTurnNetDelta} HP/T"
            else -> "NET RESIDUAL: 0 HP/T"
        }
        Text(
            text = "START HP: ${verdict.effectiveStartHp} · $netText · ${verdict.summaryLabel}",
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 9.5.sp,
            color = SlateLight
        )
    }
}

@Composable
private fun KoMetricCell(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontFamily = SilkscreenFontFamily, fontSize = 8.5.sp, color = color)
            Text(value, fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
        }
    }
}

/**
 * Interactive Speed Scenario Matrix + "EVs TO OUTSPEED" solver for the Damage & Speed Lab.
 */
@Composable
internal fun SpeedTierMatrixCard(
    attackerName: String,
    defenderName: String,
    attackerRawSpe: Int,
    defenderRawSpe: Int,
    trickRoom: Boolean,
    evTarget: SpeedEvTargetResult?,
    onToggleTrickRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows: List<SpeedScenarioRow> = remember(attackerRawSpe, defenderRawSpe, trickRoom) {
        CalcExtensions.buildSpeedScenarioMatrix(attackerRawSpe, defenderRawSpe, trickRoom)
    }

    TacticalPanelCard(borderColor = TacticalViolet.copy(alpha = 0.65f), modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("SPEED BENCHMARK MATRIX", fontFamily = SilkscreenFontFamily, fontSize = 9.5.sp, color = TacticalViolet)
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = if (trickRoom) TacticalViolet.copy(alpha = 0.25f) else TacticalPanel,
                border = BorderStroke(1.dp, if (trickRoom) TacticalViolet else TacticalBorder),
                modifier = Modifier.clickable(onClick = onToggleTrickRoom)
            ) {
                Text(
                    if (trickRoom) "TRICK RM ON" else "TRICK RM OFF",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (trickRoom) TacticalViolet else SlateMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        evTarget?.let { ev ->
            LcdWell(modifier = Modifier.fillMaxWidth()) {
                val msg = if (ev.neededEvs != null) {
                    "$attackerName NEEDS ${ev.neededEvs} SPE EVs TO OUTSPEED $defenderName (${ev.targetSpeed})"
                } else {
                    "$attackerName MAX ${ev.achievedSpeed} < $defenderName ${ev.targetSpeed} (UNREACHABLE)"
                }
                Text(
                    text = msg,
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ev.neededEvs != null) TacticalEmerald else SensorCrimson
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        rows.forEach { r ->
            val winnerColor = when {
                r.isSpeedTie -> TacticalAmber
                r.attackerMovesFirst -> SideABlue
                else -> SideBRed
            }
            val tag = when {
                r.isSpeedTie -> "TIE"
                r.attackerMovesFirst -> "ATK"
                else -> "DEF"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .background(TacticalPanel)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(r.label, fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = SlateLight, modifier = Modifier.weight(1.2f))
                Text("${r.attackerSpeed} vs ${r.defenderSpeed}", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IceWhite, modifier = Modifier.weight(1f))
                Text(tag, fontFamily = SilkscreenFontFamily, fontSize = 8.5.sp, color = winnerColor)
            }
        }
    }
}

/**
 * Filterable dialog to pick any real offline-cached PokéAPI move inside the Damage Calc.
 */
@Composable
internal fun CachedMovePickerDialog(
    cachedMoves: List<MoveDetail>,
    onPick: (MoveDetail) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(cachedMoves, query) {
        val q = query.trim().lowercase()
        cachedMoves
            .filter { it.category != MoveCategory.STATUS && (it.power ?: 0) > 0 }
            .filter { q.isEmpty() || it.displayName.lowercase().contains(q) || it.type.displayName.lowercase().contains(q) }
            .sortedByDescending { it.power ?: 0 }
            .take(60)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        shape = RoundedCornerShape(3.dp),
        title = { Text("CACHED MOVES (${filtered.size})", fontFamily = SilkscreenFontFamily, fontSize = 11.sp, color = ScannerCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search move or type") },
                    singleLine = true,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text("No cached damaging moves yet. Inspect Pokémon or run sync to cache moves.", fontSize = 11.sp, color = SlateMuted)
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(filtered, key = { it.apiName }) { mv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, TacticalBorder, RoundedCornerShape(2.dp))
                                    .background(TacticalPanel)
                                    .clickable { onPick(mv) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(mv.displayName, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                                    Text("${mv.type.shortName} · ${mv.category.name.take(4)}", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.sp, color = mv.type.color)
                                }
                                Text("${mv.power ?: 0} BP", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = TacticalAmber)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE") } }
    )
}

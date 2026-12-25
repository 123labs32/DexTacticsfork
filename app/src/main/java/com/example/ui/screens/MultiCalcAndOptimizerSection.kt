package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.InvestmentMode
import com.example.domain.KoSeverity
import com.example.domain.MetaGauntlet
import com.example.domain.MoveCategory
import com.example.domain.MultiCalcAndOptimizer
import com.example.domain.PokeType
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

@Composable
fun MultiCalcAndOptimizerSection(
    teams: List<TeamWithMembers>,
    shinyMode: Boolean,
    onApplyOptimizedSpread: (TeamMemberModel, StatsBlock) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTeamId by remember(teams) { mutableStateOf(teams.firstOrNull()?.id) }
    val activeTeam = teams.firstOrNull { it.id == selectedTeamId } ?: teams.firstOrNull()
    val members = activeTeam?.members.orEmpty()

    var selectedThreatIdx by remember { mutableIntStateOf(0) }
    var evaluateAllGauntlet by remember { mutableStateOf(false) }
    var stealthRockOn by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(InvestmentMode.CLASSIC_EV) }
    var targetHits by remember { mutableIntStateOf(2) }
    var selectedMemberIdx by remember { mutableIntStateOf(0) }

    val threats = remember(selectedThreatIdx, evaluateAllGauntlet) {
        if (evaluateAllGauntlet) MetaGauntlet.threats.take(6)
        else listOf(MetaGauntlet.threats[selectedThreatIdx.coerceIn(0, MetaGauntlet.threats.lastIndex)])
    }
    val matrixCells = remember(members, threats, stealthRockOn) {
        MultiCalcAndOptimizer.evaluateSquadVsThreats(
            members = members,
            threats = threats,
            entryHazardChipFraction = if (stealthRockOn) 0.125 else 0.0
        )
    }

    val focusMember = members.getOrNull(selectedMemberIdx.coerceIn(0, (members.size - 1).coerceAtLeast(0)))
    val focusThreat = MetaGauntlet.threats[selectedThreatIdx.coerceIn(0, MetaGauntlet.threats.lastIndex)]
    val optResult = remember(focusMember, focusThreat, mode, targetHits, stealthRockOn) {
        focusMember?.let { m ->
            val usePhys = focusThreat.statsAt50.atk >= focusThreat.statsAt50.spa
            val cat = if (usePhys) MoveCategory.PHYSICAL else MoveCategory.SPECIAL
            MultiCalcAndOptimizer.optimizeDefensiveBulk(
                defenderBase = m.baseStats,
                defenderTypes = m.types,
                defenderNature = m.nature,
                defenderLevel = m.level,
                defenderItem = m.heldItemEnum,
                defenderAbility = m.ability,
                attackerLevel = 50,
                attackerStats = focusThreat.statsAt50,
                attackerTypes = focusThreat.types,
                attackerItem = focusThreat.heldItem,
                attackerAbility = focusThreat.ability,
                moveType = focusThreat.types.firstOrNull() ?: PokeType.NORMAL,
                moveCategory = cat,
                movePower = 90,
                hitsToSurvive = targetHits,
                mode = mode,
                entryHazardDamagePct = if (stealthRockOn) 0.125 else 0.0,
                defenderPokemonId = m.pokemonId
            )
        }
    }

    @Composable
    fun MultiCalcPane(paneMod: Modifier) {
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("MULTI-CALC LAB · WHOLE SQUAD")
                        if (teams.isEmpty()) {
                            Text("Create a team first in the Teams tab to run squad-wide calculations.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(teams, key = { it.id }) { tw ->
                                    FilterChip(
                                        selected = activeTeam?.id == tw.id,
                                        onClick = { selectedTeamId = tw.id; selectedMemberIdx = 0 },
                                        label = { Text(tw.name, maxLines = 1) },
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("multicalc_team_${tw.id}")
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Include Stealth Rock (12.5%)", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                            Switch(
                                checked = stealthRockOn,
                                onCheckedChange = { stealthRockOn = it },
                                modifier = Modifier.testTag("multicalc_sr_toggle")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !evaluateAllGauntlet,
                                onClick = { evaluateAllGauntlet = false },
                                label = { Text("1 Threat") },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("multicalc_single_threat")
                            )
                            FilterChip(
                                selected = evaluateAllGauntlet,
                                onClick = { evaluateAllGauntlet = true },
                                label = { Text("Top 6 Gauntlet") },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("multicalc_gauntlet_toggle")
                            )
                        }
                        if (!evaluateAllGauntlet) {
                            val threats = remember { MetaGauntlet.threats.take(12) }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                itemsIndexed(threats, key = { idx, t -> "threat_${idx}_${t.name}" }) { i, t ->
                                    FilterChip(
                                        selected = selectedThreatIdx == i,
                                        onClick = { selectedThreatIdx = i },
                                        label = { Text(t.name, maxLines = 1) },
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            items(matrixCells, key = { "${it.memberId}_${it.threatId}_${it.moveUsedLabel}" }) { cell ->
                val sevCol = when (cell.severity) {
                    KoSeverity.OHKO -> SensorCrimson
                    KoSeverity.TWO_HKO -> TacticalAmber
                    KoSeverity.THREE_HKO -> ScannerCyan
                    KoSeverity.BULKY -> TacticalEmerald
                    KoSeverity.IMMUNE -> SlateMuted
                }
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalSurface,
                    border = BorderStroke(1.dp, sevCol.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().clickable {
                        val idx = members.indexOfFirst { it.id == cell.memberId }
                        if (idx >= 0) selectedMemberIdx = idx
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PokemonArtwork(
                            url = artworkUrlFor(cell.pokemonId, shinyMode),
                            contentDescription = cell.memberName,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cell.memberName, style = MaterialTheme.typography.titleSmall, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("vs ${cell.threatName} (${cell.moveUsedLabel})", style = MaterialTheme.typography.bodySmall, color = SlateMuted, maxLines = 1)
                            Text(
                                "${"%.1f".format(cell.minPct)}–${"%.1f".format(cell.maxPct)}% · ${if (cell.outspeedsThreat) "OUTSPEEDS" else "SLOWER"}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 11.sp,
                                color = IceWhite
                            )
                        }
                        Surface(shape = RoundedCornerShape(3.dp), color = sevCol.copy(alpha = 0.2f), border = BorderStroke(1.dp, sevCol)) {
                            Text(
                                cell.severity.code,
                                fontFamily = SilkscreenFontFamily,
                                fontSize = 10.sp,
                                color = sevCol,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun BulkOptimizerPane(paneMod: Modifier) {
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionEyebrow("BULK OPTIMIZER · REVERSE SOLVER")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            InvestmentMode.entries.forEach { m ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = { mode = m },
                                    label = { Text(m.label) },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("optimizer_mode_${m.name.lowercase()}")
                                )
                            }
                        }
                        Text("Survive incoming hits from ${focusThreat.name}:", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..4).forEach { h ->
                                OutlinedButton(
                                    onClick = { targetHits = h },
                                    shape = RoundedCornerShape(3.dp),
                                    border = BorderStroke(1.dp, if (targetHits == h) SensorCrimson else TacticalBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (targetHits == h) SensorCrimson.copy(alpha = 0.16f) else TacticalPanel
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize().weight(1f).testTag("optimizer_hits_$h")
                                ) {
                                    Text("${h}HKO", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = if (targetHits == h) SensorCrimson else IceWhite)
                                }
                            }
                        }
                        if (focusMember == null || optResult == null) {
                            Text("Select a team member from the Multi-Calc panel to compute minimum defensive bulk.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        } else {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, if (optResult.achieved) TacticalEmerald else TacticalAmber),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(focusMember.displayLabel, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                    Text(
                                        optResult.summary,
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (optResult.achieved) TacticalEmerald else TacticalAmber
                                    )
                                    Text(
                                        "Worst roll: ${"%.1f".format(optResult.worstRollDamagePct)}% · Mode: ${mode.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMuted
                                    )
                                }
                            }
                            if (optResult.achieved) {
                                Button(
                                    onClick = {
                                        val isPhys = focusThreat.statsAt50.atk >= focusThreat.statsAt50.spa
                                        val hpEv = if (mode == InvestmentMode.CHAMPIONS_SP) MultiCalcAndOptimizer.spToEv(optResult.optimalHpInvestment) else optResult.optimalHpInvestment
                                        val defEv = if (mode == InvestmentMode.CHAMPIONS_SP) MultiCalcAndOptimizer.spToEv(optResult.optimalDefInvestment) else optResult.optimalDefInvestment
                                        val nextEvs = if (isPhys) focusMember.evs.copy(hp = hpEv, def = defEv) else focusMember.evs.copy(hp = hpEv, spd = defEv)
                                        onApplyOptimizedSpread(focusMember, nextEvs)
                                    },
                                    shape = RoundedCornerShape(3.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("optimizer_apply_spread")
                                ) {
                                    Text("APPLY SPREAD TO ${focusMember.displayLabel.uppercase()}", fontFamily = SilkscreenFontFamily, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        if (maxWidth >= 760.dp) {
            Row(modifier = Modifier.fillMaxSize()) {
                MultiCalcPane(Modifier.weight(1.25f).fillMaxHeight())
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(TacticalBorder))
                BulkOptimizerPane(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            var subTab by remember { mutableIntStateOf(0) }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalSurface).padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text("Multi-Calc") },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().weight(1f)
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text("Bulk Solver") },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().weight(1f)
                    )
                }
                if (subTab == 0) MultiCalcPane(Modifier.weight(1f).fillMaxWidth())
                else BulkOptimizerPane(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.GmCardQrCodec
import com.example.domain.GmEncounterCard
import com.example.ui.components.copyPlainTextToClipboard
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface

@Composable
fun GmCardQrShareDialog(
    card: GmEncounterCard,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val payload = remember(card) { GmCardQrCodec.encode(card) }
    val matrix = remember(card) { GmCardQrCodec.encodeQrMatrix(card) }
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(3.dp),
        containerColor = TacticalSurface,
        title = {
            Text(
                "SHARE CARD · ${card.title.uppercase()}",
                fontFamily = SilkscreenFontFamily,
                fontSize = 12.sp,
                color = IceWhite
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, TacticalBorder),
                    modifier = Modifier.size(216.dp)
                ) {
                    Canvas(modifier = Modifier.padding(12.dp).size(192.dp)) {
                        val n = matrix.size
                        if (n > 0) {
                            val cellW = size.width / n
                            val cellH = size.height / n
                            for (r in 0 until n) {
                                for (c in 0 until n) {
                                    if (matrix[r][c]) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cellW, r * cellH),
                                            size = Size(cellW + 0.5f, cellH + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    "Offline DT1 compact code (${payload.length} bytes)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted
                )
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color.Black.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, TacticalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        payload,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 10.sp,
                        color = IceWhite,
                        maxLines = 4,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    copyPlainTextToClipboard(context, "DexTactics GM Card", payload)
                    copied = true
                },
                shape = RoundedCornerShape(3.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (copied) TacticalEmerald else ScannerCyan, contentColor = DarkInk),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("gm_qr_copy_button")
            ) {
                Text(if (copied) "COPIED" else "COPY CODE", fontFamily = SilkscreenFontFamily, fontSize = 10.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("CLOSE", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = SlateMuted)
            }
        }
    )
}

@Composable
fun GmCardQrImportDialog(
    onImport: (GmEncounterCard) -> Unit,
    onDismiss: () -> Unit
) {
    var rawCode by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val preview = remember(rawCode) {
        if (rawCode.isBlank()) null else GmCardQrCodec.decode(rawCode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(3.dp),
        containerColor = TacticalSurface,
        title = {
            Text("IMPORT GM CARD", fontFamily = SilkscreenFontFamily, fontSize = 12.sp, color = IceWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paste a DT1|... share code scanned from a GM QR card.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { rawCode = it; errorMsg = null },
                    label = { Text("DT1 Share Code") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("gm_import_code_input")
                )
                preview?.onSuccess { card ->
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = TacticalEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TacticalEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("${card.title} (${card.category.code})", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = TacticalEmerald)
                            Text("CR ${card.crScore} · Lv ${card.targetLevel} · ${card.slots.size} slots", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = IceWhite)
                        }
                    }
                }?.onFailure { e ->
                    Text(e.message ?: "Invalid code", style = MaterialTheme.typography.bodySmall, color = SensorCrimson)
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SensorCrimson) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val res = GmCardQrCodec.decode(rawCode)
                    res.onSuccess { card ->
                        onImport(card)
                        onDismiss()
                    }.onFailure { e ->
                        errorMsg = e.message ?: "Invalid share code."
                    }
                },
                shape = RoundedCornerShape(3.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("gm_import_confirm_button")
            ) {
                Text("SAVE CARD", fontFamily = SilkscreenFontFamily, fontSize = 10.sp)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(3.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("CANCEL", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = SlateMuted)
            }
        }
    )
}

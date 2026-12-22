package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.QrMatrixEncoder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalSurface

@Composable
fun QrCodeDialog(
    title: String,
    payload: String,
    caption: String,
    onDismiss: () -> Unit
) {
    val matrix = remember(payload) { QrMatrixEncoder.encode(payload) }
    val sizePx = matrix.size
    val quietZone = 4

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                        val totalModules = (sizePx + quietZone * 2).toFloat()
                        val modSize = this.size.width / totalModules
                        drawRect(Color.White)
                        for (r in 0 until sizePx) {
                            for (c in 0 until sizePx) {
                                if (matrix[r][c]) {
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = Offset((c + quietZone) * modSize, (r + quietZone) * modSize),
                                        size = Size(modSize + 0.5f, modSize + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

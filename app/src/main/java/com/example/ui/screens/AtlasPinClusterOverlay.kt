package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AtlasPinClusterItem
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.TacticalAmber
import kotlin.math.roundToInt

/**
 * Crisp DS pixel-framed badge rendered when multiple map pins collapse into a spatial cluster.
 * Enforces a full 48dp minimum interactive touch target while keeping the visual badge compact.
 */
@Composable
fun AtlasPinClusterBadge(
    cluster: AtlasPinClusterItem.Cluster,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(cluster.leadPin.category.colorArgb)
    val halfPx = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
    Box(
        modifier = modifier
            .offset { IntOffset((cluster.screenX - halfPx).roundToInt(), (cluster.screenY - halfPx).roundToInt()) }
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Pin cluster with ${cluster.count} locations. Tap to zoom in." }
            .testTag("atlas_pin_cluster_${cluster.count}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0A0F1A))
                .border(2.dp, TacticalAmber, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(accent.copy(alpha = 0.88f), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${cluster.count}",
                    color = IceWhite,
                    fontFamily = IbmPlexMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

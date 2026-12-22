package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.PokeType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoStatStyle
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalPanelHigh
import com.example.ui.theme.TacticalSurface

@Composable
fun TacticalPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = TacticalBorder,
    backgroundColor: Color = TacticalSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = 520f, dampingRatio = 0.78f),
        label = "card_press_scale"
    )
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(interactionSource = interactionSource, indication = androidx.compose.material3.ripple(), onClick = onClick)
                } else Modifier
            ),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun SectionEyebrow(
    title: String,
    modifier: Modifier = Modifier,
    accent: Color = ScannerCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
                .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = TacticalBorder
        )
        if (trailing != null) {
            trailing()
        }
    }
}

private fun colorBlindGlyph(type: PokeType): String = when (type) {
    PokeType.NORMAL -> "●"
    PokeType.FIRE -> "▲"
    PokeType.WATER -> "◆"
    PokeType.ELECTRIC -> "Z"
    PokeType.GRASS -> "♣"
    PokeType.ICE -> "*"
    PokeType.FIGHTING -> "■"
    PokeType.POISON -> "×"
    PokeType.GROUND -> "▼"
    PokeType.FLYING -> "△"
    PokeType.PSYCHIC -> "◎"
    PokeType.BUG -> "◈"
    PokeType.ROCK -> "⬟"
    PokeType.GHOST -> "◌"
    PokeType.DRAGON -> "⬡"
    PokeType.DARK -> "◐"
    PokeType.STEEL -> "□"
    PokeType.FAIRY -> "✦"
}

@Composable
fun TypeBadge(
    type: PokeType,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val cb = com.example.ui.theme.LocalColorBlindTypes.current
    val rawLabel = if (compact) type.shortName else type.displayName.uppercase()
    val display = if (cb) "${colorBlindGlyph(type)} $rawLabel" else rawLabel
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 6.dp else 8.dp))
            .background(type.color)
            .padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.5.dp else 4.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = display,
            fontFamily = com.example.ui.theme.IbmPlexSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 10.sp else 11.sp,
            letterSpacing = 0.4.sp,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
fun SelectableTypeChip(
    type: PokeType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) type.color else type.color.copy(alpha = 0.11f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) type.color else type.color.copy(alpha = 0.42f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (compact) type.shortName else type.displayName.uppercase(),
            fontFamily = com.example.ui.theme.IbmPlexSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.35.sp,
            color = if (selected) Color.White else type.color,
            maxLines = 1
        )
    }
}

@Composable
fun StatusBadge(
    status: MajorStatus,
    modifier: Modifier = Modifier
) {
    if (status == MajorStatus.NONE) return
    val bg = when (status) {
        MajorStatus.BURN -> Color(0xFFEA580C)
        MajorStatus.PARALYSIS -> Color(0xFFCA8A04)
        MajorStatus.POISON, MajorStatus.TOXIC -> Color(0xFF9333EA)
        MajorStatus.SLEEP -> Color(0xFF64748B)
        MajorStatus.FREEZE -> Color(0xFF0891B2)
        MajorStatus.NONE -> TacticalEmerald
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.code,
            fontFamily = com.example.ui.theme.IbmPlexSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = Color.White
        )
    }
}

@Composable
fun MultiplierPill(
    multiplier: Double,
    modifier: Modifier = Modifier
) {
    val bg: Color
    val fg: Color
    val palette = com.example.ui.theme.LocalDexColors.current
    when {
        multiplier == 0.0 -> {
            bg = palette.panelHigh
            fg = palette.inkSecondary
        }
        multiplier >= 4.0 -> {
            bg = palette.crimsonContainer
            fg = palette.crimson
        }
        multiplier >= 2.0 -> {
            bg = palette.amberContainer
            fg = palette.amber
        }
        multiplier <= 0.25 -> {
            bg = palette.emeraldContainer
            fg = palette.emerald
        }
        multiplier <= 0.5 -> {
            bg = palette.cyanContainer
            fg = palette.cyan
        }
        else -> {
            bg = palette.panel
            fg = palette.inkMuted
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.28f), RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = MainlineMechanics.formatMultiplier(multiplier),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            color = fg
        )
    }
}

@Composable
fun StatBarRow(
    label: String,
    baseValue: Int,
    calculatedValue: Int,
    barColor: Color,
    modifier: Modifier = Modifier,
    maxForBar: Float = 200f,
    natureTag: String? = null
) {
    val ratio = (baseValue / maxForBar).coerceIn(0.04f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(stiffness = 260f),
        label = "stat_bar_$label"
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.width(50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SlateMuted
            )
            if (natureTag != null) {
                Text(
                    text = natureTag,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (natureTag == "+") TacticalEmerald else SensorCrimson
                )
            }
        }
        Text(
            text = baseValue.toString().padStart(3, ' '),
            style = MonoStatStyle.copy(fontSize = 12.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.End
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(TacticalPanel)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedRatio)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(barColor.copy(alpha = 0.78f), barColor)
                        )
                    )
            )
        }
        Text(
            text = calculatedValue.toString(),
            style = MonoStatStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun TacticalHpBar(
    currentHp: Int,
    maxHp: Int,
    modifier: Modifier = Modifier,
    previewMinHp: Int? = null,
    previewMaxHp: Int? = null,
    height: Dp = 10.dp
) {
    val safeMax = maxHp.coerceAtLeast(1)
    val frac = (currentHp.toFloat() / safeMax).coerceIn(0f, 1f)
    val animatedFrac by animateFloatAsState(
        targetValue = frac,
        animationSpec = spring(stiffness = 320f, dampingRatio = 0.85f),
        label = "hp_bar"
    )
    // Delayed damage drain ghost trail (Pokémon-style settle trail on HP drop)
    val trailFrac by animateFloatAsState(
        targetValue = frac,
        animationSpec = if (frac < animatedFrac) tween(durationMillis = 520, delayMillis = 160) else tween(durationMillis = 160),
        label = "hp_trail"
    )
    val barColor = when {
        frac > 0.5f -> TacticalEmerald
        frac > 0.22f -> TacticalAmber
        else -> SensorCrimson
    }
    val ghostHighFrac = previewMaxHp?.let { (it.toFloat() / safeMax).coerceIn(0f, frac) }
    val ghostLowFrac = previewMinHp?.let { (it.toFloat() / safeMax).coerceIn(0f, frac) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(TacticalPanelHigh)
    ) {
        if (ghostHighFrac != null) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFrac)
                    .background(SensorCrimson.copy(alpha = 0.45f))
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ghostHighFrac)
                    .background(TacticalAmber.copy(alpha = 0.55f))
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ghostLowFrac ?: 0f)
                    .background(barColor)
            )
        } else {
            if (trailFrac > animatedFrac + 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(trailFrac)
                        .background(TacticalAmber.copy(alpha = 0.72f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFrac)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun PokemonArtwork(
    url: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
    accentColor: Color = ScannerCyan
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val bucketPx = remember(size, density) {
        with(density) { (size.toPx() * 1.1f).toInt().coerceIn(48, 512) }
    }
    val imageRequest = remember(url, bucketPx) {
        ImageRequest.Builder(context)
            .data(url)
            .size(bucketPx, bucketPx)
            .precision(Precision.INEXACT)
            .memoryCacheKey("${url}_$bucketPx")
            .crossfade(120)
            .build()
    }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.04f)
        )
    }
}

@Composable
fun TacticalPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = ScannerCyan
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accentColor else TacticalSurface)
            .border(
                width = 1.dp,
                color = if (selected) accentColor else TacticalBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) com.example.ui.theme.DarkInk else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier, size: Dp = 7.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

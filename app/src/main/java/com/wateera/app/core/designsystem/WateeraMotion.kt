package com.wateera.app.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class WateeraPaperStyle(val nameEn: String, val nameAr: String) {
    RULED("Ruled Paper", "ورق مخطط"),
    DOT_GRID("Dot Grid", "ورق منقّط"),
    GRAPH_GRID("Graph Grid", "ورق مربعات"),
    VINTAGE_SCROLL("Vintage Scroll", "مخطوطة تراثية"),
    CLEAN("Clean Sheet", "ورق نقي")
}

/**
 * Tactile paper-look writing surface drawn natively at 60fps via Compose Canvas.
 * Adapts smoothly to both Light parchment tones and high-contrast Dark mode paper tones.
 */
@Composable
fun WateeraPaperSurface(
    paperStyle: WateeraPaperStyle,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = WateeraTheme.colors
    val isDark = colors.canvasBg.luminance() < 0.3f

    val paperBg = when (paperStyle) {
        WateeraPaperStyle.RULED -> if (isDark) Color(0xFF1D2927) else Color(0xFFFFFDF7)
        WateeraPaperStyle.DOT_GRID -> if (isDark) Color(0xFF1A2528) else Color(0xFFFAFBF8)
        WateeraPaperStyle.GRAPH_GRID -> if (isDark) Color(0xFF18242C) else Color(0xFFF5FAFF)
        WateeraPaperStyle.VINTAGE_SCROLL -> if (isDark) Color(0xFF28231B) else Color(0xFFFBF3E0)
        WateeraPaperStyle.CLEAN -> colors.surfaceCard
    }
    val lineColor = when (paperStyle) {
        WateeraPaperStyle.RULED -> if (isDark) Color(0xFF364D49) else Color(0xFFDDE7E4)
        WateeraPaperStyle.DOT_GRID -> if (isDark) Color(0xFF476460) else Color(0xFFB8C9C4)
        WateeraPaperStyle.GRAPH_GRID -> if (isDark) Color(0xFF2B4152) else Color(0xFFD5E6F5)
        WateeraPaperStyle.VINTAGE_SCROLL -> if (isDark) Color(0xFF5C4B32) else Color(0xFFDDC79E)
        WateeraPaperStyle.CLEAN -> Color.Transparent
    }
    val marginAccent = if (isDark) Color(0xFF7B4B4B) else Color(0xFFE7A1A1)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = paperBg,
        border = BorderStroke(
            width = if (paperStyle == WateeraPaperStyle.VINTAGE_SCROLL) 1.8.dp else 1.3.dp,
            color = if (paperStyle == WateeraPaperStyle.VINTAGE_SCROLL) lineColor else colors.inkOutline
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                when (paperStyle) {
                    WateeraPaperStyle.RULED -> {
                        val spacing = 26.dp.toPx()
                        var y = spacing
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                            y += spacing
                        }
                        val marginX = 34.dp.toPx()
                        drawLine(marginAccent.copy(alpha = 0.6f), Offset(marginX, 0f), Offset(marginX, size.height), strokeWidth = 1.2.dp.toPx())
                    }
                    WateeraPaperStyle.DOT_GRID -> {
                        val step = 18.dp.toPx()
                        val r = 1.3.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            var x = step
                            while (x < size.width) {
                                drawCircle(lineColor, radius = r, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                    WateeraPaperStyle.GRAPH_GRID -> {
                        val step = 20.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
                            y += step
                        }
                        var x = step
                        while (x < size.width) {
                            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8.dp.toPx())
                            x += step
                        }
                    }
                    WateeraPaperStyle.VINTAGE_SCROLL -> {
                        val inset = 8.dp.toPx()
                        drawRect(
                            color = lineColor.copy(alpha = 0.65f),
                            topLeft = Offset(inset, inset),
                            size = androidx.compose.ui.geometry.Size(
                                (size.width - inset * 2).coerceAtLeast(0f),
                                (size.height - inset * 2).coerceAtLeast(0f)
                            ),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                        )
                        val spacing = 28.dp.toPx()
                        var y = spacing + inset
                        while (y < size.height - inset) {
                            drawLine(lineColor.copy(alpha = 0.45f), Offset(inset * 2, y), Offset(size.width - inset * 2, y), strokeWidth = 0.8.dp.toPx())
                            y += spacing
                        }
                    }
                    WateeraPaperStyle.CLEAN -> Unit
                }
            }
            content()
        }
    }
}

/**
 * Smooth animated 3-dot wave loader used inside processing overlays and buttons.
 */
@Composable
fun WateeraPulseDots(modifier: Modifier = Modifier) {
    val colors = WateeraTheme.colors
    val infinite = rememberInfiniteTransition(label = "wateeraPulse")
    val dot1 by infinite.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "d1"
    )
    val dot2 by infinite.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 160, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "d2"
    )
    val dot3 by infinite.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 320, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "d3"
    )
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size((10 * (0.65f + dot1 * 0.35f)).dp).clip(CircleShape).background(colors.primaryEmerald.copy(alpha = dot1)))
        Box(Modifier.size((10 * (0.65f + dot2 * 0.35f)).dp).clip(CircleShape).background(colors.onSecondaryLilac.copy(alpha = dot2)))
        Box(Modifier.size((10 * (0.65f + dot3 * 0.35f)).dp).clip(CircleShape).background(colors.onTertiaryLime.copy(alpha = dot3)))
    }
}

/**
 * Reusable animated processing overlay shown during Cloud Backup/Restore, Multi-Format Export, or Admin Broadcast publishing.
 */
@Composable
fun WateeraProcessingOverlay(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = WateeraTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF162321).copy(alpha = 0.42f)),
            contentAlignment = Alignment.Center
        ) {
            WateeraOutlinedCard(
                containerColor = colors.surfaceCard,
                cornerRadius = 22.dp,
                modifier = Modifier.padding(horizontal = 36.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WateeraPulseDots()
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

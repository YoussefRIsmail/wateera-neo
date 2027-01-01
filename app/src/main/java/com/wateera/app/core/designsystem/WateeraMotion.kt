package com.wateera.app.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// Wateera Fantasy Motion System (60fps GPU-deferred, RTL-aware, zero #000000)
// ─────────────────────────────────────────────────────────────────────────────

object WateeraMotionSpecs {
    val CalmEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val SilkEasing = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)

    val SilkSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 340f
    )
    val PlayfulSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val SlideSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = 380f
    )
}

/**
 * Route-aware cinematic transitions for WateeraNavHost.
 * All transforms are direction-aware (rtlSign = -1 for Arabic RTL, +1 for LTR).
 */
object WateeraTransitions {

    fun tabEnter(rtlSign: Int): EnterTransition =
        fadeIn(tween(260, easing = WateeraMotionSpecs.CalmEasing)) +
            scaleIn(initialScale = 0.955f, animationSpec = tween(320, easing = WateeraMotionSpecs.SilkEasing)) +
            slideInHorizontally(animationSpec = tween(320, easing = WateeraMotionSpecs.SilkEasing)) { rtlSign * (it / 9) }

    fun tabExit(rtlSign: Int): ExitTransition =
        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.97f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { -rtlSign * (it / 16) }

    fun tabPopEnter(rtlSign: Int): EnterTransition =
        fadeIn(tween(240, easing = WateeraMotionSpecs.CalmEasing)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(300, easing = WateeraMotionSpecs.SilkEasing)) +
            slideInHorizontally(animationSpec = tween(300, easing = WateeraMotionSpecs.SilkEasing)) { -rtlSign * (it / 10) }

    fun tabPopExit(rtlSign: Int): ExitTransition =
        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.965f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing)) { rtlSign * (it / 10) }

    fun modalEnter(): EnterTransition =
        fadeIn(tween(260, easing = WateeraMotionSpecs.CalmEasing)) +
            scaleIn(initialScale = 0.93f, transformOrigin = TransformOrigin(0.5f, 0.85f), animationSpec = tween(360, easing = WateeraMotionSpecs.SilkEasing)) +
            slideInVertically(animationSpec = tween(360, easing = WateeraMotionSpecs.SilkEasing)) { it / 5 }

    fun modalExit(): ExitTransition =
        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.95f, transformOrigin = TransformOrigin(0.5f, 0.85f), animationSpec = tween(220, easing = FastOutSlowInEasing)) +
            slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { it / 7 }

    fun detailEnter(rtlSign: Int): EnterTransition =
        fadeIn(tween(280, easing = WateeraMotionSpecs.CalmEasing)) +
            scaleIn(initialScale = 0.92f, animationSpec = tween(360, easing = WateeraMotionSpecs.SilkEasing)) +
            slideInHorizontally(animationSpec = tween(340, easing = WateeraMotionSpecs.SilkEasing)) { rtlSign * (it / 7) }

    fun detailExit(rtlSign: Int): ExitTransition =
        fadeOut(tween(200, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.94f, animationSpec = tween(240, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(animationSpec = tween(240, easing = FastOutSlowInEasing)) { -rtlSign * (it / 12) }

    fun detailPopEnter(rtlSign: Int): EnterTransition =
        fadeIn(tween(240, easing = WateeraMotionSpecs.CalmEasing)) +
            scaleIn(initialScale = 0.95f, animationSpec = tween(320, easing = WateeraMotionSpecs.SilkEasing))

    fun detailPopExit(rtlSign: Int): ExitTransition =
        fadeOut(tween(190, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.91f, animationSpec = tween(250, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(animationSpec = tween(260, easing = FastOutSlowInEasing)) { rtlSign * (it / 6) }
}

/**
 * Cascading waterfall entrance using deferred GPU `graphicsLayer` reads — zero layout thrash.
 */
fun Modifier.wateeraStaggeredReveal(
    index: Int,
    delayStepMs: Int = 36,
    initialOffsetY: Float = 28f
): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    val delayMs = (index.coerceIn(0, 10)) * delayStepMs
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 300f),
        label = "stagger_$index"
    )
    graphicsLayer {
        alpha = progress.coerceIn(0f, 1f)
        translationY = (1f - progress) * initialOffsetY
        val s = 0.96f + 0.04f * progress
        scaleX = s
        scaleY = s
    }
}

/**
 * Tactile spring bounce when pressed — pure GPU scale without interrupting child click targets.
 */
fun Modifier.wateeraPressBounce(scaleDown: Float = 0.968f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = WateeraMotionSpecs.PlayfulSpring,
        label = "pressBounce"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * Ethereal drifting emerald / lilac / lime aurora backdrop drawn on a single GPU Canvas.
 * Safe in both Light and Dark themes (never uses #000000).
 */
@Composable
fun WateeraAuroraBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val colors = WateeraTheme.colors
    val isDark = colors.canvasBg.luminance() < 0.3f
    val baseAlpha = (if (isDark) 0.16f else 0.22f) * intensity.coerceIn(0.2f, 1.5f)
    val infinite = rememberInfiniteTransition(label = "auroraBackdrop")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "auroraPhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val r1 = (w * 0.56f).coerceAtLeast(100f)
        val r2 = (w * 0.48f).coerceAtLeast(90f)
        val r3 = (w * 0.42f).coerceAtLeast(80f)

        val c1 = Offset(w * (0.24f + 0.14f * cos(phase)), h * (0.28f + 0.12f * sin(phase)))
        val c2 = Offset(w * (0.78f + 0.12f * sin(phase * 0.9f)), h * (0.34f + 0.14f * cos(phase)))
        val c3 = Offset(w * (0.52f + 0.16f * cos(phase * 1.1f + 1.4f)), h * (0.82f + 0.10f * sin(phase * 0.8f)))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.primaryEmerald.copy(alpha = baseAlpha), Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.secondaryLilac.copy(alpha = baseAlpha * 1.15f), Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.tertiaryLime.copy(alpha = baseAlpha * 0.9f), Color.Transparent),
                center = c3,
                radius = r3
            ),
            radius = r3,
            center = c3
        )
    }
}

/**
 * Rolling vertical counter transition for completion counts, streaks, XP, and timers.
 */
@Composable
fun WateeraAnimatedCounter(
    text: String,
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(240, easing = WateeraMotionSpecs.CalmEasing)) { it / 2 } + fadeIn(tween(200)))
                .togetherWith(slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160)))
                .using(SizeTransform(clip = false))
        },
        modifier = modifier,
        label = "animatedCounter"
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}

/**
 * Graceful floating particle burst drawn on Canvas whenever a task/habit is completed.
 */
@Composable
fun WateeraCelebrationBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return
    val colors = WateeraTheme.colors
    var started by remember(triggerKey) { mutableStateOf(false) }
    LaunchedEffect(triggerKey) {
        started = false
        delay(16L)
        started = true
    }
    val t by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 820, easing = WateeraMotionSpecs.SilkEasing),
        label = "celebration_$triggerKey"
    )
    if (t >= 0.99f) return
    val palette = remember(colors) {
        listOf(colors.primaryEmerald, colors.brandGold, colors.secondaryLilac, colors.tertiaryLime)
    }
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxRadius = (size.minDimension * 0.48f).coerceAtLeast(120f)
        val count = 14
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count) + (triggerKey * 0.37)
            val dist = maxRadius * (0.20f + 0.80f * t) * (if (i % 2 == 0) 1f else 0.72f)
            val px = cx + (cos(angle) * dist).toFloat()
            val py = cy + (sin(angle) * dist).toFloat() - (22f * t)
            val r = (7.dp.toPx() * (1f - t * 0.65f)).coerceAtLeast(2f)
            drawCircle(
                color = palette[i % palette.size].copy(alpha = (1f - t).coerceIn(0f, 1f)),
                radius = r,
                center = Offset(px, py)
            )
        }
    }
}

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
                            size = Size(
                                (size.width - inset * 2).coerceAtLeast(0f),
                                (size.height - inset * 2).coerceAtLeast(0f)
                            ),
                            style = Stroke(width = 1.dp.toPx())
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
 * Smooth animated 3-dot wave loader used in subtle footers and boot animations.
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
 * Premium dual-orbital animated spinner with breathing center emblem for Cloud Sync, Export, and Publishing.
 */
@Composable
fun WateeraOrbitalLoader(modifier: Modifier = Modifier) {
    val colors = WateeraTheme.colors
    val infinite = rememberInfiniteTransition(label = "orbitalLoader")
    val outerAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "outerAngle"
    )
    val innerAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "innerAngle"
    )
    val iconPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "iconPulse"
    )

    Box(modifier = modifier.size(68.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 4.dp.toPx()
            val innerInset = 10.dp.toPx()
            val innerStroke = 3.dp.toPx()

            drawArc(
                color = colors.surfaceMintTint,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = outerStroke)
            )
            drawArc(
                color = colors.primaryEmerald,
                startAngle = outerAngle,
                sweepAngle = 115f,
                useCenter = false,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.onSecondaryLilac,
                startAngle = innerAngle,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .scale(iconPulse)
                .clip(CircleShape)
                .background(colors.surfaceMintTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudSync,
                contentDescription = null,
                tint = colors.primaryEmerald,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Perfectly centered, RTL/LTR-symmetrical processing overlay with dual-orbital animation and shimmer bar.
 */
@Composable
fun WateeraProcessingOverlay(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = WateeraTheme.colors
    val infinite = rememberInfiniteTransition(label = "shimmerBar")
    val barProgress by infinite.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "barProgress"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.92f, animationSpec = WateeraMotionSpecs.PlayfulSpring),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF162321).copy(alpha = 0.46f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {},
            contentAlignment = Alignment.Center
        ) {
            WateeraOutlinedCard(
                containerColor = colors.surfaceCard,
                cornerRadius = 24.dp,
                modifier = Modifier
                    .widthIn(min = 248.dp, max = 304.dp)
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WateeraOrbitalLoader()
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMintTint),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(barProgress)
                                .clip(CircleShape)
                                .background(colors.primaryEmerald)
                        )
                    }
                }
            }
        }
    }
}

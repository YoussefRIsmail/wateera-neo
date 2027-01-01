package com.wateera.app.feature.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wateera.app.BuildConfig
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraPillBadge
import com.wateera.app.core.designsystem.WateeraPulseDots
import com.wateera.app.core.designsystem.WateeraTheme
import kotlinx.coroutines.delay

@Composable
fun WateeraSplashScreen(onFinished: () -> Unit) {
    val colors = WateeraTheme.colors
    var started by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.65f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "logoScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "contentAlpha"
    )
    val slideOffset by animateDpAsState(
        targetValue = if (started) 0.dp else 18.dp,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "slideOffset"
    )
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0.08f,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
        label = "bootProgress"
    )
    val infinite = rememberInfiniteTransition(label = "haloPulse")
    val haloScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloScale"
    )

    LaunchedEffect(Unit) {
        started = true
        delay(1220L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        com.wateera.app.core.designsystem.WateeraAuroraBackdrop(
            modifier = Modifier.fillMaxSize(),
            intensity = 1.25f
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha)
                .offset(y = slideOffset)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(haloScale)
                        .clip(RoundedCornerShape(40.dp))
                        .background(colors.surfaceMintTint.copy(alpha = 0.72f))
                )
                Box(modifier = Modifier.scale(logoScale)) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .offset(y = 4.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(colors.inkOutline)
                    )
                    Surface(
                        modifier = Modifier.size(112.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = colors.primaryEmerald,
                        border = BorderStroke(2.dp, colors.inkOutline)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.wateera_brand_logo),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.splash_brand_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.splash_brand_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            WateeraPillBadge(
                text = "v${BuildConfig.VERSION_NAME}",
                containerColor = colors.secondaryLilac,
                contentColor = colors.onSecondaryLilac
            )

            Spacer(Modifier.height(4.dp))

            // Smooth animated boot progress bar
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceMintTint)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(CircleShape)
                        .background(colors.primaryEmerald)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WateeraPulseDots()
            Text(
                text = stringResource(R.string.splash_offline_badge),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
    }
}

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
import com.wateera.app.core.designsystem.WateeraTheme
import kotlinx.coroutines.delay

@Composable
fun WateeraSplashScreen(onFinished: () -> Unit) {
    val colors = WateeraTheme.colors
    var started by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "logoScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "contentAlpha"
    )
    val ringScale by animateFloatAsState(
        targetValue = if (started) 1.06f else 0.85f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "ringScale"
    )

    LaunchedEffect(Unit) {
        started = true
        delay(1150L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .scale(ringScale)
                        .clip(RoundedCornerShape(36.dp))
                        .background(colors.surfaceMintTint)
                )
                Box(modifier = Modifier.scale(logoScale)) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .offset(y = 4.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(colors.inkOutline)
                    )
                    Surface(
                        modifier = Modifier.size(110.dp),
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
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .alpha(contentAlpha),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.primaryEmerald))
            Text(
                text = stringResource(R.string.splash_offline_badge),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
    }
}

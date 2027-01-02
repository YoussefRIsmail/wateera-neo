package com.wateera.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.LocalDate
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WateeraOutlinedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = WateeraTheme.colors.surfaceCard,
    cornerRadius: Dp = 18.dp,
    @Suppress("UNUSED_PARAMETER") borderWidth: Dp = 1.dp,
    @Suppress("UNUSED_PARAMETER") shadowOffset: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = WateeraTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .then(if (onClick != null) Modifier.wateeraPressBounce(0.978f).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, colors.dividerSubtle),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun WateeraDotGridBackground(modifier: Modifier = Modifier) {
    val colors = WateeraTheme.colors
    Box(modifier = modifier.background(colors.canvasBg))
}

@Composable
fun WateeraScreenHeader(
    title: String,
    accentColor: Color = WateeraTheme.colors.brandGold,
    onSearchClick: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = WateeraTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Wateera Signature Brand Wordmark
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.primaryEmerald,
                    maxLines = 1
                )
            }
            // Serene Pill Search Trigger
            Surface(
                onClick = onSearchClick,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.dividerSubtle)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.search_placeholder_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            WateeraIconCircleButton(Icons.Rounded.NotificationsNone, "Notifications", onNotificationClick, size = 40.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WateeraDetailTopBar(
    title: String,
    onBack: () -> Unit,
    onSearchClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    showActions: Boolean = true
) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WateeraIconCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showActions) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WateeraIconCircleButton(Icons.Rounded.Search, "Search", onSearchClick)
                WateeraIconCircleButton(Icons.Rounded.NotificationsNone, "Notifications", onNotificationClick)
            }
        }
    }
}

@Composable
fun WateeraIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    containerColor: Color = WateeraTheme.colors.surfaceCard,
    iconTint: Color = WateeraTheme.colors.textPrimary,
    size: Dp = 38.dp
) {
    val colors = WateeraTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize().size(size),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, colors.dividerSubtle)
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = contentDescription, tint = iconTint, modifier = Modifier.size(19.dp)) }
    }
}

@Composable
fun WateeraPillBadge(
    text: String,
    containerColor: Color = WateeraTheme.colors.surfaceCard,
    contentColor: Color = WateeraTheme.colors.textPrimary,
    bordered: Boolean = true,
    modifier: Modifier = Modifier
) {
    val border = if (!bordered) null else BorderStroke(1.dp, WateeraTheme.colors.dividerSubtle)
    Surface(modifier = modifier, shape = CircleShape, color = containerColor, border = border) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = contentColor, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
fun WateeraPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true, showArrow: Boolean = false) {
    val colors = WateeraTheme.colors
    val border = if (filled) null else BorderStroke(1.dp, colors.dividerSubtle)
    Surface(onClick = onClick, modifier = modifier.wateeraPressBounce(0.96f).heightIn(min = 44.dp), shape = CircleShape, color = if (filled) colors.primaryEmerald else colors.surfaceCard, border = border) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(text, style = MaterialTheme.typography.titleSmall, color = if (filled) colors.onPrimaryEmerald else colors.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
            if (showArrow) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = if (filled) colors.onPrimaryEmerald else colors.textPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun WateeraSectionHeader(title: String, countBadge: Int? = null, actionText: String? = null, onActionClick: (() -> Unit)? = null) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            if (countBadge != null) {
                Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(colors.surfaceMintTint), contentAlignment = Alignment.Center) {
                    Text(countBadge.toString(), style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
                }
            }
        }
        if (actionText != null && onActionClick != null) {
            Surface(onClick = onActionClick, shape = CircleShape, color = colors.surfaceCard, border = BorderStroke(1.dp, colors.dividerSubtle)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(actionText, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
fun WateeraColoredIconTile(icon: ImageVector, containerColor: Color, iconTint: Color, size: Dp = 40.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp)) }
}


@Composable
fun WateeraUserAvatar(
    photoPath: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = WateeraTheme.colors
    val cleanPath = remember(photoPath) { photoPath.substringBefore("?t=").trim() }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photoPath) {
        value = if (cleanPath.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val f = java.io.File(cleanPath)
                if (!f.exists()) return@runCatching null
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) {
                    sample *= 2
                }
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                android.graphics.BitmapFactory.decodeFile(f.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.secondaryLilac)
            .border(1.4.dp, colors.inkOutline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = currentBitmap,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = colors.onSecondaryLilac,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

/**
 * Returns the live [LocalDate.now] and refreshes it whenever the screen resumes
 * (e.g. after midnight while the app stayed open in memory).
 */
@Composable
fun rememberCurrentLocalDate(): LocalDate {
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = LocalDate.now()
                if (now != currentDate) currentDate = now
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return currentDate
}

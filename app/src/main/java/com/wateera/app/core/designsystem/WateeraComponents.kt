package com.wateera.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Signature Tactile Outlined Card matching the Rapid UI screenshots:
 * - Crisp 1.5dp ink outline border
 * - Tactile 2.5dp solid bottom offset shadow lip
 */
@Composable
fun WateeraOutlinedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = WateeraTheme.colors.surfaceCard,
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 1.4.dp,
    shadowOffset: Dp = 2.5.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val outline = WateeraTheme.colors.inkOutline
    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier) {
        // Tactile bottom lip shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(outline)
        )
        // Main foreground card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, outline)
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun WateeraScreenHeader(
    title: String,
    accentColor: Color = WateeraTheme.colors.onSecondaryLilac,
    onSearchClick: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = WateeraTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WateeraIconCircleButton(Icons.Rounded.Search, "Search", onSearchClick)
            WateeraIconCircleButton(Icons.Rounded.NotificationsNone, "Notifications", onNotificationClick)
        }
    }
}

@Composable
fun WateeraDetailTopBar(
    title: String,
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationClick: () -> Unit
) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WateeraIconCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WateeraIconCircleButton(Icons.Rounded.Search, "Search", onSearchClick)
            WateeraIconCircleButton(Icons.Rounded.NotificationsNone, "Notifications", onNotificationClick)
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
    Surface(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.3.dp, WateeraTheme.colors.inkOutline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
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
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = if (bordered) BorderStroke(1.1.dp, WateeraTheme.colors.inkOutline) else null
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun WateeraPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    showArrow: Boolean = false
) {
    val colors = WateeraTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 42.dp),
        shape = CircleShape,
        color = if (filled) colors.primaryEmerald else colors.surfaceCard,
        border = BorderStroke(1.4.dp, colors.inkOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = if (filled) colors.onPrimaryEmerald else colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            if (showArrow) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = if (filled) colors.onPrimaryEmerald else colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun WateeraSectionHeader(
    title: String,
    countBadge: Int? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            if (countBadge != null) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.secondaryLilac)
                        .border(1.dp, colors.inkOutline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSecondaryLilac
                    )
                }
            }
        }
        if (actionText != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.2.dp, colors.inkOutline)
            ) {
                Text(
                    text = "$actionText ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun WateeraColoredIconTile(
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    size: Dp = 40.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(1.25.dp, WateeraTheme.colors.inkOutline, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

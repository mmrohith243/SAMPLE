package com.gallerymind.ai.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import com.gallerymind.ai.ui.theme.OrangeAccent
import com.gallerymind.ai.ui.theme.PositiveLight
import com.gallerymind.ai.ui.theme.PurpleAILight
import com.gallerymind.ai.ui.theme.RedAccent

@Composable
fun GradientSuggestionCard(
    tag: String,
    headline: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = GmIcons.Scan,
) {
    val shape = RoundedCornerShape(GalleryMindTokens.AICardRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .clip(shape)
            .background(BrandGradientBrush)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Text(tag, style = GmType.CardTitle.copy(fontSize = 16.sp), color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = headline,
                    style = GmType.BannerTitle,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Icon(GmIcons.Next, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun StatisticCard(
    value: String,
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(GalleryMindTokens.CardRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(shape)
            .background(backgroundColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = value,
                style = GmType.StatValue,
                color = colors.ink,
                maxLines = 1
            )
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
        Text(
            text = label,
            style = GmType.Label,
            color = colors.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@Composable
fun ActionRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = GmIcons.Next,
    iconTint: Color? = null,
    iconBgColor: Color? = null,
    backgroundColor: Color? = null,
    thumbnailUri: String? = null,
    isSensitiveBlurred: Boolean = false,
    showUnreadDot: Boolean = false,
    showChevron: Boolean = true,
    toggleChecked: Boolean? = null,
    onToggleChange: ((Boolean) -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(GalleryMindTokens.CardRadius)
    val effectiveTint = iconTint ?: colors.primaryBlue
    val effectiveIconBg = iconBgColor ?: if (effectiveTint == colors.aiPurple || effectiveTint == PurpleAILight) colors.lavender else if (effectiveTint == colors.danger || effectiveTint == RedAccent) colors.alertRedBg else colors.tintBlue
    val hasSubtitle = !subtitle.isNullOrBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (hasSubtitle) 78.dp else 64.dp)
            .clip(shape)
            .background(backgroundColor ?: colors.surface)
            .then(
                if (onClick != null && toggleChecked == null) Modifier.clickable(onClick = onClick)
                else if (toggleChecked != null && onToggleChange != null) Modifier.clickable { onToggleChange(!toggleChecked) }
                else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            if (thumbnailUri != null) {
                PhotoThumbnail(
                    uri = thumbnailUri,
                    contentDescription = title,
                    cornerRadius = 12.dp,
                    blurSensitive = isSensitiveBlurred,
                    modifier = Modifier.size(56.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(effectiveIconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = effectiveTint, modifier = Modifier.size(22.dp))
                }
            }
            if (showUnreadDot) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(colors.aiPurple)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GmType.CardTitle,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (hasSubtitle) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle.orEmpty(),
                    style = GmType.Supporting,
                    color = colors.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            trailingContent != null -> trailingContent()
            toggleChecked != null && onToggleChange != null -> SettingsToggle(
                checked = toggleChecked,
                onCheckedChange = onToggleChange
            )
            showChevron && onClick != null -> Icon(
                GmIcons.Next, null, tint = colors.caption, modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun TaskCard(
    title: String,
    subtitle: String,
    priority: String,
    completed: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sourceImageUri: String? = null,
    isSensitiveBlurred: Boolean = false,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(GalleryMindTokens.CardRadius)
    val priorityBarColor = when (priority.lowercase()) {
        "high" -> RedAccent
        "medium" -> OrangeAccent
        else -> PositiveLight
    }
    val checkBg by animateColorAsState(
        targetValue = if (completed) colors.primaryBlue else colors.track,
        animationSpec = tween(200),
        label = "taskCheck"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .clip(shape)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Checkbox, onClick = onToggleComplete),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(checkBg),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(GmIcons.Check, "Completed", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GmType.CardTitle.copy(
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (completed) colors.caption else colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = GmType.Supporting,
                color = colors.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (completed) colors.positive else priorityBarColor)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (completed) "Done" else priority,
                    style = GmType.Tiny,
                    color = if (completed) colors.positive else priorityBarColor
                )
            }
        }
        if (sourceImageUri != null) {
            Spacer(Modifier.width(10.dp))
            PhotoThumbnail(
                uri = sourceImageUri,
                contentDescription = title,
                cornerRadius = 12.dp,
                blurSensitive = isSensitiveBlurred,
                modifier = Modifier.size(56.dp)
            )
        }
    }
}

@Composable
fun PhotoThumbnail(
    uri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = GalleryMindTokens.GridImageRadius,
    isAnalysed: Boolean = false,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    blurSensitive: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.tintBlue)
            .then(
                if (isSelected) Modifier.border(3.dp, colors.primaryBlue, shape) else Modifier
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(Uri.parse(uri))
                .crossfade(true)
                .size(360)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurSensitive) Modifier.blur(18.dp) else Modifier)
        )
        if (blurSensitive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A).copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(GmIcons.Shield, "Sensitive content hidden", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        if (isAnalysed && !selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(BrandGradientBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(GmIcons.Scan, "Analysed", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.primaryBlue else Color.Black.copy(alpha = 0.45f))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(GmIcons.Check, "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
fun AlbumCard(
    title: String,
    countText: String,
    coverUri: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = GmIcons.Gallery,
    onRenameClick: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(182.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = colors.surface,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(colors.tintBlue),
                contentAlignment = Alignment.Center
            ) {
                if (coverUri != null) {
                    PhotoThumbnail(
                        uri = coverUri,
                        contentDescription = title,
                        cornerRadius = 0.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(fallbackIcon, null, tint = colors.primaryBlue.copy(alpha = 0.7f), modifier = Modifier.size(36.dp))
                }
                if (onRenameClick != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(onClick = onRenameClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Edit", style = GmType.Tiny, color = Color.White)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(title, style = GmType.CardTitle, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(countText, style = GmType.Caption, color = colors.caption, maxLines = 1)
            }
        }
    }
}

@Composable
fun ScreenshotNoticeCard(
    header: String,
    title: String,
    footer: String,
    accentColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    uri: String? = null,
    isAnalysed: Boolean = false,
    isSensitiveBlurred: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(16.dp)
    if (uri != null) {
        PhotoThumbnail(
            uri = uri,
            contentDescription = title,
            cornerRadius = 16.dp,
            isAnalysed = isAnalysed,
            blurSensitive = isSensitiveBlurred,
            onClick = onClick,
            modifier = modifier
        )
        return
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(accentColor)
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(header, style = GmType.Tiny, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(modifier = Modifier.padding(10.dp).weight(1f, fill = false)) {
            Text(title, style = GmType.Caption, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(0.8f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFAFBFD3)))
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth(0.6f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFAFBFD3)))
            Spacer(Modifier.height(8.dp))
            Text(footer, style = GmType.Tiny, color = accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun CircularProgressCard(
    totalTasks: Int,
    completedTasks: Int,
    pendingTasks: Int,
    overdueTasks: Int,
    modifier: Modifier = Modifier,
) {
    val progressTarget = if (totalTasks > 0) completedTasks.toFloat() / totalTasks.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "completionArc"
    )
    val percentage = (animatedProgress * 100).toInt()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(GalleryMindTokens.AICardRadius))
            .background(BrandGradientBrush)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 11.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    drawArc(
                        color = Color.White.copy(alpha = 0.25f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$percentage%",
                    style = GmType.AppBarTitle.copy(fontSize = 23.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.width(24.dp))
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = "$totalTasks ${if (totalTasks == 1) "task" else "tasks"}",
                    style = GmType.StatValue,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "$completedTasks completed",
                    style = GmType.BodyLarge,
                    color = Color.White.copy(alpha = 0.95f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$pendingTasks pending  •  $overdueTasks overdue",
                    style = GmType.Body,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
fun NotificationCard(
    title: String,
    subtitle: String,
    timeLabel: String,
    icon: ImageVector,
    unread: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    ActionRow(
        title = title,
        subtitle = "$subtitle  •  $timeLabel",
        icon = icon,
        iconTint = if (unread) colors.aiPurple else colors.primaryBlue,
        backgroundColor = if (unread) colors.lavender else colors.surface,
        showUnreadDot = unread,
        showChevron = onDelete == null,
        trailingContent = if (onDelete != null) {
            {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", fontSize = 18.sp, color = colors.caption)
                }
            }
        } else null,
        onClick = onClick,
        modifier = modifier
    )
}

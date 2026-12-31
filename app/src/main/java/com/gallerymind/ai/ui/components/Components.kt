package com.gallerymind.ai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gallerymind.ai.ui.theme.BluePressed
import com.gallerymind.ai.ui.theme.BluePrimaryLight
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.DangerLight
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import com.gallerymind.ai.ui.theme.InkLight
import com.gallerymind.ai.ui.theme.PositiveLight
import com.gallerymind.ai.ui.theme.PurpleAILight

enum class ButtonVisualState {
    DEFAULT, SELECTED, PRESSED, DISABLED, LOADING, SUCCESS, ERROR
}

@Composable
fun GalleryMindLogo(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    cornerRadius: Dp = 24.dp,
    iconSize: Dp = 56.dp,
    showShadow: Boolean = true,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showShadow) Modifier.shadow(12.dp, shape, ambientColor = BluePrimaryLight.copy(alpha = 0.25f), spotColor = PurpleAILight.copy(alpha = 0.25f))
                else Modifier
            )
            .clip(shape)
            .background(BrandGradientBrush),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = GmIcons.Logo,
            contentDescription = "GalleryMind AI logo",
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun BaseActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isGradient: Boolean = false,
    baseColor: Color,
    contentColor: Color,
    state: ButtonVisualState = ButtonVisualState.DEFAULT,
    leadingIcon: ImageVector? = null,
    height: Dp = GalleryMindTokens.PrimaryButtonHeight,
    cornerRadius: Dp = GalleryMindTokens.CardRadius,
) {
    val colors = GalleryMindTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val effectiveState = when {
        state == ButtonVisualState.DEFAULT && isPressed -> ButtonVisualState.PRESSED
        else -> state
    }
    val enabled = effectiveState != ButtonVisualState.DISABLED && effectiveState != ButtonVisualState.LOADING
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = tween(120),
        label = "btnScale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    val solidBg = when (effectiveState) {
        ButtonVisualState.SELECTED -> PurpleAILight
        ButtonVisualState.PRESSED -> if (baseColor == BluePrimaryLight) BluePressed else baseColor.copy(alpha = 0.88f)
        ButtonVisualState.DISABLED -> colors.disabledBg
        ButtonVisualState.SUCCESS -> PositiveLight
        ButtonVisualState.ERROR -> DangerLight
        else -> baseColor
    }
    val useGrad = isGradient && effectiveState == ButtonVisualState.DEFAULT
    val useGradPressed = isGradient && effectiveState == ButtonVisualState.PRESSED
    val fg = when (effectiveState) {
        ButtonVisualState.DISABLED -> colors.caption
        ButtonVisualState.SELECTED, ButtonVisualState.SUCCESS, ButtonVisualState.ERROR -> Color.White
        else -> contentColor
    }
    val bgModifier = when {
        useGrad -> Modifier.background(BrandGradientBrush, shape)
        useGradPressed -> Modifier.background(
            Brush.linearGradient(listOf(BluePressed, Color(0xFF6D28D9))),
            shape
        )
        else -> Modifier.background(solidBg, shape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .scale(scale)
            .clip(shape)
            .then(bgModifier)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (effectiveState == ButtonVisualState.LOADING) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.4.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (effectiveState == ButtonVisualState.SUCCESS) {
                    Icon(GmIcons.Check, null, tint = fg, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                } else if (leadingIcon != null) {
                    Icon(leadingIcon, null, tint = fg, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = GmType.Button,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonVisualState = ButtonVisualState.DEFAULT,
    leadingIcon: ImageVector? = null,
) {
    BaseActionButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        baseColor = BluePrimaryLight,
        contentColor = Color.White,
        state = state,
        leadingIcon = leadingIcon
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonVisualState = ButtonVisualState.DEFAULT,
    leadingIcon: ImageVector? = null,
    textColor: Color? = null,
    containerColor: Color? = null,
) {
    val colors = GalleryMindTokens.colors
    BaseActionButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        baseColor = containerColor ?: colors.tintBlue,
        contentColor = textColor ?: colors.primaryBlue,
        state = state,
        leadingIcon = leadingIcon
    )
}

@Composable
fun GradientAIButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonVisualState = ButtonVisualState.DEFAULT,
    leadingIcon: ImageVector? = null,
) {
    BaseActionButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        isGradient = true,
        baseColor = BluePrimaryLight,
        contentColor = Color.White,
        state = state,
        leadingIcon = leadingIcon
    )
}

@Composable
fun DarkActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ButtonVisualState = ButtonVisualState.DEFAULT,
    leadingIcon: ImageVector? = null,
) {
    val colors = GalleryMindTokens.colors
    BaseActionButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        baseColor = if (colors.isDark) Color(0xFF334155) else InkLight,
        contentColor = Color.White,
        state = state,
        leadingIcon = leadingIcon
    )
}

@Composable
fun GmFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 0.dp,
    height: Dp = 44.dp,
    leadingIcon: ImageVector? = null,
) {
    val colors = GalleryMindTokens.colors
    val bg by animateColorAsState(
        targetValue = if (selected) BluePrimaryLight else colors.track,
        animationSpec = tween(180),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else colors.caption,
        animationSpec = tween(180),
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .heightIn(min = height)
            .then(if (minWidth > 0.dp) Modifier.width(minWidth) else Modifier)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = GmType.Label,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GalleryMindSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search photos, text and tasks",
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(GalleryMindTokens.SearchBarRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(GalleryMindTokens.SearchBarHeight)
            .then(
                if (onClick != null && readOnly) Modifier.clip(shape).clickable(onClick = onClick)
                else Modifier
            ),
        shape = shape,
        color = colors.surface,
        shadowElevation = if (colors.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = GmIcons.Search,
                contentDescription = "Search",
                tint = colors.caption,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = GmType.Body,
                        color = colors.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (readOnly) {
                    if (query.isNotEmpty()) {
                        Text(
                            text = query,
                            style = GmType.Body,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = GmType.Body.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.primaryBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (query.isNotEmpty() && !readOnly) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", fontSize = 18.sp, color = colors.caption)
                }
            } else if (trailingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onTrailingClick?.invoke() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(trailingIcon, null, tint = colors.primaryBlue, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun CustomTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val colors = GalleryMindTokens.colors
    val shape = RoundedCornerShape(16.dp)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .clip(shape)
                .background(colors.surface)
                .border(
                    width = if (errorText != null) 1.5.dp else 1.dp,
                    color = if (errorText != null) colors.danger else colors.divider.copy(alpha = 0.6f),
                    shape = shape
                )
                .then(
                    if (onClick != null && readOnly) Modifier.clickable(onClick = onClick) else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = GmType.Caption, color = colors.caption)
                    Spacer(Modifier.height(4.dp))
                    if (readOnly) {
                        Text(
                            text = value.ifEmpty { placeholder },
                            style = GmType.BodyLarge.copy(fontSize = 15.sp),
                            color = if (value.isEmpty()) colors.caption.copy(alpha = 0.7f) else colors.ink
                        )
                    } else {
                        Box {
                            if (value.isEmpty() && placeholder.isNotEmpty()) {
                                Text(
                                    placeholder,
                                    style = GmType.BodyLarge.copy(fontSize = 15.sp),
                                    color = colors.caption.copy(alpha = 0.6f)
                                )
                            }
                            BasicTextField(
                                value = value,
                                onValueChange = onValueChange,
                                singleLine = singleLine,
                                minLines = minLines,
                                textStyle = GmType.BodyLarge.copy(fontSize = 15.sp, color = colors.ink),
                                cursorBrush = SolidColor(colors.primaryBlue),
                                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                if (showChevron) {
                    Icon(GmIcons.Next, null, tint = colors.caption, modifier = Modifier.size(20.dp))
                }
            }
        }
        if (errorText != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = errorText,
                style = GmType.Caption,
                color = colors.danger,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
fun SettingsToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalleryMindTokens.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) BluePrimaryLight else colors.track,
        animationSpec = tween(180),
        label = "toggleTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = tween(180),
        label = "toggleThumb"
    )
    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset, top = 4.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun LoadingDots(
    modifier: Modifier = Modifier,
    dotColor: Color = Color.White,
    dotSize: Dp = 12.dp,
) {
    val transition = rememberInfiniteTransition(label = "loadingDots")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = index * 180, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot$index"
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    message: String = "Loading...",
) {
    val colors = GalleryMindTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = colors.primaryBlue, strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(message, style = GmType.Body, color = colors.caption)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    darkSurface: Boolean = false,
) {
    val colors = GalleryMindTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = GmType.SectionHeading,
            color = if (darkSurface) Color.White else colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = actionLabel,
                    style = GmType.Label.copy(fontSize = 14.sp),
                    color = colors.primaryBlue
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = GmIcons.Scan,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
        color = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.lavender),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = colors.aiPurple, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = GmType.CardTitle.copy(fontSize = 16.sp), color = colors.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = GmType.Supporting, color = colors.caption, textAlign = TextAlign.Center)
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                SecondaryButton(text = actionText, onClick = onAction)
            }
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val colors = GalleryMindTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
        color = colors.alertRedBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(message, style = GmType.CardTitle, color = colors.danger, textAlign = TextAlign.Center)
            if (onRetry != null) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.danger)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("Retry", style = GmType.Label, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun PriorityBadge(
    priority: String,
    modifier: Modifier = Modifier,
) {
    val colors = GalleryMindTokens.colors
    val (bg, fg) = when (priority.lowercase()) {
        "high", "overdue", "urgent", "conflict" -> colors.alertRedBg to colors.danger
        "medium", "soon" -> colors.alertAmberBg to colors.warning
        "low", "completed", "done" -> colors.alertGreenBg to colors.positive
        else -> colors.tintBlue to colors.primaryBlue
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(priority, style = GmType.Caption.copy(fontSize = 12.sp), color = fg, maxLines = 1)
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
) {
    val colors = GalleryMindTokens.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.track.copy(alpha = alpha))
    )
}

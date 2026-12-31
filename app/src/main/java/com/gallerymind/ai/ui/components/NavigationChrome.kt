package com.gallerymind.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gallerymind.ai.ui.theme.BluePrimaryLight
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import com.gallerymind.ai.ui.theme.PurpleAILight

enum class BottomTab(val label: String, val icon: ImageVector) {
    HOME("Home", GmIcons.Home),
    GALLERY("Gallery", GmIcons.Gallery),
    SCAN("AI Scan", GmIcons.Scan),
    TASKS("Tasks", GmIcons.Tasks),
    PROFILE("Profile", GmIcons.Profile),
}

@Composable
fun CustomTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailingIcon: ImageVector? = null,
    trailingTint: Color? = null,
    trailingText: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    darkSurface: Boolean = false,
) {
    val colors = GalleryMindTokens.colors
    val fg = if (darkSurface) Color.White else colors.ink
    val bg = if (darkSurface) colors.viewerBg else colors.canvas
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bg)
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(GmIcons.Back, contentDescription = "Back", tint = fg, modifier = Modifier.size(24.dp))
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = GmType.AppBarTitle,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )
        if (trailingText != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onTrailingClick)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = trailingText,
                    style = GmType.Button,
                    color = colors.primaryBlue
                )
            }
        } else if (trailingIcon != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onTrailingClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = "Action",
                    tint = trailingTint ?: if (darkSurface) Color.White else colors.aiPurple,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

@Composable
fun CustomBottomNavigation(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalleryMindTokens.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .shadow(
                elevation = 0.dp,
                ambientColor = Color.Transparent
            )
    ) {
        // Subtle top hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.divider.copy(alpha = 0.65f))
                .align(Alignment.TopCenter)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(78.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                if (tab == BottomTab.SCAN) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(role = Role.Tab) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = (-12).dp)
                                .size(56.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = CircleShape,
                                    ambientColor = BluePrimaryLight.copy(alpha = 0.35f),
                                    spotColor = PurpleAILight.copy(alpha = 0.35f)
                                )
                                .clip(CircleShape)
                                .background(BrandGradientBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            style = GmType.Caption.copy(fontSize = 11.sp),
                            color = colors.aiPurple,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.offset(y = (-6).dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Tab) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSelected) colors.primaryBlue else Color.Transparent)
                        )
                        Spacer(Modifier.height(12.dp))
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) colors.primaryBlue else colors.caption,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tab.label,
                            style = GmType.Caption.copy(fontSize = 12.sp),
                            color = if (isSelected) colors.primaryBlue else colors.caption,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScanFloatingButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .size(GalleryMindTokens.FabSize)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = BluePrimaryLight.copy(alpha = 0.35f),
                spotColor = PurpleAILight.copy(alpha = 0.35f)
            )
            .clip(CircleShape)
            .background(BrandGradientBrush)
            .clickable(role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

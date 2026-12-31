package com.gallerymind.ai.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.ActivityLogEntity
import com.gallerymind.ai.data.entity.UserProfileEntity
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.InfoOverlayDialog
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * SCREEN 29 — PROFILE (Real stats, real 7-day activity chart, real device storage summary)
 */
@Composable
fun ProfileScreen(
    profile: UserProfileEntity?,
    displayNameFallback: String,
    roleFallback: String,
    analysedCount: Int,
    completedTasksCount: Int,
    activeReminderCount: Int,
    mediaStorageBytes: Long,
    analysisStorageBytes: Long,
    activityLogs: List<ActivityLogEntity>,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onUpdateAvatar: (String, String, String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var showStorageDialog by remember { mutableStateOf(false) }

    val name = profile?.displayName?.ifBlank { displayNameFallback }?.ifBlank { "GalleryMind User" }
        ?: displayNameFallback.ifBlank { "GalleryMind User" }
    val role = profile?.role?.ifBlank { roleFallback } ?: roleFallback

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onUpdateAvatar(name, role, uri.toString())
    }

    // Build 7-day activity counts from real ActivityLogEntity rows
    val today = LocalDate.now()
    val weeklyBars = remember(activityLogs, today) {
        val countsByDate = activityLogs.groupBy { DateTimeUtils.epochToLocalDate(it.timestamp) }
            .mapValues { it.value.size }
        (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val label = when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "M"
                DayOfWeek.TUESDAY -> "T"
                DayOfWeek.WEDNESDAY -> "W"
                DayOfWeek.THURSDAY -> "T"
                DayOfWeek.FRIDAY -> "F"
                DayOfWeek.SATURDAY -> "S"
                DayOfWeek.SUNDAY -> "S"
            }
            Triple(label, countsByDate[date] ?: 0, daysAgo == 0)
        }
    }
    val maxCount = (weeklyBars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Profile",
            onBack = onBack,
            trailingIcon = GmIcons.Menu,
            onTrailingClick = onOpenSettings
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(BrandGradientBrush)
                    .clickable {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!profile?.avatarUri.isNullOrBlank()) {
                    PhotoThumbnail(
                        uri = profile!!.avatarUri!!,
                        contentDescription = "Profile photo",
                        cornerRadius = 56.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val initials = name.split(" ").filter { it.isNotBlank() }.take(2)
                        .joinToString("") { it.first().uppercase() }.ifEmpty { "G" }
                    Text(initials, style = GmType.SplashTitle, color = Color.White)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(name, style = GmType.LargeHeading, color = colors.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(role, style = GmType.BodyLarge, color = colors.caption, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            SecondaryButton(text = "Edit profile", onClick = onEditProfile)
            Spacer(Modifier.height(16.dp))

            // Real Statistics Card
            Surface(
                shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStat(analysedCount.toString(), "Analysed", Modifier.weight(1f))
                    ProfileStat(completedTasksCount.toString(), "Completed", Modifier.weight(1f))
                    ProfileStat(activeReminderCount.toString(), "Reminders", Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader(title = "This week")
            Spacer(Modifier.height(8.dp))

            // Weekly Activity Bar Chart matching Figma Screen 29
            Surface(
                shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
                color = colors.tintBlue,
                modifier = Modifier.fillMaxWidth().height(156.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyBars.forEach { (label, count, isToday) ->
                        val heightFraction = if (count == 0) 0.10f else (count.toFloat() / maxCount.toFloat()).coerceIn(0.18f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(94.dp * heightFraction)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isToday) colors.aiPurple else colors.primaryBlue)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(label, style = GmType.Caption, color = colors.caption)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            ActionRow(
                title = "Storage",
                subtitle = "${DateTimeUtils.formatFileSize(mediaStorageBytes)} indexed on this device",
                icon = GmIcons.Gallery,
                onClick = { showStorageDialog = true }
            )
            Spacer(Modifier.height(12.dp))
            ActionRow(
                title = "Privacy",
                subtitle = "ContextGuard AI",
                icon = GmIcons.Shield,
                onClick = onOpenPrivacy
            )
            Spacer(Modifier.height(12.dp))
            ActionRow(
                title = "Application settings",
                subtitle = "Appearance and alerts",
                icon = GmIcons.Menu,
                onClick = onOpenSettings
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showStorageDialog) {
        InfoOverlayDialog(
            title = "Device storage",
            message = "${DateTimeUtils.formatFileSize(mediaStorageBytes)} referenced photos\n${DateTimeUtils.formatFileSize(analysisStorageBytes)} local analysis database & cache",
            primaryText = "Open Privacy",
            secondaryText = "Close",
            onPrimary = {
                showStorageDialog = false
                onOpenPrivacy()
            },
            onDismiss = { showStorageDialog = false }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = GalleryMindTokens.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = GmType.StatValue, color = colors.aiPurple)
        Spacer(Modifier.height(4.dp))
        Text(label, style = GmType.Label, color = colors.caption)
    }
}

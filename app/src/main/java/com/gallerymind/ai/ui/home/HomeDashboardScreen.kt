package com.gallerymind.ai.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gallerymind.ai.ai.deadlineguard.DeadlineUrgency
import com.gallerymind.ai.ai.deadlineguard.TaskUrgencyInfo
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.MediaItemEntity
import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import com.gallerymind.ai.data.entity.UserProfileEntity
import com.gallerymind.ai.ui.TaskStats
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GalleryMindSearchBar
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.GradientSuggestionCard
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.components.StatisticCard
import com.gallerymind.ai.ui.components.TaskCard
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import com.gallerymind.ai.ui.theme.RedAccent
import java.time.LocalDate
import java.util.Locale

/**
 * SCREEN 07 — HOME DASHBOARD
 * Every statistic and preview comes strictly from real Room/MediaStore application state.
 */
@Composable
fun HomeDashboardScreen(
    profile: UserProfileEntity?,
    displayNameFallback: String,
    unreadNotifications: Int,
    photoCount: Int,
    screenshotCount: Int,
    taskStats: TaskStats,
    activeSuggestionCount: Int,
    recentPhotos: List<MediaItemEntity>,
    recentScreenshots: List<MediaItemEntity>,
    analysedMap: Map<Long, ScreenshotAnalysisEntity>,
    evaluatedTasks: List<TaskUrgencyInfo>,
    hideSensitivePreviews: Boolean,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenScreenshots: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenDeadlines: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskComplete: (Long) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val effectiveName = profile?.displayName?.ifBlank { displayNameFallback } ?: displayNameFallback
    val greeting = DateTimeUtils.greetingForCurrentHour(effectiveName)
    val unanalysedCount = recentScreenshots.count { it.id !in analysedMap }

    val bannerHeadline = when {
        activeSuggestionCount > 0 -> "$activeSuggestionCount ${if (activeSuggestionCount == 1) "suggestion ready" else "suggestions ready"}\nfor your review."
        unanalysedCount > 0 -> "$unanalysedCount ${if (unanalysedCount == 1) "screenshot" else "screenshots"} may contain\nimportant deadlines."
        screenshotCount == 0 -> "Pick or capture a screenshot\nto extract tasks offline."
        else -> "All analysed screenshots are\norganised and up to date."
    }

    val upcomingDeadlines = evaluatedTasks.filter {
        it.urgency == DeadlineUrgency.OVERDUE ||
            it.urgency == DeadlineUrgency.CRITICAL ||
            it.urgency == DeadlineUrgency.SOON
    }.take(2)

    val today = LocalDate.now()
    val todayTasks = evaluatedTasks.filter { info ->
        !info.task.isCompleted && info.task.dueDateMillis?.let { DateTimeUtils.epochToLocalDate(it) == today } == true
    }.ifEmpty {
        evaluatedTasks.filter { !it.task.isCompleted }.take(2)
    }.take(2)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            start = GalleryMindTokens.ScreenHorizontalPadding,
            end = GalleryMindTokens.ScreenHorizontalPadding,
            top = 12.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(BrandGradientBrush)
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profile?.avatarUri.isNullOrBlank()) {
                        PhotoThumbnail(
                            uri = profile!!.avatarUri!!,
                            contentDescription = "Profile",
                            cornerRadius = 26.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val initials = effectiveName.trim()
                            .split(" ")
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }
                            .ifEmpty { "G" }
                        Text(initials, style = GmType.SectionHeading, color = Color.White)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = greeting,
                    style = GmType.AppBarTitle,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenNotifications),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(GmIcons.Bell, "Notifications", tint = colors.ink, modifier = Modifier.size(24.dp))
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 2.dp)
                                .clip(CircleShape)
                                .background(RedAccent)
                        )
                    }
                }
            }
        }

        // Search bar
        item {
            GalleryMindSearchBar(
                query = "",
                onQueryChange = {},
                readOnly = true,
                onClick = onOpenSearch
            )
        }

        // SnapAction AI Gradient Suggestion Banner
        item {
            GradientSuggestionCard(
                tag = "SnapAction AI",
                headline = bannerHeadline,
                onClick = onOpenScan
            )
        }

        // 2x2 Statistic Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatisticCard(
                        value = String.format(Locale.ENGLISH, "%,d", photoCount),
                        label = "Photos",
                        icon = GmIcons.Gallery,
                        backgroundColor = colors.tintBlue,
                        iconTint = colors.primaryBlue,
                        onClick = onOpenGallery,
                        modifier = Modifier.weight(1f)
                    )
                    StatisticCard(
                        value = String.format(Locale.ENGLISH, "%,d", screenshotCount),
                        label = "Screenshots",
                        icon = GmIcons.Camera,
                        backgroundColor = colors.lavender,
                        iconTint = colors.aiPurple,
                        onClick = onOpenScreenshots,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatisticCard(
                        value = taskStats.pending.toString(),
                        label = "Pending tasks",
                        icon = GmIcons.Tasks,
                        backgroundColor = colors.statGreenBg,
                        iconTint = colors.positive,
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                    StatisticCard(
                        value = taskStats.upcomingDeadlines.toString(),
                        label = "Upcoming deadlines",
                        icon = GmIcons.Time,
                        backgroundColor = colors.statOrangeBg,
                        iconTint = colors.warning,
                        onClick = onOpenDeadlines,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent photos
        item {
            SectionHeader(title = "Recent photos", actionLabel = "See all", onAction = onOpenGallery)
            Spacer(Modifier.height(8.dp))
            if (recentPhotos.isEmpty()) {
                EmptyState(
                    title = "No photos yet",
                    subtitle = "Grant media access or use Photo Picker to browse your photos locally.",
                    icon = GmIcons.Gallery,
                    actionText = "Open Gallery",
                    onAction = onOpenGallery
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing)) {
                    recentPhotos.take(3).forEach { media ->
                        val analysis = analysedMap[media.id]
                        PhotoThumbnail(
                            uri = media.contentUri,
                            contentDescription = media.displayName,
                            isAnalysed = analysis != null,
                            blurSensitive = hideSensitivePreviews && analysis?.hasSensitiveInfo == true,
                            onClick = { onOpenPhoto(media.id) },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    }
                    repeat((3 - recentPhotos.take(3).size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick actions
        item {
            SectionHeader(title = "Quick actions")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(text = "Groups", selected = false, onClick = onOpenGroups, modifier = Modifier.weight(1f))
                GmFilterChip(text = "Calendar", selected = false, onClick = onOpenCalendar, modifier = Modifier.weight(1f))
                GmFilterChip(text = "Saved", selected = false, onClick = onOpenFavourites, modifier = Modifier.weight(1f))
            }
        }

        // Recent screenshots
        item {
            SectionHeader(title = "Recent screenshots", actionLabel = "See all", onAction = onOpenScreenshots)
            Spacer(Modifier.height(8.dp))
            if (recentScreenshots.isEmpty()) {
                EmptyState(
                    title = "No screenshots detected",
                    subtitle = "Scan a screenshot from your device or capture a notice with the camera.",
                    icon = GmIcons.Camera,
                    actionText = "Scan Screenshot",
                    onAction = onOpenScan
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(GalleryMindTokens.GridSpacing)) {
                    recentScreenshots.take(3).forEach { shot ->
                        val analysis = analysedMap[shot.id]
                        PhotoThumbnail(
                            uri = shot.contentUri,
                            contentDescription = shot.displayName,
                            isAnalysed = analysis != null,
                            blurSensitive = hideSensitivePreviews && analysis?.hasSensitiveInfo == true,
                            onClick = { onOpenPhoto(shot.id) },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.82f)
                        )
                    }
                    repeat((3 - recentScreenshots.take(3).size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Upcoming deadlines
        item {
            SectionHeader(title = "Upcoming deadlines", actionLabel = "See all", onAction = onOpenDeadlines)
            Spacer(Modifier.height(8.dp))
            if (upcomingDeadlines.isEmpty()) {
                EmptyState(
                    title = "No urgent deadlines",
                    subtitle = "Scan an assignment or event screenshot to track deadlines automatically.",
                    icon = GmIcons.Time
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    upcomingDeadlines.forEach { info ->
                        val dueText = info.task.dueDateMillis?.let {
                            "${info.remainingLabel}  •  ${info.task.category}"
                        } ?: info.task.category
                        TaskCard(
                            title = info.task.title,
                            subtitle = dueText,
                            priority = if (info.urgency == DeadlineUrgency.OVERDUE) "High" else info.task.priority,
                            completed = info.task.isCompleted,
                            sourceImageUri = info.task.sourceMediaUri,
                            isSensitiveBlurred = hideSensitivePreviews && info.task.isSensitive,
                            onToggleComplete = { onToggleTaskComplete(info.task.id) },
                            onClick = { onOpenTask(info.task.id) }
                        )
                    }
                }
            }
        }

        // Today's tasks
        item {
            SectionHeader(title = "Today’s tasks", actionLabel = "See all", onAction = onOpenTasks)
            Spacer(Modifier.height(8.dp))
            if (todayTasks.isEmpty()) {
                EmptyState(
                    title = "All caught up",
                    subtitle = "Create a task or scan a screenshot with SnapAction AI.",
                    icon = GmIcons.Tasks
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    todayTasks.forEach { info ->
                        val sub = info.task.dueDateMillis?.let {
                            "${DateTimeUtils.formatRelativeDay(it)}, ${DateTimeUtils.formatTime(it)}  •  ${info.task.category}"
                        } ?: info.task.category
                        TaskCard(
                            title = info.task.title,
                            subtitle = sub,
                            priority = info.task.priority,
                            completed = info.task.isCompleted,
                            sourceImageUri = info.task.sourceMediaUri,
                            isSensitiveBlurred = hideSensitivePreviews && info.task.isSensitive,
                            onToggleComplete = { onToggleTaskComplete(info.task.id) },
                            onClick = { onOpenTask(info.task.id) }
                        )
                    }
                }
            }
        }
    }
}

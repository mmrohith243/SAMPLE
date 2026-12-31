package com.gallerymind.ai.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.NotificationEntity
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.NotificationCard
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import java.time.LocalDate

/**
 * SCREEN 27 — NOTIFICATIONS
 */
@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (Long) -> Unit,
    onOpenNotification: (NotificationEntity) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)

    val todayList = notifications.filter { DateTimeUtils.epochToLocalDate(it.createdAt) == today }
    val yesterdayList = notifications.filter { DateTimeUtils.epochToLocalDate(it.createdAt) == yesterday }
    val earlierList = notifications.filter { DateTimeUtils.epochToLocalDate(it.createdAt) < yesterday }

    fun iconFor(type: String) = when (type) {
        "SUGGESTION" -> GmIcons.Scan
        "CONFLICT" -> GmIcons.Time
        "REVISED" -> GmIcons.Date
        "COMPLETED" -> GmIcons.Check
        else -> GmIcons.Bell
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Notifications",
            onBack = onBack,
            trailingIcon = GmIcons.Menu,
            onTrailingClick = onOpenSettings
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = GalleryMindTokens.ScreenHorizontalPadding,
                end = GalleryMindTokens.ScreenHorizontalPadding,
                top = 8.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    EmptyState(
                        title = "All caught up",
                        subtitle = "Task reminders, deadline alerts, conflict warnings, and AI suggestions will appear here.",
                        icon = GmIcons.Bell
                    )
                }
            } else {
                if (todayList.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Today", actionLabel = "Mark all read", onAction = onMarkAllRead)
                    }
                    items(todayList, key = { it.id }) { item ->
                        NotificationCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            timeLabel = DateTimeUtils.formatTime(item.createdAt),
                            icon = iconFor(item.type),
                            unread = !item.isRead,
                            onDelete = { onDeleteNotification(item.id) },
                            onClick = { onOpenNotification(item) }
                        )
                    }
                }
                if (yesterdayList.isNotEmpty()) {
                    item { SectionHeader(title = "Yesterday") }
                    items(yesterdayList, key = { it.id }) { item ->
                        NotificationCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            timeLabel = DateTimeUtils.formatTime(item.createdAt),
                            icon = iconFor(item.type),
                            unread = !item.isRead,
                            onDelete = { onDeleteNotification(item.id) },
                            onClick = { onOpenNotification(item) }
                        )
                    }
                }
                if (earlierList.isNotEmpty()) {
                    item { SectionHeader(title = "Earlier") }
                    items(earlierList, key = { it.id }) { item ->
                        NotificationCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            timeLabel = DateTimeUtils.formatShortDate(item.createdAt),
                            icon = iconFor(item.type),
                            unread = !item.isRead,
                            onDelete = { onDeleteNotification(item.id) },
                            onClick = { onOpenNotification(item) }
                        )
                    }
                }
            }
            item {
                SecondaryButton(text = "Notification settings", onClick = onOpenSettings)
            }
        }
    }
}

package com.gallerymind.ai.ui.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.DeadlineRevisionEntity
import com.gallerymind.ai.data.entity.GroupMediaCrossRef
import com.gallerymind.ai.data.entity.SmartGroupEntity
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.ConfirmationDialog
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GradientAIButton
import com.gallerymind.ai.ui.components.PrimaryButton
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.theme.BrandGradientBrush
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType

/**
 * SCREEN 23 — GROUPMIND AI (TF-IDF + Cosine Similarity Smart Clusters)
 */
@Composable
fun GroupMindScreen(
    groups: List<SmartGroupEntity>,
    crossRefs: List<GroupMediaCrossRef>,
    pendingRevisionCount: Int,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
    onRecomputeGroups: () -> Unit,
    onRenameGroup: (Long, String) -> Unit,
    onMergeGroups: (Long, Long) -> Unit,
    onOpenRevisedNotices: () -> Unit,
    onOpenScreenshots: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var selectedGroup by remember { mutableStateOf<SmartGroupEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "GroupMind AI", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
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
            item {
                Text("Related Information,\nTogether", style = GmType.LargeHeading, color = colors.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Grouped automatically on-device using TF-IDF keyword extraction and cosine similarity.",
                    style = GmType.Supporting,
                    color = colors.caption
                )
            }
            if (groups.isEmpty()) {
                item {
                    EmptyState(
                        title = "No smart groups yet",
                        subtitle = "Analyse two or more screenshots and GroupMind AI will cluster related subjects automatically.",
                        icon = GmIcons.Scan,
                        actionText = "Refresh Groups",
                        onAction = onRecomputeGroups
                    )
                }
            } else {
                items(groups, key = { it.id }) { group ->
                    val count = crossRefs.count { it.groupId == group.id }
                    ActionRow(
                        title = group.name,
                        subtitle = "$count ${if (count == 1) "screenshot" else "screenshots"}  •  ${group.taskCount} tasks  •  ${DateTimeUtils.formatRelativeAgo(group.updatedAt)}",
                        thumbnailUri = group.coverUri,
                        icon = GmIcons.Gallery,
                        onClick = {
                            selectedGroup = group
                            renameText = group.name
                        }
                    )
                }
            }
            item {
                GradientAIButton(
                    text = if (pendingRevisionCount > 0) "Review revised notice ($pendingRevisionCount)" else "Review revised notice",
                    onClick = onOpenRevisedNotices
                )
            }
            item {
                SecondaryButton(
                    text = "Recompute smart groups",
                    onClick = onRecomputeGroups
                )
            }
        }
    }

    selectedGroup?.let { target ->
        val mergeCandidates = groups.filter { it.id != target.id }
        ConfirmationDialog(
            title = "Manage group",
            message = "Rename this group or open screenshots.",
            confirmText = "Save name",
            onConfirm = {
                onRenameGroup(target.id, renameText)
                selectedGroup = null
            },
            onDismiss = { selectedGroup = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CustomTextField(label = "Group name", value = renameText, onValueChange = { renameText = it })
                if (mergeCandidates.isNotEmpty()) {
                    SecondaryButton(
                        text = "Merge into \"${mergeCandidates.first().name}\"",
                        onClick = {
                            onMergeGroups(target.id, mergeCandidates.first().id)
                            selectedGroup = null
                        }
                    )
                }
                SecondaryButton(
                    text = "View screenshots",
                    onClick = {
                        selectedGroup = null
                        onOpenScreenshots()
                    }
                )
            }
        }
    }
}

/**
 * SCREEN 24 — REVISED NOTICE DETECTION
 */
@Composable
fun RevisedNoticeScreen(
    revisionId: Long,
    allRevisions: List<DeadlineRevisionEntity>,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onResolveRevision: (revisionId: Long, action: String, onDone: () -> Unit) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val target = remember(revisionId, allRevisions) {
        allRevisions.firstOrNull { it.id == revisionId }
            ?: allRevisions.firstOrNull { it.status == "PENDING" }
            ?: allRevisions.firstOrNull()
    }
    var confirmUpdate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "Revised notice", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (target == null) {
                Text("No Revised Notices", style = GmType.LargeHeading, color = colors.ink)
                EmptyState(
                    title = "No conflicting deadlines found",
                    subtitle = "When two screenshots refer to the same assignment with different dates, GroupMind AI flags them here for review.",
                    icon = GmIcons.Date
                )
            } else {
                Text("Updated Deadline Found", style = GmType.LargeHeading, color = colors.ink)
                Text(
                    "Two notices refer to the same assignment.\nConfirm which date you want to keep. (Similarity: ${(target.similarityScore * 100).toInt()}%)",
                    style = GmType.Body,
                    color = colors.caption
                )
                SectionHeader(
                    title = "Original notice",
                    actionLabel = "View original",
                    onAction = { onOpenPhoto(target.originalMediaId) }
                )
                ActionRow(
                    title = target.title,
                    subtitle = DateTimeUtils.formatFullDate(target.originalDeadlineMillis),
                    icon = GmIcons.Date,
                    iconTint = colors.caption,
                    onClick = { onOpenPhoto(target.originalMediaId) }
                )
                SectionHeader(
                    title = "Revised notice",
                    actionLabel = "View revised",
                    onAction = { onOpenPhoto(target.revisedMediaId) }
                )
                ActionRow(
                    title = target.title,
                    subtitle = DateTimeUtils.formatFullDate(target.revisedDeadlineMillis),
                    icon = GmIcons.Date,
                    iconTint = colors.positive,
                    backgroundColor = colors.revisedGreenBg,
                    onClick = { onOpenPhoto(target.revisedMediaId) }
                )
                Spacer(Modifier.height(6.dp))
                GradientAIButton(
                    text = "Update existing task",
                    onClick = { confirmUpdate = true }
                )
                SecondaryButton(
                    text = "Keep existing deadline",
                    onClick = { onResolveRevision(target.id, "KEPT_ORIGINAL", onBack) }
                )
                SecondaryButton(
                    text = "Create separate task",
                    onClick = { onResolveRevision(target.id, "SEPARATED", onBack) }
                )
                SecondaryButton(
                    text = "Dismiss",
                    onClick = { onResolveRevision(target.id, "DISMISSED", onBack) }
                )

                val history = allRevisions.filter { it.status != "PENDING" }
                if (history.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(title = "Revision history")
                    history.forEach { item ->
                        ActionRow(
                            title = item.title,
                            subtitle = "${DateTimeUtils.formatShortDate(item.originalDeadlineMillis)} → ${DateTimeUtils.formatShortDate(item.revisedDeadlineMillis)}  •  ${item.status}",
                            icon = GmIcons.Time,
                            showChevron = false
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmUpdate && target != null) {
        ConfirmationDialog(
            title = "Update deadline?",
            message = "Move the due date from ${DateTimeUtils.formatFullDate(target.originalDeadlineMillis)} to ${DateTimeUtils.formatFullDate(target.revisedDeadlineMillis)} and reschedule active reminders?",
            confirmText = "Confirm",
            onConfirm = {
                confirmUpdate = false
                onResolveRevision(target.id, "UPDATED", onBack)
            },
            onDismiss = { confirmUpdate = false }
        )
    }
}

/**
 * SCREEN 25 — CONTEXTGUARD AI (Privacy controls & local analysis management)
 */
@Composable
fun ContextGuardScreen(
    analysedCount: Int,
    sensitiveCount: Int,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenScreenshots: () -> Unit,
    onToggleHideSensitive: (Boolean) -> Unit,
    onClearExtractedText: () -> Unit,
    onDeleteAnalysisHistory: () -> Unit,
    onOpenScan: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var confirmClearText by remember { mutableStateOf(false) }
    var confirmDeleteHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "ContextGuard AI", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Your Privacy, Your Control", style = GmType.LargeHeading, color = colors.ink)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(GalleryMindTokens.AICardRadius))
                    .background(BrandGradientBrush)
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(GmIcons.Shield, null, tint = Color.White, modifier = Modifier.size(64.dp))
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("On-device analysis", style = GmType.BannerTitle, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Only selected photos are read.\nNo account is required.\n$sensitiveCount sensitive items flagged.",
                        style = GmType.Body,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
            ActionRow(
                title = "Selected photos",
                subtitle = "Manage permissions",
                icon = GmIcons.Gallery,
                onClick = onOpenPermissions
            )
            ActionRow(
                title = "Hide sensitive previews",
                subtitle = "Blurs OTPs, IDs & financial cards",
                icon = GmIcons.Shield,
                toggleChecked = hideSensitivePreviews,
                onToggleChange = onToggleHideSensitive
            )
            ActionRow(
                title = "Analysed images",
                subtitle = "$analysedCount ${if (analysedCount == 1) "screenshot" else "screenshots"}",
                icon = GmIcons.Gallery,
                onClick = onOpenScreenshots
            )
            ActionRow(
                title = "Clear extracted text",
                icon = GmIcons.Text,
                iconTint = colors.danger,
                onClick = { confirmClearText = true }
            )
            ActionRow(
                title = "Delete analysis history",
                icon = GmIcons.Time,
                iconTint = colors.danger,
                onClick = { confirmDeleteHistory = true }
            )
            Text(
                "Removing analysis keeps your original images safe on this device.",
                style = GmType.Supporting,
                color = colors.caption
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmClearText) {
        ConfirmationDialog(
            title = "Clear extracted text?",
            message = "Recognised OCR text and saved snippets will be cleared. Original photos stay on this device.",
            confirmText = "Confirm",
            isDestructive = true,
            onConfirm = {
                confirmClearText = false
                onClearExtractedText()
            },
            onDismiss = { confirmClearText = false }
        )
    }
    if (confirmDeleteHistory) {
        ConfirmationDialog(
            title = "Clear local data?",
            message = "Analysis history, smart groups, and revision detections will be deleted. Original photos will stay on this device.",
            confirmText = "Confirm",
            isDestructive = true,
            onConfirm = {
                confirmDeleteHistory = false
                onDeleteAnalysisHistory()
            },
            onDismiss = { confirmDeleteHistory = false }
        )
    }
}

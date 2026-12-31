package com.gallerymind.ai.ui.tasks

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.ai.deadlineguard.DeadlineUrgency
import com.gallerymind.ai.ai.deadlineguard.TaskUrgencyInfo
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.MediaItemEntity
import com.gallerymind.ai.data.entity.ReminderEntity
import com.gallerymind.ai.data.entity.ScreenshotAnalysisEntity
import com.gallerymind.ai.data.entity.TaskEntity
import com.gallerymind.ai.ui.TaskStats
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.CircularProgressCard
import com.gallerymind.ai.ui.components.ConfirmationDialog
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.GradientSuggestionCard
import com.gallerymind.ai.ui.components.InfoOverlayDialog
import com.gallerymind.ai.ui.components.PhotoThumbnail
import com.gallerymind.ai.ui.components.PrimaryButton
import com.gallerymind.ai.ui.components.PriorityBadge
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.components.SelectionOptionDialog
import com.gallerymind.ai.ui.components.TaskCard
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * SCREEN 16 — NEW / EDIT TASK
 */
@Composable
fun NewTaskScreen(
    existingTask: TaskEntity?,
    sourceMedia: MediaItemEntity?,
    sourceAnalysis: ScreenshotAnalysisEntity?,
    onBack: () -> Unit,
    onViewMyTasks: () -> Unit = onBack,
    onSaveTask: (TaskEntity, (Long) -> Unit) -> Unit,
    onOpenReminderForTask: (Long) -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val context = LocalContext.current
    val colors = GalleryMindTokens.colors
    val isEdit = existingTask != null

    var title by remember(existingTask, sourceAnalysis) {
        mutableStateOf(existingTask?.title ?: sourceAnalysis?.suggestedTitle.orEmpty())
    }
    var description by remember(existingTask, sourceAnalysis) {
        mutableStateOf(existingTask?.description ?: sourceAnalysis?.suggestedDescription.orEmpty())
    }
    var category by remember(existingTask, sourceAnalysis) {
        mutableStateOf(existingTask?.category ?: sourceAnalysis?.detectedCategory ?: "Education")
    }
    val defaultDueMillis = existingTask?.dueDateMillis ?: sourceAnalysis?.detectedDeadlineMillis
    var selectedDate by remember(defaultDueMillis) {
        mutableStateOf(defaultDueMillis?.let { DateTimeUtils.epochToLocalDate(it) } ?: LocalDate.now().plusDays(1))
    }
    var selectedTime by remember(defaultDueMillis) {
        mutableStateOf(defaultDueMillis?.let { DateTimeUtils.epochToLocalTime(it) } ?: LocalTime.of(17, 0))
    }
    var priority by remember(existingTask, sourceAnalysis) {
        mutableStateOf(existingTask?.priority ?: sourceAnalysis?.suggestedPriority ?: "High")
    }
    var reminderLabel by remember(existingTask) {
        mutableStateOf(existingTask?.reminderLabel ?: "1 day before")
    }
    var notes by remember(existingTask) { mutableStateOf(existingTask?.notes.orEmpty()) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var savedTaskId by remember { mutableStateOf<Long?>(null) }

    val categories = listOf("Education", "Project", "Meetings", "Events", "Documents", "Finance", "Personal")
    val reminderOptions = listOf("None", "10 minutes before", "1 hour before", "1 day before", "3 days before")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = if (isEdit) "Edit task" else "New task", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomTextField(
                label = "Task title",
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null) titleError = null
                },
                placeholder = "e.g., Computer Vision Assignment",
                errorText = titleError
            )
            CustomTextField(
                label = "Description",
                value = description,
                onValueChange = { description = it },
                placeholder = "Add task details or instructions",
                singleLine = false,
                minLines = 2
            )
            CustomTextField(
                label = "Category",
                value = category,
                onValueChange = {},
                readOnly = true,
                showChevron = true,
                onClick = { showCategoryDialog = true }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = selectedDate.format(DateTimeUtils.shortDateFormatter),
                    selected = true,
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> selectedDate = LocalDate.of(y, m + 1, d) },
                            selectedDate.year, selectedDate.monthValue - 1, selectedDate.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = DateTimeUtils.formatTime(selectedTime),
                    selected = true,
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, min -> selectedTime = LocalTime.of(h, min) },
                            selectedTime.hour, selectedTime.minute, false
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            SectionHeader(title = "Priority")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Low", "Medium", "High").forEach { level ->
                    GmFilterChip(
                        text = level,
                        selected = priority == level,
                        onClick = { priority = level },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            ActionRow(
                title = "Reminder",
                subtitle = reminderLabel,
                icon = GmIcons.Bell,
                onClick = { showReminderDialog = true }
            )

            val attachedUri = existingTask?.sourceMediaUri ?: sourceMedia?.contentUri
            val attachedId = existingTask?.sourceMediaId ?: sourceMedia?.id
            if (attachedUri != null && attachedId != null) {
                ActionRow(
                    title = "Source image",
                    subtitle = "Screenshot attached",
                    thumbnailUri = attachedUri,
                    onClick = { onOpenPhoto(attachedId) }
                )
            }

            CustomTextField(
                label = "Notes",
                value = notes,
                onValueChange = { notes = it },
                placeholder = "Additional notes or submission checklist",
                singleLine = false,
                minLines = 2
            )

            Spacer(Modifier.height(6.dp))
            PrimaryButton(
                text = if (isEdit) "Update task" else "Save task",
                onClick = {
                    if (title.isBlank()) {
                        titleError = "Please enter a task title"
                        return@PrimaryButton
                    }
                    val dueEpoch = DateTimeUtils.toEpochMillis(selectedDate, selectedTime)
                    val entity = (existingTask ?: TaskEntity(title = title.trim())).copy(
                        title = title.trim(),
                        description = description.trim(),
                        category = category,
                        priority = priority,
                        dueDateMillis = dueEpoch,
                        hasTime = true,
                        reminderLabel = reminderLabel,
                        notes = notes.trim(),
                        sourceMediaId = attachedId,
                        sourceMediaUri = attachedUri,
                        isSensitive = sourceAnalysis?.hasSensitiveInfo ?: existingTask?.isSensitive ?: false
                    )
                    onSaveTask(entity) { newId -> savedTaskId = newId }
                }
            )
            SecondaryButton(text = "Cancel", onClick = onBack)
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showCategoryDialog) {
        SelectionOptionDialog(
            title = "Category",
            options = categories,
            selectedOption = category,
            onSelect = {
                category = it
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false }
        )
    }
    if (showReminderDialog) {
        SelectionOptionDialog(
            title = "Reminder",
            options = reminderOptions,
            selectedOption = reminderLabel,
            onSelect = {
                reminderLabel = it
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false }
        )
    }
    savedTaskId?.let { id ->
        InfoOverlayDialog(
            title = if (isEdit) "Task updated" else "Task created",
            message = "$title is in My Tasks.",
            primaryText = "View My Tasks",
            secondaryText = "Customise Reminder",
            onPrimary = {
                savedTaskId = null
                onViewMyTasks()
            },
            onDismiss = {
                savedTaskId = null
                onOpenReminderForTask(id)
            }
        )
    }
}

/**
 * SCREEN 17 — MY TASKS
 */
@Composable
fun MyTasksScreen(
    stats: TaskStats,
    evaluatedTasks: List<TaskUrgencyInfo>,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDeadlineGuard: () -> Unit,
    onOpenTaskDetails: (Long) -> Unit,
    onToggleComplete: (Long) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var filter by remember { mutableStateOf("Upcoming") }
    val today = LocalDate.now()

    val filtered = remember(evaluatedTasks, filter) {
        when (filter) {
            "Today" -> evaluatedTasks.filter { info ->
                !info.task.isCompleted && info.task.dueDateMillis?.let { DateTimeUtils.epochToLocalDate(it) == today } == true
            }
            "Upcoming" -> evaluatedTasks.filter { !it.task.isCompleted }
            "Completed" -> evaluatedTasks.filter { it.task.isCompleted }
            else -> evaluatedTasks
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "My Tasks",
            onBack = onBack,
            trailingIcon = GmIcons.Date,
            onTrailingClick = onOpenCalendar
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = GalleryMindTokens.ScreenHorizontalPadding,
                end = GalleryMindTokens.ScreenHorizontalPadding,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CircularProgressCard(
                    totalTasks = stats.total,
                    completedTasks = stats.completed,
                    pendingTasks = stats.pending,
                    overdueTasks = stats.overdue
                )
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    listOf("Today", "Upcoming", "Completed", "All tasks").forEach { tab ->
                        GmFilterChip(text = tab, selected = filter == tab, onClick = { filter = tab })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        title = "No tasks in $filter",
                        subtitle = "Tap + to add a task or scan a screenshot with SnapAction AI.",
                        icon = GmIcons.Tasks
                    )
                }
            } else {
                items(filtered, key = { it.task.id }) { info ->
                    val sub = info.task.dueDateMillis?.let {
                        "${DateTimeUtils.formatRelativeDay(it)}, ${DateTimeUtils.formatTime(it)}   •   ${info.task.category}"
                    } ?: info.task.category
                    TaskCard(
                        title = info.task.title,
                        subtitle = sub,
                        priority = info.task.priority,
                        completed = info.task.isCompleted,
                        sourceImageUri = info.task.sourceMediaUri,
                        isSensitiveBlurred = hideSensitivePreviews && info.task.isSensitive,
                        onToggleComplete = { onToggleComplete(info.task.id) },
                        onClick = { onOpenTaskDetails(info.task.id) }
                    )
                }
            }
            item {
                ActionRow(
                    title = "DeadlineGuard AI",
                    subtitle = "${stats.upcomingDeadlines} urgent or upcoming ${if (stats.upcomingDeadlines == 1) "deadline" else "deadlines"}",
                    icon = GmIcons.Time,
                    iconTint = colors.aiPurple,
                    onClick = onOpenDeadlineGuard
                )
            }
        }
    }
}

/**
 * SCREEN 18 — TASK DETAILS
 */
@Composable
fun TaskDetailsScreen(
    task: TaskEntity?,
    reminders: List<ReminderEntity>,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onToggleComplete: (Long) -> Unit,
    onEditTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onOpenReminder: (Long) -> Unit,
    onOpenDeadlineGuard: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onOpenScan: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (task == null) {
        Column(Modifier.fillMaxSize().background(colors.canvas)) {
            CustomTopAppBar(title = "Task details", onBack = onBack)
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyState(title = "Task not found", subtitle = "This task may have been deleted.")
            }
        }
        return
    }

    val activeReminder = reminders.firstOrNull { !it.isCancelled }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(
            title = "Task details",
            onBack = onBack,
            trailingIcon = GmIcons.Scan,
            onTrailingClick = onOpenScan
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(task.title, style = GmType.LargeHeading, color = colors.ink)
            if (task.description.isNotBlank()) {
                Text(task.description, style = GmType.BodyLarge, color = colors.caption)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityBadge("${task.priority} priority")
                PriorityBadge(if (task.isCompleted) "Completed" else "Pending")
            }
            ActionRow(
                title = task.dueDateMillis?.let { DateTimeUtils.formatFullDate(it) } ?: "No deadline set",
                subtitle = task.dueDateMillis?.let { "${DateTimeUtils.formatTime(it)}   •   DeadlineGuard AI" } ?: "Tap to manage",
                icon = GmIcons.Time,
                iconTint = colors.danger,
                iconBgColor = colors.alertRedBg,
                onClick = onOpenDeadlineGuard
            )
            ActionRow(
                title = "Reminder",
                subtitle = activeReminder?.let {
                    "${DateTimeUtils.formatShortDate(it.triggerAtMillis)} at ${DateTimeUtils.formatTime(it.triggerAtMillis)}"
                } ?: task.reminderLabel.ifBlank { "Tap to set reminder" },
                icon = GmIcons.Bell,
                onClick = { onOpenReminder(task.id) }
            )
            if (task.notes.isNotBlank()) {
                ActionRow(
                    title = "Notes",
                    subtitle = task.notes,
                    icon = GmIcons.Text,
                    showChevron = false
                )
            }
            if (task.sourceMediaUri != null && task.sourceMediaId != null) {
                SectionHeader(
                    title = "Original instructions",
                    actionLabel = "Open",
                    onAction = { onOpenPhoto(task.sourceMediaId) }
                )
                PhotoThumbnail(
                    uri = task.sourceMediaUri,
                    contentDescription = task.title,
                    blurSensitive = hideSensitivePreviews && task.isSensitive,
                    onClick = { onOpenPhoto(task.sourceMediaId) },
                    modifier = Modifier.fillMaxWidth().height(194.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            PrimaryButton(
                text = if (task.isCompleted) "Reopen task" else "Mark as completed",
                onClick = { onToggleComplete(task.id) }
            )
            SecondaryButton(text = "Edit task", onClick = { onEditTask(task.id) })
            SecondaryButton(
                text = "Delete task",
                textColor = colors.danger,
                containerColor = colors.alertRedBg,
                onClick = { showDeleteConfirm = true }
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "Delete task?",
            message = "This will permanently remove \"${task.title}\" and cancel its scheduled reminders.",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteTask(task.id)
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

/**
 * SCREEN 19 — DEADLINEGUARD AI
 */
@Composable
fun DeadlineGuardScreen(
    evaluatedTasks: List<TaskUrgencyInfo>,
    onBack: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onManageReminders: (Long) -> Unit,
) {
    val colors = GalleryMindTokens.colors
    val today = LocalDate.now()
    val upcoming = evaluatedTasks.filter {
        it.urgency == DeadlineUrgency.CRITICAL || it.urgency == DeadlineUrgency.SOON || it.urgency == DeadlineUrgency.UPCOMING
    }
    val overdue = evaluatedTasks.filter { it.urgency == DeadlineUrgency.OVERDUE }
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val dateFmt = DateTimeFormatter.ofPattern("d EEE", Locale.ENGLISH)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "DeadlineGuard AI", onBack = onBack, trailingIcon = GmIcons.Date, onTrailingClick = onOpenCalendar)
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
                Text("Stay Ahead of\nYour Deadlines", style = GmType.LargeHeading, color = colors.ink)
            }
            item {
                val firstUrgent = upcoming.firstOrNull() ?: overdue.firstOrNull()
                GradientSuggestionCard(
                    tag = "DeadlineGuard AI",
                    headline = if (firstUrgent != null) {
                        "Set an early reminder for\n${firstUrgent.task.title}."
                    } else {
                        "All deadlines are clear.\nGreat job staying organised!"
                    },
                    onClick = { firstUrgent?.let { onManageReminders(it.task.id) } ?: onOpenCalendar() }
                )
            }
            item {
                SectionHeader(
                    title = "${today.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${today.year}",
                    actionLabel = "Calendar",
                    onAction = onOpenCalendar
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    (0..3).forEach { offset ->
                        val d = today.plusDays(offset.toLong())
                        GmFilterChip(
                            text = d.format(dateFmt),
                            selected = selectedDayOffset == offset,
                            onClick = { selectedDayOffset = offset },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item { SectionHeader(title = "Coming up") }
            if (upcoming.isEmpty()) {
                item {
                    EmptyState(title = "No upcoming deadlines", subtitle = "Tasks with deadlines will appear here with urgency indicators.", icon = GmIcons.Time)
                }
            } else {
                items(upcoming, key = { "up_${it.task.id}" }) { info ->
                    val (bg, tint) = when (info.urgency) {
                        DeadlineUrgency.CRITICAL -> colors.alertRedBg to colors.danger
                        DeadlineUrgency.SOON -> colors.alertAmberBg to colors.warning
                        else -> colors.alertGreenBg to colors.positive
                    }
                    ActionRow(
                        title = info.task.title,
                        subtitle = "${info.remainingLabel}  •  Suggested: ${info.suggestedEarlyAlertLabel}",
                        icon = if (info.urgency == DeadlineUrgency.CRITICAL) GmIcons.Time else GmIcons.Date,
                        iconTint = tint,
                        backgroundColor = bg,
                        onClick = { onOpenTask(info.task.id) }
                    )
                }
            }
            if (overdue.isNotEmpty()) {
                item { SectionHeader(title = "Overdue") }
                items(overdue, key = { "ov_${it.task.id}" }) { info ->
                    ActionRow(
                        title = info.task.title,
                        subtitle = info.remainingLabel,
                        icon = GmIcons.Time,
                        iconTint = colors.danger,
                        backgroundColor = colors.alertRedBg,
                        onClick = { onOpenTask(info.task.id) }
                    )
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    text = "Manage reminders",
                    onClick = {
                        val targetId = (upcoming.firstOrNull() ?: overdue.firstOrNull() ?: evaluatedTasks.firstOrNull())?.task?.id ?: -1L
                        onManageReminders(targetId)
                    }
                )
            }
        }
    }
}

/**
 * SCREEN 20 — SET REMINDER
 */
@Composable
fun SetReminderScreen(
    task: TaskEntity?,
    hideSensitivePreviews: Boolean,
    onBack: () -> Unit,
    onSaveReminder: (taskId: Long, offsetLabel: String, triggerMillis: Long, repeatRule: String, notifEnabled: Boolean, onSaved: () -> Unit) -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val context = LocalContext.current
    val colors = GalleryMindTokens.colors

    if (task == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
        ) {
            CustomTopAppBar(title = "Set reminder", onBack = onBack)
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Task not found",
                    subtitle = "Choose an existing task from My Tasks to schedule a reminder.",
                    actionText = "Go Back",
                    onAction = onBack
                )
            }
        }
        return
    }

    val dueMillis = task.dueDateMillis ?: DateTimeUtils.toEpochMillis(LocalDate.now().plusDays(1), LocalTime.of(17, 0))
    val dueDate = DateTimeUtils.epochToLocalDate(dueMillis)
    val dueTime = DateTimeUtils.epochToLocalTime(dueMillis)

    var selectedPreset by remember { mutableStateOf("1 day") }
    var reminderDate by remember { mutableStateOf(dueDate.minusDays(1)) }
    var reminderTime by remember { mutableStateOf(dueTime) }
    var repeatRule by remember { mutableStateOf("Once") }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var showSavedDialog by remember { mutableStateOf(false) }

    fun applyPreset(preset: String) {
        selectedPreset = preset
        val targetMillis = when (preset) {
            "10 minutes" -> dueMillis - 10L * 60_000L
            "1 hour" -> dueMillis - 60L * 60_000L
            "1 day" -> dueMillis - 24L * 60 * 60_000L
            "3 days" -> dueMillis - 3L * 24 * 60 * 60_000L
            else -> DateTimeUtils.toEpochMillis(reminderDate, reminderTime)
        }
        reminderDate = DateTimeUtils.epochToLocalDate(targetMillis)
        reminderTime = DateTimeUtils.epochToLocalTime(targetMillis)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "Set reminder", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionRow(
                title = task?.title ?: "Select a task",
                subtitle = "Due ${DateTimeUtils.formatFullDate(dueMillis)} at ${DateTimeUtils.formatTime(dueMillis)}",
                icon = GmIcons.Tasks,
                showChevron = false
            )

            SectionHeader(title = "Remind me before")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("10 minutes", "1 hour", "1 day").forEach { preset ->
                    GmFilterChip(text = preset, selected = selectedPreset == preset, onClick = { applyPreset(preset) }, modifier = Modifier.weight(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(text = "3 days", selected = selectedPreset == "3 days", onClick = { applyPreset("3 days") }, modifier = Modifier.weight(1f))
                GmFilterChip(text = "Custom", selected = selectedPreset == "Custom", onClick = { selectedPreset = "Custom" }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GmFilterChip(
                    text = reminderDate.format(DateTimeUtils.shortDateFormatter),
                    selected = true,
                    onClick = {
                        selectedPreset = "Custom"
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> reminderDate = LocalDate.of(y, m + 1, d) },
                            reminderDate.year, reminderDate.monthValue - 1, reminderDate.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )
                GmFilterChip(
                    text = DateTimeUtils.formatTime(reminderTime),
                    selected = true,
                    onClick = {
                        selectedPreset = "Custom"
                        TimePickerDialog(
                            context,
                            { _, h, min -> reminderTime = LocalTime.of(h, min) },
                            reminderTime.hour, reminderTime.minute, false
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            CustomTextField(
                label = "Repeat",
                value = repeatRule,
                onValueChange = {},
                readOnly = true,
                showChevron = true,
                onClick = { showRepeatDialog = true }
            )

            ActionRow(
                title = "Show notifications",
                icon = GmIcons.Bell,
                toggleChecked = notificationsEnabled,
                onToggleChange = { notificationsEnabled = it }
            )

            SectionHeader(title = "Notification preview")
            val isRedacted = task?.isSensitive == true && hideSensitivePreviews
            ActionRow(
                title = if (isRedacted) "GalleryMind AI Reminder" else (task?.title ?: "Assignment due tomorrow"),
                subtitle = if (isRedacted) "Private content hidden by ContextGuard AI"
                else "GalleryMind AI   •   ${DateTimeUtils.formatTime(reminderTime)}",
                icon = GmIcons.Bell,
                iconTint = colors.aiPurple,
                backgroundColor = colors.lavender,
                showChevron = false
            )

            val previewTriggerMillis = DateTimeUtils.toEpochMillis(reminderDate, reminderTime)
            if (previewTriggerMillis < System.currentTimeMillis()) {
                Text(
                    text = "⚠ Selected reminder time is in the past. Choose a future date/time so Android can schedule an alert.",
                    style = GmType.Caption,
                    color = colors.warning
                )
            }

            PrimaryButton(
                text = "Save reminder",
                onClick = {
                    val targetTaskId = task?.id ?: return@PrimaryButton
                    val trigger = DateTimeUtils.toEpochMillis(reminderDate, reminderTime)
                    onSaveReminder(targetTaskId, selectedPreset, trigger, repeatRule, notificationsEnabled) {
                        showSavedDialog = true
                    }
                }
            )
            SecondaryButton(text = "View calendar", onClick = onOpenCalendar)
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showRepeatDialog) {
        SelectionOptionDialog(
            title = "Repeat",
            options = listOf("Once", "Daily", "Weekly"),
            selectedOption = repeatRule,
            onSelect = {
                repeatRule = it
                showRepeatDialog = false
            },
            onDismiss = { showRepeatDialog = false }
        )
    }

    if (showSavedDialog) {
        InfoOverlayDialog(
            title = "Reminder saved",
            message = "${reminderDate.format(DateTimeUtils.fullDateFormatter)} at ${DateTimeUtils.formatTime(reminderTime)}",
            primaryText = "Continue",
            secondaryText = null,
            onPrimary = {
                showSavedDialog = false
                onBack()
            },
            onDismiss = {
                showSavedDialog = false
                onBack()
            }
        )
    }
}

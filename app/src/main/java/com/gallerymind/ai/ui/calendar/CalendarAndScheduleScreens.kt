package com.gallerymind.ai.ui.calendar

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gallerymind.ai.ai.schedulesense.ScheduleConflict
import com.gallerymind.ai.ai.schedulesense.ScheduleSenseEngine
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.EventEntity
import com.gallerymind.ai.data.entity.TaskEntity
import com.gallerymind.ai.ui.components.ActionRow
import com.gallerymind.ai.ui.components.CalendarComponent
import com.gallerymind.ai.ui.components.ConfirmationDialog
import com.gallerymind.ai.ui.components.CustomTextField
import com.gallerymind.ai.ui.components.CustomTopAppBar
import com.gallerymind.ai.ui.components.EmptyState
import com.gallerymind.ai.ui.components.GmFilterChip
import com.gallerymind.ai.ui.components.GradientSuggestionCard
import com.gallerymind.ai.ui.components.InfoOverlayDialog
import com.gallerymind.ai.ui.components.PrimaryButton
import com.gallerymind.ai.ui.components.SecondaryButton
import com.gallerymind.ai.ui.components.SectionHeader
import com.gallerymind.ai.ui.components.TaskCard
import com.gallerymind.ai.ui.theme.GalleryMindTokens
import com.gallerymind.ai.ui.theme.GmIcons
import com.gallerymind.ai.ui.theme.GmType
import com.gallerymind.ai.ui.theme.PurpleAILight
import com.gallerymind.ai.ui.theme.RedAccent
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * SCREEN 21 — CALENDAR
 */
@Composable
fun CalendarScreen(
    events: List<EventEntity>,
    tasks: List<TaskEntity>,
    conflicts: List<ScheduleConflict>,
    onBack: () -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenScheduleSense: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskComplete: (Long) -> Unit,
    onAddEvent: (EventEntity, (List<ScheduleConflict>) -> Unit) -> Unit,
    onOpenScan: () -> Unit,
) {
    val context = LocalContext.current
    val colors = GalleryMindTokens.colors
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    var newTitle by remember { mutableStateOf("") }
    var newStartTime by remember { mutableStateOf(LocalTime.of(10, 0)) }
    var newEndTime by remember { mutableStateOf(LocalTime.of(11, 0)) }
    var newDesc by remember { mutableStateOf("") }

    val indicatorColors = remember(events, tasks, conflicts) {
        val map = mutableMapOf<LocalDate, MutableList<Color>>()
        events.forEach { ev ->
            val d = DateTimeUtils.epochToLocalDate(ev.startMillis)
            map.getOrPut(d) { mutableListOf() }.add(PurpleAILight)
        }
        tasks.filter { !it.isCompleted && it.dueDateMillis != null }.forEach { t ->
            val d = DateTimeUtils.epochToLocalDate(t.dueDateMillis!!)
            map.getOrPut(d) { mutableListOf() }.add(RedAccent)
        }
        conflicts.forEach { c ->
            map.getOrPut(c.date) { mutableListOf() }.add(Color(0xFFF59E0B))
        }
        map
    }

    val dayEvents = remember(events, selectedDate) {
        events.filter { DateTimeUtils.epochToLocalDate(it.startMillis) == selectedDate }
            .sortedBy { it.startMillis }
    }
    val conflictingIds = remember(conflicts) {
        conflicts.flatMap { listOf(it.first.id, it.second.id) }.toSet()
    }
    val upcomingTasks = remember(tasks) {
        tasks.filter { !it.isCompleted && it.dueDateMillis != null }
            .sortedBy { it.dueDateMillis }
            .take(4)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "Calendar", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GmFilterChip(text = "Calendar", selected = true, onClick = {}, modifier = Modifier.weight(1f))
                    GmFilterChip(text = "Agenda", selected = false, onClick = onOpenAgenda, modifier = Modifier.weight(1f))
                }
            }
            item {
                CalendarComponent(
                    displayedMonth = displayedMonth,
                    selectedDate = selectedDate,
                    onSelectDate = { selectedDate = it },
                    onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                    onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                    indicatorColors = indicatorColors
                )
            }
            item {
                SectionHeader(
                    title = selectedDate.format(DateTimeUtils.weekdayDateFormatter),
                    actionLabel = "Add event",
                    onAction = { showAddEventDialog = true }
                )
            }
            if (dayEvents.isEmpty()) {
                item {
                    EmptyState(
                        title = "No events scheduled",
                        subtitle = "Tap Add event to schedule meetings or classes on this day.",
                        icon = GmIcons.Date,
                        actionText = "Add event",
                        onAction = { showAddEventDialog = true }
                    )
                }
            } else {
                items(dayEvents, key = { it.id }) { ev ->
                    val isConflict = ev.id in conflictingIds
                    val range = DateTimeUtils.formatHourRange(ev.startMillis, ev.endMillis)
                    ActionRow(
                        title = ev.title,
                        subtitle = if (isConflict) "$range  •  Conflict" else range,
                        icon = GmIcons.Time,
                        iconTint = if (isConflict) colors.danger else colors.primaryBlue,
                        backgroundColor = if (isConflict) colors.alertRedBg else colors.surface,
                        onClick = { if (isConflict) onOpenScheduleSense() }
                    )
                }
            }
            if (conflicts.isNotEmpty()) {
                item {
                    SecondaryButton(
                        text = "Review ${conflicts.size} schedule ${if (conflicts.size == 1) "conflict" else "conflicts"}",
                        textColor = colors.danger,
                        containerColor = colors.alertRedBg,
                        onClick = onOpenScheduleSense
                    )
                }
            }
            item { SectionHeader(title = "Upcoming") }
            if (upcomingTasks.isEmpty()) {
                item {
                    EmptyState(title = "No upcoming deadlines", subtitle = "Tasks with dates appear here automatically.", icon = GmIcons.Tasks)
                }
            } else {
                items(upcomingTasks, key = { "cal_task_${it.id}" }) { task ->
                    val sub = task.dueDateMillis?.let {
                        "${DateTimeUtils.formatRelativeDay(it)}, ${DateTimeUtils.formatTime(it)}   •   ${task.category}"
                    } ?: task.category
                    TaskCard(
                        title = task.title,
                        subtitle = sub,
                        priority = task.priority,
                        completed = task.isCompleted,
                        sourceImageUri = task.sourceMediaUri,
                        onToggleComplete = { onToggleTaskComplete(task.id) },
                        onClick = { onOpenTask(task.id) }
                    )
                }
            }
        }
    }

    if (showAddEventDialog) {
        ConfirmationDialog(
            title = "Add event",
            message = selectedDate.format(DateTimeUtils.weekdayFullDateFormatter),
            confirmText = "Save event",
            onConfirm = {
                if (newTitle.isNotBlank()) {
                    val start = DateTimeUtils.toEpochMillis(selectedDate, newStartTime)
                    val endTimeSafe = when {
                        newEndTime.isAfter(newStartTime) -> newEndTime
                        newStartTime.hour >= 23 -> LocalTime.of(23, 59)
                        else -> newStartTime.plusHours(1)
                    }
                    val end = DateTimeUtils.toEpochMillis(selectedDate, endTimeSafe)
                    onAddEvent(
                        EventEntity(
                            title = newTitle.trim(),
                            description = newDesc.trim(),
                            startMillis = start,
                            endMillis = end
                        )
                    ) { foundConflicts ->
                        newTitle = ""
                        newDesc = ""
                        showAddEventDialog = false
                        if (foundConflicts.isNotEmpty()) onOpenScheduleSense()
                    }
                }
            },
            onDismiss = { showAddEventDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CustomTextField(label = "Event title", value = newTitle, onValueChange = { newTitle = it }, placeholder = "e.g., Project Meeting")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GmFilterChip(
                        text = "Start: ${DateTimeUtils.formatTime(newStartTime)}",
                        selected = true,
                        onClick = {
                            TimePickerDialog(context, { _, h, m -> newStartTime = LocalTime.of(h, m) }, newStartTime.hour, newStartTime.minute, false).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    GmFilterChip(
                        text = "End: ${DateTimeUtils.formatTime(newEndTime)}",
                        selected = false,
                        onClick = {
                            TimePickerDialog(context, { _, h, m -> newEndTime = LocalTime.of(h, m) }, newEndTime.hour, newEndTime.minute, false).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                CustomTextField(label = "Notes", value = newDesc, onValueChange = { newDesc = it }, placeholder = "Optional location or notes")
            }
        }
    }
}

/**
 * SCREEN 22 — SCHEDULESENSE AI (Visual overlap timeline & safe rescheduling)
 */
@Composable
fun ScheduleSenseScreen(
    conflicts: List<ScheduleConflict>,
    scheduleSenseEngine: ScheduleSenseEngine,
    onBack: () -> Unit,
    onRescheduleEvent: (eventId: Long, newStart: Long, newEnd: Long) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenScan: () -> Unit,
) {
    val colors = GalleryMindTokens.colors
    var movedMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        CustomTopAppBar(title = "ScheduleSense AI", onBack = onBack, trailingIcon = GmIcons.Scan, onTrailingClick = onOpenScan)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryMindTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (conflicts.isEmpty()) {
                Text("No Schedule Conflicts", style = GmType.LargeHeading, color = colors.ink)
                EmptyState(
                    title = "Your schedule is clear",
                    subtitle = "ScheduleSense AI continuously checks calendar events and timed tasks for overlaps.",
                    icon = GmIcons.Date,
                    actionText = "View Calendar",
                    onAction = onOpenCalendar
                )
            } else {
                val conflict = conflicts.first()
                Text("Schedule Conflict\nDetected", style = GmType.LargeHeading, color = colors.ink)
                Text(
                    conflict.date.format(DateTimeUtils.weekdayFullDateFormatter),
                    style = GmType.BodyLarge,
                    color = colors.caption
                )

                // Visual overlap timeline card matching Figma Screen 22
                val windowStart = minOf(conflict.first.startMillis, conflict.second.startMillis)
                val windowEnd = maxOf(conflict.first.endMillis, conflict.second.endMillis)
                val totalSpan = (windowEnd - windowStart).coerceAtLeast(30L * 60_000L).toFloat()
                val timelineHeightDp = 216.dp

                Surface(
                    shape = RoundedCornerShape(GalleryMindTokens.CardRadius),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(256.dp).padding(16.dp)) {
                        // Hour marker lines
                        listOf(
                            windowStart,
                            conflict.overlapStartMillis,
                            conflict.overlapEndMillis,
                            windowEnd
                        ).distinct().sorted().forEach { mark ->
                            val frac = ((mark - windowStart) / totalSpan).coerceIn(0f, 1f)
                            val yOff = timelineHeightDp * frac
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().offset(y = yOff)
                            ) {
                                Text(
                                    DateTimeUtils.formatTime(mark),
                                    style = GmType.Tiny,
                                    color = colors.caption,
                                    modifier = Modifier.width(64.dp)
                                )
                                Box(Modifier.weight(1f).height(1.dp).background(colors.divider))
                            }
                        }

                        // Event A block (left column)
                        val aTop = ((conflict.first.startMillis - windowStart) / totalSpan).coerceIn(0f, 1f)
                        val aHeight = ((conflict.first.endMillis - conflict.first.startMillis) / totalSpan).coerceIn(0.22f, 1f)
                        Box(
                            modifier = Modifier
                                .padding(start = 70.dp, end = 148.dp)
                                .offset(y = timelineHeightDp * aTop)
                                .fillMaxWidth()
                                .height(timelineHeightDp * aHeight)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.tintBlue)
                                .padding(10.dp)
                        ) {
                            Text(
                                "${conflict.first.title}\n${DateTimeUtils.formatHourRange(conflict.first.startMillis, conflict.first.endMillis)}",
                                style = GmType.Caption,
                                color = colors.primaryBlue
                            )
                        }

                        // Event B block (right column)
                        val bTop = ((conflict.second.startMillis - windowStart) / totalSpan).coerceIn(0f, 1f)
                        val bHeight = ((conflict.second.endMillis - conflict.second.startMillis) / totalSpan).coerceIn(0.22f, 1f)
                        Box(
                            modifier = Modifier
                                .padding(start = 186.dp)
                                .offset(y = timelineHeightDp * bTop)
                                .fillMaxWidth()
                                .height(timelineHeightDp * bHeight)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.lavender)
                                .padding(10.dp)
                        ) {
                            Text(
                                "${conflict.second.title}\n${DateTimeUtils.formatHourRange(conflict.second.startMillis, conflict.second.endMillis)}",
                                style = GmType.Caption,
                                color = colors.aiPurple,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }

                        // Highlighted overlap band spanning both
                        val oTop = ((conflict.overlapStartMillis - windowStart) / totalSpan).coerceIn(0f, 1f)
                        val oHeight = ((conflict.overlapEndMillis - conflict.overlapStartMillis) / totalSpan).coerceIn(0.18f, 1f)
                        Box(
                            modifier = Modifier
                                .padding(start = 70.dp)
                                .offset(y = timelineHeightDp * oTop)
                                .fillMaxWidth()
                                .height(timelineHeightDp * oHeight)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.overlapRedBg.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${conflict.overlapMinutes} min overlap  •  ${DateTimeUtils.formatHourRange(conflict.overlapStartMillis, conflict.overlapEndMillis)}",
                                style = GmType.Label,
                                color = colors.danger,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                val suggestionMsg = scheduleSenseEngine.formatSuggestionMessage(conflict)
                GradientSuggestionCard(
                    tag = "ScheduleSense AI",
                    headline = suggestionMsg,
                    onClick = onOpenCalendar
                )

                val movableEvent = scheduleSenseEngine.reschedulableEvent(conflict)
                val canReschedule = movableEvent != null && conflict.suggestedStartMillis != null && conflict.suggestedEndMillis != null
                PrimaryButton(
                    text = "Reschedule",
                    onClick = {
                        if (canReschedule) {
                            onRescheduleEvent(movableEvent.id, conflict.suggestedStartMillis!!, conflict.suggestedEndMillis!!)
                            movedMessage = "${conflict.date.format(DateTimeUtils.weekdayDateFormatter)}  •  ${DateTimeUtils.formatHourRange(conflict.suggestedStartMillis, conflict.suggestedEndMillis)}"
                        } else {
                            onOpenCalendar()
                        }
                    }
                )
                SecondaryButton(text = "Keep both", onClick = onOpenCalendar)
                SecondaryButton(text = "View calendar", onClick = onOpenCalendar)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    movedMessage?.let { summary ->
        InfoOverlayDialog(
            title = "Meeting rescheduled",
            message = summary,
            primaryText = "View Calendar",
            secondaryText = null,
            onPrimary = {
                movedMessage = null
                onOpenCalendar()
            },
            onDismiss = { movedMessage = null }
        )
    }
}

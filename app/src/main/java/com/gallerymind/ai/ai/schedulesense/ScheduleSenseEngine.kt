package com.gallerymind.ai.ai.schedulesense

import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.entity.EventEntity
import com.gallerymind.ai.data.entity.TaskEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class ScheduleItem(
    val id: Long,
    val title: String,
    val isEvent: Boolean,
    val startMillis: Long,
    val endMillis: Long,
)

data class ScheduleConflict(
    val date: LocalDate,
    val first: ScheduleItem,
    val second: ScheduleItem,
    val overlapStartMillis: Long,
    val overlapEndMillis: Long,
    val overlapMinutes: Long,
    val suggestedStartMillis: Long?,
    val suggestedEndMillis: Long?,
)

/**
 * ScheduleSense AI — deterministic interval sweep conflict detector.
 * Identifies overlapping events/tasks on the same day, calculates exact overlap duration,
 * and suggests genuinely free alternative time slots within the day (08:00–21:00).
 */
@Singleton
class ScheduleSenseEngine @Inject constructor() {

    fun detectConflicts(
        events: List<EventEntity>,
        tasks: List<TaskEntity> = emptyList(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<ScheduleConflict> {
        val items = buildList {
            events.forEach { ev ->
                if (ev.endMillis > ev.startMillis) {
                    add(ScheduleItem(ev.id, ev.title, true, ev.startMillis, ev.endMillis))
                }
            }
            // Include pending tasks with explicit times as 30-min blocks
            tasks.filter { !it.isCompleted && it.dueDateMillis != null && it.hasTime }.forEach { task ->
                val start = task.dueDateMillis!!
                add(ScheduleItem(task.id, task.title, false, start, start + 30L * 60_000L))
            }
        }

        val byDate = items.groupBy {
            java.time.Instant.ofEpochMilli(it.startMillis).atZone(zoneId).toLocalDate()
        }

        val conflicts = mutableListOf<ScheduleConflict>()
        for ((date, dayItems) in byDate) {
            val sorted = dayItems.sortedBy { it.startMillis }
            for (i in sorted.indices) {
                for (j in i + 1 until sorted.size) {
                    val a = sorted[i]
                    val b = sorted[j]
                    if (b.startMillis < a.endMillis) {
                        val overlapStart = maxOf(a.startMillis, b.startMillis)
                        val overlapEnd = minOf(a.endMillis, b.endMillis)
                        val overlapMins = (overlapEnd - overlapStart) / 60_000L
                        if (overlapMins > 0) {
                            val durationMillis = (a.endMillis - a.startMillis).coerceAtLeast(30L * 60_000L)
                            val freeSlot = findNextFreeSlot(date, sorted, durationMillis, maxOf(a.endMillis, b.endMillis), zoneId)
                            conflicts.add(
                                ScheduleConflict(
                                    date = date,
                                    first = a,
                                    second = b,
                                    overlapStartMillis = overlapStart,
                                    overlapEndMillis = overlapEnd,
                                    overlapMinutes = overlapMins,
                                    suggestedStartMillis = freeSlot?.first,
                                    suggestedEndMillis = freeSlot?.second
                                )
                            )
                        }
                    } else {
                        break
                    }
                }
            }
        }
        return conflicts.sortedBy { it.overlapStartMillis }
    }

    fun findNextFreeSlot(
        date: LocalDate,
        dayItems: List<ScheduleItem>,
        durationMillis: Long,
        searchFromMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Pair<Long, Long>? {
        val dayStart = date.atTime(LocalTime.of(8, 0)).atZone(zoneId).toInstant().toEpochMilli()
        val dayEnd = date.atTime(LocalTime.of(21, 0)).atZone(zoneId).toInstant().toEpochMilli()
        val roundedStart = roundUpToHalfHour(maxOf(dayStart, searchFromMillis))
        val busy = dayItems.sortedBy { it.startMillis }

        var cursor = roundedStart
        for (item in busy) {
            if (item.endMillis <= cursor) continue
            if (cursor + durationMillis <= item.startMillis) {
                return cursor to (cursor + durationMillis)
            }
            cursor = roundUpToHalfHour(maxOf(cursor, item.endMillis))
        }
        return if (cursor + durationMillis <= dayEnd) {
            cursor to (cursor + durationMillis)
        } else {
            // Try earlier morning gap before busy items
            var morningCursor = dayStart
            for (item in busy) {
                if (morningCursor + durationMillis <= item.startMillis) {
                    return morningCursor to (morningCursor + durationMillis)
                }
                morningCursor = roundUpToHalfHour(maxOf(morningCursor, item.endMillis))
            }
            null
        }
    }

    private fun roundUpToHalfHour(millis: Long): Long {
        val block = 30L * 60_000L
        return if (millis % block == 0L) millis else ((millis / block) + 1) * block
    }

    fun reschedulableEvent(conflict: ScheduleConflict): ScheduleItem? = when {
        conflict.first.isEvent -> conflict.first
        conflict.second.isEvent -> conflict.second
        else -> null
    }

    fun formatSuggestionMessage(conflict: ScheduleConflict): String {
        val start = conflict.suggestedStartMillis ?: return "Consider moving one event to another day."
        val end = conflict.suggestedEndMillis ?: (start + 60L * 60_000L)
        val target = reschedulableEvent(conflict) ?: conflict.first
        return "Move ${target.title} to ${DateTimeUtils.formatTime(start)}.\n${DateTimeUtils.formatHourRange(start, end)} is free."
    }
}

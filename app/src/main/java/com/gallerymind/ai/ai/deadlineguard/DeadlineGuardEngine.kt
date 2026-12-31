package com.gallerymind.ai.ai.deadlineguard

import com.gallerymind.ai.data.entity.TaskEntity
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

enum class DeadlineUrgency {
    OVERDUE,
    CRITICAL,   // < 24h
    SOON,       // 24h..72h
    UPCOMING,   // > 72h
    COMPLETED,
    NO_DEADLINE
}

data class TaskUrgencyInfo(
    val task: TaskEntity,
    val urgency: DeadlineUrgency,
    val remainingLabel: String,
    val suggestedEarlyAlertLabel: String,
    val millisRemaining: Long?,
)

@Singleton
class DeadlineGuardEngine @Inject constructor() {

    fun evaluateTask(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()): TaskUrgencyInfo {
        if (task.isCompleted) {
            return TaskUrgencyInfo(task, DeadlineUrgency.COMPLETED, "Completed", "None", null)
        }
        val due = task.dueDateMillis ?: return TaskUrgencyInfo(
            task, DeadlineUrgency.NO_DEADLINE, "No deadline set", "Custom", null
        )
        val diff = due - nowMillis
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        val mins = TimeUnit.MILLISECONDS.toMinutes(diff)

        val urgency = when {
            diff < 0 -> DeadlineUrgency.OVERDUE
            hours < 24 -> DeadlineUrgency.CRITICAL
            hours < 72 -> DeadlineUrgency.SOON
            else -> DeadlineUrgency.UPCOMING
        }

        val remainingLabel = when {
            diff < 0 -> {
                val overdueHours = (-hours).coerceAtLeast(1)
                if (overdueHours < 24) "Overdue by ${overdueHours}h"
                else "Overdue by ${(-days).coerceAtLeast(1)}d"
            }
            mins < 60 -> "Due in ${mins.coerceAtLeast(1)} min"
            hours < 24 -> "Due in ${hours}h"
            days == 1L -> "Due tomorrow"
            else -> "In $days days"
        }

        val earlyAlert = when (urgency) {
            DeadlineUrgency.OVERDUE -> "Immediate"
            DeadlineUrgency.CRITICAL -> "1 hour before"
            DeadlineUrgency.SOON -> "1 day before"
            DeadlineUrgency.UPCOMING -> if (days > 5) "3 days before" else "1 day before"
            else -> "None"
        }

        return TaskUrgencyInfo(
            task = task,
            urgency = urgency,
            remainingLabel = remainingLabel,
            suggestedEarlyAlertLabel = earlyAlert,
            millisRemaining = diff
        )
    }

    fun evaluateAll(tasks: List<TaskEntity>, nowMillis: Long = System.currentTimeMillis()): List<TaskUrgencyInfo> =
        tasks.map { evaluateTask(it, nowMillis) }
            .sortedWith(
                compareBy<TaskUrgencyInfo> {
                    when (it.urgency) {
                        DeadlineUrgency.OVERDUE -> 0
                        DeadlineUrgency.CRITICAL -> 1
                        DeadlineUrgency.SOON -> 2
                        DeadlineUrgency.UPCOMING -> 3
                        DeadlineUrgency.NO_DEADLINE -> 4
                        DeadlineUrgency.COMPLETED -> 5
                    }
                }.thenBy { it.task.dueDateMillis ?: Long.MAX_VALUE }
            )

    fun computeTriggerMillis(dueMillis: Long, offsetLabel: String): Long = when (offsetLabel) {
        "10 minutes", "10 minutes before" -> dueMillis - TimeUnit.MINUTES.toMillis(10)
        "1 hour", "1 hour before" -> dueMillis - TimeUnit.HOURS.toMillis(1)
        "1 day", "1 day before" -> dueMillis - TimeUnit.DAYS.toMillis(1)
        "3 days", "3 days before" -> dueMillis - TimeUnit.DAYS.toMillis(3)
        else -> dueMillis - TimeUnit.HOURS.toMillis(1)
    }
}

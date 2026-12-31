package com.gallerymind.ai.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.gallerymind.ai.ai.contextguard.ContextGuardEngine
import com.gallerymind.ai.ai.deadlineguard.DeadlineGuardEngine
import com.gallerymind.ai.ai.deadlineguard.DeadlineUrgency
import com.gallerymind.ai.core.notifications.NotificationHelper
import com.gallerymind.ai.core.notifications.ReminderScheduler
import com.gallerymind.ai.data.dao.NotificationDao
import com.gallerymind.ai.data.dao.ReminderDao
import com.gallerymind.ai.data.dao.TaskDao
import com.gallerymind.ai.data.entity.NotificationEntity
import com.gallerymind.ai.data.preferences.AppPreferences
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class RescheduleRemindersWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val reminderDao: ReminderDao,
    private val reminderScheduler: ReminderScheduler,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val pending = reminderDao.getPendingToSchedule()
        pending.forEach { reminderScheduler.schedule(it) }
        return Result.success()
    }
}

@HiltWorker
class DeadlineMonitorWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: TaskDao,
    private val notificationDao: NotificationDao,
    private val preferences: AppPreferences,
    private val deadlineGuard: DeadlineGuardEngine,
    private val contextGuard: ContextGuardEngine,
    private val notificationHelper: NotificationHelper,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = preferences.settings.first()
        if (!settings.deadlineAlertsEnabled) return Result.success()

        val pending = taskDao.getPending()
        val evaluated = deadlineGuard.evaluateAll(pending)
        val urgent = evaluated.filter {
            it.urgency == DeadlineUrgency.OVERDUE || it.urgency == DeadlineUrgency.CRITICAL
        }

        if (urgent.isNotEmpty()) {
            val existing = notificationDao.observeAll().first()
            val twelveHoursAgo = System.currentTimeMillis() - 12L * 60 * 60 * 1000
            urgent.take(3).forEach { info ->
                val alreadyNotified = existing.any {
                    it.type == "DEADLINE" && it.targetId == info.task.id && it.createdAt > twelveHoursAgo
                }
                if (!alreadyNotified) {
                    val rawTitle = if (info.urgency == DeadlineUrgency.OVERDUE) "Overdue task" else "Deadline approaching"
                    val rawBody = "${info.task.title} • ${info.remainingLabel}"
                    val (title, body) = contextGuard.redactForNotification(
                        rawTitle, rawBody, info.task.isSensitive, settings.hideSensitivePreviews
                    )
                    notificationHelper.postNotification(
                        notificationId = 5000 + info.task.id.toInt(),
                        channelId = NotificationHelper.CHANNEL_DEADLINES,
                        title = title,
                        body = body,
                        route = "task_details",
                        targetId = info.task.id,
                        taskId = info.task.id,
                        isSensitiveRedacted = info.task.isSensitive && settings.hideSensitivePreviews
                    )
                    notificationDao.insert(
                        NotificationEntity(
                            type = "DEADLINE",
                            title = title,
                            subtitle = body,
                            targetRoute = "task_details",
                            targetId = info.task.id,
                            isRedacted = info.task.isSensitive && settings.hideSensitivePreviews
                        )
                    )
                }
            }
        }
        return Result.success()
    }
}

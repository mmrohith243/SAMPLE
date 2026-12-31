package com.gallerymind.ai.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gallerymind.ai.ai.contextguard.ContextGuardEngine
import com.gallerymind.ai.core.notifications.NotificationHelper
import com.gallerymind.ai.core.notifications.ReminderScheduler
import com.gallerymind.ai.core.utils.DateTimeUtils
import com.gallerymind.ai.data.dao.NotificationDao
import com.gallerymind.ai.data.dao.ReminderDao
import com.gallerymind.ai.data.dao.TaskDao
import com.gallerymind.ai.data.entity.NotificationEntity
import com.gallerymind.ai.data.preferences.AppPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var notificationDao: NotificationDao
    @Inject lateinit var preferences: AppPreferences
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var contextGuard: ContextGuardEngine

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(NotificationHelper.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminder = reminderDao.getById(reminderId) ?: return@launch
                if (reminder.isCancelled || !reminder.notificationsEnabled) return@launch
                val task = taskDao.getById(reminder.taskId) ?: return@launch
                if (task.isCompleted) {
                    reminderDao.cancelById(reminder.id)
                    return@launch
                }
                val settings = preferences.settings.first()
                if (!settings.taskRemindersEnabled) return@launch

                val dueSummary = task.dueDateMillis?.let { DateTimeUtils.formatDateTimeSummary(it) } ?: "Upcoming"
                val (finalTitle, finalBody) = contextGuard.redactForNotification(
                    originalTitle = task.title,
                    originalBody = "Due $dueSummary • ${task.category}",
                    isSensitive = task.isSensitive,
                    hideEnabled = settings.hideSensitivePreviews
                )
                val isRedacted = task.isSensitive && settings.hideSensitivePreviews

                notificationHelper.postNotification(
                    notificationId = reminder.id.toInt() + 1000,
                    channelId = NotificationHelper.CHANNEL_REMINDERS,
                    title = finalTitle,
                    body = finalBody,
                    route = "task_details",
                    targetId = task.id,
                    taskId = task.id,
                    isSensitiveRedacted = isRedacted
                )

                notificationDao.insert(
                    NotificationEntity(
                        type = "REMINDER",
                        title = finalTitle,
                        subtitle = finalBody,
                        targetRoute = "task_details",
                        targetId = task.id,
                        isRedacted = isRedacted
                    )
                )

                // Handle repeating reminders
                val nextTrigger = when (reminder.repeatRule) {
                    "Daily" -> reminder.triggerAtMillis + TimeUnit.DAYS.toMillis(1)
                    "Weekly" -> reminder.triggerAtMillis + TimeUnit.DAYS.toMillis(7)
                    else -> null
                }
                if (nextTrigger != null && (task.dueDateMillis == null || nextTrigger <= task.dueDateMillis + TimeUnit.DAYS.toMillis(1))) {
                    val updated = reminder.copy(triggerAtMillis = nextTrigger, isTriggered = false)
                    reminderDao.update(updated)
                    reminderScheduler.schedule(updated)
                } else {
                    reminderDao.markTriggered(reminder.id)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

package com.gallerymind.ai.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.gallerymind.ai.core.notifications.NotificationHelper
import com.gallerymind.ai.core.notifications.ReminderScheduler
import com.gallerymind.ai.data.dao.ActivityLogDao
import com.gallerymind.ai.data.dao.ReminderDao
import com.gallerymind.ai.data.dao.TaskDao
import com.gallerymind.ai.data.entity.ActivityLogEntity
import com.gallerymind.ai.data.entity.ReminderEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var reminderDao: ReminderDao
    @Inject lateinit var activityLogDao: ActivityLogDao
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        if (taskId <= 0) return

        if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    NotificationHelper.ACTION_MARK_DONE -> {
                        taskDao.setCompleted(taskId, true, System.currentTimeMillis())
                        reminderDao.getActiveForTask(taskId).forEach { reminderScheduler.cancel(it) }
                        reminderDao.cancelForTask(taskId)
                        activityLogDao.insert(ActivityLogEntity(actionType = "TASK_COMPLETED", details = "Marked done from notification"))
                    }
                    NotificationHelper.ACTION_SNOOZE_1H -> {
                        val snoozeTime = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)
                        val reminder = ReminderEntity(
                            taskId = taskId,
                            offsetLabel = "Snoozed 1 hour",
                            triggerAtMillis = snoozeTime,
                            repeatRule = "Once",
                            requestCode = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
                        )
                        val id = reminderDao.insert(reminder)
                        reminderScheduler.schedule(reminder.copy(id = id))
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

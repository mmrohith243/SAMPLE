package com.gallerymind.ai.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.gallerymind.ai.MainActivity
import com.gallerymind.ai.R
import com.gallerymind.ai.receiver.NotificationActionReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_REMINDERS = "gm_reminders"
        const val CHANNEL_DEADLINES = "gm_deadlines"
        const val CHANNEL_CONFLICTS = "gm_conflicts"
        const val CHANNEL_INSIGHTS = "gm_insights"

        const val EXTRA_NAV_ROUTE = "extra_nav_route"
        const val EXTRA_TARGET_ID = "extra_target_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val ACTION_MARK_DONE = "com.gallerymind.ai.ACTION_MARK_DONE"
        const val ACTION_SNOOZE_1H = "com.gallerymind.ai.ACTION_SNOOZE_1H"
    }

    fun createNotificationChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = context.getString(R.string.channel_reminders_desc) },
            NotificationChannel(
                CHANNEL_DEADLINES,
                context.getString(R.string.channel_deadlines_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = context.getString(R.string.channel_deadlines_desc) },
            NotificationChannel(
                CHANNEL_CONFLICTS,
                context.getString(R.string.channel_conflicts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.channel_conflicts_desc) },
            NotificationChannel(
                CHANNEL_INSIGHTS,
                context.getString(R.string.channel_insights_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.channel_insights_desc) },
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun postNotification(
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        route: String = "tasks",
        targetId: Long? = null,
        taskId: Long? = null,
        isSensitiveRedacted: Boolean = false,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        createNotificationChannels()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_ROUTE, route)
            if (targetId != null) putExtra(EXTRA_TARGET_ID, targetId)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_gallerymind)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .setVisibility(
                if (isSensitiveRedacted) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPriority(
                if (channelId == CHANNEL_REMINDERS || channelId == CHANNEL_DEADLINES)
                    NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )

        if (taskId != null && !isSensitiveRedacted) {
            val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_MARK_DONE
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 1,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Mark Done", donePending)

            val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_SNOOZE_1H
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val snoozePending = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 2,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Snooze 1h", snoozePending)
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }
}

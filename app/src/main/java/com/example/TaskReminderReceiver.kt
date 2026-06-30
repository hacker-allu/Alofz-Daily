package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val taskId = intent.getIntExtra("task_id", 0)
        val originalId = intent.getIntExtra("original_id", taskId / 100)
        val taskTitle = intent.getStringExtra("task_title") ?: "Cozy Task Reminder"
        val taskNote = intent.getStringExtra("task_note") ?: "Time to check off your daily routine! 🌸"
        val type = intent.getStringExtra("notification_type") ?: "task"

        val prefs = context.getSharedPreferences("alofz_preferences", Context.MODE_PRIVATE)
        val soundName = when (type) {
            "habit" -> prefs.getString("habit_sound", "Zen Bowl") ?: "Zen Bowl"
            "event" -> prefs.getString("event_sound", "Soft Bell") ?: "Soft Bell"
            else -> prefs.getString("task_sound", "Cozy Chime") ?: "Cozy Chime"
        }
        val baseVolume = prefs.getFloat("notification_volume", 1.0f)
        val volumeMultiplier = intent.getFloatExtra("volume_multiplier", 1.0f)
        val volume = baseVolume * volumeMultiplier

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "cozy_reminders_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Cozy Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "System notifications for your daily tasks, habits, and schedules"
                setSound(null, null) // We play custom sound manually
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            taskId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titleIcon = when (type) {
            "habit" -> "🔥 "
            "event" -> "📅 "
            else -> "🌸 "
        }

        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(titleIcon + taskTitle)
            .setContentText(taskNote)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val markCompletedIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "com.example.ACTION_MARK_COMPLETED"
            putExtra("id", originalId)
            putExtra("type", type)
            putExtra("notification_id", taskId)
        }
        val markCompletedPendingIntent = PendingIntent.getBroadcast(
            context,
            taskId,
            markCompletedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        notificationBuilder.addAction(
            android.R.drawable.ic_menu_edit,
            "Mark as completed",
            markCompletedPendingIntent
        )

        val rescheduleIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            action = "com.example.ACTION_RESCHEDULE"
            putExtra("open_reschedule_id", originalId)
            putExtra("open_reschedule_type", type)
        }
        val reschedulePendingIntent = PendingIntent.getActivity(
            context,
            taskId + 1, // different request code
            rescheduleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        notificationBuilder.addAction(
            android.R.drawable.ic_menu_revert,
            "Reschedule",
            reschedulePendingIntent
        )

        val notification = notificationBuilder.build()

        notificationManager.notify(taskId, notification)

        // Play the custom app notification chime sound asynchronously
        try {
            CozyNotificationHelper.playCustomSound(soundName, volume)
        } finally {
            pendingResult.finish()
        }
    }
}

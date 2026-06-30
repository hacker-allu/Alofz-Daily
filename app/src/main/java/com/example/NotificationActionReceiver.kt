package com.example

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.widget.Toast
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val id = intent.getIntExtra("id", -1)
        val type = intent.getStringExtra("type") ?: ""
        val notificationId = intent.getIntExtra("notification_id", -1)

        if (id == -1) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (action) {
            "com.example.ACTION_MARK_COMPLETED" -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getDatabase(context)
                        if (type == "task" || type == "habit") {
                            val task = db.taskDao().getAllTasksDirect().find { it.id == id }
                            if (task != null) {
                                db.taskDao().updateTask(task.copy(isCompleted = true))
                            }
                        } else if (type == "event") {
                            val event = db.eventDao().getAllEventsDirect().find { it.id == id }
                            if (event != null) {
                                db.eventDao().updateEvent(event.copy(isCompleted = true))
                            }
                        }
                        
                        // Cancel notification
                        if (notificationId != -1) {
                            notificationManager.cancel(notificationId)
                        }
                        
                        // Update widgets
                        CozyAlofzWidgetProvider.triggerUpdate(context)
                        CozyAlofzHabitsWidgetProvider.triggerUpdate(context)
                        CozyAlofzCalendarWidgetProvider.triggerUpdate(context)
                        
                        CoroutineScope(Dispatchers.Main).launch {
                            Toast.makeText(context, "Marked as completed! \uD83C\uDF38", Toast.LENGTH_SHORT).show()
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}

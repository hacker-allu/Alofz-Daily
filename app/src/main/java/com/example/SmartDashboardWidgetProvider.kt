package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class SmartDashboardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    updateWidget(context, appWidgetManager, appWidgetId)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.example.REFRESH_DASHBOARD" || intent.action == "refresh_data") {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val widgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, SmartDashboardWidgetProvider::class.java))
                    for (appWidgetId in widgetIds) {
                        updateWidget(context, appWidgetManager, appWidgetId)
                    }
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }

    private suspend fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_smart_dashboard)

        try {
            val db = AppDatabase.getDatabase(context)
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(java.util.Date())
            
            val tasks = db.taskDao().getAllTasksDirect() ?: emptyList()
            val events = db.eventDao().getAllEventsDirect() ?: emptyList()
            
            val todayTasks = tasks.filter { !it.isHabit && (it.dueDate.isEmpty() || it.dueDate == todayStr) }
            val habits = tasks.filter { it.isHabit }
            val todayEvents = events.filter { it.eventDate == todayStr }

            val completedTasks = todayTasks.count { it.isCompleted }
            val completedHabits = habits.count { it.isCompleted }
            
            val totalItems = todayTasks.size + habits.size
            val completedItems = completedTasks + completedHabits
            val completionPercent = if (totalItems > 0) (completedItems * 100) / totalItems else 0

            // Get user name
            val prefs = context.getSharedPreferences("alofz_preferences", Context.MODE_PRIVATE)
            val userName = prefs.getString("user_name", "Aloof") ?: "Aloof"

            val istZone = TimeZone.getTimeZone("Asia/Kolkata")
            val cal = Calendar.getInstance(istZone)
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val greeting = when (hour) {
                in 5..11 -> "Good Morning"
                in 12..16 -> "Good Afternoon"
                in 17..20 -> "Good Evening"
                else -> "Good Night"
            }

            views.setTextViewText(R.id.dash_greeting, "🌤 $greeting, $userName")
            views.setTextViewText(R.id.dash_tasks_count, todayTasks.size.toString())
            views.setTextViewText(R.id.dash_habits_count, habits.size.toString())
            views.setTextViewText(R.id.dash_events_count, todayEvents.size.toString())
            views.setTextViewText(R.id.dash_completion, "$completionPercent%")
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Set up pending intents for quick buttons
        val intentAdd = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("widget_action", "add_task")
        }
        val piAdd = PendingIntent.getActivity(context, 100, intentAdd, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.btn_dash_add_task, piAdd)

        val intentHabit = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("widget_action", "add_habit")
        }
        val piHabit = PendingIntent.getActivity(context, 101, intentHabit, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.btn_dash_add_habit, piHabit)

        val intentNote = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("widget_action", "add_note")
        }
        val piNote = PendingIntent.getActivity(context, 102, intentNote, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.btn_dash_add_note, piNote)

        val intentApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val piApp = PendingIntent.getActivity(context, 103, intentApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.dash_greeting, piApp)
        
        val intentRefresh = Intent(context, SmartDashboardWidgetProvider::class.java).apply {
            action = "com.example.REFRESH_DASHBOARD"
        }
        val piRefresh = PendingIntent.getBroadcast(context, 104, intentRefresh, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.dash_refresh, piRefresh)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val intent = Intent(context, SmartDashboardWidgetProvider::class.java).apply {
                action = "com.example.REFRESH_DASHBOARD"
            }
            context.sendBroadcast(intent)
        }
    }
}

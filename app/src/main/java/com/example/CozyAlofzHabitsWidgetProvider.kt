package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class CozyAlofzHabitsWidgetProvider : AppWidgetProvider() {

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
        val action = intent.action
        val taskId = intent.getIntExtra("taskId", -1)

        if (taskId != -1 && action == "toggle_habit_complete") {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val allTasks = db.taskDao().getAllTasksDirect()
                    val targetTask = allTasks.find { it.id == taskId }
                    if (targetTask != null) {
                        val updatedTask = targetTask.copy(
                            isCompleted = !targetTask.isCompleted,
                            habitStreak = if (!targetTask.isCompleted) targetTask.habitStreak + 1 else Math.max(0, targetTask.habitStreak - 1)
                        )
                        db.taskDao().updateTask(updatedTask)

                        // Trigger widget update
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        val widgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzHabitsWidgetProvider::class.java))
                        for (id in widgetIds) {
                            updateWidget(context, appWidgetManager, id)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }

    private suspend fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.cozy_alofz_habits_widget)

        // Set click behavior – clicking the widget registers a pending intent to open MainActivity
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Habits")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 3, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        try {
            val db = AppDatabase.getDatabase(context)
            val allTasks = db.taskDao().getAllTasksDirect()
            val activeHabits = allTasks.filter { it.isHabit }

            if (activeHabits.isEmpty()) {
                views.setViewVisibility(R.id.widget_no_habits, View.VISIBLE)
                views.setViewVisibility(R.id.widget_habits_container, View.GONE)
                views.setViewVisibility(R.id.txt_habits_more_counts, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_no_habits, View.GONE)
                views.setViewVisibility(R.id.widget_habits_container, View.VISIBLE)

                // Helper function to bind a row
                fun bindRow(habit: com.example.data.Task, toggleId: Int, titleId: Int, streakId: Int, rowId: Int) {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(titleId, habit.title)
                    views.setTextViewText(streakId, "🔥 ${habit.habitStreak} days")
                    
                    val resId = if (habit.isCompleted) android.R.drawable.checkbox_on_background else R.drawable.ic_widget_unchecked
                    views.setImageViewResource(toggleId, resId)

                    val toggleIntent = Intent(context, CozyAlofzHabitsWidgetProvider::class.java).apply {
                        action = "toggle_habit_complete"
                        putExtra("taskId", habit.id)
                    }
                    val togglePendingIntent = PendingIntent.getBroadcast(
                        context, habit.id * 10, toggleIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(toggleId, togglePendingIntent)
                }

                // Row 1
                bindRow(activeHabits[0], R.id.btn_habit_toggle_1, R.id.txt_habit_title_1, R.id.txt_habit_streak_1, R.id.row_habit_1)

                // Row 2
                if (activeHabits.size > 1) {
                    bindRow(activeHabits[1], R.id.btn_habit_toggle_2, R.id.txt_habit_title_2, R.id.txt_habit_streak_2, R.id.row_habit_2)
                } else {
                    views.setViewVisibility(R.id.row_habit_2, View.GONE)
                }

                // Row 3
                if (activeHabits.size > 2) {
                    bindRow(activeHabits[2], R.id.btn_habit_toggle_3, R.id.txt_habit_title_3, R.id.txt_habit_streak_3, R.id.row_habit_3)
                } else {
                    views.setViewVisibility(R.id.row_habit_3, View.GONE)
                }

                // More Count
                if (activeHabits.size > 3) {
                    views.setViewVisibility(R.id.txt_habits_more_counts, View.VISIBLE)
                    views.setTextViewText(R.id.txt_habits_more_counts, "+ ${activeHabits.size - 3} more habits tracking")
                } else {
                    views.setViewVisibility(R.id.txt_habits_more_counts, View.GONE)
                }
            }
        } catch (e: Exception) {
            views.setViewVisibility(R.id.widget_no_habits, View.VISIBLE)
            views.setTextViewText(R.id.widget_no_habits, "Alofz Habits • Open app to sync! 🌿")
            views.setViewVisibility(R.id.widget_habits_container, View.GONE)
            views.setViewVisibility(R.id.txt_habits_more_counts, View.GONE)
        } finally {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val habitWidgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzHabitsWidgetProvider::class.java))
            if (habitWidgetIds.isNotEmpty()) {
                val intent = Intent(context, CozyAlofzHabitsWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, habitWidgetIds)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

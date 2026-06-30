package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class CozyAlofzWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.getStringExtra("action") ?: intent.action
        val taskId = intent.getIntExtra("taskId", -1)

        if (taskId != -1 && action == "toggle_complete") {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val task = db.taskDao().getTaskById(taskId)
                    if (task != null) {
                        // Toggle completeness
                        db.taskDao().insertTask(task.copy(isCompleted = !task.isCompleted))
                        
                        // Notify update immediately to widget manager
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        val widgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzWidgetProvider::class.java))
                        appWidgetManager.notifyAppWidgetViewDataChanged(widgetIds, R.id.widget_list_view)
                        
                        // Trigger general refresh
                        triggerUpdate(context)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult?.finish()
                }
            }
        } else if (action == "com.example.REFRESH_WIDGET" || action == "refresh_data") {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzWidgetProvider::class.java))
            appWidgetManager.notifyAppWidgetViewDataChanged(widgetIds, R.id.widget_list_view)
            for (appWidgetId in widgetIds) {
                updateWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.cozy_alofz_widget)

        val prefs = context.getSharedPreferences("alofz_preferences", Context.MODE_PRIVATE)
        val selectedTheme = prefs.getString("widget_tasks_theme", "Notepad") ?: "Notepad"
        val selectedColor = prefs.getString("widget_tasks_color", "Paper Light") ?: "Paper Light"

        var bgRes = R.drawable.widget_bg_theme_notepad
        var clrTitle = android.graphics.Color.parseColor("#5D4037")
        var clrButton = android.graphics.Color.parseColor("#795548")
        var clrDivider = android.graphics.Color.parseColor("#EF9A9A")
        var clrEmpty = android.graphics.Color.parseColor("#8D6E63")
        var clrTint = android.graphics.Color.parseColor("#FFFFFF") // default no tint for old logic, but we will apply it

        // 1. Select Shape
        when (selectedTheme) {
            "Notepad" -> bgRes = R.drawable.widget_bg_theme_notepad
            "Unshaped Pages" -> bgRes = R.drawable.widget_bg_theme_unshaped_pages
            "Glassmorphic" -> bgRes = R.drawable.widget_bg_theme_glassmorphic
            "Modern Card" -> bgRes = R.drawable.widget_bg_tasks // default clean card
            else -> bgRes = R.drawable.widget_bg_theme_notepad
        }

        // 2. Select Color
        when (selectedColor) {
            "Paper Light" -> {
                clrTint = android.graphics.Color.parseColor("#FDFBF7")
                clrTitle = android.graphics.Color.parseColor("#5D4037")
                clrButton = android.graphics.Color.parseColor("#795548")
                clrDivider = android.graphics.Color.parseColor("#D7CCC8")
                clrEmpty = android.graphics.Color.parseColor("#8D6E63")
            }
            "Midnight Dark" -> {
                clrTint = android.graphics.Color.parseColor("#1E293B")
                clrTitle = android.graphics.Color.parseColor("#E2E8F0")
                clrButton = android.graphics.Color.parseColor("#38BDF8")
                clrDivider = android.graphics.Color.parseColor("#334155")
                clrEmpty = android.graphics.Color.parseColor("#94A3B8")
            }
            "Rose Gold" -> {
                clrTint = android.graphics.Color.parseColor("#FFF0F5")
                clrTitle = android.graphics.Color.parseColor("#5B1B30")
                clrButton = android.graphics.Color.parseColor("#E26189")
                clrDivider = android.graphics.Color.parseColor("#F8BBD0")
                clrEmpty = android.graphics.Color.parseColor("#8A5D6E")
            }
            "Forest Sage" -> {
                clrTint = android.graphics.Color.parseColor("#E8F5E9")
                clrTitle = android.graphics.Color.parseColor("#1B4D3E")
                clrButton = android.graphics.Color.parseColor("#2E7D32")
                clrDivider = android.graphics.Color.parseColor("#C8E6C9")
                clrEmpty = android.graphics.Color.parseColor("#4E775A")
            }
            "Ocean Blue" -> {
                clrTint = android.graphics.Color.parseColor("#E3F2FD")
                clrTitle = android.graphics.Color.parseColor("#0D47A1")
                clrButton = android.graphics.Color.parseColor("#1976D2")
                clrDivider = android.graphics.Color.parseColor("#BBDEFB")
                clrEmpty = android.graphics.Color.parseColor("#1565C0")
            }
            "Lavender Dream" -> {
                clrTint = android.graphics.Color.parseColor("#F3E5F5")
                clrTitle = android.graphics.Color.parseColor("#3D1B78")
                clrButton = android.graphics.Color.parseColor("#7C3AED")
                clrDivider = android.graphics.Color.parseColor("#E1BEE7")
                clrEmpty = android.graphics.Color.parseColor("#6D569E")
            }
        }

        // Apply Image Resource for Background (retaining shape)
        views.setImageViewResource(R.id.widget_bg_image, bgRes)
        
        // Tint the background
        views.setInt(R.id.widget_bg_image, "setColorFilter", clrTint)

        // Clear the old background root logic to prevent double backgrounds
        views.setInt(R.id.widget_root, "setBackgroundResource", 0)

        views.setTextColor(R.id.widget_title, clrTitle)
        views.setInt(R.id.btn_widget_refresh, "setColorFilter", clrButton)
        views.setInt(R.id.btn_widget_add, "setColorFilter", clrButton)
        views.setInt(R.id.btn_widget_settings, "setColorFilter", clrButton)
        views.setInt(R.id.widget_divider, "setBackgroundColor", clrDivider)
        views.setTextColor(R.id.widget_empty_text, clrEmpty)

        // Header click opens App general Tasks view
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Tasks")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 10, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_title, pendingIntent)

        // 1. Refresh action: triggers broadcast update
        val refreshIntent = Intent(context, CozyAlofzWidgetProvider::class.java).apply {
            action = "com.example.REFRESH_WIDGET"
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context, appWidgetId * 10 + 3, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_widget_refresh, refreshPendingIntent)

        // 2. Plus button: opens MainActivity and immediately displays the New Task Dialog
        val addIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Tasks")
            putExtra("openAddTaskDialog", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val addPendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 10 + 4, addIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_widget_add, addPendingIntent)

        // 3. Settings button: opens MainActivity and focuses the Widgets settings tab
        val settingsIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Widgets")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val settingsPendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 10 + 5, settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_widget_settings, settingsPendingIntent)

        // Set adapter
        val serviceIntent = Intent(context, TaskWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        views.setRemoteAdapter(R.id.widget_list_view, serviceIntent)

        // Bind click broadcast template for task checkboxes toggle behavior
        val toggleIntent = Intent(context, CozyAlofzWidgetProvider::class.java)
        val togglePendingIntent = PendingIntent.getBroadcast(
            context, appWidgetId * 10 + 2, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        views.setPendingIntentTemplate(R.id.widget_list_view, togglePendingIntent)

        views.setEmptyView(R.id.widget_list_view, R.id.widget_empty_text)

        appWidgetManager.updateAppWidget(appWidgetId, views)
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list_view)
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val taskIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzWidgetProvider::class.java))
            if (taskIds.isNotEmpty()) {
                val intent = Intent(context, CozyAlofzWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, taskIds)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

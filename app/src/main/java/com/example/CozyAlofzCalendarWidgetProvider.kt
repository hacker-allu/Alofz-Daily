package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CozyAlofzCalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.cozy_alofz_calendar_widget)

        // Month formatted beautifully: e.g. "June 2026 📅"
        val cal = Calendar.getInstance()
        val monthSdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        views.setTextViewText(R.id.widget_calendar_title, "${monthSdf.format(cal.time)} 📅")

        // Setup "Open Event Planner" click action
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("targetTab", "Calendar")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 100 + 51, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_open_calendar, pendingIntent)

        // Setup the GridView adapter using RemoteViewsService:
        val serviceIntent = Intent(context, CozyAlofzCalendarWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        views.setRemoteAdapter(R.id.widget_calendar_grid, serviceIntent)

        // Bind pending intent template for grid cells click deep links
        val cellPendingIntent = PendingIntent.getActivity(
            context, appWidgetId * 100 + 52, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setPendingIntentTemplate(R.id.widget_calendar_grid, cellPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_calendar_grid)
    }

    companion object {
        fun triggerUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val calIds = appWidgetManager.getAppWidgetIds(ComponentName(context, CozyAlofzCalendarWidgetProvider::class.java))
            if (calIds.isNotEmpty()) {
                val intent = Intent(context, CozyAlofzCalendarWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, calIds)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
